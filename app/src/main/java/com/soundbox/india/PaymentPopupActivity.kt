package com.soundbox.india

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PaymentPopupEvent
import com.soundbox.india.core.model.PopupAutoDismiss
import com.soundbox.india.core.model.ThemeMode
import com.soundbox.india.core.theme.ThemeManager
import com.soundbox.india.detection.PaymentPopupNotifier
import com.soundbox.india.ui.screens.PaymentReceivedPopup
import com.soundbox.india.ui.theme.SoundboxTheme
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * Full-screen payment received Activity triggered via Android's official Full-Screen Notification
 * Intent when a real UPI payment arrives while Sound Box India is in the background or on the
 * lock screen.
 *
 * Never replays TTS (DetectionPipeline handles single-playback audio) and never fabricates data:
 * if extras are missing or invalid, this Activity finishes cleanly without crashing.
 */
class PaymentPopupActivity : FragmentActivity() {

    private var popupEvent by mutableStateOf<PaymentPopupEvent?>(null)
    private var autoDismissSeconds by mutableIntStateOf(PopupAutoDismiss.FIFTEEN_SECONDS.seconds)
    private var themeMode by mutableStateOf(ThemeMode.LIGHT)

    override fun onCreate(savedInstanceState: Bundle?) {
        themeMode = ThemeManager.currentTheme(this)
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            val currentSettings = runCatching {
                (application as? SoundboxApp)?.container?.settings?.current()
            }.getOrNull()
            if (currentSettings != null) {
                themeMode = currentSettings.theme
            }
            val enforceSecure = currentSettings != null &&
                (currentSettings.screenPrivacyEnabled || currentSettings.appLockEnabled)
            if (enforceSecure) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }

        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            )
        }.onFailure { error ->
            AppLog.warn("popup", "Could not apply edge-to-edge on popup activity", error)
        }

        val resolved = parseEvent(intent)
        if (resolved == null) {
            finish()
            return
        }
        popupEvent = resolved
        autoDismissSeconds = intent.getIntExtra(
            EXTRA_AUTO_DISMISS_SECONDS,
            PopupAutoDismiss.FIFTEEN_SECONDS.seconds
        )

        setContent {
            val current = popupEvent
            if (current != null) {
                SoundboxTheme(themeMode = themeMode) {
                    PaymentReceivedPopup(
                        event = current,
                        autoDismissSeconds = autoDismissSeconds,
                        onDismiss = { dismissAndFinish() },
                        onViewHistory = { openHistoryAndFinish() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseEvent(intent)?.let { updated ->
            popupEvent = updated
            autoDismissSeconds = intent.getIntExtra(
                EXTRA_AUTO_DISMISS_SECONDS,
                PopupAutoDismiss.FIFTEEN_SECONDS.seconds
            )
        }
    }

    private fun dismissAndFinish() {
        PaymentPopupNotifier.cancel(this)
        runCatching { (application as? SoundboxApp)?.container?.detection?.dismissPopup() }
        finish()
    }

    private fun openHistoryAndFinish() {
        PaymentPopupNotifier.cancel(this)
        runCatching { (application as? SoundboxApp)?.container?.detection?.dismissPopup() }
        runCatching {
            val openHistory = Intent(this, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_INITIAL_ROUTE, "history")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(openHistory)
        }.onFailure { error ->
            AppLog.warn("popup", "Could not open history screen from popup", error)
        }
        finish()
    }

    private fun parseEvent(source: Intent?): PaymentPopupEvent? {
        val extras = source ?: return fallbackActiveEvent()
        val amountRaw = extras.getStringExtra(EXTRA_AMOUNT)
        val amount = amountRaw?.toBigDecimalOrNull() ?: return fallbackActiveEvent()
        val eventId = extras.getStringExtra(EXTRA_EVENT_ID).orEmpty().ifBlank {
            "${amount.toPlainString()}_${System.currentTimeMillis()}"
        }
        return PaymentPopupEvent(
            eventId = eventId,
            amount = amount,
            payerName = extras.getStringExtra(EXTRA_PAYER).orEmpty(),
            upiApp = extras.getStringExtra(EXTRA_UPI_APP).orEmpty().ifBlank { "UPI" },
            timestamp = extras.getLongExtra(EXTRA_TIMESTAMP, System.currentTimeMillis()),
            referenceId = extras.getStringExtra(EXTRA_REFERENCE_ID)?.takeIf { it.isNotBlank() },
            announcementText = extras.getStringExtra(EXTRA_ANNOUNCEMENT_TEXT).orEmpty(),
            language = Language.fromCode(extras.getStringExtra(EXTRA_LANGUAGE)),
            ultraLoudMode = extras.getBooleanExtra(EXTRA_ULTRA_LOUD, true),
            soundPlayed = extras.getBooleanExtra(EXTRA_SOUND_PLAYED, true)
        )
    }

    private fun fallbackActiveEvent(): PaymentPopupEvent? =
        runCatching { (application as? SoundboxApp)?.container?.detection?.activePopup?.value }.getOrNull()

    companion object {
        private const val EXTRA_EVENT_ID = "extra_event_id"
        private const val EXTRA_AMOUNT = "extra_amount"
        private const val EXTRA_PAYER = "extra_payer"
        private const val EXTRA_UPI_APP = "extra_upi_app"
        private const val EXTRA_TIMESTAMP = "extra_timestamp"
        private const val EXTRA_REFERENCE_ID = "extra_reference_id"
        private const val EXTRA_ANNOUNCEMENT_TEXT = "extra_announcement_text"
        private const val EXTRA_LANGUAGE = "extra_language"
        private const val EXTRA_ULTRA_LOUD = "extra_ultra_loud"
        private const val EXTRA_SOUND_PLAYED = "extra_sound_played"
        private const val EXTRA_AUTO_DISMISS_SECONDS = "extra_auto_dismiss_seconds"

        fun createIntent(
            context: Context,
            event: PaymentPopupEvent,
            autoDismissSeconds: Int
        ): Intent = Intent(context, PaymentPopupActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_EVENT_ID, event.eventId)
            putExtra(EXTRA_AMOUNT, event.amount.toPlainString())
            putExtra(EXTRA_PAYER, event.payerName)
            putExtra(EXTRA_UPI_APP, event.upiApp)
            putExtra(EXTRA_TIMESTAMP, event.timestamp)
            putExtra(EXTRA_REFERENCE_ID, event.referenceId)
            putExtra(EXTRA_ANNOUNCEMENT_TEXT, event.announcementText)
            putExtra(EXTRA_LANGUAGE, event.language.code)
            putExtra(EXTRA_ULTRA_LOUD, event.ultraLoudMode)
            putExtra(EXTRA_SOUND_PLAYED, event.soundPlayed)
            putExtra(EXTRA_AUTO_DISMISS_SECONDS, autoDismissSeconds)
        }
    }
}
