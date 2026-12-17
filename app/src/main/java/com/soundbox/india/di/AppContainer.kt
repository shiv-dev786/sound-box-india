package com.soundbox.india.di

import android.content.Context
import com.soundbox.india.BuildConfig
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.network.NetworkStatus
import com.soundbox.india.core.network.NetworkStatusMonitor
import com.soundbox.india.core.security.EncryptionStatus
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.data.CustomAppRepository
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SettingsRepository
import com.soundbox.india.data.StaffRepository
import com.soundbox.india.data.TransactionRepository
import com.soundbox.india.data.db.LegacyDatabaseMigrator
import com.soundbox.india.data.db.SecurityMaintenance
import com.soundbox.india.data.db.SoundboxDatabase
import com.soundbox.india.detection.DetectionPipeline
import com.soundbox.india.parsing.Deduplicator
import com.soundbox.india.parsing.ParsingConfigLoader
import com.soundbox.india.parsing.PaymentParser
import com.soundbox.india.tts.AnnouncementQueue
import com.soundbox.india.tts.OfflineVoiceStatus
import com.soundbox.india.tts.TtsEngine
import com.soundbox.india.tts.TtsInitStatus
import com.soundbox.india.update.GitHubReleaseClient
import com.soundbox.india.update.UpdateManager
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        AppLog.warn("app", "Unhandled background coroutine error", throwable)
    }

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + coroutineExceptionHandler)

    private val _startupWarnings = MutableStateFlow<List<String>>(emptyList())
    val startupWarnings: StateFlow<List<String>> = _startupWarnings.asStateFlow()

    private val _encryptionStatus = MutableStateFlow(
        EncryptionStatus(verifiedReady = false, hardwareBacked = false, fallbackActive = false)
    )
    val encryptionStatus: StateFlow<EncryptionStatus> = _encryptionStatus.asStateFlow()

    val networkMonitor = NetworkStatusMonitor(appContext)
    val networkStatus: StateFlow<NetworkStatus> = networkMonitor.status

    @Volatile
    private var offlineModeOnlySnapshot: Boolean = false

    val db: SoundboxDatabase = runCatching {
        SoundboxDatabase.open(appContext)
    }.getOrElse { error ->
        AppLog.warn("db", "On-disk database failed to open; using safe temporary storage", error)
        addStartupWarning(
            "Local database recovery mode active. Please restart the app or check free storage."
        )
        SoundboxDatabase.openInMemory(appContext)
    }

    val settings = SettingsRepository(appContext)
    val transactions = TransactionRepository(db.transactionDao(), appScope, db)
    val staff = StaffRepository(db.staffDao(), appScope)
    val customApps = CustomAppRepository(db.customAppDao(), appScope)

    val parser = PaymentParser { ParsingConfigLoader.load(appContext) }

    private val tts = TtsEngine(appContext)
    val ttsInitStatus: StateFlow<TtsInitStatus> = tts.initStatus
    val announcements = AnnouncementQueue(appContext, tts, settings, appScope)

    /** Installed TTS voices for a language tag, for the voice picker. */
    suspend fun voicesFor(localeTag: String) = tts.voicesFor(localeTag)

    suspend fun offlineVoiceStatus(localeTag: String): OfflineVoiceStatus = tts.offlineVoiceStatus(localeTag)

    fun audioOutputLabel(): String = tts.currentAudioOutputLabel()

    fun applySystemVolume(percent: Int) = tts.applySystemVolume(percent)

    fun refreshEncryptionStatus(): EncryptionStatus {
        val status = SecretBox.verifyEncryptionRoundTrip()
        _encryptionStatus.value = status
        return status
    }

    fun dismissStartupWarning(message: String) {
        _startupWarnings.update { current -> current.filterNot { it == message } }
    }

    private fun addStartupWarning(message: String) {
        _startupWarnings.update { current ->
            if (message in current) current else current + message
        }
    }

    val detection = DetectionPipeline(
        context = appContext,
        settings = settings,
        transactions = transactions,
        parser = parser,
        deduplicator = Deduplicator(),
        announcements = announcements,
        customApps = customApps,
        scope = appScope
    )

    /** Public release-only GitHub repository; configured at build time, never with a token. */
    val updates = UpdateManager(
        context = appContext,
        client = GitHubReleaseClient(
            owner = BuildConfig.UPDATE_GITHUB_OWNER,
            repo = BuildConfig.UPDATE_GITHUB_REPO
        ),
        scope = appScope,
        networkMonitor = networkMonitor,
        isOfflineModeOnly = { offlineModeOnlySnapshot }
    )

    internal val startupMaintenanceJob: kotlinx.coroutines.Job

    init {
        appScope.launch {
            settings.settings.collect { current ->
                offlineModeOnlySnapshot = current.offlineModeOnly
                detection.syncSettingsSnapshot(current.alertsEnabled, current.smsMode)
            }
        }

        appScope.launch {
            tts.initStatus.collect { status ->
                if (status == TtsInitStatus.UNAVAILABLE) {
                    addStartupWarning(
                        "Voice alerts engine (Text-to-Speech) is unavailable on this device. Install or enable Speech Services in Android Settings."
                    )
                }
            }
        }

        startupMaintenanceJob = appScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { parser.warmUp() }
                    .onFailure { AppLog.warn("init", "Parser warmup skipped safely", it) }
            }
            val cryptoStatus = withContext(Dispatchers.IO) { refreshEncryptionStatus() }
            if (!cryptoStatus.verifiedReady) {
                addStartupWarning(
                    "Android Keystore AES-256 verification failed; sensitive writes are blocked from plaintext fallback."
                )
            }

            val dbHealthy = withContext(Dispatchers.IO) { SoundboxDatabase.verifyIntegrity(db) }
            if (!dbHealthy) {
                addStartupWarning(
                    "Local database integrity check reported an issue. Please export or restore an encrypted backup."
                )
            }

            // Remove the QR-only preference left by builds that had the payment QR feature.
            runCatching { settings.purgeLegacyQrData() }
                .onFailure { AppLog.warn("init", "Legacy QR preference cleanup failed", it) }

            // Upgrade any plaintext profile/voice strings to Keystore envelopes.
            runCatching { settings.encryptSensitiveValues() }
                .onFailure { AppLog.warn("init", "Settings encryption maintenance failed", it) }

            // Import the pre-Room SQLite database (idempotent; retried on the next launch on failure).
            runCatching { LegacyDatabaseMigrator.migrateIfNeeded(appContext, db) }
                .onFailure { AppLog.warn("init", "Legacy DB migration skipped safely", it) }

            // Retry column encryption if a previous start could not reach the Keystore.
            runCatching { SecurityMaintenance.encryptPlaintextSecrets(db) }
                .onFailure { AppLog.warn("init", "DB secret maintenance skipped safely", it) }

            withContext(Dispatchers.IO) {
                purgeLegacyQrFiles()
                LocalStorageManager.clearDownloadedUpdates(appContext)
            }

            // Warm the package cache so the first notification is not delayed.
            runCatching { detection.refreshCustomApps() }
                .onFailure { AppLog.warn("init", "Custom app cache warmup skipped safely", it) }
        }
    }

    /** Destructive full reset used by the explicit "reset everything" flow. */
    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        runCatching { db.clearAllTables() }
            .onFailure { AppLog.warn("db", "Failed clearing database tables", it) }
        LocalStorageManager.clearAppCache(appContext)
        LocalStorageManager.clearDownloadedUpdates(appContext)
        Unit
    }

    /** Deletes legacy QR files and any transient share cache files from previous sessions. */
    private fun purgeLegacyQrFiles() {
        LocalStorageManager.purgeTransientExports(appContext)
        listOf(
            File(appContext.filesDir, "payment_qr"),
            File(appContext.cacheDir, "qr_share"),
            File(appContext.cacheDir, "shared/upi_qr.png")
        ).forEach { target ->
            runCatching { target.deleteRecursively() }
        }
    }

    fun shutdown() {
        runCatching { networkMonitor.unregister() }
        runCatching { tts.shutdown() }
    }
}
