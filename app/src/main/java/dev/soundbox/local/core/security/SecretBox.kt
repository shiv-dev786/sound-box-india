package dev.soundbox.local.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dev.soundbox.local.core.common.AppLog
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM encryption backed by the Android Keystore.
 *
 * The key is generated on first use and is not exportable: it never appears in code, resources,
 * preferences or the database. Every value gets a fresh 96-bit IV from the cipher, which is stored
 * in front of the ciphertext inside an [SecretEnvelope] envelope.
 *
 * Values written before encryption existed are still readable ([read] returns them unchanged), so
 * the Room migration in [dev.soundbox.local.data.db.LegacyDatabaseMigrator] can upgrade rows in
 * place without losing history. If the Keystore is temporarily unavailable, [write] keeps the
 * value usable instead of failing the caller; [read] returns an empty string for an envelope it
 * cannot open rather than crashing.
 */
object SecretBox {

    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "soundbox_secret_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128

    /**
     * Keystore lookups cross a binder boundary, so the key is cached for the process lifetime.
     * Without this, reading a large history would perform two Keystore lookups per row.
     */
    @Volatile
    private var cachedKey: SecretKey? = null

    fun isEncrypted(value: String?): Boolean = SecretEnvelope.isEnvelope(value)

    /** Encrypts [value], returning an envelope string (or the raw value if the Keystore is unusable). */
    fun write(value: String): String {
        if (value.isEmpty() || isEncrypted(value)) return value
        return runCatching { encrypt(value) }.getOrElse { error ->
            AppLog.warn("secret", "Encryption unavailable; value stored without envelope", error)
            value
        }
    }

    /**
     * Returns plaintext for an envelope, a legacy plaintext value unchanged, or "" when an
     * envelope cannot be opened (for example after the Keystore key was cleared).
     */
    fun read(value: String): String {
        if (value.isEmpty() || !isEncrypted(value)) return value
        return runCatching { decrypt(value) }.getOrElse { error ->
            AppLog.warn("secret", "Stored secret could not be decrypted", error)
            ""
        }
    }

    fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return SecretEnvelope.seal(cipher.iv, ciphertext)
    }

    fun decrypt(stored: String): String {
        val opened = SecretEnvelope.open(stored) ?: error("Not an encrypted value")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, opened.iv))
        return String(cipher.doFinal(opened.ciphertext), Charsets.UTF_8)
    }

    @Synchronized
    private fun key(): SecretKey {
        cachedKey?.let { return it }

        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val key = (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
            ?: generateKey()
        cachedKey = key
        return key
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
