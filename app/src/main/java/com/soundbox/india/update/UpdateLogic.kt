package com.soundbox.india.update

import java.util.Locale

/**
 * Pure, JVM-testable rules for the updater. Keeping URL/checksum/version parsing here means the
 * security-critical decisions are covered by unit tests without an Android device.
 */
object UpdateLogic {

    /** The only hosts the updater may ever contact (GitHub API, release page, asset CDN). */
    val ALLOWED_UPDATE_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    private val TAG_VERSION_CODE = Regex("""[-+_](\d{1,9})$""")
    private val BODY_VERSION_CODE = Regex("""(?im)^\s*versionCode\s*[:=]\s*(\d{1,9})\s*$""")
    private val SHA256 = Regex("""^[a-fA-F0-9]{64}$""")
    private val SHA256_IN_TEXT = Regex("""(?i)sha-?256\s*[:=]?\s*([a-fA-F0-9]{64})""")
    private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val CODE_FENCE_REGEX = Regex("""```[\s\S]*?```""")
    private val HASH_LINE_REGEX = Regex("""(?im)^.*(?:sha-?256|versionCode)\s*[:=].*$""")

    fun isNewer(latest: Int, installed: Int): Boolean = latest > installed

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
     * Authoritative update comparison: when the remote release declares a positive Android
     * `versionCode`, compare `versionCode` strictly so Android never attempts a downgrade.
     * Fall back to semantic version comparison only when no `versionCode` is present.
     */
    fun isReleaseNewer(
        latestCode: Int,
        latestName: String,
        installedCode: Int,
        installedName: String
    ): Boolean = if (latestCode > 0) {
        isNewer(latestCode, installedCode)
    } else {
        isSemverNewer(latestName, installedName)
    }

    private fun parseSemverParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (clean.isEmpty()) return emptyList()
        return clean.split('.').mapNotNull { it.trim().toIntOrNull() }
    }

    /**
     * Only HTTPS on an allow-listed host, no embedded credentials and no non-standard port.
     * Redirect hops are validated with the same rule, so a GitHub redirect can never downgrade
     * the updater to plaintext or to an unrelated host.
     */
    fun isAllowedHttpsUrl(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val uri = runCatching { java.net.URI(raw.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.userInfo != null) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host in ALLOWED_UPDATE_HOSTS
    }

    /**
     * Resolves the direct HTTPS APK download URL for the "Install update now" browser action,
     * falling back cleanly to the release page URL or official releases URL if no direct `.apk`
     * asset URL is present or allow-listed.
     */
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

    /**
     * The release must declare its Android versionCode. Preferred tag shape: `v1.0-2`
     * (versionName-versionCode). A `versionCode: 2` line in the release body is also accepted.
     */
    fun parseVersionCode(tag: String?, body: String?): Int? {
        TAG_VERSION_CODE.find(tag?.trim().orEmpty())
            ?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
            ?.let { return it }
        BODY_VERSION_CODE.find(body.orEmpty())
            ?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it > 0 }
            ?.let { return it }
        return null
    }

    /** `v1.0-2` -> `1.0`; falls back to the release name or the installed name. */
    fun releaseVersionName(tag: String?, releaseName: String?, fallback: String): String {
        val fromTag = tag?.trim().orEmpty()
            .removePrefix("v")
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
        return if (unit == 0) "${bytes} B" else String.format(Locale.US, "%.1f %s", value, units[unit])
    }
}
