package com.soundbox.india.update

import com.soundbox.india.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Queries the public GitHub Releases REST API using OkHttp & Coroutines.
 *
 * Features:
 * - Cache-busting headers (`Cache-Control: no-cache`) so new releases appear immediately
 * - Draft & prerelease filtering (falls back to `/releases` list if `/releases/latest` is 404/filtered)
 * - Prefers signed-metadata `update.json` asset when attached, falling back to GitHub Release API + `.sha256` asset
 * - Bounded retries on transient network / 5xx server failures
 * - Strict redirect host validation (`UpdateLogic.isAllowedHttpsUrl` in production)
 */
class GitHubReleaseClient(
    private val owner: String,
    private val repo: String,
    private val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    private val urlValidator: (String?) -> Boolean = UpdateLogic::isAllowedHttpsUrl,
    private val okHttpClient: OkHttpClient = defaultOkHttpClient()
) {

    fun isConfigured(): Boolean = OWNER.matches(owner) && REPO.matches(repo)

    fun endpoint(): String = "${apiBaseUrl.trimEnd('/')}/repos/$owner/$repo/releases/latest"

    fun listReleasesEndpoint(): String =
        "${apiBaseUrl.trimEnd('/')}/repos/$owner/$repo/releases?per_page=10"

    fun latestReleasesPageUrl(): String = if (isConfigured()) {
        "https://github.com/$owner/$repo/releases/latest"
    } else {
        ApkInstaller.OFFICIAL_RELEASES_URL
    }

    /**
     * Fetches the latest stable (non-draft, non-prerelease) release metadata.
     * Returns `Result.success(null)` when no published stable release exists yet (HTTP 404).
     */
    suspend fun fetchLatestOrNull(): Result<ReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured()) {
                throw UpdateException(OFFLINE_FRIENDLY_ERROR, UpdateFailureKind.API_UNAVAILABLE)
            }
            val latestBody = fetchTextWithRetry(
                url = endpoint(),
                accept = ACCEPT_JSON,
                allow404 = true,
                maxBytes = MAX_METADATA_BYTES
            )
            if (latestBody != null) {
                val json = parseJsonObjectOrThrow(latestBody)
                if (!isDraftOrPrerelease(json)) {
                    return@runCatching parseReleaseObject(json)
                }
            }

            // Fallback: list recent releases and choose the first published non-draft, non-prerelease entry.
            val listBody = fetchTextWithRetry(
                url = listReleasesEndpoint(),
                accept = ACCEPT_JSON,
                allow404 = true,
                maxBytes = MAX_METADATA_BYTES
            ) ?: return@runCatching null

            val array = runCatching { JSONArray(listBody) }
                .getOrElse { throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE, it) }

            for (i in 0 until array.length()) {
                val candidate = array.optJSONObject(i) ?: continue
                if (!isDraftOrPrerelease(candidate)) {
                    return@runCatching parseReleaseObject(candidate)
                }
            }
            null
        }
    }

    private suspend fun parseReleaseObject(json: JSONObject): ReleaseInfo {
        val tag = json.optString("tag_name")
        val body = json.optString("body")
        val releaseName = json.optString("name")
        val htmlUrl = json.optString("html_url").trim()
        val releasePageUrl = htmlUrl.takeIf { urlValidator(it) } ?: latestReleasesPageUrl()

        val assets = json.optJSONArray("assets")
        val apkAssets = mutableListOf<JSONObject>()
        var manifestAssetUrl: String? = null
        var shaAssetUrl: String? = null

        if (assets != null) {
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val assetName = asset.optString("name").trim()
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (assetName.equals("update.json", ignoreCase = true) && urlValidator(downloadUrl)) {
                    manifestAssetUrl = downloadUrl
                } else if (assetName.endsWith(".apk", ignoreCase = true)) {
                    apkAssets += asset
                } else if (assetName.endsWith(".sha256", ignoreCase = true) && urlValidator(downloadUrl)) {
                    shaAssetUrl = downloadUrl
                }
            }
        }

        val apkAsset = apkAssets.firstOrNull {
            it.optString("name").contains("sound", ignoreCase = true)
        } ?: apkAssets.firstOrNull()

        val assetApkName = apkAsset?.optString("name").orEmpty().take(120)
        val assetApkSize = apkAsset?.optLong("size", 0L) ?: 0L
        val assetApkUrl = apkAsset?.optString("browser_download_url")
            ?.trim()
            ?.takeIf { UpdateLogic.isApkAssetUrl(it, urlValidator) }

        // Prefer official update.json manifest asset if present & valid
        if (manifestAssetUrl != null) {
            val manifestRaw = runCatching {
                fetchTextWithRetry(
                    url = manifestAssetUrl,
                    accept = "application/json",
                    allow404 = true,
                    maxBytes = MAX_MANIFEST_BYTES
                )
            }.getOrNull()
            if (manifestRaw != null) {
                val manifest = UpdateLogic.parseUpdateManifest(manifestRaw, urlValidator)
                if (manifest != null) {
                    val fileName = manifest.apkUrl.substringAfterLast('/').substringBefore('?')
                        .ifBlank { assetApkName }
                        .take(120)
                    return ReleaseInfo(
                        versionCode = manifest.versionCode,
                        versionName = manifest.versionName,
                        notes = manifest.releaseNotes.ifBlank { UpdateLogic.sanitizeReleaseNotes(body) },
                        releasePageUrl = releasePageUrl,
                        apkName = fileName,
                        apkSize = assetApkSize,
                        sha256 = manifest.sha256,
                        apkUrl = manifest.apkUrl,
                        mandatory = manifest.mandatory
                    )
                }
            }
        }

        // Fallback: parse GitHub Release JSON + optional .sha256 asset
        val versionCode = UpdateLogic.parseVersionCodeLong(tag, body) ?: 0L
        val versionName = UpdateLogic.releaseVersionName(tag, releaseName, BuildConfig.VERSION_NAME)

        var resolvedSha256 = UpdateLogic.normalizeSha256(apkAsset?.optString("digest"))
            ?: UpdateLogic.findSha256InText(body)

        if (resolvedSha256 == null && shaAssetUrl != null) {
            val shaText = runCatching {
                fetchTextWithRetry(
                    url = shaAssetUrl,
                    accept = "text/plain",
                    allow404 = true,
                    maxBytes = MAX_SHA_FILE_BYTES
                )
            }.getOrNull()
            resolvedSha256 = UpdateLogic.normalizeSha256(shaText)
        }

        return ReleaseInfo(
            versionCode = versionCode,
            versionName = versionName,
            notes = UpdateLogic.sanitizeReleaseNotes(body),
            releasePageUrl = releasePageUrl,
            apkName = assetApkName,
            apkSize = assetApkSize,
            sha256 = resolvedSha256,
            apkUrl = assetApkUrl,
            mandatory = false
        )
    }

    private fun isDraftOrPrerelease(json: JSONObject): Boolean =
        json.optBoolean("draft", false) || json.optBoolean("prerelease", false)

    private fun parseJsonObjectOrThrow(raw: String): JSONObject =
        runCatching { JSONObject(raw) }
            .getOrElse { throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE, it) }

    private suspend fun fetchTextWithRetry(
        url: String,
        accept: String,
        allow404: Boolean,
        maxBytes: Long
    ): String? {
        var lastError: Throwable? = null
        for (attempt in 0 until MAX_ATTEMPTS) {
            try {
                return executeGetText(url, accept, allow404, maxBytes)
            } catch (e: UpdateException) {
                lastError = e
                val retryable = e.kind == UpdateFailureKind.NETWORK_ERROR || e.kind == UpdateFailureKind.API_UNAVAILABLE
                if (!retryable || attempt == MAX_ATTEMPTS - 1) throw e
            } catch (e: IOException) {
                lastError = e
                if (attempt == MAX_ATTEMPTS - 1) {
                    throw mapIoException(e)
                }
            }
            delay(RETRY_DELAYS_MS[attempt])
        }
        throw (lastError as? UpdateException) ?: UpdateException(OFFLINE_FRIENDLY_ERROR, UpdateFailureKind.NETWORK_ERROR)
    }

    private fun executeGetText(
        startUrl: String,
        accept: String,
        allow404: Boolean,
        maxBytes: Long
    ): String? {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!urlValidator(currentUrl)) {
                throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
            }
            val request = Request.Builder()
                .url(currentUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", accept)
                .header("Cache-Control", "no-cache")
                .header("Pragma", "no-cache")
                .header("User-Agent", "SoundBoxIndia-Android/${BuildConfig.VERSION_CODE}")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val code = response.code
                when {
                    code in 200..299 -> {
                        return readBoundedBody(response, maxBytes)
                    }
                    code == 404 -> {
                        if (allow404) return null
                        throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
                    }
                    code in 300..399 -> {
                        val location = response.header("Location")
                            ?: throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
                        val resolved = currentUrl.toHttpUrlOrNull()?.resolve(location)?.toString()
                            ?: throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
                        currentUrl = resolved
                    }
                    code >= 500 || code == 429 || code == 403 -> {
                        throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
                    }
                    else -> {
                        throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
                    }
                }
            }
        }
        throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
    }

    private fun readBoundedBody(response: Response, maxBytes: Long): String {
        val body = response.body ?: throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
        val contentLength = body.contentLength()
        if (contentLength > maxBytes) {
            throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
        }
        body.byteStream().use { stream ->
            val buffer = ByteArray(8 * 1024)
            var total = 0L
            val out = java.io.ByteArrayOutputStream()
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) {
                    throw UpdateException(API_UNAVAILABLE_ERROR, UpdateFailureKind.API_UNAVAILABLE)
                }
                out.write(buffer, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private fun mapIoException(e: IOException): UpdateException =
        when (e) {
            is UnknownHostException,
            is ConnectException,
            is SocketTimeoutException,
            is InterruptedIOException ->
                UpdateException(OFFLINE_FRIENDLY_ERROR, UpdateFailureKind.NETWORK_ERROR, e)
            else ->
                UpdateException(OFFLINE_FRIENDLY_ERROR, UpdateFailureKind.NETWORK_ERROR, e)
        }

    companion object {
        const val DEFAULT_API_BASE_URL = "https://api.github.com"

        const val OFFLINE_FRIENDLY_ERROR =
            "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया नेटवर्क जांचकर दोबारा प्रयास करें।"
        const val API_UNAVAILABLE_ERROR =
            "GitHub अपडेट सर्वर अभी उपलब्ध नहीं है। कृपया थोड़ी देर बाद दोबारा प्रयास करें।"
        const val ASSET_MISSING_ERROR =
            "नया वर्ज़न उपलब्ध है, लेकिन इस रिलीज़ में APK फ़ाइल मौजूद नहीं है।"
        const val BROWSER_OPEN_FRIENDLY_ERROR =
            "GitHub Releases पेज अभी नहीं खुल सका। कृपया ब्राउज़र सेटिंग जांचें।"

        private val OWNER = Regex("[A-Za-z0-9](?:[A-Za-z0-9._-]{0,98}[A-Za-z0-9])?")
        private val REPO = Regex("[A-Za-z0-9._-]{1,100}")
        private val RETRY_DELAYS_MS = longArrayOf(350L, 900L)
        private const val ACCEPT_JSON = "application/vnd.github+json"
        private const val CONNECT_TIMEOUT_SEC = 15L
        private const val READ_TIMEOUT_SEC = 30L
        private const val CALL_TIMEOUT_SEC = 45L
        private const val MAX_REDIRECTS = 5
        private const val MAX_ATTEMPTS = 3
        private const val MAX_METADATA_BYTES = 1_000_000L
        private const val MAX_MANIFEST_BYTES = 256_000L
        private const val MAX_SHA_FILE_BYTES = 1_024L

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SEC, TimeUnit.SECONDS)
            .writeTimeout(CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SEC, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
}
