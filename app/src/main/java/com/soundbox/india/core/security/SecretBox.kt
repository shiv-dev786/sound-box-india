package com.soundbox.india.core.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.compose.runtime.Immutable
import com.soundbox.india.core.common.AppLog
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import java.security.SecureRandom
import java.security.UnrecoverableKeyException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class EncryptionUnavailableException(
    message: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

@Immutable
data class EncryptionStatus(
    val verifiedReady: Boolean,
    val hardwareBacked: Boolean,
    val fallbackActive: Boolean
)

/**
 * End-to-end local AES-256-GCM encryption backed by the Android Keystore System, plus optional
 * PBKDF2WithHmacSHA256 passphrase-protected portable AES-256-GCM (`SBX2`) for cross-device backups.
 *
 * The 256-bit Keystore key is generated on first use inside the hardware-backed Android Keystore
 * and is non-exportable. Every encrypted record and `.enc` / `.sbx` file uses a fresh random
 * 96-bit IV with a 128-bit GCM authentication tag (`AES/GCM/NoPadding`).
 *
 * Strictly refuses to fall back to plaintext persistence on disk: if Keystore encryption fails,
 * [write] retries once after resetting the cached key handle and otherwise fails closed.
 */
object SecretBox {

    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "soundbox_secret_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val PBKDF2_SALT_BYTES = 16
    private const val AES_KEY_BITS = 256
    private const val MIN_PASSPHRASE_CHARS = 6

    private val FILE_MAGIC = byteArrayOf('S'.code.toByte(), 'B'.code.toByte(), 'X'.code.toByte(), '1'.code.toByte())
    private val PASSPHRASE_MAGIC = byteArrayOf('S'.code.toByte(), 'B'.code.toByte(), 'X'.code.toByte(), '2'.code.toByte())
    private val secureRandom by lazy { SecureRandom() }

    @Volatile
    private var cachedKey: SecretKey? = null

    @Volatile
    private var fallbackActive: Boolean = false

    fun isEncrypted(value: String?): Boolean = SecretEnvelope.isEnvelope(value)

    fun isFallbackActive(): Boolean = fallbackActive

    fun isKeystoreReady(): Boolean = verifyEncryptionRoundTrip().verifiedReady

    /**
     * Performs a real AES-256-GCM encrypt + decrypt round-trip probe in memory using the active
     * Android Keystore key rather than only checking alias presence.
     */
    fun verifyEncryptionRoundTrip(): EncryptionStatus {
        val probe = "sbx_probe_v1"
        val verified = runCatching {
            val sealed = encrypt(probe)
            val opened = decrypt(sealed)
            opened == probe
        }.onFailure { error ->
            cachedKey = null
            fallbackActive = true
            AppLog.warn("secret", "Android Keystore round-trip verification failed", error)
        }.getOrDefault(false)

        if (verified) {
            fallbackActive = false
        }
        return EncryptionStatus(
            verifiedReady = verified,
            hardwareBacked = if (verified) isHardwareBacked() else false,
            fallbackActive = fallbackActive
        )
    }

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

    fun isKeystoreFileEncrypted(bytes: ByteArray): Boolean =
        bytes.size >= FILE_MAGIC.size && FILE_MAGIC.indices.all { bytes[it] == FILE_MAGIC[it] }

    fun isPassphraseFileEncrypted(bytes: ByteArray): Boolean =
        bytes.size >= PASSPHRASE_MAGIC.size && PASSPHRASE_MAGIC.indices.all { bytes[it] == PASSPHRASE_MAGIC[it] }

    /**
     * Encrypts a portable cross-device backup payload using PBKDF2WithHmacSHA256 (120,000 iterations)
     * + AES-256-GCM:
     * `[4-byte magic "SBX2"][1-byte saltLen][salt][1-byte ivLen][iv][ciphertext+tag]`.
     * Callers are responsible for clearing the returned/supplied arrays as needed; internal
     * key material and the [passphrase] copy are wiped immediately after derivation.
     */
    fun encryptBytesWithPassphrase(plaintext: ByteArray, passphrase: CharArray): ByteArray {
        require(passphrase.size >= MIN_PASSPHRASE_CHARS) {
            "Backup passphrase must be at least $MIN_PASSPHRASE_CHARS characters"
        }
        val salt = ByteArray(PBKDF2_SALT_BYTES).also { secureRandom.nextBytes(it) }
        val keyBytes = derivePassphraseKeyBytes(passphrase, salt)
        return try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext)
            val out = ByteArrayOutputStream(
                PASSPHRASE_MAGIC.size + 1 + salt.size + 1 + iv.size + ciphertext.size
            )
            out.write(PASSPHRASE_MAGIC)
            out.write(salt.size and 0xFF)
            out.write(salt)
            out.write(iv.size and 0xFF)
            out.write(iv)
            out.write(ciphertext)
            out.toByteArray()
        } finally {
            keyBytes.fill(0)
        }
    }

    /**
     * Decrypts a portable `SBX2` backup file created by [encryptBytesWithPassphrase], authenticating
     * the GCM tag before returning plaintext.
     */
    fun decryptBytesWithPassphrase(sealed: ByteArray, passphrase: CharArray): ByteArray {
        require(passphrase.isNotEmpty()) { "Backup passphrase is required" }
        val magicLen = PASSPHRASE_MAGIC.size
        require(sealed.size > magicLen + 2) { "Encrypted backup is corrupted or incomplete" }
        require(isPassphraseFileEncrypted(sealed)) { "Unrecognized portable backup format" }

        val saltLen = sealed[magicLen].toInt() and 0xFF
        require(saltLen in 16..32 && sealed.size > magicLen + 1 + saltLen + 1) {
            "Corrupted backup header (invalid salt)"
        }
        val saltStart = magicLen + 1
        val salt = sealed.copyOfRange(saltStart, saltStart + saltLen)

        val ivLenOffset = saltStart + saltLen
        val ivLen = sealed[ivLenOffset].toInt() and 0xFF
        require(ivLen in 12..16 && sealed.size > ivLenOffset + 1 + ivLen) {
            "Corrupted backup header (invalid IV)"
        }
        val ivStart = ivLenOffset + 1
        val iv = sealed.copyOfRange(ivStart, ivStart + ivLen)
        val ciphertext = sealed.copyOfRange(ivStart + ivLen, sealed.size)

        val keyBytes = derivePassphraseKeyBytes(passphrase, salt)
        return try {
            val secretKey = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, iv))
            try {
                cipher.doFinal(ciphertext)
            } catch (badTag: AEADBadTagException) {
                throw IllegalArgumentException(
                    "Incorrect backup passphrase or corrupted backup file",
                    badTag
                )
            }
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun derivePassphraseKeyBytes(passphrase: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, AES_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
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
