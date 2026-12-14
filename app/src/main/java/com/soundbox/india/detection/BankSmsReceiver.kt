package com.soundbox.india.detection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.common.AppLog
import kotlinx.coroutines.launch

/**
 * Opt-in local-only fallback receiver for incoming Indian bank credit SMS alerts.
 *
 * Disabled in AndroidManifest by default and enabled via [SmsReceiverController] ONLY when the
 * user explicitly turns ON "Bank SMS Alert Detector" and grants `RECEIVE_SMS`. SMS bodies are
 * parsed strictly in-memory on this device and are never persisted raw or transmitted off-device.
 */
class BankSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!SmsReceiverController.hasReceiveSmsPermission(context)) return

        val container = runCatching {
            (context.applicationContext as? SoundboxApp)?.container
        }.getOrNull() ?: return

        val parts = runCatching {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)?.toList().orEmpty()
        }.onFailure { error ->
            AppLog.warn("sms", "Could not decode incoming SMS broadcast", error)
        }.getOrDefault(emptyList())

        if (parts.isEmpty()) return

        // Reassemble multi-part bank SMS messages per sender so long alerts parse intact.
        val grouped = linkedMapOf<String, MutableList<Pair<String, Long>>>()
        for (part in parts) {
            val sender = (part.displayOriginatingAddress ?: part.originatingAddress)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: continue
            val body = part.displayMessageBody ?: part.messageBody ?: ""
            if (body.isBlank()) continue
            val ts = part.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            grouped.getOrPut(sender) { mutableListOf() }.add(body to ts)
        }
        if (grouped.isEmpty()) return

        val pendingResult = goAsync()
        container.appScope.launch {
            try {
                for ((sender, segments) in grouped) {
                    val mergedBody = segments.joinToString("") { it.first }.trim()
                    val timestamp = segments.maxOfOrNull { it.second } ?: System.currentTimeMillis()
                    if (mergedBody.isBlank()) continue
                    runCatching {
                        container.detection.handleSms(
                            sender = sender,
                            body = mergedBody,
                            timestamp = timestamp
                        )
                    }.onFailure { error ->
                        AppLog.warn("sms", "Safe SMS payment handling failure", error)
                    }
                }
            } catch (error: Throwable) {
                AppLog.warn("sms", "Unexpected BankSmsReceiver error", error)
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}
