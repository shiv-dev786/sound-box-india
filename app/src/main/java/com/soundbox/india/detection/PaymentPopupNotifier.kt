package com.soundbox.india.detection

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.soundbox.india.PaymentPopupActivity
import com.soundbox.india.R
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.PaymentPopupEvent

/**
 * Posts a silent high-priority heads-up payment alert notification when the app is in the
 * background so the merchant can tap to view [PaymentPopupActivity] without requesting restricted
 * `USE_FULL_SCREEN_INTENT` or `SYSTEM_ALERT_WINDOW` permissions.
 */
object PaymentPopupNotifier {

    const val CHANNEL_ID = "payment_popup_fullscreen"
    const val NOTIFICATION_ID = 2002

    fun canUseFullScreenIntent(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.areNotificationsEnabled() ?: true
    }.getOrDefault(true)

    fun fullScreenIntentSettings(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun showFullScreenPaymentAlert(
        context: Context,
        event: PaymentPopupEvent,
        autoDismissSeconds: Int,
        redactSensitive: Boolean = true
    ) {
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            ensureChannel(context, manager)

            val launchIntent = PaymentPopupActivity.createIntent(
                context = context,
                event = event,
                autoDismissSeconds = autoDismissSeconds
            )
            val tapPendingIntent = PendingIntent.getActivity(
                context,
                event.eventId.hashCode(),
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val amountLabel = Formatters.money(event.amount)
            val largeIcon = runCatching {
                ContextCompat.getDrawable(context, R.drawable.ic_brand_logo)?.toBitmap(128, 128)
            }.getOrNull()

            val visibility = if (redactSensitive) {
                NotificationCompat.VISIBILITY_PRIVATE
            } else {
                NotificationCompat.VISIBILITY_PUBLIC
            }

            val publicFallback = if (redactSensitive) {
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle("Sound Box India")
                    .setContentText("New payment received • Unlock to view details")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_STATUS)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setSilent(true)
                    .build()
            } else {
                null
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(largeIcon)
                .setContentTitle("Payment Received • $amountLabel")
                .setContentText("From ${event.displayPayerName} via ${event.upiApp}")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(visibility)
                .setSilent(true)
                .setAutoCancel(true)
                .setContentIntent(tapPendingIntent)

            if (publicFallback != null) {
                builder.setPublicVersion(publicFallback)
            }

            if (autoDismissSeconds > 0) {
                builder.setTimeoutAfter(autoDismissSeconds * 1000L + 2_000L)
            }

            manager.notify(NOTIFICATION_ID, builder.build())
        }.onFailure { error ->
            AppLog.warn("popup", "Could not post payment alert notification", error)
        }
    }

    fun cancel(context: Context) {
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.cancel(NOTIFICATION_ID)
        }
    }

    private fun ensureChannel(context: Context, manager: NotificationManager) {
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.popup_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.popup_channel_desc)
            setSound(null, null) // Silent channel so TTS voice announcement is the sole audio output
            enableVibration(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
            setBypassDnd(false)
        }
        manager.createNotificationChannel(channel)
    }
}
