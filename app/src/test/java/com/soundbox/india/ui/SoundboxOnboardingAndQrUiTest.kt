package com.soundbox.india.ui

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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.MainActivity
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.model.AnnouncementStatus
import com.soundbox.india.core.model.AppLockTimeout
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.PaymentType
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.core.model.ValidationStatus
import com.soundbox.india.testutil.FakeAndroidKeyStore
import com.soundbox.india.ui.screens.AboutScreen
import com.soundbox.india.ui.screens.MyQrScreen
import com.soundbox.india.ui.screens.PrivacyScreen
import com.soundbox.india.ui.theme.SoundboxTheme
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
class SoundboxOnboardingAndQrUiTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitUntilTagDisplayed(tag: String) {
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            runCatching { composeRule.onNodeWithTag(tag).isDisplayed() }.getOrDefault(false)
        }
    }

    private fun waitUntilTextDisplayed(text: String) {
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 6_000L) {
            runCatching { composeRule.onNodeWithText(text).isDisplayed() }.getOrDefault(false)
        }
    }

    private fun scrollLazyColumnToTag(listTag: String, targetTag: String) {
        waitUntilTagDisplayed(listTag)
        composeRule.onNodeWithTag(listTag).performScrollToNode(hasTestTag(targetTag))
        waitUntilTagDisplayed(targetTag)
    }

    @Test
    fun firstLaunchOnboardingFlowAndDashboardNavigation() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        runBlocking {
            app.container.settings.reset()
        }
        composeRule.activityRule.scenario.recreate()

        // 1. Welcome screen shows exact Hindi greeting and tagline, without old onboarding cards
        waitUntilTagDisplayed("welcome_heading_text")
        composeRule.onNodeWithTag("welcome_tagline_text").assertIsDisplayed()
        composeRule.onNodeWithText("शुरू करें").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Announcement Language").fetchSemanticsNodes().isEmpty())

        // Tap Start -> navigates to minimal Shop Information Setup
        composeRule.onNodeWithTag("welcome_start_button").performScrollTo().performClick()
        waitUntilTagDisplayed("shop_setup_name_input")

        // 2. Shop Info Setup: ONLY two fields (Shop Name + Location)
        composeRule.onNodeWithTag("shop_setup_name_input").performTextInput("गुप्ता किराना स्टोर")
        composeRule.onNodeWithTag("shop_setup_location_input").performTextInput("इंदौर")
        composeRule.onNodeWithTag("shop_setup_continue_button").performScrollTo().performClick()

        // 3. Permission Center ("ऐप को तैयार करें") appears with clear cards and never blocks Dashboard
        waitUntilTextDisplayed("ऐप को तैयार करें")
        composeRule.onNodeWithTag("perm_notification_access_card").assertIsDisplayed()
        scrollLazyColumnToTag("permission_center_list", "perm_sms_card")

        // Continue to Dashboard even when Notification Access is not granted
        scrollLazyColumnToTag("permission_center_list", "permission_center_continue_button")
        composeRule.onNodeWithTag("permission_center_continue_button").performClick()

        // 4. Home Dashboard renders with saved shop name, 3 bottom nav items, and missing-permission chip
        waitUntilTextDisplayed("Shop: गुप्ता किराना स्टोर")
        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_history").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_settings").assertIsDisplayed()
        scrollLazyColumnToTag("home_list", "home_permission_status_chip")

        // 5. Settings displays all 9 organized entries & About hides SHA-256 fingerprint
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        scrollLazyColumnToTag("settings_list", "settings_cat_payment_alerts")
        scrollLazyColumnToTag("settings_list", "settings_cat_voice")
        scrollLazyColumnToTag("settings_list", "settings_cat_audio")
        scrollLazyColumnToTag("settings_list", "settings_cat_permissions")
        scrollLazyColumnToTag("settings_list", "settings_cat_shop_info")
        scrollLazyColumnToTag("settings_list", "settings_cat_upi_qr")
        scrollLazyColumnToTag("settings_list", "settings_cat_privacy")
        scrollLazyColumnToTag("settings_list", "settings_cat_backup")
        scrollLazyColumnToTag("settings_list", "settings_cat_about")
        composeRule.onNodeWithTag("settings_cat_about").performClick()

        waitUntilTextDisplayed("Made by Shiv Dev")
        assertTrue(composeRule.onAllNodesWithText("Release Key SHA-256").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun qrAddEditDeleteConfirmationAndHistoryPreservation() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        runBlocking {
            app.container.settings.reset()
            app.container.settings.setOnboardingComplete(true)
            app.container.settings.setShopName("Verma Electronics")
            app.container.settings.setUpiId("")
            app.container.transactions.clearTransactions()
            app.container.transactions.add(
                Transaction(
                    id = 0L,
                    transactionId = "qr_preserve_tx_1",
                    amount = BigDecimal("420"),
                    payerName = "Kiran Patel",
                    upiApp = "PhonePe",
                    timestamp = System.currentTimeMillis(),
                    source = TransactionSource.NOTIFICATION,
                    referenceId = "REF420",
                    paymentType = PaymentType.RECEIVED,
                    validationStatus = ValidationStatus.PARSED,
                    announcementStatus = AnnouncementStatus.SPOKEN
                )
            )
        }
        composeRule.activityRule.scenario.recreate()

        // Subsequent launch goes directly to Home Dashboard
        waitUntilTextDisplayed("Shop: Verma Electronics")
        scrollLazyColumnToTag("home_list", "my_qr_code_card")
        composeRule.onNodeWithTag("my_qr_code_card").performClick()

        // Empty state shown initially when UPI ID is blank
        waitUntilTagDisplayed("qr_empty_state_text")
        composeRule.onNodeWithTag("add_upi_empty_button").performClick()

        // Add valid UPI ID and generate QR
        waitUntilTagDisplayed("upi_id_input")
        composeRule.onNodeWithTag("upi_id_input").performTextInput("verma.store@okaxis")
        composeRule.onNodeWithTag("generate_qr_button").performClick()
        waitUntilTagDisplayed("qr_code_image")
        composeRule.onNodeWithTag("qr_copy_upi_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("UPI ID: verma.store@okaxis").assertIsDisplayed()

        // Edit UPI ID
        composeRule.onNodeWithTag("edit_upi_id_button").performScrollTo().performClick()
        waitUntilTagDisplayed("upi_id_input")
        composeRule.onNodeWithTag("upi_id_input").performTextClearance()
        composeRule.onNodeWithTag("upi_id_input").performTextInput("verma.pay@ybl")
        composeRule.onNodeWithTag("generate_qr_button").performClick()
        waitUntilTagDisplayed("qr_copy_upi_button")
        composeRule.onNodeWithTag("qr_copy_upi_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("UPI ID: verma.pay@ybl").assertIsDisplayed()

        // Delete -> Cancel keeps UPI ID & QR intact
        composeRule.onNodeWithTag("delete_upi_id_button").performScrollTo().performClick()
        waitUntilTextDisplayed("UPI ID हटाएं?")
        composeRule.onNodeWithText("क्या आप इस UPI ID और इससे बना QR Code हमेशा के लिए हटाना चाहते हैं?").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_delete_cancel_button").performClick()
        waitUntilTagDisplayed("qr_code_image")

        // Delete -> Confirm removes UPI ID & QR and renders Empty State, while preserving payment history
        composeRule.onNodeWithTag("delete_upi_id_button").performScrollTo().performClick()
        waitUntilTagDisplayed("qr_delete_confirm_button")
        composeRule.onNodeWithTag("qr_delete_confirm_button").performClick()
        waitUntilTagDisplayed("qr_empty_state_text")
        composeRule.onNodeWithTag("add_upi_empty_button").assertIsDisplayed()
        assertEquals(1, app.container.transactions.transactions.value.size)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrivacyAndAboutScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun privacyScreenShowsTimeoutOptionsWhenAppLockEnabled() {
        var selectedTimeout = AppLockTimeout.IMMEDIATE
        composeRule.setContent {
            SoundboxTheme {
                PrivacyScreen(
                    settings = AppSettings(appLockEnabled = true, appLockTimeout = AppLockTimeout.IMMEDIATE),
                    transactionCount = 3,
                    storageSizeLabel = "1.2 MB",
                    savedFiles = emptyList(),
                    onBack = {},
                    onToggleAppLock = {},
                    onSelectAppLockTimeout = { selectedTimeout = it },
                    onBackupNow = {},
                    onRestoreBackupFile = {},
                    onClearTransactionHistory = {},
                    onClearAlertHistory = {},
                    onResetApp = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("app_lock_timeout_thirty_seconds").assertIsDisplayed().performClick()
        assertEquals(AppLockTimeout.THIRTY_SECONDS, selectedTimeout)
        composeRule.onNodeWithTag("app_lock_timeout_five_minutes").assertIsDisplayed().performClick()
        assertEquals(AppLockTimeout.FIVE_MINUTES, selectedTimeout)
    }

    @Test
    fun myQrDeleteInvokesCallbackOnlyAfterConfirmation() {
        var deleted = false
        composeRule.setContent {
            SoundboxTheme {
                MyQrScreen(
                    shopName = "Demo Store",
                    upiId = "demo@okicici",
                    uiLanguage = UiLanguage.ENGLISH,
                    onBack = {},
                    onSaveUpiId = {},
                    onDeleteUpiProfile = { deleted = true },
                    onDownloadHighResQr = { _, _ -> },
                    onShareQr = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("delete_upi_id_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qr_delete_cancel_button").performClick()
        assertFalse(deleted)

        composeRule.onNodeWithTag("delete_upi_id_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qr_delete_confirm_button").performClick()
        assertTrue(deleted)
    }

    @Test
    fun aboutScreenNeverDisplaysSha256AndPreservesDeveloperCredit() {
        composeRule.setContent {
            SoundboxTheme {
                AboutScreen(
                    uiLanguage = UiLanguage.ENGLISH,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Made by Shiv Dev").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Release Key SHA-256").fetchSemanticsNodes().isEmpty())
    }
}
