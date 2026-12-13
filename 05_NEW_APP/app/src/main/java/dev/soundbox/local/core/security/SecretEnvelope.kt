package dev.soundbox.local.core.security

import java.util.Base64

/**
 * Wire format for a value protected by [SecretBox].
 *
 * Layout: `enc:v1:` + base64(iv || ciphertext)
 *
 * Kept free of Android APIs so the envelope can be unit tested on the JVM. The key itself never
 * leaves the Android Keystore; only the per-value IV and ciphertext are written to disk.
 */
object SecretEnvelope {

    const val PREFIX = "enc:v1:"
    const val IV_BYTES = 12

    data class Opened(val iv: ByteArray, val ciphertext: ByteArray)

    fun seal(iv: ByteArray, ciphertext: ByteArray): String {
        require(iv.size == IV_BYTES) { "Unexpected IV length" }
        val payload = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, payload, 0, iv.size)
        System.arraycopy(ciphertext, 0, payload, iv.size, ciphertext.size)
        return PREFIX + Base64.getEncoder().withoutPadding().encodeToString(payload)
    }

    fun open(stored: String): Opened? {
        if (!stored.startsWith(PREFIX)) return null
        val raw = runCatching {
            Base64.getDecoder().decode(stored.removePrefix(PREFIX))
        }.getOrNull() ?: return null
        if (raw.size <= IV_BYTES) return null
        return Opened(
            iv = raw.copyOfRange(0, IV_BYTES),
            ciphertext = raw.copyOfRange(IV_BYTES, raw.size)
        )
    }

    fun isEnvelope(stored: String?): Boolean = stored?.startsWith(PREFIX) == true
}
