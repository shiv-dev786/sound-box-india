package com.soundbox.india.detection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.soundbox.india.SoundboxApp
import kotlinx.coroutines.launch

class PaymentSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.firstOrNull()?.originatingAddress.orEmpty()
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val timestamp = messages.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
        if (body.isBlank()) return

        val container = (context.applicationContext as? SoundboxApp)?.container ?: return
        val pendingResult = goAsync()
        container.appScope.launch {
            try {
                container.detection.handleSms(sender, body, timestamp)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
