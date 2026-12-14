package com.soundbox.india.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File

/**
 * Hands a downloaded APK directly to Android's official package installer via [FileProvider],
 * falling back cleanly to the HTTPS release link only if the system cannot open the installer.
 */
object ApkInstaller {

    private const val APK_MIME = "application/vnd.android.package-archive"

    fun canInstall(context: Context): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    fun unknownSourcesIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun install(context: Context, apk: File, fallbackUrl: String? = null): Result<Unit> = runCatching {
        if (!apk.isFile) {
            throw UpdateException("Update file is no longer available. Please download again.")
        }
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

        val launchedInstaller = runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!launchedInstaller) {
            if (!fallbackUrl.isNullOrBlank() && UpdateLogic.isAllowedHttpsUrl(fallbackUrl)) {
                openDownloadInBrowser(context, fallbackUrl).getOrThrow()
            } else {
                throw UpdateException("Please allow installation from this device to continue.")
            }
        }
    }

    fun openDownloadInBrowser(context: Context, httpsUrl: String): Result<Unit> = runCatching {
        if (!UpdateLogic.isAllowedHttpsUrl(httpsUrl)) {
            throw UpdateException("Unable to open update right now.")
        }
        val browserIntent = Intent(Intent.ACTION_VIEW, httpsUrl.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(browserIntent)
    }
}
