package com.soundbox.india.detection

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.core.content.ContextCompat
import com.soundbox.india.core.common.AppLog
import java.util.concurrent.atomic.AtomicLong

object MonitorController {

    private const val REBIND_COOLDOWN_MS = 5_000L
    private val lastRebindAttemptMs = AtomicLong(0L)

    fun canListen(context: Context): Boolean = runCatching {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        if (enabled.isBlank()) return@runCatching false
        val component = ComponentName(context, PaymentNotificationListener::class.java)
        enabled.split(':').any { entry ->
            ComponentName.unflattenFromString(entry) == component
        }
    }.onFailure { error ->
        AppLog.warn("monitor", "Could not check notification listener access", error)
    }.getOrDefault(false)

    /**
     * Asks Android to rebind [PaymentNotificationListener] when Notification Access is already
     * granted but the listener became unbound (e.g., after an APK update or OEM background kill).
     * Rate-limited so repeated lifecycle resumes never spam the system service.
     */
    fun requestRebind(context: Context, force: Boolean = false): Boolean {
        if (!canListen(context)) return false
        val now = SystemClock.elapsedRealtime()
        val previous = lastRebindAttemptMs.get()
        if (!force && previous > 0L && now - previous < REBIND_COOLDOWN_MS) {
            return false
        }
        lastRebindAttemptMs.set(now)
        return runCatching {
            val component = ComponentName(context.applicationContext, PaymentNotificationListener::class.java)
            NotificationListenerService.requestRebind(component)
            true
        }.onFailure { error ->
            AppLog.warn("monitor", "Could not request notification listener rebind", error)
        }.getOrDefault(false)
    }

    fun canMonitor(context: Context, smsMode: Boolean): Boolean =
        canListen(context) || (smsMode && SmsReceiverController.hasReceiveSmsPermission(context))

    fun listenerSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun start(context: Context): Boolean = runCatching {
        val intent = Intent(context, PaymentMonitorService::class.java)
        ContextCompat.startForegroundService(context, intent)
        true
    }.onFailure { error ->
        AppLog.warn("monitor", "Could not start payment monitor foreground service", error)
    }.getOrDefault(false)

    fun stop(context: Context) {
        runCatching {
            context.stopService(Intent(context, PaymentMonitorService::class.java))
        }.onFailure { error ->
            AppLog.warn("monitor", "Could not stop payment monitor service", error)
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(PowerManager::class.java) ?: return@runCatching true
        manager.isIgnoringBatteryOptimizations(context.packageName)
    }.onFailure { error ->
        AppLog.warn("monitor", "Could not check battery optimization state", error)
    }.getOrDefault(true)

    fun appDetailsSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * Opens the system battery-optimisation list so the user can choose Unrestricted / Don't optimize.
     * Avoids REQUEST_IGNORE_BATTERY_OPTIMIZATIONS (a Play-policy-restricted permission) and falls
     * back cleanly to App Details if an OEM hides the standard battery optimization screen.
     */
    fun batteryOptimizationIntent(context: Context): Intent {
        val primary = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolvable = runCatching {
            primary.resolveActivity(context.packageManager) != null
        }.getOrDefault(true)
        return if (resolvable) primary else appDetailsSettingsIntent(context)
    }
}
