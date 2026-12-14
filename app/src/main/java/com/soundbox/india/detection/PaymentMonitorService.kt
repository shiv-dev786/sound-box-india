package com.soundbox.india.detection

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.soundbox.india.MainActivity
import com.soundbox.india.R
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.common.AppLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Lightweight Foreground Service that keeps the app process, [PaymentNotificationListener]
 * binding, Bank SMS fallback (when enabled), and TTS announcement queue alive in the background.
 *
 * Swiping away transient notifications or clearing the notification shade never tears down
 * the application-scoped detection pipeline or TTS engine.
 */
class PaymentMonitorService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val started = runCatching {
            createChannel()
            val notification = buildNotification(smsFallbackActive = false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.onFailure { error ->
            AppLog.warn("monitor", "Foreground service start rejected by OS; stopping cleanly", error)
            runCatching { stopSelf() }
        }.getOrDefault(false)

        if (started) {
            _isRunning.value = true
            keepChannelsHealthy()
        } else {
            _isRunning.value = false
        }

        return if (started) START_STICKY else START_NOT_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // Re-assert listener binding if the user swiped the app away from Recents so incoming
        // UPI alerts continue announcing reliably.
        if (MonitorController.canListen(applicationContext) && !PaymentNotificationListener.isConnected.value) {
            MonitorController.requestRebind(applicationContext, force = true)
        }
    }

    private fun keepChannelsHealthy() {
        val container = runCatching { (application as? SoundboxApp)?.container }.getOrNull() ?: return
        container.appScope.launch {
            runCatching {
                val current = container.settings.current()
                val smsActive = current.smsMode && SmsReceiverController.hasReceiveSmsPermission(this@PaymentMonitorService)
                SmsReceiverController.sync(this@PaymentMonitorService, current.smsMode)
                if (MonitorController.canListen(this@PaymentMonitorService) &&
                    !PaymentNotificationListener.isConnected.value
                ) {
                    MonitorController.requestRebind(this@PaymentMonitorService)
                }
                if (smsActive) {
                    val manager = getSystemService(NotificationManager::class.java)
                    manager?.notify(NOTIFICATION_ID, buildNotification(smsFallbackActive = true))
                }
            }.onFailure { error ->
                AppLog.warn("monitor", "Background channel health sync skipped", error)
            }
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.monitor_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.monitor_channel_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(smsFallbackActive: Boolean): Notification {
        val listening = MonitorController.canListen(this)
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = if (listening || smsFallbackActive) {
            getString(R.string.monitor_title)
        } else {
            getString(R.string.monitor_disabled_title)
        }
        val text = when {
            listening && smsFallbackActive -> "Listening for UPI alerts • Bank SMS backup ON"
            listening -> getString(R.string.monitor_text)
            smsFallbackActive -> "Bank SMS payment alert backup is active"
            else -> getString(R.string.monitor_disabled_text)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(largeIcon())
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /**
     * Full-colour branding is only supported in the large icon; the small icon must stay a
     * monochrome silhouette (Android requirement), so it keeps using ic_notification.
     */
    private fun largeIcon(): Bitmap? = runCatching {
        ContextCompat.getDrawable(this, R.drawable.ic_brand_logo)?.toBitmap(128, 128)
    }.getOrNull()

    companion object {
        const val CHANNEL_ID = "payment_monitor"
        const val NOTIFICATION_ID = 1001

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
