package com.soundbox.india.update

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

sealed interface InstallLaunchOutcome {
    data object SessionCommitted : InstallLaunchOutcome
    data object PermissionRequired : InstallLaunchOutcome
    data class Failed(val kind: UpdateFailureKind, val message: String) : InstallLaunchOutcome
}

/**
 * Official Android [PackageInstaller] launcher for verified GitHub Release self-updates.
 *
 * - Never performs silent installation (requires explicit system user confirmation prompt)
 * - Checks `canRequestPackageInstalls()` on Android 8+ and directs user to system settings when needed
 * - Re-verifies APK SHA-256, packageName, versionCode, and signing certificate immediately prior to session commit
 * - Preserves all Room database, DataStore, and Android Keystore data across updates (`MODE_FULL_INSTALL`)
 */
object ApkInstaller {

    const val OFFICIAL_RELEASES_URL =
        "https://github.com/shiv-dev786/sound-box-india/releases/latest"

    const val NO_BROWSER_FALLBACK_TOAST =
        "No browser app found to open the releases page."

    private const val INSTALL_REQUEST_CODE = 4207

    fun canRequestPackageInstalls(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }

    fun unknownSourcesSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

    fun openUnknownSourcesSettings(context: Context): Result<Unit> = runCatching {
        context.startActivity(unknownSourcesSettingsIntent(context))
    }

    suspend fun installVerifiedApk(
        context: Context,
        apkFile: File,
        release: ReleaseInfo,
        inspector: ApkVerifier.PackageInspector = ApkVerifier.AndroidPackageInspector
    ): InstallLaunchOutcome = withContext(Dispatchers.IO) {
        if (!canRequestPackageInstalls(context)) {
            return@withContext InstallLaunchOutcome.PermissionRequired
        }

        val verification = ApkVerifier.verify(context, apkFile, release, inspector)
        val failedVerify = verification.exceptionOrNull()
        if (failedVerify != null) {
            val updateErr = failedVerify as? UpdateException
            return@withContext InstallLaunchOutcome.Failed(
                kind = updateErr?.kind ?: UpdateFailureKind.VERIFICATION_FAILED,
                message = updateErr?.message ?: "APK सत्यापन विफल रहा।"
            )
        }

        var session: PackageInstaller.Session? = null
        try {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apkFile.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                }
            }
            val sessionId = packageInstaller.createSession(params)
            session = packageInstaller.openSession(sessionId)

            apkFile.inputStream().use { input ->
                session.openWrite("soundbox_update.apk", 0, apkFile.length()).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    session.fsync(output)
                }
            }

            val callbackIntent = Intent(context, UpdateInstallResultReceiver::class.java).apply {
                setPackage(context.packageName)
            }
            val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val statusReceiver = PendingIntent.getBroadcast(
                context,
                INSTALL_REQUEST_CODE,
                callbackIntent,
                pendingFlags
            )

            session.commit(statusReceiver.intentSender)
            session.close()
            session = null
            InstallLaunchOutcome.SessionCommitted
        } catch (e: SecurityException) {
            runCatching { session?.abandon() }
            InstallLaunchOutcome.PermissionRequired
        } catch (e: IOException) {
            runCatching { session?.abandon() }
            val msg = e.message.orEmpty()
            if (msg.contains("ENOSPC", ignoreCase = true) || msg.contains("storage", ignoreCase = true)) {
                InstallLaunchOutcome.Failed(
                    UpdateFailureKind.INSUFFICIENT_STORAGE,
                    ApkDownloader.INSUFFICIENT_STORAGE_ERROR
                )
            } else {
                InstallLaunchOutcome.Failed(
                    UpdateFailureKind.INSTALL_FAILED,
                    "इंस्टॉलर सत्र शुरू नहीं हो सका। कृपया दोबारा प्रयास करें।"
                )
            }
        } catch (e: Exception) {
            runCatching { session?.abandon() }
            InstallLaunchOutcome.Failed(
                UpdateFailureKind.INSTALL_FAILED,
                "इंस्टॉलेशन शुरू करने में त्रुटि आई। कृपया दोबारा प्रयास करें।"
            )
        }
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
