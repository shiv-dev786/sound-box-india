package dev.soundbox.local.update

import dev.soundbox.local.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Talks only to the public GitHub Releases API. No token is ever embedded or sent: the update
 * repository is expected to be public and contain release artifacts only.
 *
 * Every URL (including each redirect hop) is checked against [UpdateLogic.ALLOWED_UPDATE_HOSTS]
 * and must be HTTPS. Response sizes are capped so a hostile/broken endpoint cannot exhaust disk.
 */
class GitHubReleaseClient(
    private val owner: String,
    private val repo: String
) {

    fun isConfigured(): Boolean = OWNER.matches(owner) && REPO.matches(repo)

    fun endpoint(): String = "https://api.github.com/repos/$owner/$repo/releases/latest"

    suspend fun fetchLatest(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured()) throw UpdateException("Update channel is not configured.")
            val connection = openFollowingRedirects(endpoint(), ACCEPT_JSON)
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

    suspend fun download(
        release: ReleaseInfo,
        directory: File,
        onProgress: (bytes: Long, total: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!UpdateLogic.isAllowedHttpsUrl(release.apkUrl)) {
                throw UpdateException("Blocked update URL.")
            }
            if (!directory.isDirectory && !directory.mkdirs()) {
                throw UpdateException("Could not create the update folder.")
            }
            val target = File(directory, "update-${release.versionCode}.apk")
            val partial = File(directory, target.name + ".part")
            partial.delete()

            val connection = openFollowingRedirects(release.apkUrl, ACCEPT_OCTET)
            try {
                val declared = connection.contentLengthLong
                val total = if (declared > 0) declared else release.apkSize
                if (total > MAX_APK_BYTES) {
                    throw UpdateException("The update APK is larger than the allowed limit.")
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
                                throw UpdateException("The update APK is larger than the allowed limit.")
                            }
                            output.write(buffer, 0, read)
                            onProgress(copied, total)
                        }
                    }
                }
                if (release.apkSize > 0 && copied != release.apkSize) {
                    throw UpdateException("The download size does not match the release metadata.")
                }
                if (declared > 0 && copied != declared) {
                    throw UpdateException("The download was incomplete.")
                }
                if (!partial.renameTo(target)) {
                    throw UpdateException("Could not store the downloaded update.")
                }
                target
            } finally {
                connection.disconnect()
                partial.delete()
            }
        }
    }

    private fun parseRelease(text: String): ReleaseInfo {
        val json = runCatching { JSONObject(text) }
            .getOrElse { throw UpdateException("GitHub returned an unreadable release.") }
        val tag = json.optString("tag_name")
        val body = json.optString("body")
        val versionCode = UpdateLogic.parseVersionCode(tag, body)
            ?: throw UpdateException("This release does not declare a versionCode (tag like v1.0-2).")
        val versionName = UpdateLogic.releaseVersionName(tag, json.optString("name"), versionCode.toString())
        val assets = json.optJSONArray("assets")
            ?: throw UpdateException("This release has no attached files.")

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
            it.optString("name").contains("sound_box_india", ignoreCase = true)
        } ?: apkAssets.firstOrNull() ?: throw UpdateException("This release has no APK attached.")

        val apkName = apk.optString("name").take(120)
        val apkUrl = apk.optString("browser_download_url")
        if (!UpdateLogic.isAllowedHttpsUrl(apkUrl)) {
            throw UpdateException("The release APK link is not a trusted GitHub HTTPS URL.")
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

    /** Small `.sha256` sidecar download; same host allow-list and a tight size cap. */
    private fun fetchChecksum(url: String): String? = runCatching {
        val connection = openFollowingRedirects(url, ACCEPT_OCTET)
        try {
            val text = connection.inputStream.use { stream ->
                readLimited(stream, MAX_CHECKSUM_BYTES).toString(Charsets.UTF_8)
            }
            UpdateLogic.normalizeSha256(text)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun openFollowingRedirects(url: String, accept: String): HttpURLConnection {
        var current = url
        repeat(MAX_REDIRECTS + 1) {
            if (!UpdateLogic.isAllowedHttpsUrl(current)) {
                throw UpdateException("Blocked update URL.")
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
                in 300..399 -> {
                    val location = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (location.isNullOrBlank()) {
                        throw UpdateException("GitHub redirect without a target.")
                    }
                    current = URL(URL(current), location).toString()
                }
                else -> {
                    connection.disconnect()
                    throw UpdateException("GitHub returned HTTP $code.")
                }
            }
        }
        throw UpdateException("Too many redirects.")
    }

    private fun readLimited(input: InputStream, limit: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) throw UpdateException("The update response is too large.")
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private companion object {
        val OWNER = Regex("[A-Za-z0-9](?:[A-Za-z0-9._-]{0,98}[A-Za-z0-9])?")
        val REPO = Regex("[A-Za-z0-9._-]{1,100}")
        const val ACCEPT_JSON = "application/vnd.github+json"
        const val ACCEPT_OCTET = "application/octet-stream"
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val MAX_REDIRECTS = 5
        const val MAX_METADATA_BYTES = 1_000_000L
        const val MAX_CHECKSUM_BYTES = 8_192L
        const val MAX_APK_BYTES = 200L * 1024 * 1024
        const val BUFFER_BYTES = 64 * 1024
    }
}
