package com.soundbox.india.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.model.AnnouncementStatus
import com.soundbox.india.core.model.PaymentType
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.model.ValidationStatus
import com.soundbox.india.testutil.FakeAndroidKeyStore
import com.soundbox.india.ui.screens.UpdateScreen
import com.soundbox.india.ui.theme.SoundboxTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AutoUpdateSystemTest {

    companion object {
        private const val CERT_TRUSTED = "1111111111111111111111111111111111111111111111111111111111111111"
        private const val CERT_WRONG = "9999999999999999999999999999999999999999999999999999999999999999"

        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    private lateinit var app: SoundboxApp
    private lateinit var server: MockWebServer
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        runBlocking { app.container.startupMaintenanceJob.join() }
        server = MockWebServer()
        server.start()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        scope.cancel()
        runCatching { server.shutdown() }
        File(app.filesDir, ApkDownloader.UPDATES_DIR_NAME).deleteRecursively()
    }

    private fun testOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private fun localValidator(url: String?): Boolean =
        !url.isNullOrBlank() && (url.startsWith("http://localhost") || url.startsWith("http://127.0.0.1") || UpdateLogic.isAllowedHttpsUrl(url))

    private fun sha256Of(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun fakeInspector(
        installedVersionName: String,
        installedVersionCode: Long,
        installedCert: String = CERT_TRUSTED,
        archivePackageName: String = app.packageName,
        archiveVersionCode: Long = installedVersionCode + 1L,
        archiveVersionName: String = "1.0.1",
        archiveSigners: Set<String> = setOf(CERT_TRUSTED)
    ): ApkVerifier.PackageInspector = object : ApkVerifier.PackageInspector {
        override fun inspectInstalled(context: Context) = ApkVerifier.ParsedPackageMetadata(
            packageName = context.packageName,
            versionCode = installedVersionCode,
            versionName = installedVersionName,
            signerSha256Set = setOf(installedCert)
        )

        override fun inspectArchive(context: Context, apk: File) = ApkVerifier.ParsedPackageMetadata(
            packageName = archivePackageName,
            versionCode = archiveVersionCode,
            versionName = archiveVersionName,
            signerSha256Set = archiveSigners
        )
    }

    private fun buildManager(
        inspector: ApkVerifier.PackageInspector,
        availableBytes: Long = 512L * 1024L * 1024L
    ): UpdateManager {
        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = GitHubReleaseClient(
            owner = "shiv-dev786",
            repo = "sound-box-india",
            apiBaseUrl = baseUrl,
            urlValidator = ::localValidator,
            okHttpClient = testOkHttp()
        )
        val downloader = ApkDownloader(
            context = app,
            okHttpClient = testOkHttp(),
            urlValidator = ::localValidator,
            availableBytesProvider = { availableBytes }
        )
        return UpdateManager(
            context = app,
            client = client,
            scope = scope,
            downloader = downloader,
            packageInspector = inspector
        )
    }

    private suspend fun awaitTerminalCheck(manager: UpdateManager): UpdateState {
        repeat(120) {
            val s = manager.state.value
            if (s !is UpdateState.Checking && s !is UpdateState.Idle) return s
            delay(25)
        }
        return manager.state.value
    }

    private suspend fun awaitTerminalDownload(manager: UpdateManager): UpdateState {
        repeat(200) {
            val s = manager.state.value
            if (s is UpdateState.ReadyToInstall ||
                s is UpdateState.PermissionRequired ||
                s is UpdateState.Installed ||
                s is UpdateState.Failed
            ) {
                return s
            }
            delay(25)
        }
        return manager.state.value
    }

    // 1. Installed 1.0.0, latest 1.0.1 -> Update Available (via update.json manifest)
    @Test
    fun scenario01_installed100_latest101_showsUpdateAvailable() = runBlocking {
        val apkBytes = "FAKE_APK_BINARY_V7".toByteArray()
        val sha = sha256Of(apkBytes)
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()
        val manifestUrl = server.url("/releases/download/v1.0.1/update.json").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "name": "Sound Box India v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "html_url": "https://github.com/shiv-dev786/sound-box-india/releases/tag/v1.0.1",
                  "body": "Bug fixes and voice clarity improvements",
                  "assets": [
                    { "name": "update.json", "browser_download_url": "$manifestUrl", "size": 256 },
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size} }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "versionName": "1.0.1",
                  "versionCode": 7,
                  "apkUrl": "$apkUrl",
                  "sha256": "$sha",
                  "releaseNotes": "Faster voice alerts and verified updates",
                  "mandatory": false
                }
                """.trimIndent()
            )
        )

        val manager = buildManager(fakeInspector("1.0.0", 6L))
        manager.check()
        val state = awaitTerminalCheck(manager)
        assertTrue("Expected Available but got $state", state is UpdateState.Available)
        val avail = state as UpdateState.Available
        assertEquals("1.0.1", avail.release.versionName)
        assertEquals(7L, avail.release.versionCode)
        assertEquals(sha, avail.release.sha256)

        // Verify Cache-Control: no-cache was sent
        val req = server.takeRequest()
        assertTrue(req.getHeader("Cache-Control")?.contains("no-cache") == true)
    }

    // 2. Installed 1.0.1, latest 1.0.1 -> Already Updated
    @Test
    fun scenario02_installed101_latest101_showsUpToDate() = runBlocking {
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": 1024 }
                  ]
                }
                """.trimIndent()
            )
        )

        val manager = buildManager(fakeInspector("1.0.1", 7L))
        manager.check()
        val state = awaitTerminalCheck(manager)
        assertTrue("Expected UpToDate but got $state", state is UpdateState.UpToDate)
    }

    // 3. Latest older than installed -> No downgrade allowed
    @Test
    fun scenario03_olderRemoteRelease_neverAllowsDowngrade() = runBlocking {
        val apkUrl = server.url("/releases/download/v1.0.0/SoundBoxIndia-v1.0.0.apk").toString()
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.0",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 6",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.0.apk", "browser_download_url": "$apkUrl", "size": 1024 }
                  ]
                }
                """.trimIndent()
            )
        )

        val manager = buildManager(fakeInspector("1.0.1", 7L))
        manager.check()
        val state = awaitTerminalCheck(manager)
        assertTrue("Expected UpToDate (no downgrade) but got $state", state is UpdateState.UpToDate)
    }

    // 4. No internet connection -> Network Error
    @Test
    fun scenario04_noInternetConnection_reportsNetworkError() = runBlocking {
        server.shutdown()
        val manager = buildManager(fakeInspector("1.0.0", 6L))
        manager.check()
        val state = awaitTerminalCheck(manager)
        assertTrue("Expected Failed but got $state", state is UpdateState.Failed)
        assertEquals(UpdateFailureKind.NETWORK_ERROR, (state as UpdateState.Failed).kind)
    }

    // 5. GitHub API unavailable (HTTP 503 across retries) -> API_UNAVAILABLE
    @Test
    fun scenario05_githubApiUnavailable_reportsApiUnavailableAfterRetries() = runBlocking {
        repeat(4) { server.enqueue(MockResponse().setResponseCode(503)) }
        val manager = buildManager(fakeInspector("1.0.0", 6L))
        manager.check()
        val state = awaitTerminalCheck(manager)
        assertTrue("Expected Failed but got $state", state is UpdateState.Failed)
        assertEquals(UpdateFailureKind.API_UNAVAILABLE, (state as UpdateState.Failed).kind)
    }

    // 6. APK asset missing (only zip or empty assets) -> ASSET_MISSING
    @Test
    fun scenario06_missingApkAsset_rejectsZipAndReportsAssetMissing() = runBlocking {
        val zipUrl = server.url("/archive/refs/tags/v1.0.1.zip").toString()
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7",
                  "assets": [
                    { "name": "source-v1.0.1.zip", "browser_download_url": "$zipUrl", "size": 5000 }
                  ]
                }
                """.trimIndent()
            )
        )

        val manager = buildManager(fakeInspector("1.0.0", 6L))
        manager.check()
        val state = awaitTerminalCheck(manager)
        assertTrue("Expected Failed(ASSET_MISSING) but got $state", state is UpdateState.Failed)
        assertEquals(UpdateFailureKind.ASSET_MISSING, (state as UpdateState.Failed).kind)
    }

    // 7. Invalid SHA-256 -> Verification Failed + incomplete/tampered APK deleted
    @Test
    fun scenario07_invalidSha256_failsVerificationAndDeletesApk() = runBlocking {
        val apkBytes = "REAL_APK_BYTES".toByteArray()
        val wrongSha = "a".repeat(64)
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7\nSHA-256: $wrongSha",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size} }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))

        val manager = buildManager(fakeInspector("1.0.0", 6L))
        manager.check()
        assertTrue(awaitTerminalCheck(manager) is UpdateState.Available)

        manager.downloadUpdate()
        val state = awaitTerminalDownload(manager)
        assertTrue("Expected Failed but got $state", state is UpdateState.Failed)
        assertEquals(UpdateFailureKind.VERIFICATION_FAILED, (state as UpdateState.Failed).kind)
        val updatesDir = File(app.filesDir, ApkDownloader.UPDATES_DIR_NAME)
        assertEquals(0, updatesDir.listFiles()?.size ?: 0)
    }

    // 8. Wrong package name -> Verification Failed
    @Test
    fun scenario08_wrongPackageName_failsVerification() = runBlocking {
        val apkBytes = "APK_WRONG_PACKAGE".toByteArray()
        val sha = sha256Of(apkBytes)
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7\nSHA-256: $sha",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size} }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))

        val manager = buildManager(
            fakeInspector("1.0.0", 6L, archivePackageName = "com.malicious.clone")
        )
        manager.check()
        assertTrue(awaitTerminalCheck(manager) is UpdateState.Available)
        manager.downloadUpdate()
        val state = awaitTerminalDownload(manager)
        assertTrue(state is UpdateState.Failed)
        assertEquals(UpdateFailureKind.VERIFICATION_FAILED, (state as UpdateState.Failed).kind)
    }

    // 9. Wrong signing certificate -> Signature Mismatch
    @Test
    fun scenario09_wrongSigningCertificate_failsSignatureMismatch() = runBlocking {
        val apkBytes = "APK_WRONG_CERT".toByteArray()
        val sha = sha256Of(apkBytes)
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7\nSHA-256: $sha",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size} }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))

        val manager = buildManager(
            fakeInspector("1.0.0", 6L, installedCert = CERT_TRUSTED, archiveSigners = setOf(CERT_WRONG))
        )
        manager.check()
        assertTrue(awaitTerminalCheck(manager) is UpdateState.Available)
        manager.downloadUpdate()
        val state = awaitTerminalDownload(manager)
        assertTrue(state is UpdateState.Failed)
        assertEquals(UpdateFailureKind.SIGNATURE_MISMATCH, (state as UpdateState.Failed).kind)
    }

    // 10. Correct signing certificate -> ReadyToInstall ("Download Complete")
    @Test
    fun scenario10_correctSigningCertificate_transitionsToReadyToInstall() = runBlocking {
        val apkBytes = "VALID_SIGNED_APK_BYTES".toByteArray()
        val sha = sha256Of(apkBytes)
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7\nSHA-256: $sha",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size} }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))

        val manager = buildManager(fakeInspector("1.0.0", 6L, installedCert = CERT_TRUSTED, archiveSigners = setOf(CERT_TRUSTED)))
        manager.check()
        assertTrue(awaitTerminalCheck(manager) is UpdateState.Available)
        manager.downloadUpdate()
        val state = awaitTerminalDownload(manager)
        assertTrue("Expected ReadyToInstall but got $state", state is UpdateState.ReadyToInstall)
        val ready = state as UpdateState.ReadyToInstall
        assertEquals(sha, ready.verifiedInfo.fileSha256)
        assertEquals(CERT_TRUSTED, ready.verifiedInfo.signerSha256)
        assertTrue(ready.apkFile.isFile)
    }

    // 11. User cancels installation -> USER_CANCELLED while retaining verified APK for retry
    @Test
    fun scenario11_userCancelsInstall_retainsVerifiedApkAndHandlesAbortedStatus() = runBlocking {
        val apkBytes = "VALID_SIGNED_APK_CANCEL".toByteArray()
        val sha = sha256Of(apkBytes)
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7\nSHA-256: $sha",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size} }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))

        val manager = buildManager(fakeInspector("1.0.0", 6L))
        manager.check()
        assertTrue(awaitTerminalCheck(manager) is UpdateState.Available)
        manager.downloadUpdate()
        assertTrue(awaitTerminalDownload(manager) is UpdateState.ReadyToInstall)

        UpdateInstallResultReceiver().onReceive(
            app,
            Intent().putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE_ABORTED)
        )
        delay(80)
        val state = manager.state.value
        assertTrue("Expected Failed(USER_CANCELLED) but got $state", state is UpdateState.Failed)
        val cancelled = state as UpdateState.Failed
        assertEquals(UpdateFailureKind.USER_CANCELLED, cancelled.kind)
        assertNotNull(cancelled.verifiedReadyApk)
    }

    // 12 & 13. User completes installation & Existing app data (Room, DataStore, Keystore) survives
    @Test
    fun scenario12and13_installSuccessAndExistingAppDataSurvivesUpdate() = runBlocking {
        // Seed merchant shop data & payment transaction prior to update
        app.container.settings.setShopName("Sharma Kirana")
        app.container.settings.setUpiId("sharma@okaxis")
        app.container.transactions.clearTransactions()
        app.container.transactions.add(
            Transaction(
                id = 0L,
                transactionId = "update_survival_tx_1",
                amount = BigDecimal("1250"),
                payerName = "Aarti",
                upiApp = "Google Pay",
                timestamp = 1_700_000_000_000L,
                source = TransactionSource.NOTIFICATION,
                referenceId = "UTR1250",
                paymentType = PaymentType.RECEIVED,
                validationStatus = ValidationStatus.HIGH_CONFIDENCE,
                announcementStatus = AnnouncementStatus.SPOKEN
            )
        )

        val apkBytes = "VALID_SIGNED_APK_SUCCESS".toByteArray()
        val sha = sha256Of(apkBytes)
        val apkUrl = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "tag_name": "v1.0.1",
                  "draft": false,
                  "prerelease": false,
                  "body": "versionCode: 7\nSHA-256: $sha",
                  "assets": [
                    { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$apkUrl", "size": ${apkBytes.size} }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(apkBytes)))

        val manager = buildManager(fakeInspector("1.0.0", 6L))
        manager.check()
        assertTrue(awaitTerminalCheck(manager) is UpdateState.Available)
        manager.downloadUpdate()
        val ready = awaitTerminalDownload(manager) as UpdateState.ReadyToInstall
        assertTrue(ready.apkFile.exists())

        // Simulate OS PackageInstaller STATUS_SUCCESS completion
        UpdateInstallResultReceiver().onReceive(
            app,
            Intent().putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_SUCCESS)
        )
        delay(80)
        assertTrue("Expected Installed state but got ${manager.state.value}", manager.state.value is UpdateState.Installed)

        // Verify temporary update APK directory cleaned up while all user Room + DataStore data survived intact
        val updatesDir = File(app.filesDir, ApkDownloader.UPDATES_DIR_NAME)
        assertEquals(0, updatesDir.listFiles()?.size ?: 0)
        val savedSettings = app.container.settings.current()
        assertEquals("Sharma Kirana", savedSettings.shopName)
        assertEquals("sharma@okaxis", savedSettings.upiId)
        val txs = app.container.transactions.transactions.value
        assertTrue(txs.any { it.transactionId == "update_survival_tx_1" && it.amount.compareTo(BigDecimal("1250")) == 0 })
    }

    @Test
    fun extra_draftAndPrereleaseAreIgnoredAndInsufficientStorageHandled() = runBlocking {
        // First response: /releases/latest returns 404; /releases list has draft + prerelease + older stable
        server.enqueue(MockResponse().setResponseCode(404))
        val stableApk = server.url("/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk").toString()
        val stableSha = "c".repeat(64)
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                [
                  { "tag_name": "v2.0.0-alpha", "draft": false, "prerelease": true, "body": "versionCode: 99", "assets": [] },
                  { "tag_name": "v2.0.0-draft", "draft": true, "prerelease": false, "body": "versionCode: 98", "assets": [] },
                  {
                    "tag_name": "v1.0.1",
                    "draft": false,
                    "prerelease": false,
                    "body": "versionCode: 7\nSHA-256: $stableSha",
                    "assets": [
                      { "name": "SoundBoxIndia-v1.0.1.apk", "browser_download_url": "$stableApk", "size": 1000000 }
                    ]
                  }
                ]
                """.trimIndent()
            )
        )

        val manager = buildManager(fakeInspector("1.0.0", 6L), availableBytes = 1024L)
        manager.check()
        val avail = awaitTerminalCheck(manager) as UpdateState.Available
        assertEquals("1.0.1", avail.release.versionName)

        // Low storage triggers INSUFFICIENT_STORAGE cleanly
        manager.downloadUpdate()
        val failed = awaitTerminalDownload(manager) as UpdateState.Failed
        assertEquals(UpdateFailureKind.INSUFFICIENT_STORAGE, failed.kind)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class UpdateCenterUiTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun updateCenterUiDisplaysTitleStatusAndHindiButtons() {
        val sampleRelease = ReleaseInfo(
            versionCode = 7L,
            versionName = "1.0.1",
            notes = "Fast alerts",
            releasePageUrl = ApkInstaller.OFFICIAL_RELEASES_URL,
            apkName = "SoundBoxIndia-v1.0.1.apk",
            apkSize = 15L * 1024L * 1024L,
            sha256 = "d".repeat(64),
            apkUrl = "https://github.com/shiv-dev786/sound-box-india/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk"
        )
        composeRule.setContent {
            SoundboxTheme {
                UpdateScreen(
                    state = UpdateState.Available(sampleRelease, 6L, "1.0.0"),
                    installedVersion = InstalledAppVersion("1.0.0", 6L),
                    onBack = {},
                    onCheck = {},
                    onOpenReleasesPage = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sound Box India Update Center").assertIsDisplayed()
        composeRule.onNodeWithTag("update_status_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Update Available").assertIsDisplayed()
        composeRule.onNodeWithTag("update_center_list").performScrollToNode(hasTestTag("update_screen_download_button"))
        composeRule.onNodeWithText("नया अपडेट डाउनलोड करें").assertIsDisplayed()
    }
}
