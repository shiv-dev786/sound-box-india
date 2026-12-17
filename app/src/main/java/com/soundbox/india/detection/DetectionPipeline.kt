package com.soundbox.india.detection

import android.content.Context
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.common.sha256
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.PaymentPopupEvent
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.data.CustomAppRepository
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SettingsRepository
import com.soundbox.india.data.TransactionInsertResult
import com.soundbox.india.data.TransactionRepository
import com.soundbox.india.parsing.Deduplicator
import com.soundbox.india.parsing.PaymentParser
import com.soundbox.india.tts.AnnouncementQueue
import com.soundbox.india.tts.MerchantAnnouncementComposer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

    /** Active full-screen payment pop-up event emitted strictly for real incoming payments. */
    private val _activePopup = MutableStateFlow<PaymentPopupEvent?>(null)
    val activePopup: StateFlow<PaymentPopupEvent?> = _activePopup.asStateFlow()

    /** Serializes concurrent notification callbacks so the same payment can never announce twice. */
    private val recordMutex = Mutex()

    /**
     * Cached so the notification path does not hit SQLite for every posted notification.
     * Refreshed at startup and whenever the custom-app list changes.
     */
    @Volatile
    private var cachedCustomApps: Map<String, String> = emptyMap()

    @Volatile
    private var customAppsLoaded = false

    @Volatile
    private var alertsEnabledSnapshot = true

    @Volatile
    private var smsModeSnapshot = false

    fun syncSettingsSnapshot(alertsEnabled: Boolean, smsMode: Boolean) {
        alertsEnabledSnapshot = alertsEnabled
        smsModeSnapshot = smsMode
    }

    suspend fun refreshCustomApps() {
        val loaded = runCatching { customApps.snapshot() }.getOrDefault(emptyMap())
        cachedCustomApps = loaded
        customAppsLoaded = true
    }

    /**
     * Strict fail-closed package gate used by the listener *before* it reads notification text,
     * so unsupported apps' content (OTPs, personal chats, etc.) never enters the app.
     */
    fun isSupportedPackage(packageName: String): Boolean {
        if (!alertsEnabledSnapshot) return false
        if (parser.isSupported(packageName, cachedCustomApps.keys)) return true
        return smsModeSnapshot && parser.isSmsMessagingPackage(packageName)
    }

    fun reportNonFatalNotice(message: String) {
        if (message.isNotBlank()) {
            _lastEvent.value = message
        }
    }

    fun dismissPopup() {
        _activePopup.value = null
        PaymentPopupNotifier.cancel(context)
    }

    fun clearRuntimeState() {
        deduplicator.reset()
        _lastEvent.value = null
        dismissPopup()
    }

    suspend fun handle(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String?,
        postedAt: Long,
        titleBig: String? = null,
        subText: String? = null,
        textLines: List<String> = emptyList(),
        tickerText: String? = null
    ): Boolean {
        val current = runCatching { settings.current() }.getOrElse { error ->
            AppLog.warn("detection", "Could not read settings; using safe defaults", error)
            AppSettings()
        }
        syncSettingsSnapshot(current.alertsEnabled, current.smsMode)
        if (!current.alertsEnabled) return false
        // App-wise control: a disabled app is ignored even though it is supported.
        if (packageName in current.disabledApps) return false

        val appMap = if (customAppsLoaded) {
            cachedCustomApps
        } else {
            runCatching { customApps.snapshot() }.getOrDefault(emptyMap()).also { loaded ->
                cachedCustomApps = loaded
                customAppsLoaded = true
            }
        }
        val isMessagingBackup = parser.isSmsMessagingPackage(packageName) &&
            !parser.isSupported(packageName, appMap.keys)
        if (isMessagingBackup) {
            if (!current.smsMode) return false
            val sender = (title ?: titleBig ?: subText).orEmpty().trim()
            val body = listOfNotNull(
                bigText?.trim()?.takeIf { it.isNotEmpty() },
                text?.trim()?.takeIf { it.isNotEmpty() },
                textLines.joinToString(" ").trim().takeIf { it.isNotEmpty() },
                tickerText?.trim()?.takeIf { it.isNotEmpty() }
            ).firstOrNull().orEmpty()
            if (sender.isBlank() || body.isBlank()) return false
            if (!parser.isKnownBankSender(sender)) return false
            return handleSms(sender = sender, body = body, timestamp = postedAt)
        }

        if (!parser.isSupported(packageName, appMap.keys)) return false

        val combined = NotificationTextExtractor.combine(
            title = title,
            text = text,
            bigText = bigText,
            titleBig = titleBig,
            subText = subText,
            textLines = textLines,
            tickerText = tickerText
        )
        if (combined.isBlank()) return false

        val parsed = parser.parse(packageName, combined, appMap)
        if (parsed == null) {
            if (parser.looksLikePaymentAttempt(combined)) {
                val appLabel = parser.appDisplayName(packageName, appMap)
                _lastEvent.value = "Payment alert from $appLabel could not be read (unsupported format)"
            }
            return false
        }
        return record(
            amount = parsed.amount,
            payer = parsed.payerName,
            appName = parsed.appName,
            referenceId = parsed.referenceId,
            confidence = parsed.confidence,
            timestamp = postedAt,
            source = TransactionSource.NOTIFICATION,
            settingsSnapshot = current,
            keyPrefix = packageName,
            rawTextDigest = sha256(combined)
        )
    }

    suspend fun handleSms(sender: String, body: String, timestamp: Long): Boolean {
        val current = runCatching { settings.current() }.getOrElse { error ->
            AppLog.warn("detection", "Could not read settings during SMS check", error)
            AppSettings()
        }
        if (!current.alertsEnabled || !current.smsMode) return false
        if (!parser.isKnownBankSender(sender)) return false
        val parsed = parser.parseSms(body, sender) ?: return false
        return record(
            amount = parsed.amount,
            payer = parsed.payerName,
            appName = parsed.appName,
            referenceId = parsed.referenceId,
            confidence = parsed.confidence,
            timestamp = timestamp,
            source = TransactionSource.SMS,
            settingsSnapshot = current,
            keyPrefix = "sms:${sender.uppercase()}",
            rawTextDigest = sha256(body)
        )
    }

    private suspend fun record(
        amount: java.math.BigDecimal,
        payer: String,
        appName: String,
        referenceId: String?,
        confidence: com.soundbox.india.parsing.Confidence,
        timestamp: Long,
        source: TransactionSource,
        settingsSnapshot: AppSettings,
        keyPrefix: String,
        rawTextDigest: String
    ): Boolean = recordMutex.withLock {
        val normalizedAmount = amount.stripTrailingZeros().toPlainString()
        val cleanRef = referenceId?.trim()?.lowercase()?.takeIf { it.length >= 8 }
        val echoKey = if (cleanRef != null) {
            "ref:$cleanRef"
        } else {
            "$keyPrefix|$normalizedAmount|${payer.lowercase()}|$rawTextDigest"
        }
        if (!deduplicator.acceptNotificationEcho(echoKey, timestamp)) {
            _lastEvent.value = "Duplicate ignored"
            return@withLock false
        }
        if (!deduplicator.acceptCrossChannel(source, normalizedAmount, referenceId, timestamp)) {
            _lastEvent.value = if (source == TransactionSource.SMS) {
                "Bank SMS matched recent UPI alert (duplicate skipped)"
            } else {
                "Duplicate ignored"
            }
            return@withLock false
        }

        // Exact UTR/Reference ID forms a permanent unique dedup hash; otherwise include exact
        // notification postTime + raw text digest so catchUp() on the same notification deduplicates
        // cleanly in Room while two distinct customers paying the same amount both record.
        val dedupIdentity = if (cleanRef != null) {
            "ref|$cleanRef"
        } else {
            "$keyPrefix|$normalizedAmount|${payer.lowercase()}|$timestamp|$rawTextDigest"
        }

        val willSpeak = !settingsSnapshot.muted && settingsSnapshot.merchantEnabled
        val transaction = Transaction(
            id = 0,
            transactionId = sha256(dedupIdentity),
            amount = amount,
            payerName = payer,
            upiApp = appName,
            timestamp = timestamp,
            source = source,
            referenceId = referenceId,
            paymentType = com.soundbox.india.core.model.PaymentType.RECEIVED,
            validationStatus = if (confidence == com.soundbox.india.parsing.Confidence.HIGH) {
                com.soundbox.india.core.model.ValidationStatus.HIGH_CONFIDENCE
            } else {
                com.soundbox.india.core.model.ValidationStatus.PARSED
            },
            announcementStatus = if (willSpeak) {
                com.soundbox.india.core.model.AnnouncementStatus.SPOKEN
            } else {
                com.soundbox.india.core.model.AnnouncementStatus.MUTED
            }
        )
        val insertResult = transactions.insert(transaction)
        if (insertResult == TransactionInsertResult.DUPLICATE) {
            _lastEvent.value = "Duplicate ignored"
            return@withLock false
        }

        val amountStr = amount.stripTrailingZeros().toPlainString()
        _lastEvent.value = if (insertResult == TransactionInsertResult.INSERTED) {
            "₹$amountStr from $payer ($appName)"
        } else {
            "₹$amountStr announced from $payer ($appName)"
        }

        val announcementText = MerchantAnnouncementComposer.composeFromSettings(
            amount = amount,
            settings = settingsSnapshot,
            appName = appName,
            payerName = payer,
            timestampMs = timestamp
        )
        announcements.enqueueText(announcementText, settingsSnapshot.language, amount)

        // Trigger Full-Screen Payment Pop-Up (strictly for real incoming payments when enabled).
        if (settingsSnapshot.fullScreenPopupEnabled) {
            val popupEvent = PaymentPopupEvent(
                eventId = transaction.transactionId,
                amount = amount,
                payerName = payer,
                upiApp = appName,
                timestamp = timestamp,
                referenceId = referenceId,
                announcementText = announcementText,
                language = settingsSnapshot.language,
                ultraLoudMode = settingsSnapshot.ultraLoudMode,
                soundPlayed = willSpeak
            )
            _activePopup.value = popupEvent
            if (!AppLifecycleTracker.isMainForeground) {
                PaymentPopupNotifier.showFullScreenPaymentAlert(
                    context = context,
                    event = popupEvent,
                    autoDismissSeconds = settingsSnapshot.popupAutoDismiss.seconds,
                    redactSensitive = settingsSnapshot.appLockEnabled || settingsSnapshot.hideLockscreenAmounts
                )
            }
        }

        // Auto-save AES-256-GCM encrypted backup (.enc) inside Documents/SoundBoxIndia/ when enabled (100% offline).
        if (insertResult == TransactionInsertResult.INSERTED && settingsSnapshot.deviceOnlyBackup) {
            val snapshotList = (listOf(transaction) + transactions.transactions.value)
                .distinctBy { it.transactionId }
            val activeShop = settingsSnapshot.shopName.ifBlank { settingsSnapshot.profileName }
            scope.launch(Dispatchers.IO) {
                LocalStorageManager.saveEncryptedBackup(
                    context = context,
                    transactions = snapshotList,
                    shopName = activeShop,
                    upiId = settingsSnapshot.upiId,
                    shopLocation = settingsSnapshot.shopLocation
                )
            }
        }
        true
    }
}
