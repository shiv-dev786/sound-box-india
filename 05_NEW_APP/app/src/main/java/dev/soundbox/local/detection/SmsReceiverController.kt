package dev.soundbox.local.detection

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dev.soundbox.local.core.common.AppLog

/**
 * Keeps the manifest-declared SMS receiver in sync with the user's "Bank SMS detection" switch.
 *
 * The receiver ships disabled (`android:enabled="false"`) and is only enabled while SMS mode is on
 * *and* the RECEIVE_SMS runtime permission is still granted. Disabling the component means the
 * system does not deliver SMS broadcasts to the app at all; the pipeline also re-checks the stored
 * flag, so a stale component state can never record a message.
 */
object SmsReceiverController {

    fun sync(context: Context, smsMode: Boolean) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
        setEnabled(context, smsMode && granted)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val component = ComponentName(context, PaymentSmsReceiver::class.java)
        val state = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            context.packageManager.setComponentEnabledSetting(
                component,
                state,
                PackageManager.DONT_KILL_APP
            )
        }.onFailure { error ->
            AppLog.warn("sms", "Could not change SMS receiver state", error)
        }
    }
}
