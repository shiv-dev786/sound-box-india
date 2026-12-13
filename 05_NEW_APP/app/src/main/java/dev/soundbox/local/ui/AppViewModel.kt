package dev.soundbox.local.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.soundbox.local.SoundboxApp
import dev.soundbox.local.core.common.AppLog
import dev.soundbox.local.core.model.AmountFormat
import dev.soundbox.local.core.model.AppSettings
import dev.soundbox.local.core.model.CustomUpiApp
import dev.soundbox.local.core.model.Language
import dev.soundbox.local.core.model.StaffMember
import dev.soundbox.local.core.model.Transaction
import dev.soundbox.local.detection.MonitorController
import dev.soundbox.local.detection.PaymentNotificationListener
import dev.soundbox.local.detection.SmsReceiverController
import dev.soundbox.local.tts.MerchantAnnouncementComposer
import dev.soundbox.local.tts.TtsVoiceOption
import dev.soundbox.local.update.UpdateState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as SoundboxApp).container

    val settings: StateFlow<AppSettings> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val transactions: StateFlow<List<Transaction>> = container.transactions.transactions

    val staff: StateFlow<List<StaffMember>> = container.staff.staff

    val customApps: StateFlow<List<CustomUpiApp>> = container.customApps.apps

    val lastEvent: StateFlow<String?> = container.detection.lastEvent

    val listenerConnected: StateFlow<Boolean> = PaymentNotificationListener.isConnected

    val updateState: StateFlow<UpdateState> = container.updates.state

    val updateConfigured: Boolean get() = container.updates.isConfigured

    private val _listenerEnabled = MutableStateFlow(false)
    val listenerEnabled: StateFlow<Boolean> = _listenerEnabled.asStateFlow()

    private val _bootstrapped = MutableStateFlow(false)
    val bootstrapped: StateFlow<Boolean> = _bootstrapped.asStateFlow()

    private val _batteryExempt = MutableStateFlow(true)
    val batteryExempt: StateFlow<Boolean> = _batteryExempt.asStateFlow()

    private val _ttsVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val ttsVoices: StateFlow<List<TtsVoiceOption>> = _ttsVoices.asStateFlow()

    init {
        viewModelScope.launch {
            container.settings.settings.first()
            _bootstrapped.value = true
        }
        refreshPermissions()
        refreshTtsVoices()
    }

    /** Loads the installed TTS voices for the currently selected announcement language. */
    fun refreshTtsVoices() {
        viewModelScope.launch {
            val language = container.settings.current().language
            _ttsVoices.value = runCatching {
                container.voicesFor(language.localeTag)
            }.getOrDefault(emptyList())
        }
    }

    fun refreshPermissions() {
        val context = getApplication<Application>()
        _listenerEnabled.value = MonitorController.canListen(context)
        _batteryExempt.value = MonitorController.isIgnoringBatteryOptimizations(context)
    }

    fun startMonitoring() {
        val context = getApplication<Application>()
        if (!MonitorController.canListen(context)) return
        try {
            MonitorController.start(context)
        } catch (error: RuntimeException) {
            // Background-start restrictions are common on OEM builds; record the type only.
            AppLog.warn("monitor", "Could not start monitor service", error)
        }
    }

    fun stopMonitoring() {
        MonitorController.stop(getApplication())
    }

    fun setProfileName(value: String) = viewModelScope.launch {
        container.settings.setProfileName(value)
    }

    fun setLanguage(value: Language) = viewModelScope.launch {
        container.settings.setLanguage(value)
        refreshTtsVoices()
    }

    fun setMuted(value: Boolean) = viewModelScope.launch {
        container.settings.setMuted(value)
    }

    fun setAlertsEnabled(value: Boolean) = viewModelScope.launch {
        container.settings.setAlertsEnabled(value)
        if (value) startMonitoring() else stopMonitoring()
    }

    fun setSmsMode(value: Boolean) = viewModelScope.launch {
        container.settings.setSmsMode(value)
        // The receiver is disabled in the manifest, so it must be enabled/disabled explicitly.
        SmsReceiverController.sync(getApplication(), value)
    }

    fun setEndingNote(value: String) = viewModelScope.launch {
        container.settings.setEndingNote(value)
    }

    fun setThankYouMessage(value: String) = viewModelScope.launch {
        container.settings.setThankYouMessage(value)
    }

    fun setSpeechRate(value: Float) = viewModelScope.launch {
        container.settings.setSpeechRate(value)
    }

    fun setSpeechPitch(value: Float) = viewModelScope.launch {
        container.settings.setSpeechPitch(value)
    }

    // --- Merchant payment announcement ---

    fun setMerchantEnabled(value: Boolean) = viewModelScope.launch {
        container.settings.setMerchantEnabled(value)
    }

    fun setShopName(value: String) = viewModelScope.launch {
        container.settings.setShopName(value)
    }

    fun setOpeningSentence(value: String) = viewModelScope.launch {
        container.settings.setOpeningSentence(value)
    }

    fun setPaymentTemplate(value: String) = viewModelScope.launch {
        container.settings.setPaymentTemplate(value)
    }

    fun setEndingSentence(value: String) = viewModelScope.launch {
        container.settings.setEndingSentence(value)
    }

    fun setAmountFormat(value: AmountFormat) = viewModelScope.launch {
        container.settings.setAmountFormat(value)
    }

    fun setVoiceName(value: String) = viewModelScope.launch {
        container.settings.setVoiceName(value)
    }

    /** Previews the merchant announcement with a clearly sample ₹500 payment. */
    fun testMerchantAnnouncement() {
        viewModelScope.launch {
            val current = container.settings.current()
            val sampleAmount = java.math.BigDecimal("500")
            val text = MerchantAnnouncementComposer.compose(
                amount = sampleAmount,
                language = current.language,
                shopName = current.shopName,
                profileName = current.profileName,
                openingSentence = current.openingSentence,
                paymentTemplate = current.paymentTemplate,
                endingSentence = current.endingSentence,
                thankYouMessage = current.thankYouMessage,
                endingNote = current.endingNote,
                amountFormat = current.amountFormat,
                appName = "PhonePe",
                timestampMs = System.currentTimeMillis()
            )
            container.announcements.enqueueText(text, current.language, sampleAmount, isTest = true)
        }
    }

    /** App-wise control: ignored notifications are dropped before any text is parsed. */
    fun setAppEnabled(packageName: String, enabled: Boolean) = viewModelScope.launch {
        container.settings.setAppEnabled(packageName, enabled)
    }

    fun completeOnboarding(name: String, language: Language) = viewModelScope.launch {
        container.settings.setProfileName(name)
        container.settings.setLanguage(language)
        container.settings.setOnboardingComplete(true)
        container.settings.setAlertsEnabled(true)
        if (MonitorController.canListen(getApplication())) {
            startMonitoring()
        }
    }

    fun testAnnouncement() {
        viewModelScope.launch {
            val current = container.settings.current()
            container.announcements.test(
                current.language,
                current.thankYouMessage,
                current.endingNote
            )
        }
    }

    fun replayAnnouncement(transaction: Transaction) {
        viewModelScope.launch {
            val current = container.settings.current()
            val text = MerchantAnnouncementComposer.compose(
                amount = transaction.amount,
                language = current.language,
                shopName = current.shopName,
                profileName = current.profileName,
                openingSentence = current.openingSentence,
                paymentTemplate = current.paymentTemplate,
                endingSentence = current.endingSentence,
                thankYouMessage = current.thankYouMessage,
                endingNote = current.endingNote,
                amountFormat = current.amountFormat,
                appName = transaction.upiApp,
                timestampMs = transaction.timestamp
            )
            container.announcements.enqueueText(text, current.language, transaction.amount)
        }
    }

    fun deleteTransaction(id: Long) = viewModelScope.launch {
        container.transactions.delete(id)
    }

    fun clearTransactions() = viewModelScope.launch {
        container.transactions.clearTransactions()
    }

    fun addStaff(name: String, phone: String, role: String) = viewModelScope.launch {
        container.staff.add(name, phone, role)
    }

    fun removeStaff(id: String) = viewModelScope.launch {
        container.staff.remove(id)
    }

    fun addCustomApp(packageName: String, name: String) = viewModelScope.launch {
        container.customApps.add(packageName, name)
        container.detection.refreshCustomApps()
    }

    fun removeCustomApp(packageName: String) = viewModelScope.launch {
        container.customApps.remove(packageName)
        container.detection.refreshCustomApps()
    }

    fun checkForUpdates() = container.updates.check()

    fun downloadUpdate() = container.updates.download()

    fun installUpdate() = container.updates.install()

    fun openInstallPermissionSettings() = container.updates.openInstallPermissionSettings()

    fun dismissUpdate() = container.updates.dismiss()

    fun resetEverything() = viewModelScope.launch {
        stopMonitoring()
        container.announcements.clear()
        container.detection.clearRuntimeState()
        container.clearAllData()
        container.settings.reset()
        // Fail closed after a reset: the onboarding flow re-enables alerts explicitly.
        container.settings.setAlertsEnabled(false)
        SmsReceiverController.setEnabled(getApplication(), false)
        container.detection.refreshCustomApps()
    }
}
