package com.soundbox.india.update

import org.json.JSONObject
import java.net.URI
import java.util.Locale

/**
 * Pure, JVM-testable rules for the updater. Keeping URL/checksum/version/manifest parsing here
 * allows all security-critical decisions to be thoroughly covered by unit tests.
 */
object UpdateLogic {

    /** The only hosts the updater may ever contact (GitHub API, release page, asset CDN). */
    val ALLOWED_UPDATE_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val TAG_VERSION_CODE = Regex("""[-+_](\d{1,9})$""")
    private val BODY_VERSION_CODE = Regex("""(?im)^\s*versionCode\s*[:=]\s*(\d{1,9})\s*$""")
    private val SHA256 = Regex("""^[a-fA-F0-9]{64}$""")
    private val SHA256_IN_TEXT = Regex("""(?i)sha-?256\s*[:=]?\s*([a-fA-F0-9]{64})""")
    private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val CODE_FENCE_REGEX = Regex("""```[\s\S]*?```""")
    private val HASH_LINE_REGEX = Regex("""(?im)^.*(?:sha-?256|versionCode)\s*[:=].*$""")

    fun isNewer(latest: Int, installed: Int): Boolean = latest > installed

    fun isNewer(latest: Long, installed: Long): Boolean = latest > installed

    /**
     * Compares semantic version strings such as `"1.0.4"` vs `"1.0.3"` (tolerant of leading `v`
     * and suffixes like `-beta`). Returns true only when [latestName] is strictly greater.
     */
    fun isSemverNewer(latestName: String, installedName: String): Boolean {
        val latest = parseSemverParts(latestName)
        val installed = parseSemverParts(installedName)
        if (latest.isEmpty() || installed.isEmpty()) return false
        val maxLen = maxOf(latest.size, installed.size)
        for (i in 0 until maxLen) {
            val l = latest.getOrElse(i) { 0 }
            val c = installed.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    /**
     * Authoritative update comparison: compares `versionCode` strictly numerically so Android
     * never attempts a downgrade or relies on alphabetical `versionName` ordering.
     */
    fun isReleaseNewer(
        latestCode: Long,
        latestName: String,
        installedCode: Long,
        installedName: String
    ): Boolean = if (latestCode > 0L) {
        isNewer(latestCode, installedCode)
    } else {
        isSemverNewer(latestName, installedName)
    }

    fun isReleaseNewer(
        latestCode: Int,
        latestName: String,
        installedCode: Int,
        installedName: String
    ): Boolean = isReleaseNewer(
        latestCode = latestCode.toLong(),
        latestName = latestName,
        installedCode = installedCode.toLong(),
        installedName = installedName
    )

    private fun parseSemverParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (clean.isEmpty()) return emptyList()
        return clean.split('.').mapNotNull { it.trim().toIntOrNull() }
    }

    /**
     * Only HTTPS on an allow-listed GitHub host, no embedded credentials, no non-standard port.
     */
    fun isAllowedHttpsUrl(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.userInfo != null) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host in ALLOWED_UPDATE_HOSTS
    }

    /**
     * Ensures the download URL points to an `.apk` file (never a `.zip` or source tarball).
     */
    fun isApkAssetUrl(
        raw: String?,
        urlValidator: (String?) -> Boolean = ::isAllowedHttpsUrl
    ): Boolean {
        if (!urlValidator(raw)) return false
        val path = runCatching { URI(raw!!.trim()).path.orEmpty() }.getOrDefault("")
        if (!path.endsWith(".apk", ignoreCase = true)) return false
        val lower = path.lowercase(Locale.ROOT)
        if ("/archive/" in lower || "/zipball/" in lower || "/tarball/" in lower) return false
        return true
    }

    /**
     * Validates and parses an `update.json` manifest published in a GitHub release.
     * Required keys: `versionName`, `versionCode` (> 0), `apkUrl` (valid `.apk` URL),
     * `sha256` (64-char hex). Optional keys: `releaseNotes`, `mandatory`.
     */
    fun parseUpdateManifest(
        rawJson: String,
        urlValidator: (String?) -> Boolean = ::isAllowedHttpsUrl
    ): UpdateManifest? {
        val json = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val versionName = json.optString("versionName").trim()
        val versionCode = json.optLong("versionCode", -1L)
        val apkUrl = json.optString("apkUrl").trim()
        val sha256 = normalizeSha256(json.optString("sha256"))
        if (versionName.isBlank() || versionCode <= 0L) return null
        if (!isApkAssetUrl(apkUrl, urlValidator)) return null
        if (sha256 == null) return null
        val notes = sanitizeReleaseNotes(json.optString("releaseNotes"))
        val mandatory = json.optBoolean("mandatory", false)
        return UpdateManifest(
            versionName = versionName.take(32),
            versionCode = versionCode,
            apkUrl = apkUrl,
            sha256 = sha256,
            releaseNotes = notes,
            mandatory = mandatory
        )
    }

    fun resolveApkDownloadUrl(
        apkUrl: String?,
        releasePageUrl: String?,
        fallbackUrl: String = ApkInstaller.OFFICIAL_RELEASES_URL
    ): String {
        apkUrl?.trim()?.takeIf { isAllowedHttpsUrl(it) }?.let { return it }
        releasePageUrl?.trim()?.takeIf { isAllowedHttpsUrl(it) }?.let { return it }
        fallbackUrl.trim().takeIf { isAllowedHttpsUrl(it) }?.let { return it }
        return ApkInstaller.OFFICIAL_RELEASES_URL
    }

    fun parseVersionCode(tag: String?, body: String?): Int? =
        parseVersionCodeLong(tag, body)?.toInt()

    fun parseVersionCodeLong(tag: String?, body: String?): Long? {
        TAG_VERSION_CODE.find(tag?.trim().orEmpty())
            ?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
            ?.let { return it }
        BODY_VERSION_CODE.find(body.orEmpty())
            ?.groupValues?.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L }
            ?.let { return it }
        return null
    }

    /** `v1.0-2` -> `1.0`; falls back to the release name or the installed name. */
    fun releaseVersionName(tag: String?, releaseName: String?, fallback: String): String {
        val fromTag = tag?.trim().orEmpty()
            .removePrefix("v")
            .removePrefix("V")
            .replace(TAG_VERSION_CODE, "")
            .trim()
        return fromTag.ifBlank { releaseName?.trim().orEmpty() }
            .ifBlank { fallback }
            .take(32)
    }

    /** Accepts `sha256:<hex>`, `<hex>`, or a checksum-file line (`<hex>  app.apk`). */
    fun normalizeSha256(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        val withoutPrefix = value.removePrefix("sha256:").removePrefix("SHA256:")
        val token = withoutPrefix.split(Regex("""\s+""")).firstOrNull() ?: return null
        return token.lowercase(Locale.ROOT).takeIf { SHA256.matches(it) }
    }

    fun findSha256InText(text: String?): String? =
        SHA256_IN_TEXT.find(text.orEmpty())?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)

    /**
     * Release notes are untrusted display text: control characters, raw URLs, code blocks, and
     * technical checksum/versionCode lines are stripped so only clean highlights reach the UI.
     */
    fun sanitizeReleaseNotes(raw: String?, maxChars: Int = 600): String {
        val stripped = raw.orEmpty()
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(CODE_FENCE_REGEX, "")
            .replace(HASH_LINE_REGEX, "")
            .replace(URL_REGEX, "")
            .replace(Regex("""(?m)^#+\s*"""), "")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .filter { it == '\n' || it == '\t' || !it.isISOControl() }
            .trim()
        return if (stripped.length <= maxChars) stripped else stripped.take(maxChars).trimEnd() + "…"
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return if (unit == 0) "$bytes B" else String.format(Locale.US, "%.1f %s", value, units[unit])
    }
}
