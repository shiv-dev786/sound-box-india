package dev.soundbox.local.detection

import android.content.Context
import dev.soundbox.local.core.common.sha256
import dev.soundbox.local.core.model.AppSettings
import dev.soundbox.local.core.model.Transaction
import dev.soundbox.local.core.model.TransactionSource
import dev.soundbox.local.data.CustomAppRepository
import dev.soundbox.local.data.SettingsRepository
import dev.soundbox.local.data.TransactionRepository
import dev.soundbox.local.parsing.Deduplicator
import dev.soundbox.local.parsing.PaymentParser
import dev.soundbox.local.tts.AnnouncementQueue
import dev.soundbox.local.tts.MerchantAnnouncementComposer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DetectionPipeline(
    private val context: Context,
    private val settings: SettingsRepository,
    private val transactions: TransactionRepository,
    private val parser: PaymentParser,
    private val deduplicator: Deduplicator,
    private val announcements: AnnouncementQueue,
    private val customApps: CustomAppRepository,
    private val scope: CoroutineScope
) {
    private val _lastEvent = MutableStateFlow<String?>(null)
    val lastEvent: StateFlow<String?> = _lastEvent.asStateFlow()

    /**
     * Cached so the notification path does not hit SQLite for every posted notification.
     * Refreshed at startup and whenever the custom-app list changes.
     */
    @Volatile
    private var cachedCustomApps: Map<String, String> = emptyMap()

    @Volatile
    private var customAppsLoaded = false

    suspend fun refreshCustomApps() {
        val loaded = customApps.snapshot()
        cachedCustomApps = loaded
        customAppsLoaded = true
    }

    /**
     * Cheap package gate used by the listener *before* it reads notification text, so unsupported
     * apps' content never enters the app at all. Fails open only until the first cache load.
     */
    fun isSupportedPackage(packageName: String): Boolean {
        if (!customAppsLoaded) return true
        return parser.isSupported(packageName, cachedCustomApps.keys)
    }

    fun clearRuntimeState() {
        deduplicator.reset()
        _lastEvent.value = null
    }

    suspend fun handle(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String?,
        postedAt: Long
    ): Boolean {
        val current = settings.current()
        if (!current.alertsEnabled) return false
        // App-wise control: a disabled app is ignored even though it is supported.
        if (packageName in current.disabledApps) return false

        val appMap = if (customAppsLoaded) {
            cachedCustomApps
        } else {
            customApps.snapshot().also { loaded ->
                cachedCustomApps = loaded
                customAppsLoaded = true
            }
        }
        if (!parser.isSupported(packageName, appMap.keys)) return false

        val combined = listOfNotNull(title, text, bigText)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .trim()
        if (combined.isBlank()) return false

        val parsed = parser.parse(packageName, combined, appMap) ?: return false
        return record(
            amount = parsed.amount,
            payer = parsed.payerName,
            appName = parsed.appName,
            timestamp = postedAt,
            source = TransactionSource.NOTIFICATION,
            settingsSnapshot = current,
            keyPrefix = packageName
        )
    }

    suspend fun handleSms(sender: String, body: String, timestamp: Long): Boolean {
        val current = settings.current()
        if (!current.alertsEnabled || !current.smsMode) return false
        if (!parser.isKnownBankSender(sender)) return false
        val parsed = parser.parseSms(body) ?: return false
        return record(
            amount = parsed.amount,
            payer = parsed.payerName,
            appName = "Bank SMS",
            timestamp = timestamp,
            source = TransactionSource.SMS,
            settingsSnapshot = current,
            keyPrefix = "sms:$sender"
        )
    }

    private suspend fun record(
        amount: java.math.BigDecimal,
        payer: String,
        appName: String,
        timestamp: Long,
        source: TransactionSource,
        settingsSnapshot: AppSettings,
        keyPrefix: String
    ): Boolean {
        val key = "$keyPrefix|${amount.stripTrailingZeros().toPlainString()}|" +
            "${payer.lowercase()}|${timestamp / 120_000L}"
        if (!deduplicator.accept(key, timestamp)) {
            _lastEvent.value = "Duplicate ignored"
            return false
        }

        val transaction = Transaction(
            id = 0,
            transactionId = sha256(key),
            amount = amount,
            payerName = payer,
            upiApp = appName,
            timestamp = timestamp,
            source = source
        )
        val added = transactions.add(transaction)
        if (added) {
            _lastEvent.value = "₹${amount.stripTrailingZeros().toPlainString()} from $payer ($appName)"
            // Compose from the settings snapshot taken at detection time. The amount is the
            // parser's explicitly extracted value; nothing here can invent or alter it.
            val announcementText = MerchantAnnouncementComposer.compose(
                amount = amount,
                language = settingsSnapshot.language,
                shopName = settingsSnapshot.shopName,
                profileName = settingsSnapshot.profileName,
                openingSentence = settingsSnapshot.openingSentence,
                paymentTemplate = settingsSnapshot.paymentTemplate,
                endingSentence = settingsSnapshot.endingSentence,
                thankYouMessage = settingsSnapshot.thankYouMessage,
                endingNote = settingsSnapshot.endingNote,
                amountFormat = settingsSnapshot.amountFormat,
                appName = appName,
                timestampMs = timestamp
            )
            announcements.enqueueText(announcementText, settingsSnapshot.language, amount)
        }
        return added
    }
}
