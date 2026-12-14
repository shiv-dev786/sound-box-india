package com.soundbox.india.core.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import com.soundbox.india.core.common.AppLog
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import java.security.UnrecoverableKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

class EncryptionUnavailableException(
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

/**
 * End-to-end local AES-256-GCM encryption backed by the Android Keystore System.
 *
 * The 256-bit key is generated on first use inside the hardware-backed Android Keystore and is
 * non-exportable. Every encrypted record and `.enc` file uses a fresh random 96-bit IV generated
 * by the cipher with a 128-bit GCM authentication tag (`AES/GCM/NoPadding`).
 *
 * Strictly refuses to fall back to plaintext persistence on disk: if Keystore encryption fails,
 * [write] retries once after resetting the cached key handle and otherwise fails closed.
 */
object SecretBox {

    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "soundbox_secret_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128
    private val FILE_MAGIC = byteArrayOf('S'.code.toByte(), 'B'.code.toByte(), 'X'.code.toByte(), '1'.code.toByte())

    @Volatile
    private var cachedKey: SecretKey? = null

    @Volatile
    private var fallbackActive: Boolean = false

    fun isEncrypted(value: String?): Boolean = SecretEnvelope.isEnvelope(value)

    fun isFallbackActive(): Boolean = fallbackActive

    fun isKeystoreReady(): Boolean = runCatching {
        key()
        fallbackActive = false
        true
    }.onFailure { error ->
        fallbackActive = true
        AppLog.warn("secret", "Android Keystore unavailable", error)
    }.getOrDefault(false)

    /** Returns true when the Android Keystore key resides in TEE or StrongBox secure hardware. */
    @Suppress("DEPRECATION")
    fun isHardwareBacked(): Boolean = runCatching {
        val secretKey = key()
        val factory = SecretKeyFactory.getInstance(secretKey.algorithm, KEYSTORE)
        val info = factory.getKeySpec(secretKey, KeyInfo::class.java) as KeyInfo
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            info.securityLevel == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT ||
                info.securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX
        } else {
            info.isInsideSecureHardware
        }
    }.getOrDefault(false)

    /**
     * Encrypts [value] into an AES-256-GCM envelope. Retries once on transient Keymaster hiccups
     * and fails closed with [EncryptionUnavailableException] rather than returning raw plaintext.
     */
    fun write(value: String): String {
        if (value.isEmpty() || isEncrypted(value)) return value
        return runCatching { encrypt(value) }.recoverCatching {
            cachedKey = null
            encrypt(value)
        }.getOrElse { error ->
            cachedKey = null
            fallbackActive = true
            AppLog.warn("secret", "Android Keystore encryption unavailable; refused plaintext write", error)
            throw EncryptionUnavailableException(
                "Android Keystore encryption is unavailable; refusing to persist unencrypted sensitive data.",
                error
            )
        }
    }

    /**
     * Non-throwing variant of [write]: returns the encrypted envelope (or `""` for empty input),
     * or `null` when Keystore encryption is unavailable so callers can skip writing plaintext.
     */
    fun tryWrite(value: String): String? {
        if (value.isEmpty() || isEncrypted(value)) return value
        return runCatching { write(value) }.getOrNull()
    }

    /**
     * Returns plaintext for an envelope, a legacy plaintext value unchanged, or "" when an
     * envelope cannot be opened (for example after the Keystore key was cleared).
     */
    fun read(value: String): String {
        if (value.isEmpty() || !isEncrypted(value)) return value
        return runCatching { decrypt(value) }.recoverCatching {
            cachedKey = null
            decrypt(value)
        }.getOrElse { error ->
            cachedKey = null
            AppLog.warn("secret", "Stored secret could not be decrypted", error)
            ""
        }
    }

    fun encrypt(plaintext: String): String {
        val plainBytes = plaintext.toByteArray(Charsets.UTF_8)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val ciphertext = cipher.doFinal(plainBytes)
            fallbackActive = false
            SecretEnvelope.seal(cipher.iv, ciphertext)
        } finally {
            plainBytes.fill(0)
        }
    }

    fun decrypt(stored: String): String {
        val opened = SecretEnvelope.open(stored) ?: error("Not an encrypted value")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, opened.iv))
        val plainBytes = cipher.doFinal(opened.ciphertext)
        return try {
            String(plainBytes, Charsets.UTF_8)
        } finally {
            plainBytes.fill(0)
        }
    }

    /**
     * Encrypts arbitrary binary payloads (such as `.enc`, `.csv.enc`, and `.pdf.enc` local files)
     * using AES-256-GCM with a fresh random IV per file:
     * `[4-byte magic "SBX1"][1-byte ivLen][iv][ciphertext+tag]`.
     */
    fun encryptBytes(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        fallbackActive = false
        val out = ByteArrayOutputStream(FILE_MAGIC.size + 1 + iv.size + ciphertext.size)
        out.write(FILE_MAGIC)
        out.write(iv.size and 0xFF)
        out.write(iv)
        out.write(ciphertext)
        return out.toByteArray()
    }

    /** Decrypts a payload previously sealed by [encryptBytes], verifying the GCM auth tag. */
    fun decryptBytes(sealed: ByteArray): ByteArray {
        val headerSize = FILE_MAGIC.size + 1
        require(sealed.size > headerSize) { "Encrypted file is corrupted or incomplete" }
        for (i in FILE_MAGIC.indices) {
            require(sealed[i] == FILE_MAGIC[i]) { "Unrecognized encrypted file format" }
        }
        val ivLen = sealed[FILE_MAGIC.size].toInt() and 0xFF
        require(ivLen in 12..16 && sealed.size > headerSize + ivLen) { "Invalid encryption IV" }
        val iv = sealed.copyOfRange(headerSize, headerSize + ivLen)
        val ciphertext = sealed.copyOfRange(headerSize + ivLen, sealed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    @Synchronized
    private fun key(): SecretKey {
        cachedKey?.let { return it }

        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        val hasAlias = keyStore.containsAlias(ALIAS)
        val existing = if (hasAlias) {
            try {
                (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
            } catch (error: UnrecoverableKeyException) {
                AppLog.warn("secret", "Keystore key unrecoverable; regenerating alias", error)
                runCatching { keyStore.deleteEntry(ALIAS) }
                null
            } catch (error: KeyPermanentlyInvalidatedException) {
                AppLog.warn("secret", "Keystore key permanently invalidated; regenerating alias", error)
                runCatching { keyStore.deleteEntry(ALIAS) }
                null
            }
        } else {
            null
        }

        val resolved = existing ?: generateKey()
        cachedKey = resolved
        fallbackActive = false
        return resolved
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
