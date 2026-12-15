package com.soundbox.india.update

import com.soundbox.india.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/**
 * Queries the public GitHub Releases API to check whether a newer release of Sound Box India is
 * available and streams verified release APKs over HTTPS from allow-listed GitHub hosts only.
 */
class GitHubReleaseClient(
    private val owner: String,
    private val repo: String
) {

    fun isConfigured(): Boolean = OWNER.matches(owner) && REPO.matches(repo)

    fun endpoint(): String = "https://api.github.com/repos/$owner/$repo/releases/latest"

    fun latestReleasesPageUrl(): String = if (isConfigured()) {
        "https://github.com/$owner/$repo/releases/latest"
    } else {
        ApkInstaller.OFFICIAL_RELEASES_URL
    }

    /**
     * Fetches the latest published release metadata, or returns `Result.success(null)` when no
     * release has been published yet (HTTP 404) so the user cleanly sees "up to date".
     */
    suspend fun fetchLatestOrNull(): Result<ReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured()) throw UpdateException(OFFLINE_FRIENDLY_ERROR)
            val connection = openFollowingRedirects(endpoint(), ACCEPT_JSON, allow404 = true)
                ?: return@runCatching null
            try {
                val text = connection.inputStream.use { stream ->
                    readLimited(stream, MAX_METADATA_BYTES).toString(Charsets.UTF_8)
                }
                parseRelease(text)
            } finally {
                connection.disconnect()
            }
        }
    }

    /**
     * Downloads the release APK completely to a `.part` temporary file and atomically renames it
     * to [destination] only after all bytes are flushed and verified.
     */
    suspend fun downloadApk(
        url: String,
        destination: File,
        expectedSize: Long = 0L,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!UpdateLogic.isAllowedHttpsUrl(url)) {
                throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
            }
            val parent = destination.parentFile
                ?: throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
            parent.mkdirs()

            val tempFile = File(parent, "${destination.name}.part")
            if (tempFile.exists()) tempFile.delete()
            if (destination.exists()) destination.delete()

            val connection = openFollowingRedirects(url, ACCEPT_BINARY, allow404 = false)
                ?: throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)

            try {
                val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: expectedSize
                if (contentLength > MAX_APK_BYTES) {
                    throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
                }

                var totalRead = 0L
                var lastReportMs = 0L
                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            totalRead += read
                            if (totalRead > MAX_APK_BYTES) {
                                throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
                            }
                            output.write(buffer, 0, read)
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 120L) {
                                lastReportMs = now
                                onProgress(totalRead, contentLength)
                            }
                        }
                        output.flush()
                        runCatching { output.fd.sync() }
                    }
                }

                if (totalRead <= 0L) {
                    throw UpdateException("Downloaded update file was empty. Please try again.")
                }
                if (contentLength > 0L && totalRead != contentLength) {
                    throw UpdateException("Update download was incomplete. Please try again.")
                }

                onProgress(totalRead, if (contentLength > 0L) contentLength else totalRead)

                if (!tempFile.renameTo(destination)) {
                    tempFile.copyTo(destination, overwrite = true)
                    tempFile.delete()
                }
                if (!destination.isFile || destination.length() != totalRead) {
                    throw UpdateException("Could not save the downloaded update file.")
                }
                destination
            } catch (error: Throwable) {
                runCatching { tempFile.delete() }
                runCatching { destination.delete() }
                throw error
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun parseRelease(text: String): ReleaseInfo? {
        val json = runCatching { JSONObject(text) }
            .getOrElse { throw UpdateException(OFFLINE_FRIENDLY_ERROR) }
        val tag = json.optString("tag_name")
        val body = json.optString("body")
        val versionCode = UpdateLogic.parseVersionCode(tag, body) ?: 0
        val versionName = UpdateLogic.releaseVersionName(tag, json.optString("name"), BuildConfig.VERSION_NAME)
        val htmlUrl = json.optString("html_url").trim()
        val releasePageUrl = htmlUrl.takeIf { UpdateLogic.isAllowedHttpsUrl(it) }
            ?: latestReleasesPageUrl()

        val assets = json.optJSONArray("assets")
        val apkAssets = mutableListOf<JSONObject>()
        if (assets != null) {
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                    apkAssets += asset
                }
            }
        }
        val apk = apkAssets.firstOrNull {
            it.optString("name").contains("sound", ignoreCase = true)
        } ?: apkAssets.firstOrNull()

        val apkName = apk?.optString("name").orEmpty().take(120)
        val apkSize = apk?.optLong("size", 0L) ?: 0L
        val apkUrl = apk?.optString("browser_download_url")
            ?.trim()
            ?.takeIf { UpdateLogic.isAllowedHttpsUrl(it) }
        val sha256 = UpdateLogic.normalizeSha256(apk?.optString("digest"))
            ?: UpdateLogic.findSha256InText(body)

        return ReleaseInfo(
            versionCode = versionCode,
            versionName = versionName,
            notes = UpdateLogic.sanitizeReleaseNotes(body),
            releasePageUrl = releasePageUrl,
            apkName = apkName,
            apkSize = apkSize,
            sha256 = sha256,
            apkUrl = apkUrl
        )
    }

    private fun openFollowingRedirects(
        url: String,
        accept: String,
        allow404: Boolean
    ): HttpURLConnection? {
        var current = url
        repeat(MAX_REDIRECTS + 1) {
            if (!UpdateLogic.isAllowedHttpsUrl(current)) {
                throw UpdateException(OFFLINE_FRIENDLY_ERROR)
            }
            val connection = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "SoundBoxIndia-Android/${BuildConfig.VERSION_CODE}")
                setRequestProperty("Accept", accept)
            }
            when (connection.responseCode) {
                in 200..299 -> return connection
                404 -> {
                    connection.disconnect()
                    if (allow404) return null
                    throw UpdateException(OFFLINE_FRIENDLY_ERROR)
                }
                in 300..399 -> {
                    val location = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (location.isNullOrBlank()) {
                        throw UpdateException(OFFLINE_FRIENDLY_ERROR)
                    }
                    current = URL(URL(current), location).toString()
                }
                else -> {
                    connection.disconnect()
                    throw UpdateException(OFFLINE_FRIENDLY_ERROR)
                }
            }
        }
        throw UpdateException(OFFLINE_FRIENDLY_ERROR)
    }

    private fun readLimited(input: InputStream, limit: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw UpdateException(OFFLINE_FRIENDLY_ERROR)
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    companion object {
        const val OFFLINE_FRIENDLY_ERROR =
            "Unable to check right now. Please check your internet connection."
        const val DOWNLOAD_FRIENDLY_ERROR =
            "Unable to download the update right now. Please check your internet connection or use Browser Download."
        const val BROWSER_OPEN_FRIENDLY_ERROR =
            "Unable to open the releases page right now. Please check your browser settings."

        private val OWNER = Regex("[A-Za-z0-9](?:[A-Za-z0-9._-]{0,98}[A-Za-z0-9])?")
        private val REPO = Regex("[A-Za-z0-9._-]{1,100}")
        private const val ACCEPT_JSON = "application/vnd.github+json"
        private const val ACCEPT_BINARY = "application/octet-stream"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 5
        private const val MAX_METADATA_BYTES = 1_000_000L
        private const val MAX_APK_BYTES = 150L * 1024L * 1024L
    }
}
