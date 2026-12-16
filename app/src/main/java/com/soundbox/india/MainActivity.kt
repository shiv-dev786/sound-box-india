package com.soundbox.india

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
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
import com.soundbox.india.core.model.AppLockTimeout
import com.soundbox.india.core.model.ThemeMode
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.core.security.AppLockHelper
import com.soundbox.india.core.security.AppLockTimeoutPolicy
import com.soundbox.india.data.EncryptedBackupSummary
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.detection.AppLifecycleTracker
import com.soundbox.india.detection.MonitorController
import com.soundbox.india.detection.PaymentPopupNotifier
import com.soundbox.india.detection.PermissionStatusHelper
import com.soundbox.india.ui.AppViewModel
import com.soundbox.india.ui.RestoreBackupConfirmDialog
import com.soundbox.india.ui.UpdateAvailableDialog
import com.soundbox.india.ui.VerifiedBackupDialog
import com.soundbox.india.ui.components.NeonBackground
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.exportCsvReport
import com.soundbox.india.ui.exportPdfReport
import com.soundbox.india.ui.openSavedLocalFile
import com.soundbox.india.ui.saveHighResQrStandee
import com.soundbox.india.ui.screens.AboutScreen
import com.soundbox.india.ui.screens.AppControlsScreen
import com.soundbox.india.ui.screens.AppPreferencesScreen
import com.soundbox.india.ui.screens.AudioSettingsScreen
import com.soundbox.india.ui.screens.BackupRestoreScreen
import com.soundbox.india.ui.screens.HistoryScreen
import com.soundbox.india.ui.screens.HomeScreen
import com.soundbox.india.ui.screens.MyQrScreen
import com.soundbox.india.ui.screens.PaymentAlertsScreen
import com.soundbox.india.ui.screens.PaymentAnnouncementScreen
import com.soundbox.india.ui.screens.PaymentDetailScreen
import com.soundbox.india.ui.screens.PaymentReceivedPopup
import com.soundbox.india.ui.screens.PermissionCenterScreen
import com.soundbox.india.ui.screens.PrivacyScreen
import com.soundbox.india.ui.screens.ReportsScreen
import com.soundbox.india.ui.screens.SettingsScreen
import com.soundbox.india.ui.screens.ShopSetupScreen
import com.soundbox.india.ui.screens.TeamScreen
import com.soundbox.india.ui.screens.UpdateScreen
import com.soundbox.india.ui.screens.VoiceScreen
import com.soundbox.india.ui.screens.WelcomeScreen
import com.soundbox.india.ui.shareText
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingRoute = sanitizeInitialRoute(intent?.getStringExtra(EXTRA_INITIAL_ROUTE))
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
        sanitizeInitialRoute(intent.getStringExtra(EXTRA_INITIAL_ROUTE))?.let { route ->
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
        private val ALLOWED_INITIAL_ROUTES = setOf("home", "history", "settings")

        internal fun sanitizeInitialRoute(raw: String?): String? =
            raw?.trim()?.takeIf { it in ALLOWED_INITIAL_ROUTES }
    }
}

private data class Tab(
    val route: String,
    val labelEn: String,
    val labelHi: String,
    val contentDescription: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private enum class OnboardingStep {
    WELCOME,
    SHOP_SETUP,
    PERMISSIONS
}

private val tabs = listOf(
    Tab("home", "Home", "होम", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Tab(
        "history",
        "History",
        "इतिहास",
        "History",
        Icons.AutoMirrored.Filled.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    Tab("settings", "Settings", "सेटिंग्स", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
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
    var screenLockAvailable by remember { mutableStateOf(AppLockHelper.canAuthenticate(context)) }
    var appUnlocked by rememberSaveable { mutableStateOf(false) }
    var lastBackgroundedElapsedMs by rememberSaveable { mutableLongStateOf(0L) }
    var appLockError by remember { mutableStateOf<String?>(null) }
    var authPromptVisible by remember { mutableStateOf(false) }
    var lastAuthPromptMs by remember { mutableLongStateOf(0L) }
    var onboardingStep by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }
    var permissionRefreshTick by remember { mutableIntStateOf(0) }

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
                lastBackgroundedElapsedMs = 0L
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
            Toast.makeText(context, AppLockHelper.NO_SCREEN_LOCK_MESSAGE, Toast.LENGTH_LONG).show()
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
                lastBackgroundedElapsedMs = 0L
                viewModel.setAppLockEnabled(true)
                Toast.makeText(context, "Phone screen lock enabled ✓", Toast.LENGTH_SHORT).show()
            },
            onError = { message ->
                authPromptVisible = false
                if (message.isNotBlank()) Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        )
    }

    fun requestDisableAppLock() {
        val host = activity
        if (host == null || !AppLockHelper.canAuthenticate(context)) {
            viewModel.setAppLockEnabled(false)
            Toast.makeText(context, "Phone screen lock disabled", Toast.LENGTH_SHORT).show()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (authPromptVisible || now - lastAuthPromptMs < 500L) return
        authPromptVisible = true
        lastAuthPromptMs = now
        AppLockHelper.authenticate(
            activity = host,
            title = "Disable Phone Screen Lock",
            subtitle = "Verify your phone's Fingerprint, Face Unlock, or PIN to turn off lock",
            onSuccess = {
                authPromptVisible = false
                viewModel.setAppLockEnabled(false)
                Toast.makeText(context, "Phone screen lock disabled", Toast.LENGTH_SHORT).show()
            },
            onError = { message ->
                authPromptVisible = false
                if (message.isNotBlank()) Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        )
    }

    LaunchedEffect(settings.onboardingComplete) {
        if (!settings.onboardingComplete) {
            onboardingStep = OnboardingStep.WELCOME
        }
    }

    LaunchedEffect(bootstrapped, settings.appLockEnabled, appUnlocked) {
        if (bootstrapped && settings.appLockEnabled && !appUnlocked) {
            triggerUnlock()
        }
    }

    DisposableEffect(lifecycleOwner, settings.appLockEnabled, settings.appLockTimeout) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    val now = SystemClock.elapsedRealtime()
                    if (settings.appLockEnabled && appUnlocked && lastBackgroundedElapsedMs > 0L) {
                        if (AppLockTimeoutPolicy.shouldRelock(
                                timeout = settings.appLockTimeout,
                                backgroundedAtElapsedMs = lastBackgroundedElapsedMs,
                                resumedAtElapsedMs = now
                            )
                        ) {
                            appUnlocked = false
                        } else {
                            lastBackgroundedElapsedMs = 0L
                        }
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshPermissions()
                    viewModel.refreshUpdateInstallPermission()
                    fullScreenIntentAllowed = PaymentPopupNotifier.canUseFullScreenIntent(context)
                    screenLockAvailable = AppLockHelper.canAuthenticate(context)
                    permissionRefreshTick += 1
                }
                Lifecycle.Event.ON_STOP -> {
                    val changingConfig = activity?.isChangingConfigurations == true
                    if (settings.appLockEnabled && !authPromptVisible && !changingConfig && appUnlocked) {
                        lastBackgroundedElapsedMs = SystemClock.elapsedRealtime()
                        if (settings.appLockTimeout == AppLockTimeout.IMMEDIATE) {
                            appUnlocked = false
                        }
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
    ) {
        permissionRefreshTick += 1
    }

    val smsPermissionsLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionRefreshTick += 1
    }

    fun requestPostNotificationsPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        viewModel.markNotificationPermissionAsked()
        runCatching {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }.onFailure { error ->
            AppLog.warn("ui", "Notification permission prompt unavailable", error)
        }
    }

    fun requestSmsRuntimeOrBackup() {
        if (PermissionStatusHelper.isSmsManifestDeclared(context)) {
            viewModel.markSmsPermissionAsked()
            runCatching {
                smsPermissionsLauncher.launch(
                    arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)
                )
            }.onFailure { error ->
                AppLog.warn("ui", "SMS runtime permission prompt unavailable", error)
            }
        } else {
            Toast.makeText(
                context,
                "Play नीति के अनुसार READ_SMS अनुपलब्ध है — Notification-Based Bank SMS बैकअप का उपयोग करें।",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(bootstrapped, settings.appLockEnabled) {
        screenLockAvailable = AppLockHelper.canAuthenticate(context)
    }

    LaunchedEffect(bootstrapped, settings.onboardingComplete, onboardingStep) {
        if (bootstrapped && !settings.onboardingComplete) {
            activity?.let { act ->
                runCatching {
                    act.enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = if (onboardingStep == OnboardingStep.WELCOME) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        }
                    )
                }
            }
        }
    }

    val permissionSnapshot = remember(
        permissionRefreshTick,
        listenerEnabled,
        settings.notificationPermissionAskedOnce,
        settings.smsPermissionAskedOnce,
        settings.smsMode
    ) {
        PermissionStatusHelper.snapshot(
            context = context,
            activity = activity,
            notificationAskedOnce = settings.notificationPermissionAskedOnce,
            smsAskedOnce = settings.smsPermissionAskedOnce,
            smsModeEnabled = settings.smsMode
        )
    }

    SoundboxTheme(themeMode = settings.theme) {
        val palette = SoundboxTheme.colors
        NeonBackground {
            when {
                !bootstrapped -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = palette.primaryAction)
                }

                settings.appLockEnabled && !appUnlocked -> LockGateOverlay(
                    lockMessage = appLockError?.takeIf { it.isNotBlank() }
                        ?: if (!screenLockAvailable) AppLockHelper.NO_SCREEN_LOCK_MESSAGE else null,
                    screenLockAvailable = screenLockAvailable,
                    onUnlock = { triggerUnlock() },
                    onDisableUnavailable = {
                        viewModel.setAppLockEnabled(false)
                        appUnlocked = true
                        appLockError = null
                    }
                )

                !settings.onboardingComplete -> {
                    AnimatedContent(
                        targetState = onboardingStep,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val enter = fadeIn(tween(260)) + slideInHorizontally(tween(260)) {
                                if (forward) it / 5 else -it / 5
                            }
                            val exit = fadeOut(tween(200)) + slideOutHorizontally(tween(200)) {
                                if (forward) -it / 5 else it / 5
                            }
                            enter togetherWith exit
                        },
                        label = "onboarding_steps"
                    ) { step ->
                        when (step) {
                            OnboardingStep.WELCOME -> WelcomeScreen(
                                onStartClick = { onboardingStep = OnboardingStep.SHOP_SETUP }
                            )

                            OnboardingStep.SHOP_SETUP -> ShopSetupScreen(
                                initialShopName = settings.shopName.ifBlank { settings.profileName },
                                initialShopLocation = settings.shopLocation,
                                isOnboarding = true,
                                onBack = { onboardingStep = OnboardingStep.WELCOME },
                                onContinue = { name, location ->
                                    viewModel.saveShopInformation(name, location)
                                    onboardingStep = OnboardingStep.PERMISSIONS
                                }
                            )

                            OnboardingStep.PERMISSIONS -> PermissionCenterScreen(
                                snapshot = permissionSnapshot,
                                isOnboarding = true,
                                onRefreshPermissions = {
                                    viewModel.refreshPermissions()
                                    permissionRefreshTick += 1
                                },
                                onBack = { onboardingStep = OnboardingStep.SHOP_SETUP },
                                onOpenNotificationAccess = {
                                    runCatching {
                                        context.startActivity(MonitorController.listenerSettingsIntent(context))
                                    }
                                },
                                onRequestSmsPermission = { requestSmsRuntimeOrBackup() },
                                onToggleSmsNotificationBackup = { enable ->
                                    viewModel.setSmsMode(enable)
                                    permissionRefreshTick += 1
                                },
                                onRequestPostNotifications = { requestPostNotificationsPermission() },
                                onOpenBatterySettings = {
                                    runCatching {
                                        context.startActivity(MonitorController.batteryOptimizationIntent(context))
                                    }.onFailure {
                                        runCatching {
                                            context.startActivity(MonitorController.appDetailsSettingsIntent(context))
                                        }
                                    }
                                },
                                onOpenAppSettings = {
                                    runCatching {
                                        context.startActivity(MonitorController.appDetailsSettingsIntent(context))
                                    }
                                },
                                onContinueToDashboard = { viewModel.completeWelcome() }
                            )
                        }
                    }
                }

                else -> MainScaffold(
                    viewModel = viewModel,
                    fullScreenIntentAllowed = fullScreenIntentAllowed,
                    permissionSnapshot = permissionSnapshot,
                    onRequestPostNotifications = { requestPostNotificationsPermission() },
                    onRequestSmsPermission = { requestSmsRuntimeOrBackup() },
                    onRefreshPermissions = {
                        viewModel.refreshPermissions()
                        permissionRefreshTick += 1
                    },
                    requestedRoute = requestedRoute,
                    onRouteConsumed = onRouteConsumed,
                    onRequestEnableAppLock = { requestEnableAppLock() },
                    onRequestDisableAppLock = { requestDisableAppLock() }
                )
            }
        }
    }
}

@Composable
private fun LockGateOverlay(
    lockMessage: String?,
    screenLockAvailable: Boolean,
    onUnlock: () -> Unit,
    onDisableUnavailable: () -> Unit
) {
    val palette = SoundboxTheme.colors
    Box(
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
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.size(72.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_logo),
                    contentDescription = "Sound Box India icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (!lockMessage.isNullOrBlank()) {
                Text(
                    text = lockMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            if (screenLockAvailable) {
                SaffronButton(
                    text = "Unlock with Phone Screen Lock",
                    onClick = onUnlock,
                    modifier = Modifier.testTag("native_screen_lock_unlock_button")
                )
            } else {
                TextButton(
                    onClick = onDisableUnavailable,
                    modifier = Modifier.testTag("disable_unavailable_screen_lock_button")
                ) {
                    Text(
                        text = "Disable Screen Lock & Continue",
                        color = palette.primaryAction,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MainScaffold(
    viewModel: AppViewModel,
    fullScreenIntentAllowed: Boolean,
    permissionSnapshot: com.soundbox.india.detection.PermissionCenterSnapshot,
    onRequestPostNotifications: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onRefreshPermissions: () -> Unit,
    requestedRoute: String?,
    onRouteConsumed: () -> Unit,
    onRequestEnableAppLock: () -> Unit,
    onRequestDisableAppLock: () -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val palette = SoundboxTheme.colors
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()
    val listenerEnabled by viewModel.listenerEnabled.collectAsStateWithLifecycle()
    val listenerConnected by viewModel.listenerConnected.collectAsStateWithLifecycle()
    val monitorServiceRunning by viewModel.monitorServiceRunning.collectAsStateWithLifecycle()
    val batteryExempt by viewModel.batteryExempt.collectAsStateWithLifecycle()
    val lastEvent by viewModel.lastEvent.collectAsStateWithLifecycle()
    val customApps by viewModel.customApps.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val ttsVoices by viewModel.ttsVoices.collectAsStateWithLifecycle()
    val audioOutput by viewModel.audioOutput.collectAsStateWithLifecycle()
    val storageSizeLabel by viewModel.storageSizeLabel.collectAsStateWithLifecycle()
    val savedFiles by viewModel.savedFiles.collectAsStateWithLifecycle()
    val startupWarnings by viewModel.startupWarnings.collectAsStateWithLifecycle()
    val activePopup by viewModel.activePopup.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI

    var selectedTxId by rememberSaveable { mutableStateOf<Long?>(null) }
    var verifiedBackupDialog by remember { mutableStateOf<EncryptedBackupSummary?>(null) }
    var pendingRestore by remember { mutableStateOf<Pair<SavedLocalFile, EncryptedBackupSummary>?>(null) }
    var dismissedUpdateTag by remember { mutableStateOf<String?>(null) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val showBar = tabs.any { it.route == currentRoute }

    val isDarkTheme = when (settings.theme) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val lightTopBackgroundRoute = currentRoute in setOf("update", "apps", "payment-announcement", "team")
    LaunchedEffect(isDarkTheme, lightTopBackgroundRoute) {
        activity?.let { act ->
            runCatching {
                act.enableEdgeToEdge(
                    statusBarStyle = if (!isDarkTheme && lightTopBackgroundRoute) {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }
        }
    }

    fun handleToggleBankSmsBackup(enable: Boolean) {
        if (!enable) {
            viewModel.setSmsMode(false)
            Toast.makeText(context, "Bank SMS Notification Backup turned OFF", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.setSmsMode(true)
        if (listenerEnabled) {
            Toast.makeText(context, "Bank SMS Notification Backup enabled ✓", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                context,
                "Enabled — grant Notification Access so bank SMS alerts announce automatically.",
                Toast.LENGTH_LONG
            ).show()
            runCatching { context.startActivity(MonitorController.listenerSettingsIntent(context)) }
        }
    }

    fun openBatterySettings() {
        runCatching {
            context.startActivity(MonitorController.batteryOptimizationIntent(context))
        }.onFailure {
            runCatching { context.startActivity(MonitorController.appDetailsSettingsIntent(context)) }
        }
    }

    fun openAppDetailsSettings() {
        runCatching { context.startActivity(MonitorController.appDetailsSettingsIntent(context)) }
    }

    fun handleCreateBackupNow() {
        viewModel.backupTransactionsNow { ok ->
            Toast.makeText(
                context,
                if (ok) "AES-256 encrypted backup saved to Documents/SoundBoxIndia" else "Could not save encrypted backup",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun promptRestoreBackup(file: SavedLocalFile) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                LocalStorageManager.verifyEncryptedBackup(context, file)
            }
            result.onSuccess { summary ->
                pendingRestore = file to summary
            }.onFailure {
                Toast.makeText(
                    context,
                    "Encrypted backup could not be verified on this device",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun handleOpenSavedFile(file: SavedLocalFile) {
        if (LocalStorageManager.isEncryptedExport(file.name)) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    LocalStorageManager.decryptExportToShareUri(context, file)
                }
                result.onSuccess { (uri, mime) ->
                    val decrypted = file.copy(
                        name = file.name.removeSuffix(".enc").removeSuffix(".ENC"),
                        uri = uri,
                        mimeType = mime
                    )
                    openSavedLocalFile(context, decrypted)
                }.onFailure {
                    Toast.makeText(
                        context,
                        "Encrypted export could not be opened on this device",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else if (file.name.endsWith(".enc", ignoreCase = true)) {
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

    fun handleDeleteSavedFile(file: SavedLocalFile) {
        viewModel.deleteSavedFile(file) { deleted ->
            Toast.makeText(
                context,
                if (deleted) "Deleted ${file.name}" else "Could not delete ${file.name}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun handleExportPdf(periodLabel: String, list: List<com.soundbox.india.core.model.Transaction>) {
        scope.launch {
            exportPdfReport(
                context = context,
                shopName = settings.shopName.ifBlank { settings.profileName },
                periodTitle = periodLabel,
                transactions = list,
                onSaved = { viewModel.refreshSavedFiles() }
            )
        }
    }

    fun handleExportCsv(csv: String) {
        scope.launch {
            exportCsvReport(
                context = context,
                csv = csv,
                onSaved = { viewModel.refreshSavedFiles() }
            )
        }
    }

    LaunchedEffect(requestedRoute) {
        val safeRoute = MainActivity.sanitizeInitialRoute(requestedRoute)
        if (safeRoute != null) {
            navController.go(safeRoute)
            onRouteConsumed()
        } else if (requestedRoute != null) {
            onRouteConsumed()
        }
    }

    LaunchedEffect(listenerEnabled, settings.alertsEnabled, settings.onboardingComplete) {
        if (listenerEnabled && settings.alertsEnabled && settings.onboardingComplete) {
            viewModel.startMonitoring()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = palette.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBar) {
                    Column {
                        HorizontalDivider(color = palette.cardBorder)
                        NavigationBar(
                            containerColor = palette.card,
                            tonalElevation = 0.dp
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val label = if (isHindiUi) tab.labelHi else tab.labelEn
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
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.primaryAction,
                                        selectedTextColor = palette.primaryAction,
                                        indicatorColor = palette.infoBg,
                                        unselectedIconColor = palette.textSecondary,
                                        unselectedTextColor = palette.textSecondary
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
                        color = palette.saffronSoft,
                        border = BorderStroke(1.dp, palette.saffronBorder),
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
                                tint = palette.saffron,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = activeWarning,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.dismissStartupWarning(activeWarning) },
                                modifier = Modifier.testTag("dismiss_startup_warning_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss notice",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = "home",
                    enterTransition = {
                        fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 8 }
                    },
                    exitTransition = {
                        fadeOut(tween(180))
                    },
                    popEnterTransition = {
                        fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 8 }
                    },
                    popExitTransition = {
                        fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 8 }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    composable("home") {
                        HomeScreen(
                            settings = settings,
                            transactions = transactions,
                            listenerEnabled = listenerEnabled,
                            smsActive = settings.smsMode && listenerEnabled,
                            onOpenHistory = { navController.go("history") },
                            onOpenSettings = { navController.go("settings") },
                            onOpenAlerts = { navController.navigate("payment-alerts") },
                            onOpenPermissionCenter = { navController.navigate("permission-center") },
                            onOpenQr = { navController.navigate("my-qr") },
                            onOpenPdfReport = { navController.navigate("pdf-report") },
                            onSelectTransaction = { tx ->
                                selectedTxId = tx.id
                                navController.navigate("detail")
                            },
                            onReplay = { viewModel.replayAnnouncement(it) },
                            onSaveShopProfile = { shopName, location ->
                                viewModel.saveShopInformation(shopName, location)
                            }
                        )
                    }

                    composable("history") {
                        HistoryScreen(
                            transactions = transactions,
                            savedFiles = savedFiles,
                            uiLanguage = settings.uiLanguage,
                            use24HourTime = settings.use24HourTime,
                            onSelectTransaction = { tx ->
                                selectedTxId = tx.id
                                navController.navigate("detail")
                            },
                            onDelete = { viewModel.deleteTransaction(it) },
                            onShareCsv = { handleExportCsv(it) },
                            onExportPdf = { label, list -> handleExportPdf(label, list) },
                            onReplay = { viewModel.replayAnnouncement(it) },
                            onBackupNow = { handleCreateBackupNow() },
                            onRefreshSavedFiles = { viewModel.refreshSavedFiles() },
                            onOpenSavedFile = { handleOpenSavedFile(it) },
                            onRestoreBackupFile = { promptRestoreBackup(it) },
                            onDeleteSavedFile = { handleDeleteSavedFile(it) },
                            onOpenSettings = { navController.go("settings") },
                            onBack = { navController.go("home") }
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            settings = settings,
                            listenerEnabled = listenerEnabled,
                            onBack = { navController.go("home") },
                            onOpenPaymentAlerts = { navController.navigate("payment-alerts") },
                            onOpenVoiceLanguage = { navController.navigate("voice-settings") },
                            onOpenVolumeControls = { navController.navigate("audio-settings") },
                            onOpenPermissionCenter = { navController.navigate("permission-center") },
                            onOpenShopInformation = { navController.navigate("shop-info") },
                            onOpenQrManagement = { navController.navigate("my-qr") },
                            onOpenPrivacySecurity = { navController.navigate("privacy-security") },
                            onOpenBackupRestore = { navController.navigate("backup-restore") },
                            onOpenAbout = { navController.navigate("about") }
                        )
                    }

                    composable("permission-center") {
                        PermissionCenterScreen(
                            snapshot = permissionSnapshot,
                            isOnboarding = false,
                            onRefreshPermissions = onRefreshPermissions,
                            onBack = { navController.popBackStack() },
                            onOpenNotificationAccess = {
                                runCatching {
                                    context.startActivity(MonitorController.listenerSettingsIntent(context))
                                }
                            },
                            onRequestSmsPermission = onRequestSmsPermission,
                            onToggleSmsNotificationBackup = { handleToggleBankSmsBackup(it) },
                            onRequestPostNotifications = onRequestPostNotifications,
                            onOpenBatterySettings = { openBatterySettings() },
                            onOpenAppSettings = { openAppDetailsSettings() },
                            onContinueToDashboard = { navController.popBackStack() }
                        )
                    }

                    composable("shop-info") {
                        ShopSetupScreen(
                            initialShopName = settings.shopName.ifBlank { settings.profileName },
                            initialShopLocation = settings.shopLocation,
                            isOnboarding = false,
                            onBack = { navController.popBackStack() },
                            onContinue = { name, location ->
                                viewModel.saveShopInformation(name, location)
                                navController.popBackStack()
                            }
                        )
                    }

                    composable("my-qr") {
                        MyQrScreen(
                            shopName = settings.shopName.ifBlank { settings.profileName },
                            upiId = settings.upiId,
                            uiLanguage = settings.uiLanguage,
                            onBack = { navController.popBackStack() },
                            onSaveUpiId = { viewModel.setUpiId(it) },
                            onDeleteUpiProfile = { viewModel.deleteUpiProfile() },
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
                            }
                        )
                    }

                    val reportsComposable: @Composable () -> Unit = {
                        ReportsScreen(
                            transactions = transactions,
                            savedFiles = savedFiles,
                            shopName = settings.shopName.ifBlank { settings.profileName },
                            uiLanguage = settings.uiLanguage,
                            use24HourTime = settings.use24HourTime,
                            onExportPdf = { label, list -> handleExportPdf(label, list) },
                            onExportCsv = { handleExportCsv(it) },
                            onShareSummary = { shareText(context, it) },
                            onBackupNow = { handleCreateBackupNow() },
                            onRefreshSavedFiles = { viewModel.refreshSavedFiles() },
                            onOpenSavedFile = { handleOpenSavedFile(it) },
                            onRestoreBackupFile = { promptRestoreBackup(it) },
                            onDeleteSavedFile = { handleDeleteSavedFile(it) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable("pdf-report") { reportsComposable() }
                    composable("reports") { reportsComposable() }

                    composable("detail") {
                        val selectedTx = remember(transactions, selectedTxId) {
                            selectedTxId?.let { id -> transactions.firstOrNull { it.id == id } }
                        }
                        if (selectedTx != null) {
                            PaymentDetailScreen(
                                transaction = selectedTx,
                                use24HourTime = settings.use24HourTime,
                                onBack = { navController.popBackStack() },
                                onReplay = { viewModel.replayAnnouncement(it) },
                                onDelete = { id ->
                                    viewModel.deleteTransaction(id)
                                    selectedTxId = null
                                    navController.popBackStack()
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        }
                    }

                    val paymentAlertsComposable: @Composable () -> Unit = {
                        PaymentAlertsScreen(
                            settings = settings,
                            listenerEnabled = listenerEnabled,
                            listenerConnected = listenerConnected,
                            monitorServiceRunning = monitorServiceRunning,
                            batteryExempt = batteryExempt,
                            fullScreenIntentAllowed = fullScreenIntentAllowed,
                            lastEvent = lastEvent,
                            onBack = { navController.popBackStack() },
                            onEnableMonitoring = {
                                if (viewModel.listenerEnabled.value) {
                                    viewModel.startMonitoring()
                                } else {
                                    runCatching {
                                        context.startActivity(MonitorController.listenerSettingsIntent(context))
                                    }
                                }
                            },
                            onOpenListenerSettings = {
                                runCatching {
                                    context.startActivity(MonitorController.listenerSettingsIntent(context))
                                }
                            },
                            onToggleAnnouncementSound = { enabled ->
                                viewModel.setAlertsEnabled(enabled)
                                viewModel.setMuted(!enabled)
                                viewModel.setMerchantEnabled(enabled)
                            },
                            onToggleBankSmsBackup = { handleToggleBankSmsBackup(it) },
                            onToggleFullScreenPopup = { viewModel.setFullScreenPopupEnabled(it) },
                            onSelectPopupAutoDismiss = { viewModel.setPopupAutoDismiss(it) },
                            onOpenFullScreenIntentSettings = {
                                runCatching {
                                    context.startActivity(PaymentPopupNotifier.fullScreenIntentSettings(context))
                                }
                            },
                            onOpenBatterySettings = { openBatterySettings() },
                            onOpenAppInfoSettings = { openAppDetailsSettings() },
                            onOpenApps = { navController.navigate("apps") },
                            onOpenCustomTemplates = { navController.navigate("payment-announcement") },
                            onTestSound = { viewModel.testAnnouncement() }
                        )
                    }
                    composable("payment-alerts") { paymentAlertsComposable() }
                    composable("alerts") { paymentAlertsComposable() }

                    val voiceComposable: @Composable () -> Unit = {
                        VoiceScreen(
                            settings = settings,
                            onBack = { navController.popBackStack() },
                            onLanguage = { viewModel.setLanguage(it) },
                            onVoiceGender = { viewModel.setVoiceGender(it) },
                            onSelectPreset = { viewModel.setAnnouncementPreset(it) },
                            onToggleBlock = { block, enabled -> viewModel.toggleAnnouncementBlock(block, enabled) },
                            onMoveBlockUp = { viewModel.moveAnnouncementBlockUp(it) },
                            onMoveBlockDown = { viewModel.moveAnnouncementBlockDown(it) },
                            onSaveShopName = { name ->
                                viewModel.setShopName(name)
                                viewModel.setProfileName(name)
                            },
                            onSaveThankYou = { viewModel.setThankYouMessage(it) },
                            onSpeechRate = { viewModel.setSpeechRate(it) },
                            onTest = { viewModel.testAnnouncement() },
                            onOpenPaymentAnnouncement = { navController.navigate("payment-announcement") },
                            onOpenAppPreferences = { navController.navigate("app-preferences") }
                        )
                    }
                    composable("voice-settings") { voiceComposable() }
                    composable("voice") { voiceComposable() }

                    composable("audio-settings") {
                        AudioSettingsScreen(
                            settings = settings,
                            audioOutput = audioOutput,
                            onBack = { navController.popBackStack() },
                            onVolumeChange = { viewModel.setAnnouncementVolume(it) },
                            onToggleSafeLoudMode = { viewModel.setUltraLoudMode(it) },
                            onTogglePauseOnCall = { viewModel.setPauseOnCall(it) },
                            onTestSound = { viewModel.testAnnouncement() }
                        )
                    }

                    val privacyComposable: @Composable () -> Unit = {
                        PrivacyScreen(
                            settings = settings,
                            transactionCount = transactions.size,
                            storageSizeLabel = storageSizeLabel,
                            savedFiles = savedFiles,
                            onBack = { navController.popBackStack() },
                            onToggleAppLock = { enable ->
                                if (enable) onRequestEnableAppLock() else onRequestDisableAppLock()
                            },
                            onSelectAppLockTimeout = { viewModel.setAppLockTimeout(it) },
                            onBackupNow = { handleCreateBackupNow() },
                            onRestoreBackupFile = { promptRestoreBackup(it) },
                            onClearTransactionHistory = { viewModel.clearTransactions() },
                            onClearAlertHistory = { viewModel.clearAlertHistory() },
                            onResetApp = { viewModel.resetEverything() }
                        )
                    }
                    composable("privacy-security") { privacyComposable() }
                    composable("privacy") { privacyComposable() }

                    composable("backup-restore") {
                        BackupRestoreScreen(
                            transactions = transactions,
                            savedFiles = savedFiles,
                            storageSizeLabel = storageSizeLabel,
                            uiLanguage = settings.uiLanguage,
                            use24HourTime = settings.use24HourTime,
                            onBack = { navController.popBackStack() },
                            onBackupNow = { handleCreateBackupNow() },
                            onRestoreBackupFile = { promptRestoreBackup(it) },
                            onExportPdfAll = { label, list -> handleExportPdf(label, list) },
                            onExportCsvAll = { handleExportCsv(it) },
                            onRefreshSavedFiles = { viewModel.refreshSavedFiles() },
                            onOpenSavedFile = { handleOpenSavedFile(it) },
                            onDeleteSavedFile = { handleDeleteSavedFile(it) }
                        )
                    }

                    composable("app-preferences") {
                        AppPreferencesScreen(
                            settings = settings,
                            listenerEnabled = listenerEnabled,
                            batteryExempt = batteryExempt,
                            onBack = { navController.popBackStack() },
                            onUiLanguage = { viewModel.setUiLanguage(it) },
                            onTheme = { viewModel.setTheme(it) },
                            onUse24HourTime = { viewModel.setUse24HourTime(it) },
                            onOpenListenerSettings = {
                                runCatching {
                                    context.startActivity(MonitorController.listenerSettingsIntent(context))
                                }
                            },
                            onOpenBatterySettings = { openBatterySettings() }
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
                        UpdateScreen(
                            state = updateState,
                            installedVersion = viewModel.installedAppVersion(),
                            onBack = { navController.popBackStack() },
                            onCheck = { viewModel.checkForUpdates() },
                            onDownloadUpdate = { viewModel.downloadUpdate() },
                            onInstallUpdate = { viewModel.installUpdateNow() },
                            onOpenUnknownSourcesSettings = { viewModel.openUnknownSourcesSettings() },
                            onRefreshInstallPermission = { viewModel.refreshUpdateInstallPermission() },
                            onCancelDownload = { viewModel.cancelUpdateDownload() },
                            onOpenReleasesPage = { viewModel.openOfficialReleasesPage() },
                            onDismiss = { viewModel.dismissUpdate() }
                        )
                    }

                    composable("about") {
                        AboutScreen(
                            uiLanguage = settings.uiLanguage,
                            onBack = { navController.popBackStack() },
                            onOpenUpdates = { navController.navigate("update") },
                            onShareApp = {
                                shareText(
                                    context,
                                    "Sound Box India — Instant UPI payment voice alerts on your phone. 100% local, encrypted, no login required!"
                                )
                            }
                        )
                    }
                }
            }
        }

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

    verifiedBackupDialog?.let { summary ->
        VerifiedBackupDialog(
            summary = summary,
            onDismiss = { verifiedBackupDialog = null }
        )
    }

    pendingRestore?.let { (file, summary) ->
        RestoreBackupConfirmDialog(
            file = file,
            summary = summary,
            onConfirm = { targetFile ->
                viewModel.restoreEncryptedBackup(targetFile) { result ->
                    result.onSuccess { (_, imported) ->
                        Toast.makeText(
                            context,
                            "Restored $imported new payment${if (imported == 1) "" else "s"} (duplicates skipped)",
                            Toast.LENGTH_LONG
                        ).show()
                    }.onFailure {
                        Toast.makeText(
                            context,
                            "Could not restore encrypted backup on this device",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            onDismiss = { pendingRestore = null }
        )
    }

    val availableUpdate = updateState as? UpdateState.Available
    if (availableUpdate != null && dismissedUpdateTag != availableUpdate.release.versionName) {
        UpdateAvailableDialog(
            availableUpdate = availableUpdate,
            onInstallNow = {
                dismissedUpdateTag = availableUpdate.release.versionName
                navController.navigate("update")
                viewModel.downloadUpdate()
            },
            onLater = { dismissedUpdateTag = availableUpdate.release.versionName }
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
