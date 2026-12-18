package com.soundbox.india.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.soundbox.india.core.common.AppLog
import java.io.File

/**
 * Handles secure in-app APK installation via Android PackageInstaller intent with FileProvider URI permissions.
 */
object ApkInstaller {

    const val OFFICIAL_RELEASES_URL =
        "https://github.com/shiv-dev786/sound-box-india/releases/latest"

    const val NO_BROWSER_FALLBACK_TOAST =
        "No browser app found to open the releases page."

    fun openReleasesPage(
        context: Context,
        httpsUrl: String = OFFICIAL_RELEASES_URL
    ): Result<Unit> {
        val targetUrl = httpsUrl.trim().takeIf { UpdateLogic.isAllowedHttpsUrl(it) }
            ?: OFFICIAL_RELEASES_URL
        return openUrlInBrowser(context, targetUrl)
    }

    fun installApk(context: Context, apkFile: File): Result<Unit> = runCatching {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            throw UpdateException("APK file is missing or empty.", UpdateFailureKind.VERIFICATION_FAILED)
        }
        val authority = "${context.packageName}.fileprovider"
        val apkUri: Uri = FileProvider.getUriForFile(context, authority, apkFile)

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
    }.onFailure { exception ->
        AppLog.warn("ApkInstaller", "Failed to launch package installer", exception)
        showFallbackToast(context, "अपडेट इंस्टॉल करने में विफल: ${exception.localizedMessage ?: "Unknown error"}")
    }

    private fun openUrlInBrowser(context: Context, targetUrl: String): Result<Unit> =
        runCatching {
            val browserIntent = Intent(Intent.ACTION_VIEW, targetUrl.toUri()).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(browserIntent)
        }.onFailure {
            showFallbackToast(context, NO_BROWSER_FALLBACK_TOAST)
        }

    private fun showFallbackToast(context: Context, message: String) {
        val appContext = context.applicationContext ?: context
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching { Toast.makeText(appContext, message, Toast.LENGTH_LONG).show() }
        } else {
            Handler(Looper.getMainLooper()).post {
                runCatching { Toast.makeText(appContext, message, Toast.LENGTH_LONG).show() }
            }
        }
    }
}
