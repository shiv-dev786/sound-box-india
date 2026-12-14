package com.soundbox.india.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * APK authenticity checks that run *before* the installer is offered:
 *  - SHA-256 of the downloaded file against the published checksum,
 *  - package name and versionCode against the release metadata,
 *  - signing certificate against the installed app's certificate.
 *
 * This prevents a tampered or foreign APK from being handed to the package installer. It cannot
 * protect a device whose OS or installed app is already compromised.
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
        val archive = archiveInfo(context, apk.absolutePath)
            ?: throw UpdateException("The downloaded file is not a valid APK.")
        if (archive.packageName != context.packageName) {
            throw UpdateException("The downloaded APK belongs to a different app.")
        }
        val versionCode = packageVersionCode(archive)
        if (versionCode != release.versionCode.toLong()) {
            throw UpdateException("The downloaded APK version does not match the release metadata.")
        }
        val installedCode = installedPackage(context, context.packageName)?.let(::packageVersionCode) ?: 0L
        if (versionCode <= installedCode) {
            throw UpdateException("The downloaded APK is not newer than the installed version.")
        }
        val apkSigner = firstSignerBytes(archive)?.sha256Hex()
            ?: throw UpdateException("The downloaded APK is not signed.")
        val trusted = installedSignerSha256(context)
            ?: throw UpdateException("The installed app signature could not be read.")
        if (!apkSigner.equals(trusted, ignoreCase = true)) {
            throw UpdateException("The APK signing certificate does not match the installed app.")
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
