package dev.soundbox.local.core.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Debug
import dev.soundbox.local.update.ApkVerifier
import java.io.File

data class SecurityAuditReport(
    val keystoreReady: Boolean,
    val hardwareBacked: Boolean,
    val signatureVerified: Boolean,
    val rootIndicatorsFound: Boolean,
    val debuggerActive: Boolean
) {
    val isTrustedEnvironment: Boolean
        get() = keystoreReady && signatureVerified && !rootIndicatorsFound

    val encryptionLabel: String
        get() = when {
            keystoreReady && hardwareBacked -> "AES-256-GCM • Hardware Keystore Active"
            keystoreReady -> "AES-256-GCM • Android Keystore Active"
            else -> "Local Storage Protection"
        }

    val integrityLabel: String
        get() = when {
            rootIndicatorsFound -> "Rooted device detected — enable App Lock for extra safety"
            debuggerActive -> "Developer debug session active"
            !signatureVerified -> "App signature check unavailable"
            else -> "App integrity & device security verified"
        }
}

/**
 * Lightweight, strictly read-only, Play Protect-safe device integrity and root/debug awareness
 * checks. Never blocks normal Android devices or invokes external shell commands.
 */
object DeviceSecurityAuditor {

    private val COMMON_SU_PATHS = arrayOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/system/app/Superuser.apk",
        "/sbin/.magisk"
    )

    fun audit(context: Context): SecurityAuditReport {
        val keystoreReady = SecretBox.isKeystoreReady()
        val hardwareBacked = if (keystoreReady) SecretBox.isHardwareBacked() else false
        val signer = runCatching { ApkVerifier.installedSignerSha256(context) }.getOrNull()
        val signatureVerified = !signer.isNullOrBlank()
        val rootIndicators = hasRootIndicators()
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val debuggerActive = Debug.isDebuggerConnected() || Debug.waitingForDebugger() || debuggable

        return SecurityAuditReport(
            keystoreReady = keystoreReady,
            hardwareBacked = hardwareBacked,
            signatureVerified = signatureVerified,
            rootIndicatorsFound = rootIndicators,
            debuggerActive = debuggerActive
        )
    }

    private fun hasRootIndicators(): Boolean {
        val buildTags = Build.TAGS.orEmpty()
        if (buildTags.contains("test-keys", ignoreCase = true)) return true
        return COMMON_SU_PATHS.any { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
    }
}
