package com.soundbox.india.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.net.toUri

/**
 * Play-Protect-safe release page launcher.
 *
 * Opens only allow-listed HTTPS GitHub Releases pages in the device's system browser via
 * [Intent.ACTION_VIEW], eliminating in-app APK downloading and `REQUEST_INSTALL_PACKAGES`.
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
