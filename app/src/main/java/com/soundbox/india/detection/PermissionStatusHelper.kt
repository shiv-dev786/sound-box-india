package com.soundbox.india.detection

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

enum class PermissionState {
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
    UNAVAILABLE
}

data class PermissionCenterSnapshot(
    val notificationAccess: PermissionState,
    val smsNotificationBackupEnabled: Boolean,
    val postNotifications: PermissionState,
    val batteryUnrestricted: Boolean,
    val fullScreenIntentAllowed: Boolean
)

/**
 * Evaluates real Android runtime & special permission states required by Sound Box India
 * (`NotificationListenerService`, `POST_NOTIFICATIONS`, battery optimization exemption).
 *
 * Intentionally excludes restricted SMS permissions (`READ_SMS` / `RECEIVE_SMS`) so the app
 * adheres strictly to least-privilege and Google Play policies.
 */
object PermissionStatusHelper {

    fun evaluateRuntimePermission(
        context: Context,
        activity: Activity?,
        permission: String,
        askedOnce: Boolean,
        manifestDeclared: Boolean = true
    ): PermissionState {
        if (!manifestDeclared) return PermissionState.UNAVAILABLE
        val granted = runCatching {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (granted) return PermissionState.GRANTED
        if (!askedOnce) return PermissionState.DENIED
        val showRationale = activity?.let {
            runCatching {
                ActivityCompat.shouldShowRequestPermissionRationale(it, permission)
            }.getOrDefault(false)
        } ?: true
        return if (!showRationale) PermissionState.PERMANENTLY_DENIED else PermissionState.DENIED
    }

    fun evaluatePostNotifications(
        context: Context,
        activity: Activity?,
        askedOnce: Boolean
    ): PermissionState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return PermissionState.GRANTED
        }
        return evaluateRuntimePermission(
            context = context,
            activity = activity,
            permission = Manifest.permission.POST_NOTIFICATIONS,
            askedOnce = askedOnce,
            manifestDeclared = true
        )
    }

    fun snapshot(
        context: Context,
        activity: Activity?,
        notificationAskedOnce: Boolean,
        smsModeEnabled: Boolean
    ): PermissionCenterSnapshot {
        val listenerGranted = runCatching { MonitorController.canListen(context) }.getOrDefault(false)
        return PermissionCenterSnapshot(
            notificationAccess = if (listenerGranted) PermissionState.GRANTED else PermissionState.DENIED,
            smsNotificationBackupEnabled = smsModeEnabled,
            postNotifications = evaluatePostNotifications(context, activity, notificationAskedOnce),
            batteryUnrestricted = runCatching {
                MonitorController.isIgnoringBatteryOptimizations(context)
            }.getOrDefault(true),
            fullScreenIntentAllowed = runCatching {
                PaymentPopupNotifier.canUseFullScreenIntent(context)
            }.getOrDefault(true)
        )
    }
}
