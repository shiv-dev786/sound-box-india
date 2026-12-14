package dev.soundbox.local.detection

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import dev.soundbox.local.PaymentPopupActivity
import dev.soundbox.local.R
import dev.soundbox.local.core.common.AppLog
import dev.soundbox.local.core.common.Formatters
import dev.soundbox.local.core.model.PaymentPopupEvent

/**
 * Triggers the full-screen payment received pop-up safely when the app is in the background or
 * the phone is on the lock screen using Android's official Full-Screen Notification Intent API.
 *
 * Never uses `SYSTEM_ALERT_WINDOW` overlays and uses a silent notification channel so it never
 * clashes with or duplicates the single-playback TTS announcement.
 */
object PaymentPopupNotifier {

    const val CHANNEL_ID = "payment_popup_fullscreen"
    const val NOTIFICATION_ID = 2002

    fun canUseFullScreenIntent(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.canUseFullScreenIntent() ?: true
        } else {
            true
        }
    }.getOrDefault(true)

    fun fullScreenIntentSettings(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

    fun showFullScreenPaymentAlert(
        context: Context,
        event: PaymentPopupEvent,
        autoDismissSeconds: Int
    ) {
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            ensureChannel(context, manager)

            val launchIntent = PaymentPopupActivity.createIntent(
                context = context,
                event = event,
                autoDismissSeconds = autoDismissSeconds
            )
            val fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                event.eventId.hashCode(),
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val amountLabel = Formatters.money(event.amount)
            val largeIcon = runCatching {
                ContextCompat.getDrawable(context, R.drawable.ic_brand_logo)?.toBitmap(128, 128)
            }.getOrNull()

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(largeIcon)
                .setContentTitle("Payment Received • $amountLabel")
                .setContentText("From ${event.displayPayerName} via ${event.upiApp}")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setSilent(true)
                .setAutoCancel(true)
                .setContentIntent(fullScreenPendingIntent)
                .setFullScreenIntent(fullScreenPendingIntent, true)

            if (autoDismissSeconds > 0) {
                builder.setTimeoutAfter(autoDismissSeconds * 1000L + 2_000L)
            }

            manager.notify(NOTIFICATION_ID, builder.build())
        }.onFailure { error ->
            AppLog.warn("popup", "Could not post full-screen payment notification", error)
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
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setBypassDnd(false)
        }
        manager.createNotificationChannel(channel)
    }
}
