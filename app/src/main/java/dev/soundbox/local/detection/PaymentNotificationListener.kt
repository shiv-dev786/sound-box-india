package dev.soundbox.local.detection

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.soundbox.local.SoundboxApp
import dev.soundbox.local.core.common.AppLog
import dev.soundbox.local.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PaymentNotificationListener : NotificationListenerService() {

    private val containerOrNull: AppContainer?
        get() = runCatching { (application as? SoundboxApp)?.container }.getOrNull()

    override fun onListenerConnected() {
        super.onListenerConnected()
        connected.value = true
        runCatching { catchUp() }.onFailure { error ->
            AppLog.warn("listener", "Notification catch-up failed", error)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        connected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val container = containerOrNull ?: return
        runCatching {
            if (notification.packageName == packageName) return@runCatching
            if (notification.isOngoing) return@runCatching
            if ((notification.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return@runCatching

            // Read notification text only for apps this soundbox actually handles. Unsupported
            // notifications never have their content extracted.
            if (!container.detection.isSupportedPackage(notification.packageName)) return@runCatching

            val extras = notification.notification.extras ?: return@runCatching
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            val postedAt = notification.postTime.takeIf { it > 0 } ?: System.currentTimeMillis()

            if (title.isNullOrBlank() && text.isNullOrBlank() && bigText.isNullOrBlank()) return@runCatching

            container.appScope.launch {
                runCatching {
                    container.detection.handle(
                        packageName = notification.packageName,
                        title = title,
                        text = text,
                        bigText = bigText,
                        postedAt = postedAt
                    )
                }.onFailure { error ->
                    AppLog.warn("listener", "Could not process payment notification", error)
                }
            }
        }.onFailure { error ->
            AppLog.warn("listener", "Error reading incoming notification", error)
        }
    }

    /**
     * Reads currently visible notifications so a payment that arrived while the
     * listener was restarting is not lost. Duplicates are filtered downstream.
     */
    private fun catchUp() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val cutoff = System.currentTimeMillis() - CATCH_UP_WINDOW_MS
        for (sbn in active) {
            if (sbn.packageName == packageName) continue
            if (sbn.postTime < cutoff) continue
            onNotificationPosted(sbn)
        }
    }

    companion object {
        private const val CATCH_UP_WINDOW_MS = 10 * 60 * 1000L

        private val connected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = connected.asStateFlow()
    }
}
