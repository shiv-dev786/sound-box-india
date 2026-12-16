package com.soundbox.india.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface InstallResultEvent {
    data object PendingUserAction : InstallResultEvent
    data object Success : InstallResultEvent
    data object Cancelled : InstallResultEvent
    data class Failed(val kind: UpdateFailureKind, val message: String) : InstallResultEvent
}

object UpdateInstallEvents {
    private val _events = MutableSharedFlow<InstallResultEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<InstallResultEvent> = _events.asSharedFlow()

    fun emit(event: InstallResultEvent) {
        _events.tryEmit(event)
    }
}

/**
 * Receives explicit Android [PackageInstaller] session callbacks.
 *
 * When [PackageInstaller.STATUS_PENDING_USER_ACTION] is returned, launches the system install
 * confirmation dialog so the user must explicitly approve updating the app.
 */
class UpdateInstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val statusMessage = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = IntentCompat.getParcelableExtra(
                    intent,
                    Intent.EXTRA_INTENT,
                    Intent::class.java
                )
                if (confirmIntent != null) {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching {
                        context.startActivity(confirmIntent)
                        UpdateInstallEvents.emit(InstallResultEvent.PendingUserAction)
                    }.onFailure {
                        UpdateInstallEvents.emit(
                            InstallResultEvent.Failed(
                                UpdateFailureKind.INSTALL_FAILED,
                                "सिस्टम इंस्टॉल संवाद (Install prompt) नहीं खुल सका।"
                            )
                        )
                    }
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                UpdateInstallEvents.emit(InstallResultEvent.Success)
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                UpdateInstallEvents.emit(InstallResultEvent.Cancelled)
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                UpdateInstallEvents.emit(
                    InstallResultEvent.Failed(
                        UpdateFailureKind.SIGNATURE_MISMATCH,
                        "ऐप साइनिंग सर्टिफिकेट मेल नहीं खाया। कृपया आधिकारिक रिलीज़ कुंजी से साइन किया गया APK उपयोग करें।"
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                UpdateInstallEvents.emit(
                    InstallResultEvent.Failed(
                        UpdateFailureKind.INSUFFICIENT_STORAGE,
                        ApkDownloader.INSUFFICIENT_STORAGE_ERROR
                    )
                )
            }

            PackageInstaller.STATUS_FAILURE_INVALID,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                UpdateInstallEvents.emit(
                    InstallResultEvent.Failed(
                        UpdateFailureKind.VERIFICATION_FAILED,
                        "यह APK इस डिवाइस या Android वर्ज़न के साथ संगत नहीं है।"
                    )
                )
            }

            else -> {
                val safeMsg = statusMessage.takeIf { it.isNotBlank() && it.length < 120 }
                    ?: "इंस्टॉलेशन पूरा नहीं हो सका। कृपया दोबारा प्रयास करें।"
                UpdateInstallEvents.emit(
                    InstallResultEvent.Failed(
                        UpdateFailureKind.INSTALL_FAILED,
                        safeMsg
                    )
                )
            }
        }
    }
}
