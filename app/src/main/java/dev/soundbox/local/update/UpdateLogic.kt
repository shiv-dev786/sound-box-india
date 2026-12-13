package dev.soundbox.local.update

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

    fun isNewer(latest: Int, installed: Int): Boolean = latest > installed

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
     * Release notes are untrusted display text: control characters are removed, length is capped
     * and they are always rendered as plain text (never HTML), so they cannot inject UI or logs.
     */
    fun sanitizeReleaseNotes(raw: String?, maxChars: Int = 4000): String {
        val cleaned = raw.orEmpty()
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .filter { it == '\n' || it == '\t' || !it.isISOControl() }
            .trim()
        return if (cleaned.length <= maxChars) cleaned else cleaned.take(maxChars).trimEnd() + "…"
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
