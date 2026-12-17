package com.soundbox.india.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.soundbox.india.BuildConfig

/**
 * Reads the currently installed Sound Box India version metadata cleanly from [PackageManager].
 * The app never downloads or installs APKs inside the app, avoiding `REQUEST_INSTALL_PACKAGES`.
 */
object ApkVerifier {

    data class ParsedPackageMetadata(
        val packageName: String,
        val versionCode: Long,
        val versionName: String
    )

    interface PackageInspector {
        fun inspectInstalled(context: Context): ParsedPackageMetadata?
    }

    object AndroidPackageInspector : PackageInspector {
        override fun inspectInstalled(context: Context): ParsedPackageMetadata? = runCatching {
            val info = installedPackage(context, context.packageName) ?: return@runCatching null
            ParsedPackageMetadata(
                packageName = info.packageName.orEmpty(),
                versionCode = PackageInfoCompat.getLongVersionCode(info),
                versionName = info.versionName.orEmpty().ifBlank { BuildConfig.VERSION_NAME }
            )
        }.getOrNull()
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

    private fun installedPackage(context: Context, packageName: String): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
        }
}
