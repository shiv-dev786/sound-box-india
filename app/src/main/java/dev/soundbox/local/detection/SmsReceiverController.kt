package dev.soundbox.local.detection

import android.content.Context

/**
 * Google Play Protect compliance: Sound Box India strictly uses NotificationListenerService only
 * and never registers or enables SMS broadcast receivers.
 */
object SmsReceiverController {
    @Suppress("UNUSED_PARAMETER")
    fun sync(context: Context, smsMode: Boolean) = Unit

    @Suppress("UNUSED_PARAMETER")
    fun setEnabled(context: Context, enabled: Boolean) = Unit
}
