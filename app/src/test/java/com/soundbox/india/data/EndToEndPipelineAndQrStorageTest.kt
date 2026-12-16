package com.soundbox.india.data

import android.app.Application
import android.os.Environment
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.core.model.AnnouncementStatus
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PaymentType
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.model.ValidationStatus
import com.soundbox.india.data.db.SoundboxDatabase
import com.soundbox.india.detection.DetectionPipeline
import com.soundbox.india.parsing.Deduplicator
import com.soundbox.india.parsing.ParsingConfigLoader
import com.soundbox.india.parsing.PaymentParser
import com.soundbox.india.testutil.FakeAndroidKeyStore
import com.soundbox.india.tts.AnnouncementQueue
import com.soundbox.india.tts.TtsEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EndToEndPipelineAndQrStorageTest {

    private lateinit var app: Application
    private lateinit var db: SoundboxDatabase
    private lateinit var scope: CoroutineScope

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @Before
    fun setUp() {
        FakeAndroidKeyStore.install()
        app = ApplicationProvider.getApplicationContext()
        runBlocking { (app as? com.soundbox.india.SoundboxApp)?.container?.startupMaintenanceJob?.join() }
        db = Room.inMemoryDatabaseBuilder(app, SoundboxDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    @Test
    fun paymentNotificationFlowsThroughParserDeduplicatorRoomAndVoiceAnnouncementPopup() = runBlocking {
        val settingsRepo = SettingsRepository(app)
        settingsRepo.setAlertsEnabled(true)
        settingsRepo.setMerchantEnabled(true)
        settingsRepo.setShopName("Sharma Kirana")
        settingsRepo.setLanguage(Language.HINDI)

        val txRepo = TransactionRepository(db.transactionDao(), scope)
        val customAppRepo = CustomAppRepository(db.customAppDao(), scope)
        val ttsEngine = TtsEngine(app)
        val announcements = AnnouncementQueue(app, ttsEngine, settingsRepo, scope)

        val pipeline = DetectionPipeline(
            context = app,
            settings = settingsRepo,
            transactions = txRepo,
            parser = PaymentParser(ParsingConfigLoader.load(app)),
            deduplicator = Deduplicator(),
            announcements = announcements,
            customApps = customAppRepo,
            scope = scope
        )

        val accepted = pipeline.handle(
            packageName = "com.phonepe.app",
            title = "Payment Received",
            text = "Received ₹500 from Rahul Kumar via PhonePe",
            bigText = null,
            postedAt = 1_750_000_000_000L
        )
        assertTrue(accepted)

        // Duplicate notification inside window is dropped safely
        val duplicateAccepted = pipeline.handle(
            packageName = "com.phonepe.app",
            title = "Payment Received",
            text = "Received ₹500 from Rahul Kumar via PhonePe",
            bigText = null,
            postedAt = 1_750_000_001_000L
        )
        assertFalse(duplicateAccepted)

        // Transaction persisted in Room (encrypted at rest via SecretBox & decrypted on read)
        val savedRows = db.transactionDao().observeAll().first()
        assertEquals(1, savedRows.size)
        assertEquals("500", savedRows.first().amount.value)
        assertEquals("PhonePe", savedRows.first().upiApp)

        // Active full-screen receipt / voice announcement event emitted
        val popup = pipeline.activePopup.value
        assertNotNull(popup)
        assertTrue(popup!!.announcementText.contains("500"))
        assertTrue(popup.soundPlayed)
    }

    @Test
    fun deleteLocalQrFilesCleansTransientCacheOnApi36WithoutTouchingNonQrFiles() {
        val reportsDir = File(app.cacheDir, "reports").apply { mkdirs() }
        val cachedQr = File(reportsDir, "QR_MyShop.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val cachedPdf = File(reportsDir, "daily_report_2026-12-15.pdf").apply { writeBytes(byteArrayOf(9, 8)) }

        assertTrue(LocalStorageManager.isQrStandeeFileName("QR_MyShop.png"))
        assertTrue(LocalStorageManager.isQrStandeeFileName("SoundBox_Shop_QR.png"))
        assertFalse(LocalStorageManager.isQrStandeeFileName(LocalStorageManager.BACKUP_FILE_NAME))
        assertFalse(LocalStorageManager.isQrStandeeFileName("daily_report_2026-12-15.pdf.enc"))

        val deletedCount = LocalStorageManager.deleteLocalQrFiles(app)
        assertTrue(deletedCount >= 1)
        assertFalse(cachedQr.exists())
        assertTrue(cachedPdf.exists())
    }

    @Test
    @Config(sdk = [28])
    fun deleteLocalQrFilesOnLegacyAndroidRemovesDocsAndPicturesQrWhilePreservingEncryptedBackups() {
        val reportsDir = File(app.cacheDir, "reports").apply { mkdirs() }
        val legacyDocsDir = File(app.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), LocalStorageManager.FOLDER_NAME)
            .apply { mkdirs() }
        val legacyPicturesDir = File(app.getExternalFilesDir(Environment.DIRECTORY_PICTURES), LocalStorageManager.FOLDER_NAME)
            .apply { mkdirs() }

        val cachedQr = File(reportsDir, "QR_MyShop.png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val legacyDocsQr = File(legacyDocsDir, "SoundBox_Shop_QR_old.png").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val legacyPicsQr = File(legacyPicturesDir, "shop_upi_qr_2026.png").apply { writeBytes(byteArrayOf(7, 8)) }
        val backupFile = File(legacyDocsDir, LocalStorageManager.BACKUP_FILE_NAME).apply { writeBytes(byteArrayOf(7, 8, 9)) }
        val pdfReport = File(legacyDocsDir, "daily_report_2026-12-15.pdf.enc").apply { writeBytes(byteArrayOf(10, 11)) }

        val deletedCount = LocalStorageManager.deleteLocalQrFiles(app)
        assertEquals(3, deletedCount)
        assertFalse(cachedQr.exists())
        assertFalse(legacyDocsQr.exists())
        assertFalse(legacyPicsQr.exists())
        assertTrue(backupFile.exists())
        assertTrue(pdfReport.exists())
    }

    @Test
    fun importBackupRestoresTransactionsWithoutDuplicatingExistingHistory() = runBlocking {
        val txRepo = TransactionRepository(db.transactionDao(), scope)
        val existing = Transaction(
            id = 0L,
            transactionId = "upi_tx_1001",
            amount = BigDecimal("250"),
            payerName = "Amit",
            upiApp = "GPay",
            timestamp = 1_750_000_100_000L,
            source = TransactionSource.NOTIFICATION,
            referenceId = "REF1001",
            paymentType = PaymentType.RECEIVED,
            validationStatus = ValidationStatus.PARSED,
            announcementStatus = AnnouncementStatus.SPOKEN
        )
        assertTrue(txRepo.add(existing))

        val incoming = listOf(
            existing,
            existing.copy(transactionId = "upi_tx_1002", amount = BigDecimal("750"), payerName = "Suman")
        )
        val newlyImported = txRepo.importBackup(incoming)
        assertEquals(1, newlyImported)
        assertEquals(2, db.transactionDao().observeAll().first().size)
    }
}
