package com.soundbox.india.detection

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.di.AppContainer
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
        val container = containerOrNull
        if (container != null) {
            container.appScope.launch {
                runCatching { container.detection.refreshCustomApps() }
                runCatching { catchUp() }.onFailure { error ->
                    AppLog.warn("listener", "Notification catch-up failed", error)
                }
            }
        } else {
            runCatching { catchUp() }.onFailure { error ->
                AppLog.warn("listener", "Notification catch-up failed", error)
            }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        connected.value = false
        runCatching {
            requestRebind(ComponentName(this, PaymentNotificationListener::class.java))
        }.onFailure { error ->
            AppLog.warn("listener", "Could not request listener rebind after disconnect", error)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val container = containerOrNull ?: return
        runCatching {
            val sourcePackage = notification.packageName?.takeIf { it.isNotBlank() } ?: return@runCatching
            if (sourcePackage == packageName) return@runCatching
            if (notification.isOngoing) return@runCatching
            val androidNotification = notification.notification ?: return@runCatching
            if ((androidNotification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return@runCatching
            if (androidNotification.category in IGNORED_CATEGORIES) return@runCatching

            // Read notification text only for apps this soundbox actually handles. Unsupported
            // notifications never have their content extracted.
            if (!container.detection.isSupportedPackage(sourcePackage)) return@runCatching

            val extracted = NotificationTextExtractor.extract(androidNotification)
            if (extracted.isEmpty()) return@runCatching
            val postedAt = notification.postTime.takeIf { it > 0 } ?: System.currentTimeMillis()

            container.appScope.launch {
                runCatching {
                    container.detection.handle(
                        packageName = sourcePackage,
                        title = extracted.title,
                        text = extracted.text,
                        bigText = extracted.bigText,
                        postedAt = postedAt,
                        titleBig = extracted.titleBig,
                        subText = extracted.subText,
                        textLines = extracted.textLines,
                        tickerText = extracted.tickerText
                    )
                }.onFailure { error ->
                    AppLog.warn("listener", "Could not process payment notification", error)
                    container.detection.reportNonFatalNotice(
                        "Payment notification received but could not be processed"
                    )
                }
            }
        }.onFailure { error ->
            AppLog.warn("listener", "Error reading incoming notification", error)
            container.detection.reportNonFatalNotice(
                "Could not read an incoming payment notification"
            )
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
            if (sbn == null || sbn.packageName == packageName) continue
            if (sbn.postTime < cutoff) continue
            onNotificationPosted(sbn)
        }
    }

    companion object {
        private const val CATCH_UP_WINDOW_MS = 10 * 60 * 1000L

        private val IGNORED_CATEGORIES = setOf(
            Notification.CATEGORY_CALL,
            Notification.CATEGORY_ALARM,
            Notification.CATEGORY_PROGRESS,
            Notification.CATEGORY_SERVICE,
            Notification.CATEGORY_TRANSPORT,
            Notification.CATEGORY_SYSTEM
        )

        private val connected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = connected.asStateFlow()
    }
}
