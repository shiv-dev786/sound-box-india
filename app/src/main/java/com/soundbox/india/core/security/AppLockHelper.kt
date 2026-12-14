package com.soundbox.india.core.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.soundbox.india.core.common.AppLog

/**
 * Delegates optional app unlock strictly to Android's native system screen lock via
 * [BiometricPrompt] (`BIOMETRIC_STRONG or DEVICE_CREDENTIAL`). No custom PIN, password, or
 * separate lock credential is ever created or stored by Sound Box India.
 *
 * Every BiometricManager / KeyguardManager / BiometricPrompt call is wrapped defensively so
 * devices lacking biometric hardware or with OEM HAL quirks never crash on launch or resume.
 */
object AppLockHelper {

    const val NO_SCREEN_LOCK_MESSAGE =
        "Please set a phone PIN or fingerprint in Android Settings first"

    const val LOCK_UNAVAILABLE_MESSAGE =
        "Phone screen lock is currently unavailable on this device"

    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun canAuthenticate(context: Context): Boolean = runCatching {
        val manager = BiometricManager.from(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(ALLOWED_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val hasDeviceLock = keyguard?.isDeviceSecure == true
            val hasStrongBiometric = manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            ) == BiometricManager.BIOMETRIC_SUCCESS
            hasDeviceLock || hasStrongBiometric
        }
    }.onFailure { error ->
        AppLog.warn("applock", "System screen lock capability check failed", error)
    }.getOrDefault(false)

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock Sound Box India",
        subtitle: String = "Use your phone's Fingerprint, Face Unlock, or PIN",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onError("")
            return
        }
        if (!canAuthenticate(activity)) {
            onError(NO_SCREEN_LOCK_MESSAGE)
            return
        }

        runCatching {
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (errorCode == BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL ||
                            errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS
                        ) {
                            onError(NO_SCREEN_LOCK_MESSAGE)
                        } else if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                            errorCode != BiometricPrompt.ERROR_CANCELED
                        ) {
                            onError(errString.toString().ifBlank { LOCK_UNAVAILABLE_MESSAGE })
                        } else {
                            onError("")
                        }
                    }
                }
            )

            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }

            prompt.authenticate(builder.build())
        }.onFailure { error ->
            AppLog.warn("applock", "Could not show system screen lock prompt", error)
            onError(LOCK_UNAVAILABLE_MESSAGE)
        }
    }
}
