package com.soundbox.india.core.security

import com.soundbox.india.testutil.FakeAndroidKeyStore
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecretBoxSecurityTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun installKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @Test
    fun verifyEncryptionRoundTripSucceedsWithActiveKeystore() {
        val status = SecretBox.verifyEncryptionRoundTrip()
        assertTrue(status.verifiedReady)
        assertFalse(status.fallbackActive)
        assertTrue(SecretBox.isKeystoreReady())
    }

    @Test
    fun writeAndReadPreserveSensitiveUnicodeAndUseEnvelopeFormat() {
        val sample = "verma.kirana@okicici • ₹1,250.50"
        val sealed = SecretBox.write(sample)
        assertTrue(SecretBox.isEncrypted(sealed))
        assertFalse(sealed.contains("verma.kirana"))
        assertEquals(sample, SecretBox.read(sealed))
    }

    @Test
    fun portablePassphraseEncryptionRoundTripAndHeaderDetectionWork() {
        val payload = """{"app":"Sound Box India","schemaVersion":2}""".toByteArray(Charsets.UTF_8)
        val pass = "Merchant#2026".toCharArray()
        val sealed = SecretBox.encryptBytesWithPassphrase(payload, pass)

        assertTrue(SecretBox.isPassphraseFileEncrypted(sealed))
        assertFalse(SecretBox.isKeystoreFileEncrypted(sealed))

        val decrypted = SecretBox.decryptBytesWithPassphrase(sealed, "Merchant#2026".toCharArray())
        assertArrayEquals(payload, decrypted)
    }

    @Test(expected = IllegalArgumentException::class)
    fun portablePassphraseEncryptionRejectsShortPassphrase() {
        SecretBox.encryptBytesWithPassphrase("test".toByteArray(), "12345".toCharArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun portablePassphraseDecryptionRejectsWrongPassphrase() {
        val sealed = SecretBox.encryptBytesWithPassphrase("secret-data".toByteArray(), "correctPass".toCharArray())
        SecretBox.decryptBytesWithPassphrase(sealed, "wrongPass".toCharArray())
    }

    @Test(expected = IllegalArgumentException::class)
    fun portablePassphraseDecryptionDetectsTamperedCiphertext() {
        val sealed = SecretBox.encryptBytesWithPassphrase("secret-data".toByteArray(), "correctPass".toCharArray())
        // Flip the final byte inside the GCM tag
        sealed[sealed.lastIndex] = (sealed[sealed.lastIndex].toInt() xor 0xFF).toByte()
        SecretBox.decryptBytesWithPassphrase(sealed, "correctPass".toCharArray())
    }
}
