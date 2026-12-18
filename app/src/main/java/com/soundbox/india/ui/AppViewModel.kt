package com.soundbox.india.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.AmountFormat
import com.soundbox.india.core.model.AnnouncementBlock
import com.soundbox.india.core.model.AnnouncementPreset
import com.soundbox.india.core.model.AppLockTimeout
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.CustomUpiApp
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PaymentPopupEvent
import com.soundbox.india.core.model.PopupAutoDismiss
import com.soundbox.india.core.model.StaffMember
import com.soundbox.india.core.model.ThemeMode
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.core.model.VoiceGender
import com.soundbox.india.core.network.NetworkStatus
import com.soundbox.india.core.security.EncryptionStatus
import com.soundbox.india.core.theme.ThemeManager
import com.soundbox.india.data.BackupImportCounts
import com.soundbox.india.data.BackupRestorePayload
import com.soundbox.india.data.EncryptedBackupSummary
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.data.StorageBreakdown
import com.soundbox.india.detection.MonitorController
import com.soundbox.india.detection.PaymentMonitorService
import com.soundbox.india.detection.PaymentNotificationListener
import com.soundbox.india.tts.MerchantAnnouncementComposer
import com.soundbox.india.tts.OfflineVoiceStatus
import com.soundbox.india.tts.TtsVoiceOption
import com.soundbox.india.update.UpdateState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.math.BigDecimal

sealed interface StartupUiState {
    data object Loading : StartupUiState
    data object Ready : StartupUiState
    data class Error(val message: String) : StartupUiState
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as SoundboxApp).container

    val settings: StateFlow<AppSettings> = container.settings.settings
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            AppSettings(theme = ThemeManager.currentTheme(application))
        )

    val transactions: StateFlow<List<Transaction>> = container.transactions.transactions

    val staff: StateFlow<List<StaffMember>> = container.staff.staff

    val customApps: StateFlow<List<CustomUpiApp>> = container.customApps.apps

    val lastEvent: StateFlow<String?> = container.detection.lastEvent

    val activePopup: StateFlow<PaymentPopupEvent?> = container.detection.activePopup

    val listenerConnected: StateFlow<Boolean> = PaymentNotificationListener.isConnected

    val monitorServiceRunning: StateFlow<Boolean> = PaymentMonitorService.isRunning

    val updateState: StateFlow<UpdateState> = container.updates.state

    val updateConfigured: Boolean get() = container.updates.isConfigured

    val startupWarnings: StateFlow<List<String>> = container.startupWarnings

    val networkStatus: StateFlow<NetworkStatus> = container.networkStatus

    val encryptionStatus: StateFlow<EncryptionStatus> = container.encryptionStatus

    private val _listenerEnabled = MutableStateFlow(false)
    val listenerEnabled: StateFlow<Boolean> = _listenerEnabled.asStateFlow()

    private val _bootstrapped = MutableStateFlow(false)
    val bootstrapped: StateFlow<Boolean> = _bootstrapped.asStateFlow()

    private val _startupUiState = MutableStateFlow<StartupUiState>(StartupUiState.Loading)
    val startupUiState: StateFlow<StartupUiState> = _startupUiState.asStateFlow()

    private val _batteryExempt = MutableStateFlow(true)
    val batteryExempt: StateFlow<Boolean> = _batteryExempt.asStateFlow()

    private val _ttsVoices = MutableStateFlow<List<TtsVoiceOption>>(emptyList())
    val ttsVoices: StateFlow<List<TtsVoiceOption>> = _ttsVoices.asStateFlow()

    private val _offlineVoiceStatus = MutableStateFlow(OfflineVoiceStatus())
    val offlineVoiceStatus: StateFlow<OfflineVoiceStatus> = _offlineVoiceStatus.asStateFlow()

    private val _audioOutput = MutableStateFlow("Phone Speaker")
    val audioOutput: StateFlow<String> = _audioOutput.asStateFlow()

    private val _storageSizeLabel = MutableStateFlow("0.0 MB")
    val storageSizeLabel: StateFlow<String> = _storageSizeLabel.asStateFlow()

    private val _storageBreakdown = MutableStateFlow(StorageBreakdown())
    val storageBreakdown: StateFlow<StorageBreakdown> = _storageBreakdown.asStateFlow()

    private val _savedFiles = MutableStateFlow<List<SavedLocalFile>>(emptyList())
    val savedFiles: StateFlow<List<SavedLocalFile>> = _savedFiles.asStateFlow()

    init {
        bootstrapStartup()
    }

    private fun bootstrapStartup() {
        _startupUiState.value = StartupUiState.Loading
        viewModelScope.launch {
            try {
                // Bounded local read guarantees startup never hangs indefinitely on slow storage.
                withTimeoutOrNull(2_500L) {
                    container.settings.current()
                }
                _bootstrapped.value = true
                _startupUiState.value = StartupUiState.Ready
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                AppLog.warn("init", "Startup initialization failed", t)
                _bootstrapped.value = false
                _startupUiState.value = StartupUiState.Error(
                    t.message?.takeIf { it.isNotBlank() }
                        ?: "Could not initialize local storage. Existing data is safe — tap Retry."
                )
            }
        }
        refreshPermissions()
        refreshTtsVoices()
    }

    fun retryStartup() {
        bootstrapStartup()
    }

    fun forceReadyFallback() {
        if (_startupUiState.value is StartupUiState.Loading) {
            _bootstrapped.value = true
            _startupUiState.value = StartupUiState.Ready
        }
    }

    fun dismissStartupWarning(message: String) {
        container.dismissStartupWarning(message)
    }

    fun refreshNetworkStatus() {
        container.networkMonitor.refresh()
    }

    fun refreshTtsVoices() {
        viewModelScope.launch {
            val language = runCatching { container.settings.current().language }
                .getOrDefault(Language.HINDI)
            val voices = runCatching {
                container.voicesFor(language.localeTag)
            }.onFailure { error ->
                AppLog.warn("tts", "Could not refresh TTS voices", error)
            }.getOrDefault(emptyList())
            _ttsVoices.value = voices
            _offlineVoiceStatus.value = runCatching {
                container.offlineVoiceStatus(language.localeTag)
            }.getOrDefault(OfflineVoiceStatus())
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val (canListen, batteryExempt, audio) = withContext(Dispatchers.IO) {
                val listen = runCatching { MonitorController.canListen(context) }.getOrDefault(false)
                if (listen && !PaymentNotificationListener.isConnected.value) {
                    runCatching { MonitorController.requestRebind(context) }
                }
                val battery = runCatching {
                    MonitorController.isIgnoringBatteryOptimizations(context)
                }.getOrDefault(true)
                val outLabel = runCatching { container.audioOutputLabel() }.getOrDefault("Phone Speaker")
                Triple(listen, battery, outLabel)
            }
            _listenerEnabled.value = canListen
            _batteryExempt.value = batteryExempt
            _audioOutput.value = audio
        }
        refreshStorageSize()
        refreshSavedFiles()
        refreshNetworkStatus()
    }

    fun refreshSavedFiles() {
        viewModelScope.launch {
            val files = withContext(Dispatchers.IO) {
                runCatching { LocalStorageManager.listSavedFiles(getApplication()) }.getOrDefault(emptyList())
            }
            _savedFiles.value = files
        }
    }

    fun backupTransactionsNow(onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val snapshot = container.transactions.transactions.value
            val staffList = container.staff.staff.value
            val customAppList = container.customApps.apps.value
            val currentSettings = container.settings.current()
            val activeShop = currentSettings.shopName.ifBlank { currentSettings.profileName }
            val result = withContext(Dispatchers.IO) {
                LocalStorageManager.saveEncryptedBackup(
                    context = getApplication(),
                    transactions = snapshot,
                    shopName = activeShop,
                    upiId = currentSettings.upiId,
                    shopLocation = currentSettings.shopLocation,
                    staff = staffList,
                    customApps = customAppList
                )
            }
            refreshSavedFiles()
            refreshStorageSize()
            onComplete(result.isSuccess)
        }
    }

    fun exportPortableBackupToUri(
        destinationUri: Uri,
        passphrase: CharArray,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val snapshot = container.transactions.transactions.value
            val staffList = container.staff.staff.value
            val customAppList = container.customApps.apps.value
            val currentSettings = container.settings.current()
            val activeShop = currentSettings.shopName.ifBlank { currentSettings.profileName }
            val passCopy = passphrase.copyOf()
            val result = try {
                withContext(Dispatchers.IO) {
                    LocalStorageManager.savePortableEncryptedBackupToUri(
                        context = getApplication(),
                        destinationUri = destinationUri,
                        passphrase = passCopy,
                        transactions = snapshot,
                        shopName = activeShop,
                        shopLocation = currentSettings.shopLocation,
                        upiId = currentSettings.upiId,
                        staff = staffList,
                        customApps = customAppList
                    )
                }
            } finally {
                passCopy.fill('\u0000')
                passphrase.fill('\u0000')
            }
            refreshStorageSize()
            onComplete(result)
        }
    }

    fun restoreEncryptedBackup(
        file: SavedLocalFile,
        passphrase: CharArray? = null,
        onComplete: (Result<Pair<EncryptedBackupSummary, Int>>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val passCopy = passphrase?.copyOf()
            val result = try {
                withContext(Dispatchers.IO) {
                    LocalStorageManager.readBackupFromUri(
                        context = getApplication(),
                        uri = file.uri,
                        fileName = file.name,
                        passphrase = passCopy,
                        fallbackModifiedMs = file.modifiedMs
                    ).map { payload ->
                        val counts = container.transactions.importBackupWithCounts(payload.transactions)
                        container.staff.importAll(payload.staff)
                        container.customApps.importAll(payload.customApps)
                        restoreShopProfileIfEmpty(payload)
                        payload.summary to counts.added
                    }
                }
            } finally {
                passCopy?.fill('\u0000')
                passphrase?.fill('\u0000')
            }
            refreshStorageSize()
            onComplete(result)
        }
    }

    fun restoreBackupPayload(
        payload: BackupRestorePayload,
        onComplete: (Result<Pair<EncryptedBackupSummary, BackupImportCounts>>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val counts = container.transactions.importBackupWithCounts(payload.transactions)
                    container.staff.importAll(payload.staff)
                    container.customApps.importAll(payload.customApps)
                    restoreShopProfileIfEmpty(payload)
                    container.detection.refreshCustomApps()
                    payload.summary to counts
                }
            }
            refreshStorageSize()
            onComplete(result)
        }
    }

    private suspend fun restoreShopProfileIfEmpty(payload: BackupRestorePayload) {
        val current = container.settings.current()
        if (current.shopName.isBlank() && !payload.shopName.isNullOrBlank()) {
            container.settings.setShopName(payload.shopName)
            container.settings.setProfileName(payload.shopName)
        }
        if (current.shopLocation.isBlank() && !payload.shopLocation.isNullOrBlank()) {
            container.settings.setShopLocation(payload.shopLocation)
        }
        if (current.upiId.isBlank() && !payload.upiId.isNullOrBlank()) {
            container.settings.setUpiId(payload.upiId)
        }
    }

    fun deleteSavedFile(file: SavedLocalFile, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                runCatching { LocalStorageManager.deleteFile(getApplication(), file) }.getOrDefault(false)
            }
            refreshSavedFiles()
            refreshStorageSize()
            onComplete(deleted)
        }
    }

    fun clearCache(onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) {
                LocalStorageManager.clearAppCache(getApplication())
            }
            refreshStorageSize()
            onComplete(removed)
        }
    }

    fun clearDownloadedUpdates(onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) {
                LocalStorageManager.clearDownloadedUpdates(getApplication())
            }
            refreshStorageSize()
            onComplete(removed)
        }
    }

    fun refreshStorageSize() {
        viewModelScope.launch {
            val breakdown = withContext(Dispatchers.IO) {
                LocalStorageManager.inspectStorage(
                    context = getApplication(),
                    settingsBytes = container.settings.storageSizeBytes()
                )
            }
            _storageBreakdown.value = breakdown
            val bytes = breakdown.databaseBytes
            _storageSizeLabel.value = when {
                bytes <= 0L -> "0 KB"
                bytes < 1024 * 1024 -> "${(bytes / 1024).coerceAtLeast(1)} KB"
                else -> String.format(java.util.Locale.US, "%.2f MB", bytes / (1024f * 1024f))
            }
        }
    }

    fun startMonitoring() {
        val context = getApplication<Application>()
        if (!MonitorController.canMonitor(context)) return
        if (!PaymentNotificationListener.isConnected.value) {
            MonitorController.requestRebind(context, force = true)
        }
        MonitorController.start(context)
    }

    fun stopMonitoring() {
        MonitorController.stop(getApplication())
    }

    fun setProfileName(value: String) = viewModelScope.launch {
        container.settings.setProfileName(value)
    }

    fun setShopName(value: String) = viewModelScope.launch {
        container.settings.setShopName(value)
    }

    fun setShopLocation(value: String) = viewModelScope.launch {
        container.settings.setShopLocation(value)
    }

    fun setUpiId(value: String) = viewModelScope.launch {
        container.settings.setUpiId(value.trim())
    }

    fun deleteUpiProfile(onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            container.settings.setUpiId("")
            container.settings.purgeLegacyQrData()
            val deletedOk = withContext(Dispatchers.IO) {
                runCatching {
                    LocalStorageManager.deleteLocalQrFiles(getApplication())
                    true
                }.getOrDefault(false)
            }
            refreshSavedFiles()
            onComplete(deletedOk)
        }
    }

    fun saveShopInformation(shopName: String, shopLocation: String) = viewModelScope.launch {
        val cleanName = shopName.trim().take(60)
        val cleanLoc = shopLocation.trim().take(60)
        container.settings.setShopName(cleanName)
        container.settings.setProfileName(cleanName)
        container.settings.setShopLocation(cleanLoc)
    }

    fun markNotificationPermissionAsked() = viewModelScope.launch {
        container.settings.setNotificationPermissionAskedOnce(true)
    }

    fun setLanguage(value: Language) = viewModelScope.launch {
        container.settings.setLanguage(value)
        refreshTtsVoices()
    }

    fun setUiLanguage(value: UiLanguage) = viewModelScope.launch {
        container.settings.setUiLanguage(value)
    }

    fun setTheme(value: ThemeMode) {
        ThemeManager.writeCachedTheme(getApplication(), value)
        viewModelScope.launch {
            container.settings.setTheme(value)
        }
    }

    fun setUse24HourTime(value: Boolean) = viewModelScope.launch {
        container.settings.setUse24HourTime(value)
    }

    fun setMuted(value: Boolean) = viewModelScope.launch {
        container.settings.setMuted(value)
    }

    fun setAlertsEnabled(value: Boolean) = viewModelScope.launch {
        container.settings.setAlertsEnabled(value)
        if (value) startMonitoring() else stopMonitoring()
    }

    fun setSmsMode(value: Boolean) = viewModelScope.launch {
        val context = getApplication<Application>()
        container.settings.setSmsMode(value)
        if (MonitorController.canListen(context) && container.settings.current().alertsEnabled) {
            MonitorController.start(context)
        }
    }

    fun setPauseOnCall(value: Boolean) = viewModelScope.launch {
        container.settings.setPauseOnCall(value)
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

    fun setAnnouncementVolume(percent: Int) = viewModelScope.launch {
        val clamped = percent.coerceIn(0, 100)
        container.settings.setAnnouncementVolume(clamped)
        container.applySystemVolume(clamped)
    }

    fun setUltraLoudMode(enabled: Boolean) = viewModelScope.launch {
        container.settings.setUltraLoudMode(enabled)
    }

    fun setVoiceGender(gender: VoiceGender) = viewModelScope.launch {
        container.settings.setVoiceGender(gender)
        // Clear explicit system voice name so gender-matched voice takes immediate effect
        container.settings.setVoiceName("")
    }

    fun setMerchantEnabled(value: Boolean) = viewModelScope.launch {
        container.settings.setMerchantEnabled(value)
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

    fun setShareAnonymousUsage(value: Boolean) = viewModelScope.launch {
        container.settings.setShareAnonymousUsage(value)
    }

    fun setPersonalisedExperience(value: Boolean) = viewModelScope.launch {
        container.settings.setPersonalisedExperience(value)
    }

    fun setDeviceOnlyBackup(value: Boolean) = viewModelScope.launch {
        container.settings.setDeviceOnlyBackup(value)
    }

    fun setAppLockEnabled(value: Boolean) = viewModelScope.launch {
        container.settings.setAppLockEnabled(value)
    }

    fun setAppLockTimeout(value: AppLockTimeout) = viewModelScope.launch {
        container.settings.setAppLockTimeout(value)
    }

    fun setScreenPrivacyEnabled(value: Boolean) = viewModelScope.launch {
        container.settings.setScreenPrivacyEnabled(value)
    }

    fun setHideLockscreenAmounts(value: Boolean) = viewModelScope.launch {
        container.settings.setHideLockscreenAmounts(value)
    }

    fun setOfflineModeOnly(value: Boolean) = viewModelScope.launch {
        container.settings.setOfflineModeOnly(value)
    }

    fun setFullScreenPopupEnabled(value: Boolean) = viewModelScope.launch {
        container.settings.setFullScreenPopupEnabled(value)
    }

    fun setPopupAutoDismiss(value: PopupAutoDismiss) = viewModelScope.launch {
        container.settings.setPopupAutoDismiss(value)
    }

    fun dismissActivePopup() {
        container.detection.dismissPopup()
    }

    fun setAnnouncementPreset(preset: AnnouncementPreset) = viewModelScope.launch {
        container.settings.setAnnouncementPreset(preset)
    }

    fun toggleAnnouncementBlock(block: AnnouncementBlock, enabled: Boolean) = viewModelScope.launch {
        val current = container.settings.current()
        val updated = if (enabled) {
            current.enabledBlocks + block
        } else {
            // Keep at least one block active (default AMOUNT) so the voice never goes silent.
            (current.enabledBlocks - block).ifEmpty { setOf(AnnouncementBlock.AMOUNT) }
        }
        container.settings.setEnabledBlocks(updated)
        if (current.announcementPreset != AnnouncementPreset.CUSTOM) {
            container.settings.setAnnouncementPreset(AnnouncementPreset.CUSTOM)
        }
    }

    fun moveAnnouncementBlockUp(block: AnnouncementBlock) = viewModelScope.launch {
        val current = container.settings.current()
        val list = AnnouncementBlock.normalizeOrder(current.customBlockOrder).toMutableList()
        val index = list.indexOf(block)
        if (index > 0) {
            list[index] = list[index - 1]
            list[index - 1] = block
            container.settings.setCustomBlockOrder(list)
            if (current.announcementPreset != AnnouncementPreset.CUSTOM) {
                container.settings.setAnnouncementPreset(AnnouncementPreset.CUSTOM)
            }
        }
    }

    fun moveAnnouncementBlockDown(block: AnnouncementBlock) = viewModelScope.launch {
        val current = container.settings.current()
        val list = AnnouncementBlock.normalizeOrder(current.customBlockOrder).toMutableList()
        val index = list.indexOf(block)
        if (index in 0 until list.lastIndex) {
            list[index] = list[index + 1]
            list[index + 1] = block
            container.settings.setCustomBlockOrder(list)
            if (current.announcementPreset != AnnouncementPreset.CUSTOM) {
                container.settings.setAnnouncementPreset(AnnouncementPreset.CUSTOM)
            }
        }
    }

    /**
     * Plays a ₹500 sample announcement using the current preset, block order, language, volume,
     * gender, and speed. Strictly debounced (1000ms) inside [AnnouncementQueue] to prevent double voice.
     */
    fun testMerchantAnnouncement() {
        viewModelScope.launch {
            runCatching {
                val current = container.settings.current()
                val sampleAmount = BigDecimal("500")
                val text = MerchantAnnouncementComposer.composeFromSettings(
                    amount = sampleAmount,
                    settings = current,
                    appName = "PhonePe",
                    payerName = "",
                    timestampMs = System.currentTimeMillis()
                )
                val enqueued = container.announcements.enqueueText(
                    text = text,
                    language = current.language,
                    amount = sampleAmount,
                    isTest = true
                )
                if (enqueued) {
                    container.settings.setLastTestedAt(System.currentTimeMillis())
                }
            }.onFailure { error ->
                AppLog.warn("tts", "Could not run test announcement", error)
            }
        }
    }

    fun testAnnouncement() = testMerchantAnnouncement()

    fun setAppEnabled(packageName: String, enabled: Boolean) = viewModelScope.launch {
        container.settings.setAppEnabled(packageName, enabled)
    }

    fun completeWelcome() = viewModelScope.launch {
        container.settings.setOnboardingComplete(true)
        container.settings.setAlertsEnabled(true)
        if (MonitorController.canListen(getApplication())) {
            startMonitoring()
        }
    }

    fun replayAnnouncement(transaction: Transaction) {
        viewModelScope.launch {
            runCatching {
                val current = container.settings.current()
                val text = MerchantAnnouncementComposer.composeFromSettings(
                    amount = transaction.amount,
                    settings = current,
                    appName = transaction.upiApp,
                    payerName = transaction.payerName,
                    timestampMs = transaction.timestamp
                )
                container.announcements.enqueueText(
                    text = text,
                    language = current.language,
                    amount = transaction.amount,
                    isTest = true
                )
            }.onFailure { error ->
                AppLog.warn("tts", "Could not replay announcement", error)
            }
        }
    }

    fun deleteTransaction(id: Long) = viewModelScope.launch {
        container.transactions.delete(id)
        refreshStorageSize()
    }

    fun clearTransactions() = viewModelScope.launch {
        container.transactions.clearTransactions()
        refreshStorageSize()
    }

    /** Clears only transient alert history / test timestamps while keeping core app settings. */
    fun clearAlertHistory() = viewModelScope.launch {
        container.announcements.clear()
        container.detection.clearRuntimeState()
        container.settings.setLastTestedAt(0L)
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

    fun installedAppVersion() = container.updates.installedVersion()

    fun checkForUpdates() = container.updates.check()

    fun startDownloadUpdate(release: com.soundbox.india.update.ReleaseInfo) =
        container.updates.startDownload(release)

    fun cancelUpdateDownload() = container.updates.cancelDownload()

    fun installReadyApk(apkFile: java.io.File) = container.updates.installReadyApk(apkFile)

    fun openOfficialReleasesPage() = container.updates.openOfficialReleasesPage()

    fun dismissUpdate() = container.updates.dismiss()

    fun resetEverything() = viewModelScope.launch {
        stopMonitoring()
        container.announcements.clear()
        container.detection.clearRuntimeState()
        container.clearAllData()
        container.settings.reset()
        container.settings.setAlertsEnabled(false)
        container.detection.refreshCustomApps()
        refreshStorageSize()
    }

    companion object {
        /**
         * Explicit reflection-free factory so R8 minification in release builds can never fail
         * to instantiate [AppViewModel].
         */
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AppViewModel::class.java)) {
                        return AppViewModel(application) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
