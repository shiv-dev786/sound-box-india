package com.soundbox.india.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.soundbox.india.BuildConfig
import java.io.File
import java.security.MessageDigest

/**
 * Mandatory pre-install APK authenticity checks:
 *  1. Non-empty file existence check
 *  2. SHA-256 digest verification against release metadata (never skipped)
 *  3. APK `packageName == context.packageName` (`com.soundbox.india`)
 *  4. APK `longVersionCode > installedVersionCode` (prevents downgrades)
 *  5. APK signing certificate SHA-256 matches installed app's signing certificate(s)
 */
object ApkVerifier {

    data class ApkInfo(
        val packageName: String,
        val versionCode: Long,
        val versionName: String,
        val signerSha256: String,
        val fileSha256: String
    )

    data class ParsedPackageMetadata(
        val packageName: String,
        val versionCode: Long,
        val versionName: String,
        val signerSha256Set: Set<String>
    )

    interface PackageInspector {
        fun inspectInstalled(context: Context): ParsedPackageMetadata?
        fun inspectArchive(context: Context, apk: File): ParsedPackageMetadata?
    }

    object AndroidPackageInspector : PackageInspector {
        override fun inspectInstalled(context: Context): ParsedPackageMetadata? = runCatching {
            val info = installedPackage(context, context.packageName) ?: return@runCatching null
            toParsedMetadata(info, fallbackVersionName = BuildConfig.VERSION_NAME)
        }.getOrNull()

        override fun inspectArchive(context: Context, apk: File): ParsedPackageMetadata? = runCatching {
            val info = archiveInfo(context, apk.absolutePath) ?: return@runCatching null
            toParsedMetadata(info, fallbackVersionName = "")
        }.getOrNull()

        private fun toParsedMetadata(info: PackageInfo, fallbackVersionName: String): ParsedPackageMetadata {
            val signers = extractSignerDigests(info)
            return ParsedPackageMetadata(
                packageName = info.packageName.orEmpty(),
                versionCode = PackageInfoCompat.getLongVersionCode(info),
                versionName = info.versionName.orEmpty().ifBlank { fallbackVersionName },
                signerSha256Set = signers
            )
        }
    }

    fun installedAppVersion(
        context: Context,
        inspector: PackageInspector = AndroidPackageInspector
    ): InstalledAppVersion {
        val installed = inspector.inspectInstalled(context)
        return InstalledAppVersion(
            versionName = installed?.versionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME,
            versionCode = installed?.versionCode?.takeIf { it > 0L } ?: BuildConfig.VERSION_CODE.toLong()
        )
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    fun installedSignerSha256(
        context: Context,
        inspector: PackageInspector = AndroidPackageInspector
    ): String? = inspector.inspectInstalled(context)?.signerSha256Set?.firstOrNull()

    fun verify(
        context: Context,
        apk: File,
        release: ReleaseInfo,
        inspector: PackageInspector = AndroidPackageInspector
    ): Result<ApkInfo> = runCatching {
        if (!apk.isFile || apk.length() <= 0L) {
            throw UpdateException(
                "डाउनलोड की गई अपडेट फ़ाइल मौजूद नहीं है या अधूरी है।",
                UpdateFailureKind.VERIFICATION_FAILED
            )
        }

        val expectedSha = UpdateLogic.normalizeSha256(release.sha256)
            ?: throw UpdateException(
                "रिलीज़ में SHA-256 सुरक्षा जांच (Checksum) उपलब्ध नहीं है। सुरक्षा कारणों से इंस्टॉल रोका गया।",
                UpdateFailureKind.VERIFICATION_FAILED
            )

        val actualHash = sha256(apk)
        if (!actualHash.equals(expectedSha, ignoreCase = true)) {
            throw UpdateException(
                "डाउनलोड किए गए APK का SHA-256 चेकसम मेल नहीं खाया। फ़ाइल बदली या अधूरी हो सकती है।",
                UpdateFailureKind.VERIFICATION_FAILED
            )
        }

        val archive = inspector.inspectArchive(context, apk)
            ?: throw UpdateException(
                "डाउनलोड की गई फ़ाइल एक मान्य Android APK नहीं है।",
                UpdateFailureKind.VERIFICATION_FAILED
            )

        if (archive.packageName != context.packageName) {
            throw UpdateException(
                "पैकेज नाम मेल नहीं खाया (${archive.packageName}) — यह APK Sound Box India का नहीं है।",
                UpdateFailureKind.VERIFICATION_FAILED
            )
        }

        val installed = inspector.inspectInstalled(context)
        val installedCode = installed?.versionCode ?: BuildConfig.VERSION_CODE.toLong()
        if (release.versionCode > 0L && archive.versionCode != release.versionCode) {
            throw UpdateException(
                "APK वर्ज़न कोड (${archive.versionCode}) रिलीज़ मेटाडेटा (${release.versionCode}) से मेल नहीं खाता।",
                UpdateFailureKind.VERIFICATION_FAILED
            )
        }
        if (archive.versionCode <= installedCode) {
            throw UpdateException(
                "डाउनलोड किया गया APK (build ${archive.versionCode}) मौजूदा इंस्टॉल वर्ज़न (build $installedCode) से नया नहीं है। डाउनग्रेड अनुमत नहीं है।",
                UpdateFailureKind.VERIFICATION_FAILED
            )
        }

        val apkSigners = archive.signerSha256Set
        if (apkSigners.isEmpty()) {
            throw UpdateException(
                "डाउनलोड किया गया APK डिजिटल रूप से हस्ताक्षरित (Signed) नहीं है।",
                UpdateFailureKind.SIGNATURE_MISMATCH
            )
        }

        val trustedSigners = installed?.signerSha256Set.orEmpty()
        if (trustedSigners.isEmpty()) {
            throw UpdateException(
                "मौजूदा इंस्टॉल ऐप का साइनिंग सर्टिफिकेट सत्यापित नहीं हो सका।",
                UpdateFailureKind.SIGNATURE_MISMATCH
            )
        }

        val matchingSigner = apkSigners.firstOrNull { apkSig ->
            trustedSigners.any { trustedSig -> trustedSig.equals(apkSig, ignoreCase = true) }
        } ?: throw UpdateException(
            "साइनिंग सर्टिफिकेट मेल नहीं खाया! यह APK किसी अलग कुंजी (Keystore) से साइन किया गया है और इसे मौजूदा डेटा के साथ अपडेट नहीं किया जा सकता।",
            UpdateFailureKind.SIGNATURE_MISMATCH
        )

        ApkInfo(
            packageName = archive.packageName,
            versionCode = archive.versionCode,
            versionName = archive.versionName.ifBlank { release.versionName },
            signerSha256 = matchingSigner,
            fileSha256 = actualHash
        )
    }

    private fun extractSignerDigests(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            val contents = signingInfo?.apkContentsSigners?.toList().orEmpty()
            val history = signingInfo?.signingCertificateHistory?.toList().orEmpty()
            (contents + history).distinct()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.toList().orEmpty()
        }
        return signatures
            .map { it.toByteArray().sha256Hex() }
            .filter { it.isNotBlank() }
            .toSet()
    }

    private fun installedPackage(context: Context, packageName: String): PackageInfo? =
        when {
            Build.VERSION.SDK_INT >= 33 -> context.packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            }
            else -> {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
            }
        }

    private fun archiveInfo(context: Context, path: String): PackageInfo? =
        when {
            Build.VERSION.SDK_INT >= 33 -> context.packageManager.getPackageArchiveInfo(
                path,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(path, PackageManager.GET_SIGNING_CERTIFICATES)
            }
            else -> {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(path, PackageManager.GET_SIGNATURES)
            }
        }

    private fun ByteArray.sha256Hex(): String =
        MessageDigest.getInstance("SHA-256").digest(this).toHex()

    private fun ByteArray.toHex(): String {
        val hex = "0123456789abcdef"
        val chars = CharArray(size * 2)
        for (index in indices) {
            val value = this[index].toInt() and 0xFF
            chars[index * 2] = hex[value ushr 4]
            chars[index * 2 + 1] = hex[value and 0x0F]
        }
        return String(chars)
    }
}
