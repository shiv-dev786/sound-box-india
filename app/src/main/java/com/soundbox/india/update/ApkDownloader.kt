package com.soundbox.india.update

import android.content.Context
import android.os.StatFs
import com.soundbox.india.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Reliable, HTTPS-only `.apk` downloader backed by OkHttp + Coroutines.
 *
 * - Rejects non-APK URLs (never downloads `.zip` or source tarballs)
 * - Enforces allow-listed GitHub hosts across every redirect hop
 * - Checks free internal storage via [StatFs] before and during download
 * - Stores APKs privately in `filesDir/updates/` and cleans up incomplete `.part` files on failure
 */
class ApkDownloader(
    private val context: Context,
    private val okHttpClient: OkHttpClient = defaultDownloadClient(),
    private val urlValidator: (String?) -> Boolean = UpdateLogic::isAllowedHttpsUrl,
    private val availableBytesProvider: (File) -> Long = ::defaultAvailableBytes
) {

    fun updatesDirectory(): File = File(context.filesDir, UPDATES_DIR_NAME).apply {
        if (!exists()) mkdirs()
    }

    fun cleanupDownloads() {
        runCatching {
            val dir = File(context.filesDir, UPDATES_DIR_NAME)
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { file -> file.delete() }
            }
        }
    }

    suspend fun downloadApk(
        release: ReleaseInfo,
        onProgress: (bytesDownloaded: Long, totalBytes: Long, percent: Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val apkUrl = release.apkUrl?.trim()
        if (!UpdateLogic.isApkAssetUrl(apkUrl, urlValidator)) {
            return@withContext Result.failure(
                UpdateException(GitHubReleaseClient.ASSET_MISSING_ERROR, UpdateFailureKind.ASSET_MISSING)
            )
        }

        val updatesDir = updatesDirectory()
        val finalName = "SoundBoxIndia-${release.versionCode}.apk"
        val finalFile = File(updatesDir, finalName)
        val partFile = File(updatesDir, "$finalName.part")

        // Remove stale APKs / partial downloads from earlier attempts
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.name != finalName) {
                existing.delete()
            }
        }
        if (partFile.exists()) partFile.delete()
        if (finalFile.exists()) finalFile.delete()

        val expectedMinimumBytes = maxOf(
            if (release.apkSize > 0L) release.apkSize + STORAGE_SAFETY_BUFFER_BYTES else 0L,
            MIN_REQUIRED_STORAGE_BYTES
        )
        val freeBytes = availableBytesProvider(updatesDir)
        if (freeBytes in 0 until expectedMinimumBytes) {
            return@withContext Result.failure(
                UpdateException(
                    INSUFFICIENT_STORAGE_ERROR,
                    UpdateFailureKind.INSUFFICIENT_STORAGE
                )
            )
        }

        runCatching {
            val response = openApkFollowingRedirects(apkUrl!!)
            response.use { res ->
                val body = res.body ?: throw UpdateException(
                    DOWNLOAD_FAILED_ERROR,
                    UpdateFailureKind.NETWORK_ERROR
                )
                val contentType = res.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    throw UpdateException(
                        GitHubReleaseClient.ASSET_MISSING_ERROR,
                        UpdateFailureKind.ASSET_MISSING
                    )
                }

                val headerLength = body.contentLength().takeIf { it > 0L } ?: release.apkSize
                if (headerLength > 0L) {
                    val currentFree = availableBytesProvider(updatesDir)
                    if (currentFree in 0 until (headerLength + STORAGE_SAFETY_BUFFER_BYTES)) {
                        throw UpdateException(
                            INSUFFICIENT_STORAGE_ERROR,
                            UpdateFailureKind.INSUFFICIENT_STORAGE
                        )
                    }
                }

                var downloaded = 0L
                var lastReportedPercent = -1
                var lastReportTimeMs = 0L
                onProgress(0L, headerLength, 0)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val percent = if (headerLength > 0L) {
                                ((downloaded * 100L) / headerLength).toInt().coerceIn(0, 100)
                            } else {
                                0
                            }
                            val now = System.currentTimeMillis()
                            if (percent != lastReportedPercent && (percent - lastReportedPercent >= 2 || now - lastReportTimeMs >= 150L || percent == 100)) {
                                lastReportedPercent = percent
                                lastReportTimeMs = now
                                onProgress(downloaded, headerLength, percent)
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L || (headerLength > 0L && downloaded != headerLength)) {
                    throw UpdateException(DOWNLOAD_INCOMPLETE_ERROR, UpdateFailureKind.NETWORK_ERROR)
                }
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                onProgress(downloaded, downloaded, 100)
                finalFile
            }
        }.onFailure { error ->
            runCatching { partFile.delete() }
            runCatching { finalFile.delete() }
        }.recoverCatching { error ->
            when (error) {
                is UpdateException -> throw error
                is IOException -> {
                    val msg = error.message.orEmpty()
                    if (msg.contains("ENOSPC", ignoreCase = true) || msg.contains("No space", ignoreCase = true)) {
                        throw UpdateException(INSUFFICIENT_STORAGE_ERROR, UpdateFailureKind.INSUFFICIENT_STORAGE, error)
                    }
                    throw UpdateException(DOWNLOAD_FAILED_ERROR, UpdateFailureKind.NETWORK_ERROR, error)
                }
                else -> throw error
            }
        }
    }

    private fun openApkFollowingRedirects(startUrl: String): okhttp3.Response {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!urlValidator(currentUrl)) {
                throw UpdateException(GitHubReleaseClient.API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
            }
            val request = Request.Builder()
                .url(currentUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream")
                .header("User-Agent", "SoundBoxIndia-Android/${BuildConfig.VERSION_CODE}")
                .build()

            val response = okHttpClient.newCall(request).execute()
            val code = response.code
            when {
                code in 200..299 -> return response
                code == 404 -> {
                    response.close()
                    throw UpdateException(GitHubReleaseClient.ASSET_MISSING_ERROR, UpdateFailureKind.ASSET_MISSING)
                }
                code in 300..399 -> {
                    val location = response.header("Location")
                    response.close()
                    if (location.isNullOrBlank()) {
                        throw UpdateException(DOWNLOAD_FAILED_ERROR, UpdateFailureKind.NETWORK_ERROR)
                    }
                    currentUrl = currentUrl.toHttpUrlOrNull()?.resolve(location)?.toString()
                        ?: throw UpdateException(DOWNLOAD_FAILED_ERROR, UpdateFailureKind.NETWORK_ERROR)
                }
                else -> {
                    response.close()
                    throw UpdateException(DOWNLOAD_FAILED_ERROR, UpdateFailureKind.API_UNAVAILABLE)
                }
            }
        }
        throw UpdateException(DOWNLOAD_FAILED_ERROR, UpdateFailureKind.NETWORK_ERROR)
    }

    companion object {
        const val UPDATES_DIR_NAME = "updates"
        const val MIN_REQUIRED_STORAGE_BYTES = 30L * 1024L * 1024L
        const val STORAGE_SAFETY_BUFFER_BYTES = 20L * 1024L * 1024L

        const val INSUFFICIENT_STORAGE_ERROR =
            "फोन में पर्याप्त खाली स्टोरेज नहीं है। कृपया कुछ जगह खाली करके दोबारा प्रयास करें।"
        const val DOWNLOAD_FAILED_ERROR =
            "अपडेट डाउनलोड नहीं हो सका। कृपया इंटरनेट कनेक्शन जांचकर दोबारा प्रयास करें।"
        const val DOWNLOAD_INCOMPLETE_ERROR =
            "डाउनलोड अधूरा रह गया। अधूरी फ़ाइल हटा दी गई है, कृपया दोबारा डाउनलोड करें।"

        private const val MAX_REDIRECTS = 6

        fun defaultDownloadClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        private fun defaultAvailableBytes(dir: File): Long = runCatching {
            val target = if (dir.exists()) dir else dir.parentFile ?: dir
            StatFs(target.absolutePath).availableBytes
        }.getOrDefault(Long.MAX_VALUE)
    }
}
