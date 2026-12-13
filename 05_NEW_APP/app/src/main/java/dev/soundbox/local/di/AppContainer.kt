package dev.soundbox.local.di

import android.content.Context
import dev.soundbox.local.BuildConfig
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
import dev.soundbox.local.update.GitHubReleaseClient
import dev.soundbox.local.update.UpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val db = SoundboxDatabase.open(appContext)
    val settings = SettingsRepository(appContext)
    val transactions = TransactionRepository(db.transactionDao(), appScope)
    val staff = StaffRepository(db.staffDao(), appScope)
    val customApps = CustomAppRepository(db.customAppDao(), appScope)

    private val parsingConfig = ParsingConfigLoader.load(appContext)
    val parser = PaymentParser(parsingConfig)

    private val tts = TtsEngine(appContext)
    val announcements = AnnouncementQueue(appContext, tts, settings, appScope)

    /** Installed TTS voices for a language tag, for the voice picker. */
    suspend fun voicesFor(localeTag: String) = tts.voicesFor(localeTag)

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
            // Remove the QR-only preference left by builds that had the payment QR feature.
            settings.purgeLegacyQrData()
            // Upgrade any plaintext profile/voice strings to Keystore envelopes.
            settings.encryptSensitiveValues()
            // Import the pre-Room SQLite database (idempotent; retried on the next launch on failure).
            LegacyDatabaseMigrator.migrateIfNeeded(appContext, db)
            // Retry column encryption if a previous start could not reach the Keystore.
            SecurityMaintenance.encryptPlaintextSecrets(db)
            withContext(Dispatchers.IO) { purgeLegacyQrFiles() }
            val current = settings.current()
            // The receiver is declared disabled; enable it only while SMS mode is on.
            SmsReceiverController.sync(appContext, current.smsMode)
            // Warm the package cache so the first notification is not delayed.
            detection.refreshCustomApps()
        }
    }

    /** Destructive full reset used by the explicit "reset everything" flow. */
    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        db.clearAllTables()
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
        tts.shutdown()
    }
}
