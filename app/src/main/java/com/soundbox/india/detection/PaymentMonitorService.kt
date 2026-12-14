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
import com.soundbox.india.core.common.AppLog

class PaymentMonitorService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val started = runCatching {
            createChannel()
            val notification = buildNotification()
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

        return if (started) START_STICKY else START_NOT_STICKY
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
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val listening = MonitorController.canListen(this)
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = if (listening) R.string.monitor_title else R.string.monitor_disabled_title
        val text = if (listening) R.string.monitor_text else R.string.monitor_disabled_text
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(largeIcon())
            .setContentTitle(getString(title))
            .setContentText(getString(text))
            .setContentIntent(open)
            .setOngoing(true)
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
    }
}
