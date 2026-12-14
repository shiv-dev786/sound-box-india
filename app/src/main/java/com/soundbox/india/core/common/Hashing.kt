package com.soundbox.india.core.common

import java.security.MessageDigest

private val HEX_DIGITS = "0123456789abcdef".toCharArray()

/**
 * Deterministic identifier for a dedup key. Not used for confidentiality.
 */
fun sha256(value: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    val chars = CharArray(bytes.size * 2)
    for (i in bytes.indices) {
        val unsigned = bytes[i].toInt() and 0xFF
        chars[i * 2] = HEX_DIGITS[unsigned ushr 4]
        chars[i * 2 + 1] = HEX_DIGITS[unsigned and 0x0F]
    }
    return String(chars)
}
