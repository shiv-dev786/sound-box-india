package com.soundbox.india.detection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.common.AppLog
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val container = (context.applicationContext as? SoundboxApp)?.container ?: return
        val pendingResult = goAsync()
        container.appScope.launch {
            try {
                val settings = container.settings.current()
                SmsReceiverController.sync(context, settings.smsMode)
                if (settings.alertsEnabled && MonitorController.canListen(context)) {
                    MonitorController.requestRebind(context, force = true)
                }
                if (settings.alertsEnabled && MonitorController.canMonitor(context, settings.smsMode)) {
                    try {
                        MonitorController.start(context)
                    } catch (error: RuntimeException) {
                        // Android 12+ and OEM policies can refuse a background FGS start.
                        AppLog.warn("boot", "Could not restart monitor service", error)
                    }
                }
            } catch (error: Exception) {
                AppLog.warn("boot", "Boot handling failed", error)
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}
