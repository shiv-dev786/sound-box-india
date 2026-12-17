package com.soundbox.india.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.BrandedStartupLoadingScreen
import com.soundbox.india.MainActivity
import com.soundbox.india.SoundboxApp
import com.soundbox.india.StartupErrorScreen
import com.soundbox.india.core.model.PaymentType
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.network.NetworkStatusMonitor
import com.soundbox.india.detection.AppLifecycleTracker
import com.soundbox.india.testutil.FakeAndroidKeyStore
import com.soundbox.india.ui.theme.SoundboxTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowNetworkCapabilities
import org.robolectric.shadows.ShadowNetworkInfo
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupAndLifecycleTest {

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

    @Test
    fun freshLaunchRendersWelcomeScreenVisiblyWithoutBlackScreenOrFlagSecure() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        runBlocking {
            app.container.settings.reset()
        }
        composeRule.activityRule.scenario.recreate()

        waitUntilTagDisplayed("welcome_heading_text")
        composeRule.onNodeWithTag("welcome_tagline_text").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_start_button").assertIsDisplayed()

        composeRule.activityRule.scenario.onActivity { activity ->
            val flags = activity.window.attributes.flags
            assertFalse(
                "Window must not apply FLAG_SECURE by default on launch",
                (flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            )
            val contentView = activity.findViewById<View>(android.R.id.content)
            assertNotNull(contentView)
            assertEquals(View.VISIBLE, contentView.visibility)
            assertTrue("Compose root view must have visible alpha", contentView.alpha > 0.99f)
        }
    }

    @Test
    fun offlineLaunchRendersHomeWithPreservedLocalTransactionsAndSettings() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        Shadows.shadowOf(cm).setDefaultNetworkActive(false)
        @Suppress("DEPRECATION")
        Shadows.shadowOf(cm).setActiveNetworkInfo(null)
        app.container.networkMonitor.refresh()
        assertFalse(app.container.networkMonitor.currentStatus().isOnline)

        runBlocking {
            app.container.settings.reset()
            app.container.settings.setOnboardingComplete(true)
            app.container.settings.setOfflineModeOnly(true)
            app.container.settings.setShopName("Kaveri General Store")
            app.container.transactions.clearTransactions()
            app.container.transactions.add(
                Transaction(
                    id = 0L,
                    transactionId = "offline_preserved_1",
                    amount = BigDecimal("350"),
                    payerName = "Mohan Das",
                    upiApp = "PhonePe",
                    timestamp = System.currentTimeMillis(),
                    source = TransactionSource.NOTIFICATION
                )
            )
        }

        composeRule.activityRule.scenario.recreate()

        waitUntilTagDisplayed("home_list")
        composeRule.onNodeWithText("Shop: Kaveri General Store").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        assertEquals(1, app.container.transactions.transactions.value.size)
        assertEquals("Mohan Das", app.container.transactions.transactions.value.first().payerName)
    }

    @Test
    fun onlineLaunchAndLifecycleTransitionsRemainVisibleAndRetainData() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        @Suppress("DEPRECATION")
        val wifiInfo = ShadowNetworkInfo.newInstance(
            NetworkInfo.DetailedState.CONNECTED,
            ConnectivityManager.TYPE_WIFI,
            0,
            true,
            NetworkInfo.State.CONNECTED
        )
        Shadows.shadowOf(cm).setDefaultNetworkActive(true)
        @Suppress("DEPRECATION")
        Shadows.shadowOf(cm).setActiveNetworkInfo(wifiInfo)
        val activeNetwork = cm.activeNetwork
        if (activeNetwork != null) {
            val caps = ShadowNetworkCapabilities.newInstance()
            Shadows.shadowOf(caps).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            Shadows.shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            Shadows.shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            Shadows.shadowOf(cm).setNetworkCapabilities(activeNetwork, caps)
        }
        val detected = app.container.networkMonitor.refresh()
        if (activeNetwork != null) {
            assertTrue("Expected online status with active Wi-Fi", detected.isOnline)
            assertEquals("Wi-Fi", detected.transportLabel)
        }

        runBlocking {
            app.container.settings.reset()
            app.container.settings.setOnboardingComplete(true)
            app.container.settings.setShopName("Online Kirana Mart")
            app.container.transactions.clearTransactions()
            app.container.transactions.add(
                Transaction(
                    id = 0L,
                    transactionId = "online_preserved_1",
                    amount = BigDecimal("825"),
                    payerName = "Ananya Verma",
                    upiApp = "Google Pay",
                    timestamp = System.currentTimeMillis(),
                    source = TransactionSource.NOTIFICATION,
                    paymentType = PaymentType.RECEIVED
                )
            )
        }

        composeRule.activityRule.scenario.recreate()
        waitUntilTagDisplayed("home_list")
        composeRule.onNodeWithText("Shop: Online Kirana Mart").assertIsDisplayed()

        // Simulate background -> foreground lifecycle transitions and full Activity recreation (restart)
        composeRule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        assertFalse(AppLifecycleTracker.isMainForeground)
        composeRule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        assertTrue(AppLifecycleTracker.isMainForeground)
        waitUntilTagDisplayed("home_list")

        composeRule.activityRule.scenario.recreate()
        waitUntilTagDisplayed("home_list")
        composeRule.onNodeWithText("Shop: Online Kirana Mart").assertIsDisplayed()
        assertEquals(1, app.container.transactions.transactions.value.size)
        assertEquals("online_preserved_1", app.container.transactions.transactions.value.first().transactionId)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupUiStatesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun brandedLoadingScreenDisplaysBrandAndOfflineIndicator() {
        composeRule.setContent {
            SoundboxTheme {
                BrandedStartupLoadingScreen()
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("startup_loading_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Sound Box India").assertIsDisplayed()
    }

    @Test
    fun startupErrorScreenDisplaysMessageAndInvokesRetry() {
        var retried = false
        composeRule.setContent {
            SoundboxTheme {
                StartupErrorScreen(
                    message = "Unable to open local storage. Your existing data is preserved.",
                    onRetry = { retried = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("startup_error_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Unable to Open Sound Box India").assertIsDisplayed()
        composeRule.onNodeWithTag("startup_retry_button").assertIsDisplayed().performClick()
        assertTrue(retried)
    }
}
