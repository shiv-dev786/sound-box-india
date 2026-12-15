package com.soundbox.india.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * APK authenticity checks that run *before* the installer is offered:
 *  - SHA-256 of the downloaded file when published in release metadata,
 *  - package name and versionCode against the release metadata & installed app,
 *  - signing certificate against the installed app's certificate.
 */
object ApkVerifier {

    data class ApkInfo(
        val packageName: String,
        val versionCode: Long,
        val signerSha256: String
    )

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

    fun installedSignerSha256(context: Context): String? = runCatching {
        val info = installedPackage(context, context.packageName) ?: return@runCatching null
        firstSignerBytes(info)?.sha256Hex()
    }.getOrNull()

    fun verify(context: Context, apk: File, release: ReleaseInfo): Result<ApkInfo> = runCatching {
        if (!apk.isFile || apk.length() <= 0L) {
            throw UpdateException("The downloaded update file is missing or incomplete.")
        }
        if (!release.sha256.isNullOrBlank()) {
            val actualHash = sha256(apk)
            if (!actualHash.equals(release.sha256, ignoreCase = true)) {
                throw UpdateException("The downloaded APK checksum did not match the release.")
            }
        }
        val archive = archiveInfo(context, apk.absolutePath)
            ?: throw UpdateException("The downloaded file is not a valid APK.")
        if (archive.packageName != context.packageName) {
            throw UpdateException("The downloaded APK belongs to a different app.")
        }
        val versionCode = packageVersionCode(archive)
        if (release.versionCode > 0 && versionCode != release.versionCode.toLong()) {
            throw UpdateException("The downloaded APK version does not match the release metadata.")
        }
        val installedCode = installedPackage(context, context.packageName)?.let(::packageVersionCode) ?: 0L
        if (versionCode < installedCode) {
            throw UpdateException("The downloaded APK is older than the installed version.")
        }
        val apkSigner = firstSignerBytes(archive)?.sha256Hex()
            ?: throw UpdateException("The downloaded APK is not signed.")
        val trusted = installedSignerSha256(context)
        if (trusted != null && !apkSigner.equals(trusted, ignoreCase = true)) {
            throw UpdateException(
                "This update was signed with a different certificate than the installed app. " +
                    "Use the official release signed with the same key or reinstall cleanly."
            )
        }
        ApkInfo(archive.packageName, versionCode, apkSigner)
    }

    private fun packageVersionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    private fun firstSignerBytes(info: PackageInfo): ByteArray? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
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
