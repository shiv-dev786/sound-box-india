package dev.soundbox.local

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.soundbox.local.core.common.AppLog
import dev.soundbox.local.detection.MonitorController
import dev.soundbox.local.ui.AppViewModel
import dev.soundbox.local.ui.components.NeonBackground
import dev.soundbox.local.ui.screens.AboutScreen
import dev.soundbox.local.ui.screens.AppControlsScreen
import dev.soundbox.local.ui.screens.HistoryScreen
import dev.soundbox.local.ui.screens.HomeScreen
import dev.soundbox.local.ui.screens.NotificationManagerScreen
import dev.soundbox.local.ui.screens.OnboardingScreen
import dev.soundbox.local.ui.screens.PaymentAnnouncementScreen
import dev.soundbox.local.ui.screens.PrivacyScreen
import dev.soundbox.local.ui.screens.ReportsScreen
import dev.soundbox.local.ui.screens.SettingsScreen
import dev.soundbox.local.ui.screens.TeamScreen
import dev.soundbox.local.ui.screens.UpdateScreen
import dev.soundbox.local.ui.screens.VoiceScreen
import dev.soundbox.local.ui.theme.GlassBorder
import dev.soundbox.local.ui.theme.GlassDeep
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.SoundboxTheme
import dev.soundbox.local.ui.theme.TextSecondary
import dev.soundbox.local.update.ApkInstaller
import dev.soundbox.local.update.ApkVerifier

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Every screen can show amounts or payer names, so keep the whole window out of
        // screenshots, screen recordings and the recents thumbnail.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()
        setContent {
            val viewModel: AppViewModel = viewModel()
            SoundboxRoot(viewModel = viewModel)
        }
    }
}

private data class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val tabs = listOf(
    Tab("home", "Home", Icons.Filled.Home),
    Tab("alerts", "Alerts", Icons.Filled.Notifications),
    Tab("history", "History", Icons.Filled.List),
    Tab("privacy", "Privacy", Icons.Filled.Lock),
    Tab("settings", "Settings", Icons.Filled.Settings)
)

@Composable
private fun SoundboxRoot(viewModel: AppViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bootstrapped by viewModel.bootstrapped.collectAsStateWithLifecycle()
    val listenerEnabled by viewModel.listenerEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var installAllowed by remember { mutableStateOf(ApkInstaller.canInstall(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                installAllowed = ApkInstaller.canInstall(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val smsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setSmsMode(granted)
        if (!granted) {
            Toast.makeText(context, "SMS permission was not granted", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(settings.onboardingComplete) {
        if (settings.onboardingComplete &&
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    SoundboxTheme(themeMode = settings.theme) {
        NeonBackground {
            when {
                !bootstrapped -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NeonCyan)
                }

                !settings.onboardingComplete -> OnboardingScreen(
                    initialName = settings.profileName,
                    initialLanguage = settings.language,
                    listenerEnabled = listenerEnabled,
                    onOpenNotificationSettings = {
                        runCatching {
                            context.startActivity(MonitorController.listenerSettingsIntent(context))
                        }
                    },
                    onFinish = { name, language -> viewModel.completeOnboarding(name, language) }
                )

                else -> MainScaffold(
                    viewModel = viewModel,
                    installAllowed = installAllowed,
                    onSmsMode = { enabled ->
                        if (enabled) {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECEIVE_SMS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) viewModel.setSmsMode(true)
                            else smsLauncher.launch(Manifest.permission.RECEIVE_SMS)
                        } else {
                            viewModel.setSmsMode(false)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MainScaffold(
    viewModel: AppViewModel,
    installAllowed: Boolean,
    onSmsMode: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()
    val listenerEnabled by viewModel.listenerEnabled.collectAsStateWithLifecycle()
    val listenerConnected by viewModel.listenerConnected.collectAsStateWithLifecycle()
    val batteryExempt by viewModel.batteryExempt.collectAsStateWithLifecycle()
    val customApps by viewModel.customApps.collectAsStateWithLifecycle()
    val lastEvent by viewModel.lastEvent.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val ttsVoices by viewModel.ttsVoices.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val signerSha256 = remember { ApkVerifier.installedSignerSha256(context) }

    LaunchedEffect(listenerEnabled, settings.alertsEnabled, settings.onboardingComplete) {
        if (listenerEnabled && settings.alertsEnabled && settings.onboardingComplete) {
            viewModel.startMonitoring()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val showBar = tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (showBar) {
                androidx.compose.foundation.layout.Column {
                    HorizontalDivider(color = GlassBorder.copy(alpha = 0.5f))
                    NavigationBar(
                        containerColor = GlassDeep.copy(alpha = 0.96f),
                        tonalElevation = 0.dp
                    ) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { navController.go(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan.copy(alpha = 0.14f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            composable("home") {
                HomeScreen(
                    settings = settings,
                    transactions = transactions,
                    listenerEnabled = listenerEnabled,
                    lastEvent = lastEvent,
                    onOpenSettings = { navController.go("settings") },
                    onOpenHistory = { navController.go("history") },
                    onOpenAlerts = { navController.go("alerts") },
                    onOpenVoice = { navController.go("voice") },
                    onOpenApps = { navController.go("apps") },
                    onOpenUpdate = { navController.go("update") },
                    onTestSound = { viewModel.testAnnouncement() },
                    onEnableMonitoring = {
                        if (viewModel.listenerEnabled.value) {
                            viewModel.startMonitoring()
                        } else {
                            runCatching {
                                context.startActivity(MonitorController.listenerSettingsIntent(context))
                            }
                        }
                    },
                    onReplay = { viewModel.replayAnnouncement(it) }
                )
            }

            composable("alerts") {
                NotificationManagerScreen(
                    settings = settings,
                    listenerEnabled = listenerEnabled,
                    listenerConnected = listenerConnected,
                    batteryExempt = batteryExempt,
                    lastEvent = lastEvent,
                    onAlerts = { viewModel.setAlertsEnabled(it) },
                    onMuted = { viewModel.setMuted(it) },
                    onSmsMode = onSmsMode,
                    onOpenListenerSettings = {
                        runCatching {
                            context.startActivity(MonitorController.listenerSettingsIntent(context))
                        }
                    },
                    onOpenBatterySettings = {
                        runCatching {
                            context.startActivity(MonitorController.batteryOptimizationIntent(context))
                        }
                    },
                    onTest = { viewModel.testAnnouncement() },
                    onOpenApps = { navController.go("apps") }
                )
            }

            composable("history") {
                HistoryScreen(
                    transactions = transactions,
                    onDelete = { viewModel.deleteTransaction(it) },
                    onShareCsv = { text -> shareText(context, text) },
                    onReplay = { viewModel.replayAnnouncement(it) }
                )
            }

            composable("privacy") {
                PrivacyScreen(
                    settings = settings,
                    listenerEnabled = listenerEnabled,
                    batteryExempt = batteryExempt,
                    signerSha256 = signerSha256,
                    updateConfigured = viewModel.updateConfigured,
                    onClearHistory = { viewModel.clearTransactions() },
                    onReset = { viewModel.resetEverything() }
                )
            }

            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    listenerEnabled = listenerEnabled,
                    customAppsCount = customApps.size,
                    updateConfigured = viewModel.updateConfigured,
                    onSaveName = { viewModel.setProfileName(it) },
                    onOpenVoice = { navController.go("voice") },
                    onOpenPaymentAnnouncement = { navController.go("payment-announcement") },
                    onOpenApps = { navController.go("apps") },
                    onOpenAlerts = { navController.go("alerts") },
                    onOpenPrivacy = { navController.go("privacy") },
                    onOpenReports = { navController.go("reports") },
                    onOpenTeam = { navController.go("team") },
                    onOpenUpdate = { navController.go("update") },
                    onOpenAbout = { navController.go("about") },
                    onClearTransactions = { viewModel.clearTransactions() },
                    onReset = { viewModel.resetEverything() }
                )
            }

            composable("voice") {
                VoiceScreen(
                    settings = settings,
                    onBack = { navController.popBackStack() },
                    onLanguage = { viewModel.setLanguage(it) },
                    onMuted = { viewModel.setMuted(it) },
                    onThankYou = { viewModel.setThankYouMessage(it) },
                    onEndingNote = { viewModel.setEndingNote(it) },
                    onSpeechRate = { viewModel.setSpeechRate(it) },
                    onSpeechPitch = { viewModel.setSpeechPitch(it) },
                    onTest = { viewModel.testAnnouncement() },
                    onOpenPaymentAnnouncement = { navController.go("payment-announcement") }
                )
            }

            composable("payment-announcement") {
                PaymentAnnouncementScreen(
                    settings = settings,
                    voices = ttsVoices,
                    onBack = { navController.popBackStack() },
                    onMerchantEnabled = { viewModel.setMerchantEnabled(it) },
                    onShopName = { viewModel.setShopName(it) },
                    onOpeningSentence = { viewModel.setOpeningSentence(it) },
                    onPaymentTemplate = { viewModel.setPaymentTemplate(it) },
                    onEndingSentence = { viewModel.setEndingSentence(it) },
                    onAmountFormat = { viewModel.setAmountFormat(it) },
                    onLanguage = { viewModel.setLanguage(it) },
                    onVoiceName = { viewModel.setVoiceName(it) },
                    onSpeechRate = { viewModel.setSpeechRate(it) },
                    onSpeechPitch = { viewModel.setSpeechPitch(it) },
                    onTestMerchant = { viewModel.testMerchantAnnouncement() },
                    onRefreshVoices = { viewModel.refreshTtsVoices() }
                )
            }

            composable("apps") {
                AppControlsScreen(
                    settings = settings,
                    customApps = customApps,
                    onBack = { navController.popBackStack() },
                    onAppEnabled = { pkg, enabled -> viewModel.setAppEnabled(pkg, enabled) },
                    onAddCustomApp = { pkg, name -> viewModel.addCustomApp(pkg, name) },
                    onRemoveCustomApp = { viewModel.removeCustomApp(it) }
                )
            }

            composable("reports") {
                ReportsScreen(
                    transactions = transactions,
                    onShare = { text -> shareText(context, text) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("team") {
                TeamScreen(
                    staff = staff,
                    onAdd = { name, phone, role -> viewModel.addStaff(name, phone, role) },
                    onRemove = { viewModel.removeStaff(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("update") {
                UpdateScreen(
                    state = updateState,
                    installAllowed = installAllowed,
                    onBack = { navController.popBackStack() },
                    onCheck = { viewModel.checkForUpdates() },
                    onDownload = { viewModel.downloadUpdate() },
                    onInstall = { viewModel.installUpdate() },
                    onOpenInstallSettings = { viewModel.openInstallPermissionSettings() },
                    onDismiss = { viewModel.dismissUpdate() }
                )
            }

            composable("about") {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    signerSha256 = signerSha256
                )
            }
        }
    }
}

private fun NavHostController.go(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun shareText(context: Context, text: String) {
    if (text.isBlank()) return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share"))
    } catch (error: RuntimeException) {
        AppLog.warn("share", "No activity accepted the share request", error)
    }
}
