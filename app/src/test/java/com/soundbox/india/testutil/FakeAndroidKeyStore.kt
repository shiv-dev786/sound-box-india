package com.soundbox.india.testutil

import android.security.keystore.KeyGenParameterSpec
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStore
import java.security.KeyStoreSpi
import java.security.Provider
import java.security.SecureRandom
import java.security.Security
import java.security.cert.Certificate
import java.security.spec.AlgorithmParameterSpec
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.KeyGenerator
import javax.crypto.KeyGeneratorSpi
import javax.crypto.SecretKey

/**
 * In-memory JCA Provider implementing `"AndroidKeyStore"` for JVM Robolectric unit/UI tests so
 * `SecretBox` runs real AES-256-GCM encryption/decryption end-to-end without weakening production
 * fail-closed Android Keystore code.
 */
object FakeAndroidKeyStore {

    private val entries = ConcurrentHashMap<String, SecretKey>()

    @Synchronized
    fun install() {
        if (Security.getProvider("AndroidKeyStore") == null) {
            Security.addProvider(FakeProvider())
        }
    }

    @Suppress("DEPRECATION")
    private class FakeProvider : Provider(
        "AndroidKeyStore",
        1.0,
        "Test-only in-memory AndroidKeyStore JCA provider"
    ) {
        init {
            put("KeyStore.AndroidKeyStore", FakeKeyStoreSpi::class.java.name)
            put("KeyGenerator.AES", FakeAesKeyGeneratorSpi::class.java.name)
        }
    }

    class FakeKeyStoreSpi : KeyStoreSpi() {
        override fun engineGetKey(alias: String, password: CharArray?): Key? = entries[alias]

        override fun engineGetEntry(
            alias: String,
            protParam: KeyStore.ProtectionParameter?
        ): KeyStore.Entry? = entries[alias]?.let { KeyStore.SecretKeyEntry(it) }

        override fun engineEntryInstanceOf(
            alias: String,
            entryClass: Class<out KeyStore.Entry>
        ): Boolean = entries.containsKey(alias) &&
            entryClass.isAssignableFrom(KeyStore.SecretKeyEntry::class.java)

        override fun engineGetCertificateChain(alias: String): Array<Certificate>? = null
        override fun engineGetCertificate(alias: String): Certificate? = null
        override fun engineGetCreationDate(alias: String): Date = Date(0L)
        override fun engineSetKeyEntry(
            alias: String,
            key: Key,
            password: CharArray?,
            chain: Array<out Certificate>?
        ) {
            if (key is SecretKey) entries[alias] = key
        }

        override fun engineSetKeyEntry(
            alias: String,
            key: ByteArray,
            chain: Array<out Certificate>?
        ) = Unit

        override fun engineSetCertificateEntry(alias: String, cert: Certificate) = Unit
        override fun engineDeleteEntry(alias: String) {
            entries.remove(alias)
        }

        override fun engineAliases(): Enumeration<String> = Collections.enumeration(entries.keys)
        override fun engineContainsAlias(alias: String): Boolean = entries.containsKey(alias)
        override fun engineSize(): Int = entries.size
        override fun engineIsKeyEntry(alias: String): Boolean = entries.containsKey(alias)
        override fun engineIsCertificateEntry(alias: String): Boolean = false
        override fun engineGetCertificateAlias(cert: Certificate): String? = null
        override fun engineStore(stream: OutputStream?, password: CharArray?) = Unit
        override fun engineLoad(stream: InputStream?, password: CharArray?) = Unit
        override fun engineLoad(param: KeyStore.LoadStoreParameter?) = Unit
    }

    class FakeAesKeyGeneratorSpi : KeyGeneratorSpi() {
        private var alias: String = "soundbox_secret_v1"
        private var keySizeBits: Int = 256
        private var random: SecureRandom = SecureRandom()

        override fun engineInit(random: SecureRandom?) {
            if (random != null) this.random = random
        }

        override fun engineInit(params: AlgorithmParameterSpec?, random: SecureRandom?) {
            if (random != null) this.random = random
            if (params is KeyGenParameterSpec) {
                alias = params.keystoreAlias
                keySizeBits = if (params.keySize > 0) params.keySize else 256
            }
        }

        override fun engineInit(keysize: Int, random: SecureRandom?) {
            keySizeBits = if (keysize > 0) keysize else 256
            if (random != null) this.random = random
        }

        override fun engineGenerateKey(): SecretKey {
            val generator = KeyGenerator.getInstance("AES")
            generator.init(keySizeBits, random)
            val secretKey = generator.generateKey()
            entries[alias] = secretKey
            return secretKey
        }
    }
}
