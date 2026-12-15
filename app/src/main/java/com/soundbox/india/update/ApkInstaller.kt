package com.soundbox.india.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/**
 * Play Protect-safe update opener.
 *
 * Never requests `REQUEST_INSTALL_PACKAGES`, never opens `ACTION_MANAGE_UNKNOWN_APP_SOURCES`,
 * and never invokes package-archive sideload intents from inside the app. Instead, it hands
 * the verified GitHub Release APK download URL directly to Android's system browser/downloader
 * via `Intent(Intent.ACTION_VIEW, Uri.parse(apkDownloadUrl))`.
 */
object ApkInstaller {

    const val OFFICIAL_RELEASES_URL =
        "https://github.com/shiv-dev786/sound-box-india/releases/latest"

    const val NO_BROWSER_FALLBACK_TOAST =
        "No browser app found to download the update. Please install a web browser and try again."

    fun openApkDownload(
        context: Context,
        apkDownloadUrl: String?,
        fallbackUrl: String = OFFICIAL_RELEASES_URL
    ): Result<Unit> {
        val targetUrl = UpdateLogic.resolveApkDownloadUrl(
            apkUrl = apkDownloadUrl,
            releasePageUrl = fallbackUrl,
            fallbackUrl = OFFICIAL_RELEASES_URL
        )
        return openUrlInBrowser(context, targetUrl)
    }

    fun openReleasesPage(
        context: Context,
        httpsUrl: String = OFFICIAL_RELEASES_URL
    ): Result<Unit> {
        val targetUrl = httpsUrl.trim().takeIf { UpdateLogic.isAllowedHttpsUrl(it) }
            ?: OFFICIAL_RELEASES_URL
        return openUrlInBrowser(context, targetUrl)
    }

    private fun openUrlInBrowser(context: Context, targetUrl: String): Result<Unit> =
        runCatching {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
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
