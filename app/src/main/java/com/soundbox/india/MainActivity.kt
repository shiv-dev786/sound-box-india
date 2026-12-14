package com.soundbox.india

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.fragment.app.FragmentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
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
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.security.AppLockHelper
import com.soundbox.india.data.EncryptedBackupSummary
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.detection.AppLifecycleTracker
import com.soundbox.india.detection.MonitorController
import com.soundbox.india.detection.PaymentPopupNotifier
import com.soundbox.india.detection.SmsReceiverController
import com.soundbox.india.domain.PdfReportGenerator
import com.soundbox.india.domain.UpiQrGenerator
import com.soundbox.india.ui.AppViewModel
import com.soundbox.india.ui.components.NeonBackground
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.screens.AboutScreen
import com.soundbox.india.ui.screens.AlertScreen
import com.soundbox.india.ui.screens.AppControlsScreen
import com.soundbox.india.ui.screens.HistoryScreen
import com.soundbox.india.ui.screens.HomeScreen
import com.soundbox.india.ui.screens.OnboardingScreen
import com.soundbox.india.ui.screens.PaymentAnnouncementScreen
import com.soundbox.india.ui.screens.PaymentReceivedPopup
import com.soundbox.india.ui.screens.PrivacyScreen
import com.soundbox.india.ui.screens.ReportsScreen
import com.soundbox.india.ui.screens.SettingsScreen
import com.soundbox.india.ui.screens.TeamScreen
import com.soundbox.india.ui.screens.UpdateScreen
import com.soundbox.india.ui.screens.VoiceScreen
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.CardWhite
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.InfoBlueBg
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.OffWhiteBg
import com.soundbox.india.ui.theme.SaffronBorder
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SaffronSoft
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.ApkVerifier
import com.soundbox.india.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingRoute = intent?.getStringExtra(EXTRA_INITIAL_ROUTE)
        if (!BuildConfig.DEBUG) {
            runCatching {
                window.setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE
                )
            }.onFailure { error ->
                AppLog.warn("ui", "Could not apply FLAG_SECURE", error)
            }
        }
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            )
        }.onFailure { error ->
            AppLog.warn("ui", "Could not enable edge-to-edge system bars", error)
        }
        setContent {
            val viewModel: AppViewModel = viewModel(factory = AppViewModel.factory(application))
            SoundboxRoot(
                viewModel = viewModel,
                requestedRoute = pendingRoute,
                onRouteConsumed = { pendingRoute = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_INITIAL_ROUTE)?.let { route ->
            pendingRoute = route
        }
    }

    override fun onResume() {
        super.onResume()
        AppLifecycleTracker.setMainForeground(true)
    }

    override fun onPause() {
        AppLifecycleTracker.setMainForeground(false)
        super.onPause()
    }

    companion object {
        const val EXTRA_INITIAL_ROUTE = "extra_initial_route"
    }
}

private data class Tab(
    val route: String,
    val label: String,
    val contentDescription: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val tabs = listOf(
    Tab("home", "Home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Tab(
        "history",
        "History",
        "History",
        Icons.AutoMirrored.Filled.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    Tab("settings", "Settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
private fun SoundboxRoot(
    viewModel: AppViewModel,
    requestedRoute: String?,
    onRouteConsumed: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bootstrapped by viewModel.bootstrapped.collectAsStateWithLifecycle()
    val listenerEnabled by viewModel.listenerEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current

    var fullScreenIntentAllowed by remember { mutableStateOf(PaymentPopupNotifier.canUseFullScreenIntent(context)) }
    var appUnlocked by rememberSaveable { mutableStateOf(false) }
    var appLockError by remember { mutableStateOf<String?>(null) }
    var authPromptVisible by remember { mutableStateOf(false) }
    var lastAuthPromptMs by remember { mutableLongStateOf(0L) }

    fun triggerUnlock() {
        val host = activity ?: return
        val now = SystemClock.elapsedRealtime()
        if (authPromptVisible || now - lastAuthPromptMs < 500L) return
        authPromptVisible = true
        lastAuthPromptMs = now
        appLockError = null
        AppLockHelper.authenticate(
            activity = host,
            onSuccess = {
                authPromptVisible = false
                appUnlocked = true
                appLockError = null
            },
            onError = { message ->
                authPromptVisible = false
                appLockError = message
            }
        )
    }

    fun requestEnableAppLock() {
        val host = activity
        if (host == null || !AppLockHelper.canAuthenticate(context)) {
            Toast.makeText(
                context,
                AppLockHelper.NO_SCREEN_LOCK_MESSAGE,
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (authPromptVisible || now - lastAuthPromptMs < 500L) return
        authPromptVisible = true
        lastAuthPromptMs = now
        AppLockHelper.authenticate(
            activity = host,
            title = "Unlock with Phone Screen Lock",
            subtitle = "Confirm with your phone's Fingerprint, Face Unlock, or PIN",
            onSuccess = {
                authPromptVisible = false
                appUnlocked = true
                viewModel.setAppLockEnabled(true)
                Toast.makeText(context, "Phone screen lock enabled ✓", Toast.LENGTH_SHORT).show()
            },
            onError = { message ->
                authPromptVisible = false
                if (message.isNotBlank()) {
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    LaunchedEffect(bootstrapped, settings.appLockEnabled, appUnlocked) {
        if (bootstrapped && settings.appLockEnabled && !appUnlocked) {
            triggerUnlock()
        }
    }

    DisposableEffect(lifecycleOwner, settings.appLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshPermissions()
                    viewModel.refreshSecurityAudit()
                    fullScreenIntentAllowed = PaymentPopupNotifier.canUseFullScreenIntent(context)
                }
                Lifecycle.Event.ON_STOP -> {
                    val changingConfig = activity?.isChangingConfigurations == true
                    if (settings.appLockEnabled && !authPromptVisible && !changingConfig) {
                        appUnlocked = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(settings.onboardingComplete) {
        if (settings.onboardingComplete &&
            Build.VERSION.SDK_INT >= 33 &&
            runCatching {
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        ) {
            runCatching {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }.onFailure { error ->
                AppLog.warn("ui", "Notification permission prompt unavailable", error)
            }
        }
    }

    val screenLockAvailable = remember(bootstrapped, settings.appLockEnabled) {
        AppLockHelper.canAuthenticate(context)
    }

    SoundboxTheme(themeMode = settings.theme) {
        NeonBackground {
            when {
                !bootstrapped -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = NavyDeep)
                }

                settings.appLockEnabled && !appUnlocked -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = NavyDeep,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.size(72.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_brand_logo),
                                contentDescription = "Sound Box India icon",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        val lockMessage = appLockError?.takeIf { it.isNotBlank() }
                            ?: if (!screenLockAvailable) AppLockHelper.NO_SCREEN_LOCK_MESSAGE else null
                        if (!lockMessage.isNullOrBlank()) {
                            Text(
                                text = lockMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                        if (screenLockAvailable) {
                            SaffronButton(
                                text = "Unlock with Phone Screen Lock",
                                onClick = { triggerUnlock() },
                                modifier = Modifier.testTag("native_screen_lock_unlock_button")
                            )
                        }
                        if (!screenLockAvailable || !appLockError.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    viewModel.setAppLockEnabled(false)
                                    appUnlocked = true
                                    appLockError = null
                                },
                                modifier = Modifier.testTag("disable_unavailable_screen_lock_button")
                            ) {
                                Text(
                                    text = "Disable Screen Lock & Continue",
                                    color = NavyDeep,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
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
                    fullScreenIntentAllowed = fullScreenIntentAllowed,
                    requestedRoute = requestedRoute,
                    onRouteConsumed = onRouteConsumed,
                    onRequestEnableAppLock = { requestEnableAppLock() }
                )
            }
        }
    }
}

@Composable
private fun MainScaffold(
    viewModel: AppViewModel,
    fullScreenIntentAllowed: Boolean,
    requestedRoute: String?,
    onRouteConsumed: () -> Unit,
    onRequestEnableAppLock: () -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()
    val listenerEnabled by viewModel.listenerEnabled.collectAsStateWithLifecycle()
    val listenerConnected by viewModel.listenerConnected.collectAsStateWithLifecycle()
    val monitorServiceRunning by viewModel.monitorServiceRunning.collectAsStateWithLifecycle()
    val batteryExempt by viewModel.batteryExempt.collectAsStateWithLifecycle()
    val smsPermissionGranted by viewModel.smsPermissionGranted.collectAsStateWithLifecycle()
    val lastEvent by viewModel.lastEvent.collectAsStateWithLifecycle()
    val customApps by viewModel.customApps.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val ttsVoices by viewModel.ttsVoices.collectAsStateWithLifecycle()
    val audioOutput by viewModel.audioOutput.collectAsStateWithLifecycle()
    val storageSizeLabel by viewModel.storageSizeLabel.collectAsStateWithLifecycle()
    val savedFiles by viewModel.savedFiles.collectAsStateWithLifecycle()
    val securityAudit by viewModel.securityAudit.collectAsStateWithLifecycle()
    val startupWarnings by viewModel.startupWarnings.collectAsStateWithLifecycle()
    val activePopup by viewModel.activePopup.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val signerSha256 = remember { ApkVerifier.installedSignerSha256(context) }

    var verifiedBackupDialog by remember { mutableStateOf<EncryptedBackupSummary?>(null) }
    var dismissedUpdateTag by remember { mutableStateOf<String?>(null) }
    var smsPermissionDeniedMessage by remember { mutableStateOf<String?>(null) }
    var pendingEnableSmsOnResume by rememberSaveable { mutableStateOf(false) }

    // Requested ONLY when the user explicitly toggles Bank SMS Alert Detector ON.
    val smsPermissionsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = SmsReceiverController.hasSmsPermissions(context) ||
            (results[Manifest.permission.RECEIVE_SMS] == true && results[Manifest.permission.READ_SMS] == true)
        if (granted) {
            smsPermissionDeniedMessage = null
            pendingEnableSmsOnResume = false
            viewModel.setSmsMode(true)
            viewModel.refreshPermissions()
            Toast.makeText(
                context,
                "Bank SMS Alert Detector enabled ✓",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            viewModel.setSmsMode(false)
            viewModel.refreshPermissions()
            val canAskAgain = activity != null && (
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECEIVE_SMS) ||
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_SMS)
                )
            smsPermissionDeniedMessage = if (canAskAgain) {
                "SMS permission was not granted. Turn the toggle ON again to allow SMS, or open App Info → Permissions to enable it manually."
            } else {
                "SMS permission is blocked or permanently denied. Tap below to open App Info → Permissions → SMS → Allow (on Android 13+, tap ⋮ → Allow restricted settings first if needed)."
            }
            Toast.makeText(
                context,
                "SMS permission denied — tap 'Open App Info → Permissions' to allow manually.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Recheck SMS permission on every ON_RESUME so manual changes in App Info sync immediately.
    DisposableEffect(lifecycleOwner, settings.smsMode, pendingEnableSmsOnResume) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowHasSms = SmsReceiverController.hasSmsPermissions(context)
                viewModel.refreshPermissions()
                if (nowHasSms) {
                    smsPermissionDeniedMessage = null
                    if (pendingEnableSmsOnResume) {
                        pendingEnableSmsOnResume = false
                        viewModel.setSmsMode(true)
                        Toast.makeText(
                            context,
                            "Bank SMS Alert Detector enabled ✓",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else if (settings.smsMode) {
                    viewModel.setSmsMode(false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun handleToggleBankSms(enable: Boolean) {
        if (!enable) {
            smsPermissionDeniedMessage = null
            pendingEnableSmsOnResume = false
            viewModel.setSmsMode(false)
            Toast.makeText(context, "Bank SMS Alert Detector turned OFF", Toast.LENGTH_SHORT).show()
            return
        }
        if (SmsReceiverController.hasSmsPermissions(context)) {
            smsPermissionDeniedMessage = null
            pendingEnableSmsOnResume = false
            viewModel.setSmsMode(true)
            Toast.makeText(context, "Bank SMS Alert Detector enabled ✓", Toast.LENGTH_SHORT).show()
        } else {
            runCatching {
                smsPermissionsLauncher.launch(SmsReceiverController.REQUIRED_PERMISSIONS)
            }.onFailure { error ->
                AppLog.warn("sms", "Could not launch SMS permission prompt", error)
                viewModel.setSmsMode(false)
                smsPermissionDeniedMessage =
                    "Could not open the system SMS prompt directly. Tap below to allow SMS in App Info → Permissions."
            }
        }
    }

    fun openBatterySettings() {
        runCatching {
            context.startActivity(MonitorController.batteryOptimizationIntent(context))
        }.onFailure {
            runCatching {
                context.startActivity(MonitorController.appDetailsSettingsIntent(context))
            }
        }
    }

    fun openAppDetailsSettings() {
        runCatching {
            context.startActivity(MonitorController.appDetailsSettingsIntent(context))
        }
    }

    fun openSmsAppDetailsSettings() {
        pendingEnableSmsOnResume = true
        openAppDetailsSettings()
    }

    LaunchedEffect(requestedRoute) {
        if (!requestedRoute.isNullOrBlank()) {
            navController.go(requestedRoute)
            onRouteConsumed()
        }
    }

    fun handleOpenSavedFile(file: SavedLocalFile) {
        if (file.name.endsWith(".enc", ignoreCase = true)) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    LocalStorageManager.verifyEncryptedBackup(context, file)
                }
                result.onSuccess { summary -> verifiedBackupDialog = summary }
                    .onFailure {
                        Toast.makeText(
                            context,
                            "Encrypted backup could not be verified on this device",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        } else {
            openSavedLocalFile(context, file)
        }
    }

    LaunchedEffect(listenerEnabled, settings.smsMode, smsPermissionGranted, settings.alertsEnabled, settings.onboardingComplete) {
        val canMonitor = listenerEnabled || (settings.smsMode && smsPermissionGranted)
        if (canMonitor && settings.alertsEnabled && settings.onboardingComplete) {
            viewModel.startMonitoring()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val showBar = tabs.any { it.route == currentRoute }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = OffWhiteBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                Column {
                    HorizontalDivider(color = CardBorder)
                    NavigationBar(
                        containerColor = CardWhite,
                        tonalElevation = 0.dp
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navController.go(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.contentDescription
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NavyDeep,
                                    selectedTextColor = NavyDeep,
                                    indicatorColor = InfoBlueBg,
                                    unselectedIconColor = SlateSecondary,
                                    unselectedTextColor = SlateSecondary
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val activeWarning = startupWarnings.firstOrNull()
            if (activeWarning != null) {
                Surface(
                    color = SaffronSoft,
                    border = BorderStroke(1.dp, SaffronBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("startup_warning_banner"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Startup notice",
                            tint = SaffronOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = activeWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlatePrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.dismissStartupWarning(activeWarning) },
                            modifier = Modifier.testTag("dismiss_startup_warning_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss notice",
                                tint = SlateSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
            composable("home") {
                HomeScreen(
                    settings = settings,
                    transactions = transactions,
                    listenerEnabled = listenerEnabled,
                    smsActive = settings.smsMode && smsPermissionGranted,
                    onOpenHistory = { navController.go("history") },
                    onOpenSettings = { navController.go("settings") },
                    onReplay = { viewModel.replayAnnouncement(it) },
                    onSaveShopProfile = { shopName, location ->
                        viewModel.setShopName(shopName)
                        viewModel.setProfileName(shopName)
                        viewModel.setShopLocation(location)
                    },
                    onSaveUpiId = { viewModel.setUpiId(it) },
                    onDownloadHighResQr = { upiId, shopName ->
                        scope.launch {
                            saveHighResQrStandee(
                                context = context,
                                upiId = upiId,
                                shopName = shopName,
                                shareAfterSave = false,
                                onSaved = { viewModel.refreshSavedFiles() }
                            )
                        }
                    },
                    onShareQr = { upiId, shopName ->
                        scope.launch {
                            saveHighResQrStandee(
                                context = context,
                                upiId = upiId,
                                shopName = shopName,
                                shareAfterSave = true,
                                onSaved = { viewModel.refreshSavedFiles() }
                            )
                        }
                    },
                    onDownloadTodayPdf = { todayList ->
                        scope.launch {
                            exportPdfReport(
                                context = context,
                                shopName = settings.shopName.ifBlank { settings.profileName },
                                periodTitle = "Today's Collection",
                                transactions = todayList,
                                onSaved = { viewModel.refreshSavedFiles() }
                            )
                        }
                    }
                )
            }

            composable("history") {
                HistoryScreen(
                    transactions = transactions,
                    savedFiles = savedFiles,
                    onDelete = { viewModel.deleteTransaction(it) },
                    onShareCsv = { csv ->
                        scope.launch {
                            exportCsvReport(
                                context = context,
                                csv = csv,
                                onSaved = { viewModel.refreshSavedFiles() }
                            )
                        }
                    },
                    onExportPdf = { periodLabel, list ->
                        scope.launch {
                            exportPdfReport(
                                context = context,
                                shopName = settings.shopName.ifBlank { settings.profileName },
                                periodTitle = periodLabel,
                                transactions = list,
                                onSaved = { viewModel.refreshSavedFiles() }
                            )
                        }
                    },
                    onReplay = { viewModel.replayAnnouncement(it) },
                    onBackupNow = {
                        viewModel.backupTransactionsNow { ok ->
                            Toast.makeText(
                                context,
                                if (ok) "AES-256 encrypted backup saved to Documents/SoundBoxIndia" else "Could not save encrypted backup",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onRefreshSavedFiles = { viewModel.refreshSavedFiles() },
                    onOpenSavedFile = { file -> handleOpenSavedFile(file) },
                    onDeleteSavedFile = { file ->
                        viewModel.deleteSavedFile(file) { deleted ->
                            Toast.makeText(
                                context,
                                if (deleted) "Deleted ${file.name}" else "Could not delete ${file.name}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onOpenSettings = { navController.go("settings") }
                )
            }

            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    listenerEnabled = listenerEnabled,
                    listenerConnected = listenerConnected,
                    monitorServiceRunning = monitorServiceRunning,
                    smsPermissionGranted = smsPermissionGranted,
                    smsPermissionDeniedMessage = smsPermissionDeniedMessage,
                    batteryExempt = batteryExempt,
                    fullScreenIntentAllowed = fullScreenIntentAllowed,
                    audioOutput = audioOutput,
                    lastEvent = lastEvent,
                    transactionCount = transactions.size,
                    storageSizeLabel = storageSizeLabel,
                    savedFiles = savedFiles,
                    updateState = updateState,
                    securityAudit = securityAudit,
                    onBack = { navController.go("home") },
                    onEnableMonitoring = {
                        if (viewModel.listenerEnabled.value) {
                            viewModel.startMonitoring()
                        } else {
                            runCatching {
                                context.startActivity(MonitorController.listenerSettingsIntent(context))
                            }
                        }
                    },
                    onTestSound = { viewModel.testAnnouncement() },
                    onOpenListenerSettings = {
                        runCatching {
                            context.startActivity(MonitorController.listenerSettingsIntent(context))
                        }
                    },
                    onToggleBankSms = { enable -> handleToggleBankSms(enable) },
                    onOpenSmsAppSettings = { openSmsAppDetailsSettings() },
                    onOpenBatterySettings = { openBatterySettings() },
                    onOpenAppInfoSettings = { openAppDetailsSettings() },
                    onToggleAnnouncementSound = { enabled ->
                        viewModel.setAlertsEnabled(enabled)
                        viewModel.setMuted(!enabled)
                        viewModel.setMerchantEnabled(enabled)
                    },
                    onToggleFullScreenPopup = { viewModel.setFullScreenPopupEnabled(it) },
                    onSelectPopupAutoDismiss = { viewModel.setPopupAutoDismiss(it) },
                    onOpenFullScreenIntentSettings = {
                        runCatching {
                            context.startActivity(PaymentPopupNotifier.fullScreenIntentSettings(context))
                        }
                    },
                    onVolumeChange = { viewModel.setAnnouncementVolume(it) },
                    onToggleUltraLoudMode = { viewModel.setUltraLoudMode(it) },
                    onLanguageSelect = { viewModel.setLanguage(it) },
                    onVoiceGenderSelect = { viewModel.setVoiceGender(it) },
                    onSpeechRateChange = { viewModel.setSpeechRate(it) },
                    onSelectPreset = { viewModel.setAnnouncementPreset(it) },
                    onToggleBlock = { block, enabled -> viewModel.toggleAnnouncementBlock(block, enabled) },
                    onMoveBlockUp = { viewModel.moveAnnouncementBlockUp(it) },
                    onMoveBlockDown = { viewModel.moveAnnouncementBlockDown(it) },
                    onSaveShopName = { name ->
                        viewModel.setShopName(name)
                        viewModel.setProfileName(name)
                    },
                    onSaveThankYou = { viewModel.setThankYouMessage(it) },
                    onOpenApps = { navController.navigate("apps") },
                    onOpenCustomTemplates = { navController.navigate("payment-announcement") },
                    onToggleAppLock = { enable ->
                        if (!enable) {
                            viewModel.setAppLockEnabled(false)
                            Toast.makeText(context, "Phone screen lock disabled", Toast.LENGTH_SHORT).show()
                        } else {
                            onRequestEnableAppLock()
                        }
                    },
                    onShareAnonymousUsage = { viewModel.setShareAnonymousUsage(it) },
                    onPersonalisedExperience = { viewModel.setPersonalisedExperience(it) },
                    onDeviceOnlyBackup = { viewModel.setDeviceOnlyBackup(it) },
                    onBackupNow = {
                        viewModel.backupTransactionsNow { ok ->
                            Toast.makeText(
                                context,
                                if (ok) "AES-256 encrypted backup saved to Documents/SoundBoxIndia" else "Could not save encrypted backup",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onRefreshSavedFiles = { viewModel.refreshSavedFiles() },
                    onOpenSavedFile = { file -> handleOpenSavedFile(file) },
                    onDeleteSavedFile = { file ->
                        viewModel.deleteSavedFile(file) { deleted ->
                            Toast.makeText(
                                context,
                                if (deleted) "Deleted ${file.name}" else "Could not delete ${file.name}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onClearTransactionHistory = { viewModel.clearTransactions() },
                    onClearAlertHistory = { viewModel.clearAlertHistory() },
                    onResetApp = { viewModel.resetEverything() },
                    onCheckForUpdates = {
                        dismissedUpdateTag = null
                        viewModel.checkForUpdates()
                    },
                    onOpenReleasesPage = { viewModel.openOfficialReleasesPage() },
                    onShareApp = {
                        shareText(
                            context,
                            "Sound Box India — Instant UPI payment voice alerts on your phone. 100% local, encrypted, no login required!"
                        )
                    }
                )
            }

            // Legacy deep-link compatibility routes redirect smoothly into unified Settings
            composable("alerts") {
                LaunchedEffect(Unit) { navController.go("settings") }
            }

            composable("privacy") {
                LaunchedEffect(Unit) { navController.go("settings") }
            }

            composable("voice") {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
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
                        onOpenPaymentAnnouncement = { navController.navigate("payment-announcement") }
                    )
                }
            }

            composable("payment-announcement") {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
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
            }

            composable("apps") {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    AppControlsScreen(
                        settings = settings,
                        customApps = customApps,
                        onBack = { navController.popBackStack() },
                        onAppEnabled = { pkg, enabled -> viewModel.setAppEnabled(pkg, enabled) },
                        onAddCustomApp = { pkg, name -> viewModel.addCustomApp(pkg, name) },
                        onRemoveCustomApp = { viewModel.removeCustomApp(it) }
                    )
                }
            }

            composable("reports") {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    ReportsScreen(
                        transactions = transactions,
                        onShare = { text -> shareText(context, text) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable("team") {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    TeamScreen(
                        staff = staff,
                        onAdd = { name, phone, role -> viewModel.addStaff(name, phone, role) },
                        onRemove = { viewModel.removeStaff(it) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable("update") {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    UpdateScreen(
                        state = updateState,
                        onBack = { navController.popBackStack() },
                        onCheck = { viewModel.checkForUpdates() },
                        onOpenReleasesPage = { viewModel.openOfficialReleasesPage() },
                        onDismiss = { viewModel.dismissUpdate() }
                    )
                }
            }

            composable("about") {
                Box(Modifier.fillMaxSize().statusBarsPadding()) {
                    AboutScreen(
                        onBack = { navController.popBackStack() },
                        signerSha256 = signerSha256
                    )
                }
            }
        }
        }
    }

    // Full-Screen Payment Received Pop-Up Overlay (triggers automatically on real incoming UPI payments)
    AnimatedVisibility(
        visible = activePopup != null && settings.fullScreenPopupEnabled,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut()
    ) {
        activePopup?.let { event ->
            PaymentReceivedPopup(
                event = event,
                autoDismissSeconds = settings.popupAutoDismiss.seconds,
                onDismiss = { viewModel.dismissActivePopup() },
                onViewHistory = {
                    viewModel.dismissActivePopup()
                    navController.go("history")
                }
            )
        }
    }
    }

    // Encrypted .enc backup verification dialog
    verifiedBackupDialog?.let { summary ->
        AlertDialog(
            onDismissRequest = { verifiedBackupDialog = null },
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Encrypted Backup Verified ✓",
                    fontWeight = FontWeight.Bold,
                    color = EmeraldGreen
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Decrypted locally using your device's Android Keystore AES-256-GCM key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "File: ${summary.fileName}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlatePrimary
                    )
                    if (summary.shopName.isNotBlank()) {
                        Text(
                            text = "Shop: ${summary.shopName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlatePrimary
                        )
                    }
                    Text(
                        text = "Payments: ${summary.transactionCount} • Total: ${summary.totalAmountText}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    Text(
                        text = "Saved: ${summary.exportedAtReadable}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { verifiedBackupDialog = null }) {
                    Text("Done", color = NavyDeep, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Clean Update Available Dialog (zero raw URLs or developer jargon)
    val availableUpdate = updateState as? UpdateState.Available
    if (availableUpdate != null && dismissedUpdateTag != availableUpdate.release.versionName) {
        AlertDialog(
            onDismissRequest = { dismissedUpdateTag = availableUpdate.release.versionName },
            containerColor = CardWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_logo),
                            contentDescription = "Sound Box India icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "New Update Available!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, EmeraldBorder)
                        ) {
                            Text(
                                text = "v${availableUpdate.release.versionName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = availableUpdate.release.notes.ifBlank {
                            "A newer version of Sound Box India is ready with the latest improvements."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SlatePrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    SaffronButton(
                        text = "Download Update in Browser",
                        onClick = {
                            dismissedUpdateTag = availableUpdate.release.versionName
                            viewModel.openOfficialReleasesPage()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_download_install_button")
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { dismissedUpdateTag = availableUpdate.release.versionName }) {
                    Text("Later", color = SlateSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

private fun NavHostController.go(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private suspend fun exportPdfReport(
    context: Context,
    shopName: String,
    periodTitle: String,
    transactions: List<Transaction>,
    onSaved: () -> Unit = {}
) {
    val result = withContext(Dispatchers.IO) {
        PdfReportGenerator.generateReportPdf(context, shopName, periodTitle, transactions)
    }
    result.onSuccess { uri ->
        onSaved()
        Toast.makeText(context, "Saved PDF to Documents/SoundBoxIndia", Toast.LENGTH_SHORT).show()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sound Box India — $periodTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share PDF Report"))
        } catch (error: RuntimeException) {
            AppLog.warn("pdf", "No activity accepted PDF share", error)
        }
    }.onFailure { error ->
        AppLog.warn("pdf", "PDF generation failed", error)
        Toast.makeText(context, "Could not create PDF report", Toast.LENGTH_SHORT).show()
    }
}

private suspend fun exportCsvReport(
    context: Context,
    csv: String,
    onSaved: () -> Unit = {}
) {
    val saved = withContext(Dispatchers.IO) {
        LocalStorageManager.saveCsvReport(context, csv)
    }
    saved.onSuccess { uri ->
        onSaved()
        Toast.makeText(context, "Saved CSV to Documents/SoundBoxIndia", Toast.LENGTH_SHORT).show()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sound Box India — Transactions CSV")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Share CSV Report"))
        } catch (error: RuntimeException) {
            AppLog.warn("csv", "No activity accepted CSV share", error)
            shareText(context, csv)
        }
    }.onFailure {
        shareText(context, csv)
    }
}

private fun openSavedLocalFile(context: Context, file: SavedLocalFile) {
    val viewIntent = LocalStorageManager.buildOpenFileIntent(file)
    try {
        context.startActivity(Intent.createChooser(viewIntent, "Open ${file.name}"))
    } catch (error: RuntimeException) {
        AppLog.warn("storage", "No viewer for ${file.name}, falling back to share", error)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, "Share ${file.name}"))
        } catch (shareErr: RuntimeException) {
            Toast.makeText(
                context,
                "Saved at Documents/SoundBoxIndia/${file.name}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

private suspend fun saveHighResQrStandee(
    context: Context,
    upiId: String,
    shopName: String,
    shareAfterSave: Boolean,
    onSaved: () -> Unit = {}
) {
    val pngBytes = withContext(Dispatchers.IO) {
        UpiQrGenerator.generatePrintableStandeePng(upiId, shopName)
    }
    if (pngBytes == null) {
        Toast.makeText(context, "Please enter a valid UPI ID first", Toast.LENGTH_SHORT).show()
        return
    }
    val safeShop = shopName.trim().replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').take(24)
    val fileName = if (safeShop.isNotBlank()) "QR_${safeShop}.png" else "SoundBox_Shop_QR.png"
    val saved = withContext(Dispatchers.IO) {
        LocalStorageManager.saveQrStandeePng(context, pngBytes, fileName)
    }
    saved.onSuccess { uri ->
        onSaved()
        if (shareAfterSave) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${shopName.ifBlank { "Shop" }} — UPI Payment QR")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(Intent.createChooser(intent, "Share Shop Payment QR"))
            } catch (error: RuntimeException) {
                AppLog.warn("qr", "No activity accepted QR share", error)
                Toast.makeText(context, "High-Res QR saved to Pictures/SoundBoxIndia", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(
                context,
                "High-Res QR saved to Pictures/SoundBoxIndia & Documents/SoundBoxIndia",
                Toast.LENGTH_LONG
            ).show()
        }
    }.onFailure {
        Toast.makeText(context, "Could not save QR image right now", Toast.LENGTH_SHORT).show()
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
