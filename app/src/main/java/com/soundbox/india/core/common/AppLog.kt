package com.soundbox.india.core.common

import android.util.Log
import com.soundbox.india.BuildConfig

/**
 * Debug-only diagnostic logging.
 *
 * Completely disabled in release builds (and stripped by R8 `-assumenosideeffects`). Even in debug
 * builds, only fixed non-personal messages and exception types are logged — notification text,
 * payment amounts, payer names, UPI IDs, phone numbers, API keys, and passwords are never logged.
 */
object AppLog {

    private const val TAG = "SoundboxLocal"

    fun warn(area: String, message: String, error: Throwable? = null) {
        if (!BuildConfig.DEBUG) return
        val suffix = error?.let { " (${it.javaClass.simpleName})" }.orEmpty()
        Log.w("$TAG/$area", message + suffix)
    }
}
