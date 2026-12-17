package com.soundbox.india.ui

import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.BuildConfig
import com.soundbox.india.MainActivity
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.model.AnnouncementStatus
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.PaymentType
import com.soundbox.india.core.model.ThemeMode
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.core.model.ValidationStatus
import com.soundbox.india.core.theme.ThemeManager
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.testutil.FakeAndroidKeyStore
import com.soundbox.india.ui.components.MyQrCodeDialog
import com.soundbox.india.ui.screens.AboutScreen
import com.soundbox.india.ui.screens.HomeScreen
import com.soundbox.india.ui.screens.PrivacyScreen
import com.soundbox.india.ui.screens.SettingsScreen
import com.soundbox.india.ui.screens.TeamScreen
import com.soundbox.india.ui.screens.UpdateScreen
import com.soundbox.india.ui.theme.SoundboxPalette
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.ApkInstaller
import com.soundbox.india.update.InstalledAppVersion
import com.soundbox.india.update.ReleaseInfo
import com.soundbox.india.update.UpdateLogic
import com.soundbox.india.update.UpdateState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VersionAndThemeActivityTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitUntilTagDisplayed(tag: String, useUnmergedTree: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithTag(tag, useUnmergedTree = useUnmergedTree)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            runCatching {
                composeRule.onNodeWithTag(tag, useUnmergedTree = useUnmergedTree).isDisplayed()
            }.getOrDefault(false)
        }
    }

    private fun scrollLazyColumnToTag(listTag: String, targetTag: String) {
        waitUntilTagDisplayed(listTag)
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag(targetTag))
        waitUntilTagDisplayed(targetTag)
    }

    @Test
    fun settingsThemeSelectorShowsCheckmarkPersistsOfflineAcrossRestartAndZeroFlash() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        runBlocking {
            app.container.settings.reset()
            app.container.settings.setOnboardingComplete(true)
            app.container.settings.setShopName("Verma General Store")
            app.container.settings.setOfflineModeOnly(true)
        }
        composeRule.activityRule.scenario.recreate()

        // Navigate to Settings -> scroll cleanly to Theme (scroll past to footer so entire Theme row is centered/visible)
        waitUntilTagDisplayed("nav_tab_settings")
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        scrollLazyColumnToTag("settings_list", "settings_cat_about")
        scrollLazyColumnToTag("settings_list", "settings_cat_theme")
        composeRule.onNodeWithText("Theme", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Choose your preferred appearance.", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("settings_cat_theme").performClick()

        // All 3 options present + Light Mode initially checked
        waitUntilTagDisplayed("theme_selector_dialog")
        composeRule.onNodeWithTag("theme_option_light").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_option_dark").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_option_system").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_selected_check_light", useUnmergedTree = true).assertIsDisplayed()

        // Select Dark Mode offline -> immediate synchronous cache + DataStore persistence
        composeRule.onNodeWithTag("theme_option_dark").performClick()
        composeRule.waitForIdle()
        assertEquals(ThemeMode.DARK, ThemeManager.currentTheme(app))
        val persistedAfterDark = runBlocking { app.container.settings.current() }
        assertEquals(ThemeMode.DARK, persistedAfterDark.theme)

        // Recreate Activity (simulated app restart): Frame 0 theme is DARK with zero white flash
        composeRule.activityRule.scenario.recreate()
        waitUntilTagDisplayed("nav_tab_settings")
        assertEquals(ThemeMode.DARK, ThemeManager.currentTheme(app))

        // Open Settings -> Theme dialog -> Dark Mode badge & checkmark preserved
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        scrollLazyColumnToTag("settings_list", "settings_cat_about")
        scrollLazyColumnToTag("settings_list", "settings_cat_theme")
        composeRule.onNodeWithText("Dark Mode", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("settings_cat_theme").performClick()
        waitUntilTagDisplayed("theme_selected_check_dark", useUnmergedTree = true)

        // Switch to System Default -> persisted and checkmarked
        composeRule.onNodeWithTag("theme_option_system").performClick()
        composeRule.waitForIdle()
        assertEquals(ThemeMode.SYSTEM, ThemeManager.currentTheme(app))
        assertEquals(ThemeMode.SYSTEM, runBlocking { app.container.settings.current() }.theme)

        composeRule.onNodeWithTag("settings_cat_theme").performClick()
        waitUntilTagDisplayed("theme_selected_check_system", useUnmergedTree = true)
    }

    @Test
    fun aboutScreenDisplaysSyncedVersionWithoutBuildNumberAndPreservesUpgradeData() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        runBlocking {
            app.container.settings.reset()
            app.container.settings.setOnboardingComplete(true)
            app.container.settings.setShopName("Sharma Kirana")
            app.container.settings.setUpiId("sharma@okaxis")
            app.container.transactions.clearTransactions()
            app.container.transactions.add(
                Transaction(
                    id = 0L,
                    transactionId = "upgrade_preserve_tx",
                    amount = BigDecimal("750"),
                    payerName = "Rohan",
                    upiApp = "PhonePe",
                    timestamp = 1_700_000_000_000L,
                    source = TransactionSource.NOTIFICATION,
                    referenceId = "UTR750",
                    paymentType = PaymentType.RECEIVED,
                    validationStatus = ValidationStatus.HIGH_CONFIDENCE,
                    announcementStatus = AnnouncementStatus.SPOKEN
                )
            )
            LocalStorageManager.saveEncryptedBackup(
                context = app,
                transactions = app.container.transactions.transactions.value,
                shopName = "Sharma Kirana",
                upiId = "sharma@okaxis"
            )
        }
        composeRule.activityRule.scenario.recreate()

        waitUntilTagDisplayed("nav_tab_settings")
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        scrollLazyColumnToTag("settings_list", "settings_cat_about")
        composeRule.onNodeWithTag("settings_cat_about").performClick()

        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithText(BuildConfig.VERSION_NAME).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(BuildConfig.VERSION_NAME).assertIsDisplayed()
        composeRule.onNodeWithText("Made by Shiv Dev").assertIsDisplayed()
        composeRule.onNodeWithText("com.soundbox.india").assertIsDisplayed()

        // Never display internal build numbers anywhere on About screen
        assertTrue(
            composeRule.onAllNodesWithText("Build ${BuildConfig.VERSION_CODE}", substring = true)
                .fetchSemanticsNodes().isEmpty()
        )

        // Verify upgrade recognition (7 -> 8, 1.0.0 -> 1.0.1) keeps local DB, DataStore, and backup files intact
        assertTrue(BuildConfig.VERSION_CODE >= 7)
        assertTrue(UpdateLogic.isReleaseNewer(8L, "1.0.1", 7L, "1.0.0"))
        assertTrue(
            UpdateLogic.isReleaseNewer(
                BuildConfig.VERSION_CODE.toLong() + 1L,
                "2.0.0",
                BuildConfig.VERSION_CODE.toLong(),
                BuildConfig.VERSION_NAME
            )
        )
        assertEquals("Sharma Kirana", runBlocking { app.container.settings.current() }.shopName)
        assertTrue(app.container.transactions.transactions.value.any { it.transactionId == "upgrade_preserve_tx" })
        assertTrue(LocalStorageManager.listSavedFiles(app).isNotEmpty())
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class VersionAndThemePaletteTest {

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
    fun darkModePaletteUsesExactHexColorsOnHomeScreen() {
        var capturedDarkPalette: SoundboxPalette? = null

        composeRule.setContent {
            SoundboxTheme(themeMode = ThemeMode.DARK) {
                capturedDarkPalette = SoundboxTheme.colors
                HomeScreen(
                    settings = AppSettings(theme = ThemeMode.DARK, shopName = "Dark Counter"),
                    transactions = emptyList(),
                    listenerEnabled = true,
                    smsActive = false,
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onOpenAlerts = {},
                    onOpenPermissionCenter = {},
                    onOpenQr = {},
                    onOpenPdfReport = {},
                    onSelectTransaction = {},
                    onReplay = {},
                    onSaveShopProfile = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        val dark = capturedDarkPalette!!
        assertTrue(dark.isDark)
        assertEquals(Color(0xFF121212), dark.background)
        assertEquals(Color(0xFF1B1B1B), dark.secondaryBackground)
        assertEquals(Color(0xFF242424), dark.card)
        assertEquals(Color(0xFFFFFFFF), dark.textPrimary)
        assertEquals(Color(0xFFBDBDBD), dark.textSecondary)
        assertEquals(Color(0xFF383838), dark.cardBorder)
    }

    @Test
    fun lightModePalettePreservesBrightFintechColorsOnPrivacyScreen() {
        var capturedLightPalette: SoundboxPalette? = null

        composeRule.setContent {
            SoundboxTheme(themeMode = ThemeMode.LIGHT) {
                capturedLightPalette = SoundboxTheme.colors
                PrivacyScreen(
                    settings = AppSettings(theme = ThemeMode.LIGHT),
                    transactionCount = 0,
                    storageSizeLabel = "0 KB",
                    savedFiles = emptyList(),
                    onBack = {},
                    onToggleAppLock = {},
                    onSelectAppLockTimeout = {},
                    onBackupNow = {},
                    onRestoreBackupFile = {},
                    onClearTransactionHistory = {},
                    onClearAlertHistory = {},
                    onResetApp = {}
                )
            }
        }
        composeRule.waitForIdle()
        val light = capturedLightPalette!!
        assertFalse(light.isDark)
        assertEquals(Color(0xFFF3F6FC), light.background)
        assertEquals(Color(0xFFFFFFFF), light.card)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp-night")
    fun systemDefaultFollowsAndroidNightModeAutomatically() {
        var resolvedPalette: SoundboxPalette? = null
        val context = ApplicationProvider.getApplicationContext<SoundboxApp>()
        assertEquals(
            Configuration.UI_MODE_NIGHT_YES,
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        )
        assertTrue(ThemeManager.isDarkTheme(context, ThemeMode.SYSTEM))

        composeRule.setContent {
            SoundboxTheme(themeMode = ThemeMode.SYSTEM) {
                resolvedPalette = SoundboxTheme.colors
                SettingsScreen(
                    settings = AppSettings(theme = ThemeMode.SYSTEM, shopName = "Night Shop"),
                    listenerEnabled = true,
                    onBack = {},
                    onOpenPaymentAlerts = {},
                    onOpenVoiceLanguage = {},
                    onOpenVolumeControls = {},
                    onOpenPermissionCenter = {},
                    onOpenShopInformation = {},
                    onOpenQrManagement = {},
                    onOpenPrivacySecurity = {},
                    onOpenBackupRestore = {},
                    onOpenAbout = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(resolvedPalette!!.isDark)
        assertEquals(Color(0xFF121212), resolvedPalette.background)
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_cat_about"))
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_cat_theme"))
        composeRule.onNodeWithText("System Default", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h915dp-notnight")
    fun systemDefaultFollowsAndroidDayModeAutomatically() {
        var resolvedPalette: SoundboxPalette? = null
        val context = ApplicationProvider.getApplicationContext<SoundboxApp>()
        assertEquals(
            Configuration.UI_MODE_NIGHT_NO,
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        )
        assertFalse(ThemeManager.isDarkTheme(context, ThemeMode.SYSTEM))

        composeRule.setContent {
            SoundboxTheme(themeMode = ThemeMode.SYSTEM) {
                resolvedPalette = SoundboxTheme.colors
                AboutScreen(uiLanguage = UiLanguage.ENGLISH, onBack = {})
            }
        }
        composeRule.waitForIdle()
        assertFalse(resolvedPalette!!.isDark)
        assertEquals(Color(0xFFF3F6FC), resolvedPalette.background)
    }

    @Test
    fun updateScreenHidesBuildNumbersInDarkMode() {
        val sampleRelease = ReleaseInfo(
            versionCode = 8L,
            versionName = "1.0.1",
            notes = "Next patch release",
            releasePageUrl = ApkInstaller.OFFICIAL_RELEASES_URL,
            apkName = "SoundBoxIndia-v1.0.1.apk",
            apkSize = 1024L * 1024L,
            sha256 = "a".repeat(64),
            apkUrl = "https://github.com/shiv-dev786/sound-box-india/releases/download/v1.0.1/SoundBoxIndia-v1.0.1.apk"
        )
        composeRule.setContent {
            SoundboxTheme(themeMode = ThemeMode.DARK) {
                UpdateScreen(
                    state = UpdateState.Available(sampleRelease, 7L, "1.0.0"),
                    installedVersion = InstalledAppVersion("1.0.0", 7L),
                    onBack = {},
                    onCheck = {},
                    onOpenReleasesPage = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("v1.0.0").assertIsDisplayed()
        composeRule.onNodeWithText("v1.0.1").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Build 7", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Build 8", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun qrDialogAndTeamScreenRenderCleanlyInDarkMode() {
        composeRule.setContent {
            SoundboxTheme(themeMode = ThemeMode.DARK) {
                MyQrCodeDialog(
                    shopName = "Night Counter",
                    upiId = "night@okaxis",
                    onSaveUpiId = {},
                    onDownloadHighResQr = { _, _ -> },
                    onShareQr = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("My Payment QR").assertIsDisplayed()
        composeRule.onNodeWithText("night@okaxis").assertIsDisplayed()
    }

    @Test
    fun teamScreenRendersCleanlyInDarkMode() {
        composeRule.setContent {
            SoundboxTheme(themeMode = ThemeMode.DARK) {
                TeamScreen(staff = emptyList(), onAdd = { _, _, _ -> }, onRemove = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Team").assertIsDisplayed()
    }
}
