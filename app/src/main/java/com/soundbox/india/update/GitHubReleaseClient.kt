package com.soundbox.india.update

import com.soundbox.india.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Queries the public GitHub Releases API silently in the background. No token is ever embedded.
 * Every URL (including redirect hops) is validated against [UpdateLogic.ALLOWED_UPDATE_HOSTS]
 * over HTTPS. Never exposes raw URLs, repository slugs, JSON, or HTTP codes in user-facing errors.
 */
class GitHubReleaseClient(
    private val owner: String,
    private val repo: String
) {

    fun isConfigured(): Boolean = OWNER.matches(owner) && REPO.matches(repo)

    fun endpoint(): String = "https://api.github.com/repos/$owner/$repo/releases/latest"

    /**
     * Fetches the latest published release, or returns `Result.success(null)` when no release has
     * been published yet (HTTP 404) so the user cleanly sees "up to date".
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

    suspend fun fetchLatest(): Result<ReleaseInfo> = fetchLatestOrNull().mapCatching { release ->
        release ?: throw UpdateException(OFFLINE_FRIENDLY_ERROR)
    }

    suspend fun download(
        release: ReleaseInfo,
        directory: File,
        onProgress: (bytes: Long, total: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!UpdateLogic.isAllowedHttpsUrl(release.apkUrl)) {
                throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
            }
            if (!directory.isDirectory && !directory.mkdirs()) {
                throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
            }
            val safeTag = release.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val target = File(directory, "soundbox-update-$safeTag.apk")
            val partial = File(directory, target.name + ".part")
            partial.delete()

            val connection = openFollowingRedirects(release.apkUrl, ACCEPT_OCTET, allow404 = false)
                ?: throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
            try {
                val declared = connection.contentLengthLong
                val total = if (declared > 0) declared else release.apkSize
                if (total > MAX_APK_BYTES) {
                    throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
                }
                var copied = 0L
                connection.inputStream.use { input ->
                    partial.outputStream().buffered().use { output ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            copied += read
                            if (copied > MAX_APK_BYTES) {
                                throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
                            }
                            output.write(buffer, 0, read)
                            onProgress(copied, total)
                        }
                    }
                }
                if (release.apkSize > 0 && copied != release.apkSize) {
                    throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
                }
                if (declared > 0 && copied != declared) {
                    throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
                }
                if (target.exists()) target.delete()
                if (!partial.renameTo(target)) {
                    throw UpdateException(DOWNLOAD_FRIENDLY_ERROR)
                }
                target
            } finally {
                connection.disconnect()
                partial.delete()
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
        val assets = json.optJSONArray("assets") ?: return null

        val apkAssets = mutableListOf<JSONObject>()
        var checksumAsset: JSONObject? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            when {
                name.endsWith(".apk", ignoreCase = true) -> apkAssets += asset
                name.endsWith(".sha256", ignoreCase = true) -> if (checksumAsset == null) {
                    checksumAsset = asset
                }
            }
        }
        val apk = apkAssets.firstOrNull {
            it.optString("name").contains("sound", ignoreCase = true)
        } ?: apkAssets.firstOrNull() ?: return null

        val apkName = apk.optString("name").take(120)
        val apkUrl = apk.optString("browser_download_url")
        if (!UpdateLogic.isAllowedHttpsUrl(apkUrl)) {
            throw UpdateException(OFFLINE_FRIENDLY_ERROR)
        }

        var sha256 = UpdateLogic.normalizeSha256(apk.optString("digest"))
            ?: UpdateLogic.findSha256InText(body)
        if (sha256 == null) {
            val checksumUrl = checksumAsset?.optString("browser_download_url")
            if (checksumUrl != null && UpdateLogic.isAllowedHttpsUrl(checksumUrl)) {
                sha256 = fetchChecksum(checksumUrl)
            }
        }

        return ReleaseInfo(
            versionCode = versionCode,
            versionName = versionName,
            notes = UpdateLogic.sanitizeReleaseNotes(body),
            apkName = apkName,
            apkUrl = apkUrl,
            apkSize = apk.optLong("size", 0L),
            sha256 = sha256
        )
    }

    private fun fetchChecksum(url: String): String? = runCatching {
        val connection = openFollowingRedirects(url, ACCEPT_OCTET, allow404 = true) ?: return@runCatching null
        try {
            val text = connection.inputStream.use { stream ->
                readLimited(stream, MAX_CHECKSUM_BYTES).toString(Charsets.UTF_8)
            }
            UpdateLogic.normalizeSha256(text)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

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
            when (val code = connection.responseCode) {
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
            "Unable to download update right now. Please check your internet connection."

        private val OWNER = Regex("[A-Za-z0-9](?:[A-Za-z0-9._-]{0,98}[A-Za-z0-9])?")
        private val REPO = Regex("[A-Za-z0-9._-]{1,100}")
        private const val ACCEPT_JSON = "application/vnd.github+json"
        private const val ACCEPT_OCTET = "application/octet-stream"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 25_000
        private const val MAX_REDIRECTS = 5
        private const val MAX_METADATA_BYTES = 1_000_000L
        private const val MAX_CHECKSUM_BYTES = 8_192L
        private const val MAX_APK_BYTES = 200L * 1024 * 1024
        private const val BUFFER_BYTES = 64 * 1024
    }
}
