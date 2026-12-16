package com.soundbox.india.detection

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.soundbox.india.core.common.AppLog

enum class PermissionState {
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
    UNAVAILABLE
}

data class PermissionCenterSnapshot(
    val notificationAccess: PermissionState,
    val smsPermission: PermissionState,
    val smsManifestDeclared: Boolean,
    val smsNotificationBackupEnabled: Boolean,
    val postNotifications: PermissionState,
    val batteryUnrestricted: Boolean,
    val fullScreenIntentAllowed: Boolean
)

/**
 * Computes genuine Android runtime & special permission states without bypassing system
 * permission controls or claiming unavailable permissions are granted.
 */
object PermissionStatusHelper {

    fun isSmsManifestDeclared(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
        val requested = info.requestedPermissions?.toSet().orEmpty()
        Manifest.permission.READ_SMS in requested || Manifest.permission.RECEIVE_SMS in requested
    }.onFailure { error ->
        AppLog.warn("permissions", "Could not inspect requested SMS permissions", error)
    }.getOrDefault(false)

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

    fun evaluateSmsPermission(
        context: Context,
        activity: Activity?,
        askedOnce: Boolean
    ): PermissionState {
        val declared = isSmsManifestDeclared(context)
        if (!declared) return PermissionState.UNAVAILABLE
        val readState = evaluateRuntimePermission(
            context = context,
            activity = activity,
            permission = Manifest.permission.READ_SMS,
            askedOnce = askedOnce,
            manifestDeclared = true
        )
        val receiveState = evaluateRuntimePermission(
            context = context,
            activity = activity,
            permission = Manifest.permission.RECEIVE_SMS,
            askedOnce = askedOnce,
            manifestDeclared = true
        )
        return when {
            readState == PermissionState.GRANTED || receiveState == PermissionState.GRANTED -> PermissionState.GRANTED
            readState == PermissionState.PERMANENTLY_DENIED || receiveState == PermissionState.PERMANENTLY_DENIED ->
                PermissionState.PERMANENTLY_DENIED
            else -> PermissionState.DENIED
        }
    }

    fun snapshot(
        context: Context,
        activity: Activity?,
        notificationAskedOnce: Boolean,
        smsAskedOnce: Boolean,
        smsModeEnabled: Boolean
    ): PermissionCenterSnapshot {
        val listenerGranted = runCatching { MonitorController.canListen(context) }.getOrDefault(false)
        val smsDeclared = isSmsManifestDeclared(context)
        return PermissionCenterSnapshot(
            notificationAccess = if (listenerGranted) PermissionState.GRANTED else PermissionState.DENIED,
            smsPermission = evaluateSmsPermission(context, activity, smsAskedOnce),
            smsManifestDeclared = smsDeclared,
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
