package com.soundbox.india.update

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/**
 * Play Protect-safe update opener.
 *
 * Never requests `REQUEST_INSTALL_PACKAGES`, never opens `ACTION_MANAGE_UNKNOWN_APP_SOURCES`,
 * and never invokes package-archive sideload intents from inside the app. Instead, it hands
 * the verified official GitHub Releases HTTPS URL directly to the user's browser/download manager.
 */
object ApkInstaller {

    const val OFFICIAL_RELEASES_URL =
        "https://github.com/shiv-dev786/sound-box-india/releases/latest"

    fun openReleasesPage(
        context: Context,
        httpsUrl: String = OFFICIAL_RELEASES_URL
    ): Result<Unit> = runCatching {
        val targetUrl = httpsUrl.trim().takeIf { UpdateLogic.isAllowedHttpsUrl(it) }
            ?: OFFICIAL_RELEASES_URL
        val browserIntent = Intent(Intent.ACTION_VIEW, targetUrl.toUri())
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(browserIntent)
    }
}
