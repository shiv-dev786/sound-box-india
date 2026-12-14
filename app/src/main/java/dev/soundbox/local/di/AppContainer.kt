package dev.soundbox.local.di

import android.content.Context
import dev.soundbox.local.BuildConfig
import dev.soundbox.local.core.common.AppLog
import dev.soundbox.local.core.security.SecretBox
import dev.soundbox.local.data.CustomAppRepository
import dev.soundbox.local.data.SettingsRepository
import dev.soundbox.local.data.StaffRepository
import dev.soundbox.local.data.TransactionRepository
import dev.soundbox.local.data.db.LegacyDatabaseMigrator
import dev.soundbox.local.data.db.SecurityMaintenance
import dev.soundbox.local.data.db.SoundboxDatabase
import dev.soundbox.local.detection.DetectionPipeline
import dev.soundbox.local.detection.SmsReceiverController
import dev.soundbox.local.parsing.Deduplicator
import dev.soundbox.local.parsing.ParsingConfigLoader
import dev.soundbox.local.parsing.PaymentParser
import dev.soundbox.local.tts.AnnouncementQueue
import dev.soundbox.local.tts.TtsEngine
import dev.soundbox.local.tts.TtsInitStatus
import dev.soundbox.local.update.GitHubReleaseClient
import dev.soundbox.local.update.UpdateManager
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
    val transactions = TransactionRepository(db.transactionDao(), appScope)
    val staff = StaffRepository(db.staffDao(), appScope)
    val customApps = CustomAppRepository(db.customAppDao(), appScope)

    private val parsingConfig = ParsingConfigLoader.load(appContext)
    val parser = PaymentParser(parsingConfig)

    private val tts = TtsEngine(appContext)
    val ttsInitStatus: StateFlow<TtsInitStatus> = tts.initStatus
    val announcements = AnnouncementQueue(appContext, tts, settings, appScope)

    /** Installed TTS voices for a language tag, for the voice picker. */
    suspend fun voicesFor(localeTag: String) = tts.voicesFor(localeTag)

    fun audioOutputLabel(): String = tts.currentAudioOutputLabel()

    fun applySystemVolume(percent: Int) = tts.applySystemVolume(percent)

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
        scope = appScope
    )

    init {
        appScope.launch {
            tts.initStatus.collect { status ->
                if (status == TtsInitStatus.UNAVAILABLE) {
                    addStartupWarning(
                        "Voice alerts engine (Text-to-Speech) is unavailable on this device. Install or enable Speech Services in Android Settings."
                    )
                }
            }
        }

        appScope.launch {
            val keystoreOk = withContext(Dispatchers.IO) { SecretBox.isKeystoreReady() }
            if (!keystoreOk) {
                addStartupWarning(
                    "Device hardware keystore is unavailable; local standard storage fallback is active."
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

            withContext(Dispatchers.IO) { purgeLegacyQrFiles() }

            runCatching {
                val current = settings.current()
                SmsReceiverController.sync(appContext, current.smsMode)
            }.onFailure { AppLog.warn("init", "Receiver sync skipped safely", it) }

            // Warm the package cache so the first notification is not delayed.
            runCatching { detection.refreshCustomApps() }
                .onFailure { AppLog.warn("init", "Custom app cache warmup skipped safely", it) }
        }
    }

    /** Destructive full reset used by the explicit "reset everything" flow. */
    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        runCatching { db.clearAllTables() }
            .onFailure { AppLog.warn("db", "Failed clearing database tables", it) }
        Unit
    }

    /** Deletes only files that belonged to the removed payment QR feature. */
    private fun purgeLegacyQrFiles() {
        listOf(
            File(appContext.filesDir, "payment_qr"),
            File(appContext.cacheDir, "qr_share"),
            File(appContext.cacheDir, "shared/upi_qr.png")
        ).forEach { target ->
            runCatching { target.deleteRecursively() }
        }
    }

    fun shutdown() {
        runCatching { tts.shutdown() }
    }
}
