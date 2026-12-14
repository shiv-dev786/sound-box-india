package com.soundbox.india.detection

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.soundbox.india.core.common.AppLog

/**
 * Dynamically enables or disables [BankSmsReceiver] so the app never listens to SMS broadcasts
 * until the user explicitly turns ON "Bank SMS Alert Detector" and grants `RECEIVE_SMS` & `READ_SMS`.
 */
object SmsReceiverController {

    val REQUIRED_PERMISSIONS: Array<String> = arrayOf(
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_SMS
    )

    fun hasSmsPermissions(context: Context): Boolean = runCatching {
        REQUIRED_PERMISSIONS.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }.getOrDefault(false)

    fun hasReceiveSmsPermission(context: Context): Boolean = hasSmsPermissions(context)

    fun sync(context: Context, smsMode: Boolean) {
        val shouldEnable = smsMode && hasSmsPermissions(context)
        setEnabled(context, shouldEnable)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        runCatching {
            val appContext = context.applicationContext
            val component = ComponentName(appContext, BankSmsReceiver::class.java)
            val desiredState = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            val currentState = appContext.packageManager.getComponentEnabledSetting(component)
            if (currentState != desiredState) {
                appContext.packageManager.setComponentEnabledSetting(
                    component,
                    desiredState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }.onFailure { error ->
            AppLog.warn("sms", "Could not update BankSmsReceiver component state", error)
        }
    }
}
