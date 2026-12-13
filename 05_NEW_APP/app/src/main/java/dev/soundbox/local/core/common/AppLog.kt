package dev.soundbox.local.core.common

import android.util.Log

/**
 * Minimal diagnostic logging.
 *
 * Only fixed, non-personal messages and the exception *type* are emitted. Notification text,
 * payment amounts, payer names, UPI IDs, phone numbers and file contents must never be logged.
 */
object AppLog {

    private const val TAG = "SoundboxLocal"

    fun warn(area: String, message: String, error: Throwable? = null) {
        val suffix = error?.let { " (${it.javaClass.simpleName})" }.orEmpty()
        Log.w("$TAG/$area", message + suffix)
    }
}
