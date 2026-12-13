package dev.soundbox.local.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File

/**
 * Hands a verified APK to Android's official package installer.
 *
 * There is deliberately no silent-install path: the user sees the system installer and must
 * confirm. Install permission is checked first so the UI can send the user to the right screen.
 */
object ApkInstaller {

    private const val APK_MIME = "application/vnd.android.package-archive"

    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun unknownSourcesIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun install(context: Context, apk: File): Result<Unit> = runCatching {
        if (!apk.isFile) {
            throw UpdateException("The verified update file is no longer available. Download it again.")
        }
        if (!canInstall(context)) {
            throw UpdateException("Allow installs from this app, then try again.")
        }
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.updates",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) {
            throw UpdateException("No package installer is available on this device.")
        }
        context.startActivity(intent)
    }
}
