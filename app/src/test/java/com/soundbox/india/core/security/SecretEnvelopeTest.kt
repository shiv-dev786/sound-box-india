package com.soundbox.india.core.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretEnvelopeTest {

    private val iv = ByteArray(SecretEnvelope.IV_BYTES) { it.toByte() }
    private val ciphertext = "cipher-text".toByteArray()

    @Test
    fun sealProducesVersionedEnvelope() {
        val sealed = SecretEnvelope.seal(iv, ciphertext)
        assertTrue(sealed.startsWith("enc:v1:"))
        assertTrue(SecretEnvelope.isEnvelope(sealed))
    }

    @Test
    fun openRestoresIvAndCiphertext() {
        val opened = SecretEnvelope.open(SecretEnvelope.seal(iv, ciphertext))
        requireNotNull(opened)
        assertArrayEquals(iv, opened.iv)
        assertArrayEquals(ciphertext, opened.ciphertext)
    }

    @Test
    fun plaintextIsNotAnEnvelope() {
        assertFalse(SecretEnvelope.isEnvelope("Rahul Sharma"))
        assertNull(SecretEnvelope.open("Rahul Sharma"))
        assertNull(SecretEnvelope.open("enc:v1:not-base64!!"))
    }

    @Test
    fun truncatedPayloadIsRejected() {
        val truncated = "enc:v1:" + java.util.Base64.getEncoder()
            .withoutPadding()
            .encodeToString(ByteArray(SecretEnvelope.IV_BYTES))
        assertNull(SecretEnvelope.open(truncated))
    }

    @Test(expected = IllegalArgumentException::class)
    fun sealRejectsWrongIvLength() {
        SecretEnvelope.seal(ByteArray(8), ciphertext)
    }
}
