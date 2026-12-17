package com.soundbox.india.data

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.MainActivity
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.model.AnnouncementStatus
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.CustomUpiApp
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PaymentPopupEvent
import com.soundbox.india.core.model.PaymentType
import com.soundbox.india.core.model.StaffMember
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.model.ValidationStatus
import com.soundbox.india.core.network.NetworkStatus
import com.soundbox.india.core.security.EncryptionStatus
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.data.db.SoundboxDatabase
import com.soundbox.india.detection.PaymentPopupNotifier
import com.soundbox.india.testutil.FakeAndroidKeyStore
import com.soundbox.india.tts.OfflineVoiceStatus
import com.soundbox.india.ui.screens.PrivacyScreen
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.ApkVerifier
import com.soundbox.india.update.GitHubReleaseClient
import com.soundbox.india.update.UpdateManager
import com.soundbox.india.update.UpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupAndOfflineSecurityTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: SoundboxApp
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        runBlocking { app.container.startupMaintenanceJob.join() }
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        scope.cancel()
        File(app.cacheDir, "test_cache_file.tmp").delete()
        File(app.filesDir, LocalStorageManager.LEGACY_UPDATES_DIR_NAME).deleteRecursively()
    }

    @Test
    fun backupSchemaV2PortableEncryptionRoundTripPreservesAllMerchantData() {
        val tx = Transaction(
            id = 1L,
            transactionId = "tx_v2_1",
            amount = BigDecimal("750.50"),
            payerName = "Ramesh Kumar",
            upiApp = "PhonePe",
            timestamp = 1_760_000_000_000L,
            source = TransactionSource.NOTIFICATION,
            referenceId = "REF750",
            paymentType = PaymentType.RECEIVED,
            validationStatus = ValidationStatus.PARSED,
            announcementStatus = AnnouncementStatus.SPOKEN
        )
        val staff = listOf(StaffMember("s1", "Anil", "9876543210", "Cashier", 1_760_000_000_000L))
        val customApps = listOf(CustomUpiApp("com.example.merchant", "Merchant Pay"))

        val plainBytes = LocalStorageManager.buildBackupJsonBytes(
            transactions = listOf(tx),
            shopName = "Shanti Mart",
            shopLocation = "Jaipur",
            upiId = "shanti@okaxis",
            staff = staff,
            customApps = customApps,
            encryptionLabel = "AES-256-GCM + PBKDF2-HMAC-SHA256"
        )
        val sealed = SecretBox.encryptBytesWithPassphrase(plainBytes, "StrongPass99".toCharArray())

        val payload = LocalStorageManager.decryptAndValidateBackupBytes(
            sealed = sealed,
            fileName = "soundbox_portable_backup.sbx",
            passphrase = "StrongPass99".toCharArray()
        )

        assertEquals(2, payload.summary.schemaVersion)
        assertEquals("Shanti Mart", payload.shopName)
        assertEquals("Jaipur", payload.shopLocation)
        assertEquals("shanti@okaxis", payload.upiId)
        assertEquals(1, payload.transactions.size)
        assertEquals("tx_v2_1", payload.transactions.first().transactionId)
        assertEquals(BigDecimal("750.5"), payload.transactions.first().amount.stripTrailingZeros())
        assertEquals(1, payload.staff.size)
        assertEquals("Anil", payload.staff.first().name)
        assertEquals(1, payload.customApps.size)
        assertEquals("com.example.merchant", payload.customApps.first().packageName)
    }

    @Test(expected = BackupPassphraseRequiredException::class)
    fun readingPortableBackupWithoutPassphraseThrowsRequiredException() {
        val plain = LocalStorageManager.buildBackupJsonBytes(emptyList(), shopName = "Demo")
        val sealed = SecretBox.encryptBytesWithPassphrase(plain, "Secret123".toCharArray())
        LocalStorageManager.decryptAndValidateBackupBytes(sealed, "backup.sbx", passphrase = null)
    }

    @Test
    fun parseAndValidateBackupJsonSupportsLegacyV1AndRejectsInvalidPayloads() {
        val legacyV1 = """
            {
              "app": "Sound Box India",
              "schemaVersion": 1,
              "exportedAt": 1700000000000,
              "shopName": "Old Kirana",
              "transactions": [
                {
                  "transactionId": "v1_tx_1",
                  "amount": "125",
                  "payerName": "Sita",
                  "upiApp": "GPay",
                  "timestamp": 1700000000000,
                  "source": "NOTIFICATION"
                }
              ]
            }
        """.trimIndent()
        val parsed = LocalStorageManager.parseAndValidateBackupJson(legacyV1, "legacy.enc")
        assertEquals(1, parsed.summary.schemaVersion)
        assertEquals(1, parsed.transactions.size)
        assertEquals("v1_tx_1", parsed.transactions.first().transactionId)

        // Unsupported future schema version
        val futureJson = """{"app":"Sound Box India","schemaVersion":99,"transactions":[]}"""
        val futureResult = runCatching { LocalStorageManager.parseAndValidateBackupJson(futureJson, "future.sbx") }
        assertTrue(futureResult.isFailure)

        // Wrong app identifier
        val wrongAppJson = """{"app":"Untrusted App","schemaVersion":2,"transactions":[]}"""
        val wrongAppResult = runCatching { LocalStorageManager.parseAndValidateBackupJson(wrongAppJson, "bad.sbx") }
        assertTrue(wrongAppResult.isFailure)

        // Corrupted JSON
        val corruptResult = runCatching { LocalStorageManager.parseAndValidateBackupJson("{not-valid", "corrupt.sbx") }
        assertTrue(corruptResult.isFailure)
    }

    @Test
    fun roomAtomicImportSkipsDuplicatesAndIntegrityCheckPasses() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(app, SoundboxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            assertTrue(SoundboxDatabase.verifyIntegrity(db))
            val repo = TransactionRepository(db.transactionDao(), scope, db)
            val tx1 = Transaction(
                id = 0L,
                transactionId = "atomic_1",
                amount = BigDecimal("100"),
                payerName = "A",
                upiApp = "PhonePe",
                timestamp = 1_760_000_000_000L,
                source = TransactionSource.NOTIFICATION
            )
            val tx2 = tx1.copy(transactionId = "atomic_2", amount = BigDecimal("200"))

            val first = repo.importBackupWithCounts(listOf(tx1, tx2))
            assertEquals(2, first.added)
            assertEquals(0, first.skippedDuplicates)

            val duplicateRun = repo.importBackupWithCounts(listOf(tx1, tx2))
            assertEquals(0, duplicateRun.added)
            assertEquals(2, duplicateRun.skippedDuplicates)
        } finally {
            db.close()
        }
    }

    @Test
    fun storageInspectAndTargetedCacheAndUpdateCleanupPreserveCoreData() {
        val cacheFile = File(app.cacheDir, "test_cache_file.tmp").apply { writeText("cached-report") }
        val updatesDir = File(app.filesDir, LocalStorageManager.LEGACY_UPDATES_DIR_NAME).apply { mkdirs() }
        val apkFile = File(updatesDir, "SoundBoxIndia-v1.0.1.apk").apply { writeBytes(ByteArray(2048)) }

        val before = LocalStorageManager.inspectStorage(app, settingsBytes = 512L)
        assertTrue(before.cacheBytes >= cacheFile.length())
        assertTrue(before.updatesBytes >= apkFile.length())
        assertTrue(before.availableDiskBytes >= 0L)

        val clearedCache = LocalStorageManager.clearAppCache(app)
        assertTrue(clearedCache >= 1)
        assertFalse(cacheFile.exists())
        assertTrue(apkFile.exists())

        val clearedUpdates = LocalStorageManager.clearDownloadedUpdates(app)
        assertEquals(1, clearedUpdates)
        assertFalse(apkFile.exists())
    }

    @Test
    fun strictOfflineModeBlocksUpdateCheckWithoutMakingNetworkRequest() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val baseUrl = server.url("/").toString().trimEnd('/')
            val http = OkHttpClient.Builder().connectTimeout(2, TimeUnit.SECONDS).build()
            val client = GitHubReleaseClient(
                owner = "shiv-dev786",
                repo = "sound-box-india",
                apiBaseUrl = baseUrl,
                urlValidator = { !it.isNullOrBlank() },
                okHttpClient = http
            )
            val manager = UpdateManager(
                context = app,
                client = client,
                scope = scope,
                packageInspector = object : ApkVerifier.PackageInspector {
                    override fun inspectInstalled(context: Context) = ApkVerifier.ParsedPackageMetadata(
                        packageName = context.packageName,
                        versionCode = 1L,
                        versionName = "1.0.0"
                    )
                },
                isOfflineModeOnly = { true }
            )

            manager.check()
            val state = manager.state.value
            assertTrue(state is UpdateState.Failed)
            assertEquals(UpdateManager.STRICT_OFFLINE_ERROR, (state as UpdateState.Failed).message)
            assertEquals(0, server.requestCount)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun lockscreenNotificationRedactionAttachesPublicVersionWhenEnabled() {
        val event = PaymentPopupEvent(
            eventId = "ev_1",
            amount = BigDecimal("999"),
            payerName = "Priya Sharma",
            upiApp = "Google Pay",
            timestamp = System.currentTimeMillis(),
            referenceId = "REF999",
            announcementText = "Received 999 rupees",
            language = Language.ENGLISH,
            ultraLoudMode = false,
            soundPlayed = true
        )
        val manager = app.getSystemService(NotificationManager::class.java)
        val shadowManager = Shadows.shadowOf(manager)

        PaymentPopupNotifier.showFullScreenPaymentAlert(
            context = app,
            event = event,
            autoDismissSeconds = 5,
            redactSensitive = true
        )
        val privateNotification = shadowManager.getNotification(PaymentPopupNotifier.NOTIFICATION_ID)
        assertNotNull(privateNotification)
        assertEquals(Notification.VISIBILITY_PRIVATE, privateNotification.visibility)
        assertNotNull(privateNotification.publicVersion)
        assertEquals(
            "New payment received • Unlock to view details",
            privateNotification.publicVersion.extras.getString(Notification.EXTRA_TEXT)
        )

        PaymentPopupNotifier.showFullScreenPaymentAlert(
            context = app,
            event = event,
            autoDismissSeconds = 5,
            redactSensitive = false
        )
        val publicNotification = shadowManager.getNotification(PaymentPopupNotifier.NOTIFICATION_ID)
        assertEquals(Notification.VISIBILITY_PUBLIC, publicNotification.visibility)
    }

    @Test
    fun mainActivityClearsFlagSecureByDefaultAndEnforcesWhenOptedIn() {
        runBlocking {
            app.container.settings.reset()
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        composeRule.waitForIdle()
        val defaultFlags = activity.window.attributes.flags
        assertFalse(
            "Default launch must not set FLAG_SECURE so streaming/virtual displays never render black",
            (defaultFlags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        )

        runBlocking {
            app.container.settings.setScreenPrivacyEnabled(true)
        }
        composeRule.waitUntil(timeoutMillis = 4_000L) {
            (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        }
        assertTrue((activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0)

        runBlocking {
            app.container.settings.setScreenPrivacyEnabled(false)
        }
        composeRule.waitUntil(timeoutMillis = 4_000L) {
            (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) == 0
        }
        controller.pause().stop().destroy()
    }

    @Test
    fun privacyScreenRendersVerifiedEncryptionStorageAndOfflineControls() {
        composeRule.setContent {
            SoundboxTheme {
                PrivacyScreen(
                    settings = AppSettings(
                        screenPrivacyEnabled = true,
                        hideLockscreenAmounts = true,
                        offlineModeOnly = true
                    ),
                    transactionCount = 4,
                    storageSizeLabel = "1.5 MB",
                    savedFiles = emptyList(),
                    onBack = {},
                    onToggleAppLock = {},
                    onBackupNow = {},
                    onRestoreBackupFile = {},
                    onClearTransactionHistory = {},
                    onClearAlertHistory = {},
                    onResetApp = {},
                    encryptionStatus = EncryptionStatus(
                        verifiedReady = false,
                        hardwareBacked = false,
                        fallbackActive = true
                    ),
                    storageBreakdown = StorageBreakdown(
                        databaseBytes = 1024L * 512L,
                        settingsBytes = 2048L,
                        cacheBytes = 4096L,
                        updatesBytes = 0L,
                        exportedDocsBytes = 8192L,
                        exportedFileCount = 2,
                        availableDiskBytes = 20L * 1024L * 1024L,
                        isLowStorage = true
                    ),
                    networkStatus = NetworkStatus(isOnline = false, transportLabel = "Offline"),
                    offlineVoiceStatus = OfflineVoiceStatus(
                        engineReady = true,
                        languageInstalledOffline = false,
                        offlineVoiceCount = 0,
                        networkOnlyVoiceCount = 1
                    )
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("privacy_list").performScrollToNode(hasTestTag("privacy_screen_privacy_switch"))
        composeRule.onNodeWithTag("privacy_screen_privacy_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_list").performScrollToNode(hasTestTag("privacy_lockscreen_privacy_switch"))
        composeRule.onNodeWithTag("privacy_lockscreen_privacy_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_list").performScrollToNode(hasTestTag("privacy_offline_mode_switch"))
        composeRule.onNodeWithTag("privacy_offline_mode_switch").assertIsDisplayed()

        composeRule.onNodeWithTag("privacy_list").performScrollToNode(hasTestTag("privacy_encryption_status_line"))
        composeRule.onNodeWithTag("privacy_encryption_status_line").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Keystore verification unavailable", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("privacy_list").performScrollToNode(hasTestTag("privacy_storage_card"))
        composeRule.onNodeWithTag("privacy_storage_card").performScrollTo().assertIsDisplayed()
    }
}
