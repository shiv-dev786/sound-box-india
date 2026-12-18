package com.soundbox.india

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.OpenableColumns
import android.view.WindowManager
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AppLockTimeout
import com.soundbox.india.core.model.ThemeMode
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.core.security.AppLockHelper
import com.soundbox.india.core.security.AppLockTimeoutPolicy
import com.soundbox.india.core.theme.ThemeManager
import com.soundbox.india.data.BackupPassphraseRequiredException
import com.soundbox.india.data.BackupRestorePayload
import com.soundbox.india.data.EncryptedBackupSummary
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.detection.AppLifecycleTracker
import com.soundbox.india.detection.MonitorController
import com.soundbox.india.detection.PaymentPopupNotifier
import com.soundbox.india.detection.PermissionStatusHelper
import com.soundbox.india.ui.AppViewModel
import com.soundbox.india.ui.BackupPassphraseCreateDialog
import com.soundbox.india.ui.BackupPassphraseUnlockDialog
import com.soundbox.india.ui.RestoreBackupConfirmDialog
import com.soundbox.india.ui.StartupUiState
import com.soundbox.india.ui.UpdateAvailableDialog
import com.soundbox.india.ui.VerifiedBackupDialog
import com.soundbox.india.ui.components.NeonBackground
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.exportCsvTransactions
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
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme
import com.soundbox.india.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val initialThemeMode = ThemeManager.init(this)
        val initialDark = ThemeManager.isDarkTheme(this, initialThemeMode)
        super.onCreate(savedInstanceState)
        pendingRoute = sanitizeInitialRoute(intent?.getStringExtra(EXTRA_INITIAL_ROUTE))
        runCatching {
            window?.setBackgroundDrawable(
                ColorDrawable(if (initialDark) 0xFF121212.toInt() else 0xFFF3F6FC.toInt())
            )
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = if (initialDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
            )
        }.onFailure { error ->
            AppLog.warn("ui", "Could not enable edge-to-edge system bars", error)
        }
        setContent {
            var retryAttempt by remember { mutableIntStateOf(0) }
            val containerAttempt = remember(retryAttempt) {
                runCatching { (application as SoundboxApp).container }
            }
            val initError = containerAttempt.exceptionOrNull()
            if (initError != null) {
                SoundboxTheme(themeMode = initialThemeMode) {
                    StartupErrorScreen(
                        message = initError.message?.takeIf { it.isNotBlank() }
                            ?: "Unable to open local storage. Your existing data is preserved.",
                        onRetry = { retryAttempt += 1 }
                    )
                }
            } else {
                val viewModel: AppViewModel = viewModel(factory = AppViewModel.factory(application))
                SoundboxRoot(
                    viewModel = viewModel,
                    requestedRoute = pendingRoute,
                    onRouteConsumed = { pendingRoute = null }
                )
            }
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

@Immutable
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
    val startupUiState by viewModel.startupUiState.collectAsStateWithLifecycle()
    val listenerEnabled by viewModel.listenerEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val rootScope = rememberCoroutineScope()

    LaunchedEffect(startupUiState) {
        if (startupUiState is StartupUiState.Loading) {
            delay(3_000L)
            viewModel.forceReadyFallback()
        }
    }

    var fullScreenIntentAllowed by remember { mutableStateOf(true) }
    var screenLockAvailable by remember { mutableStateOf(false) }
    var appUnlocked by rememberSaveable { mutableStateOf(false) }
    var lastBackgroundedElapsedMs by rememberSaveable { mutableLongStateOf(0L) }
    var appLockError by remember { mutableStateOf<String?>(null) }
    var authPromptVisible by remember { mutableStateOf(false) }
    var lastAuthPromptMs by remember { mutableLongStateOf(0L) }
    var onboardingStep by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }
    var permissionRefreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(context) {
        val (fsi, lock) = withContext(Dispatchers.IO) {
            PaymentPopupNotifier.canUseFullScreenIntent(context) to AppLockHelper.canAuthenticate(context)
        }
        fullScreenIntentAllowed = fsi
        screenLockAvailable = lock
    }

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
                    if (authPromptVisible && now - lastAuthPromptMs > 15_000L) {
                        authPromptVisible = false
                    }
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
                    permissionRefreshTick += 1
                    rootScope.launch {
                        val (fsi, lock) = withContext(Dispatchers.IO) {
                            PaymentPopupNotifier.canUseFullScreenIntent(context) to
                                AppLockHelper.canAuthenticate(context)
                        }
                        fullScreenIntentAllowed = fsi
                        screenLockAvailable = lock
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    val changingConfig = activity?.isChangingConfigurations == true
                    if (!changingConfig && !settings.appLockEnabled) {
                        authPromptVisible = false
                    }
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

    fun requestPostNotificationsPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        viewModel.markNotificationPermissionAsked()
        runCatching {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }.onFailure { error ->
            AppLog.warn("ui", "Notification permission prompt unavailable", error)
        }
    }

    LaunchedEffect(bootstrapped, settings.appLockEnabled) {
        screenLockAvailable = withContext(Dispatchers.IO) { AppLockHelper.canAuthenticate(context) }
    }

    LaunchedEffect(activity, settings.screenPrivacyEnabled, settings.appLockEnabled, appUnlocked) {
        val act = activity ?: return@LaunchedEffect
        val enforceSecure = settings.screenPrivacyEnabled || (settings.appLockEnabled && !appUnlocked)
        withContext(Dispatchers.Main.immediate) {
            val window = act.window ?: return@withContext
            if (enforceSecure) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    val resolvedRootDark = when (settings.theme) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    LaunchedEffect(resolvedRootDark, bootstrapped, settings.onboardingComplete, onboardingStep) {
        val act = activity ?: return@LaunchedEffect
        withContext(Dispatchers.Main.immediate) {
            runCatching {
                act.window?.setBackgroundDrawable(
                    ColorDrawable(if (resolvedRootDark) 0xFF121212.toInt() else 0xFFF3F6FC.toInt())
                )
                if (bootstrapped && !settings.onboardingComplete) {
                    act.enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = if (resolvedRootDark || onboardingStep == OnboardingStep.WELCOME) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        }
                    )
                } else if (!bootstrapped || startupUiState is StartupUiState.Error || (settings.appLockEnabled && !appUnlocked)) {
                    act.enableEdgeToEdge(
                        statusBarStyle = if (resolvedRootDark || !bootstrapped) {
                            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                        },
                        navigationBarStyle = if (resolvedRootDark || !bootstrapped) {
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
        settings.smsMode
    ) {
        PermissionStatusHelper.snapshot(
            context = context,
            activity = activity,
            notificationAskedOnce = settings.notificationPermissionAskedOnce,
            smsModeEnabled = settings.smsMode
        )
    }

    SoundboxTheme(themeMode = settings.theme) {
        val palette = SoundboxTheme.colors
        NeonBackground {
            when {
                startupUiState is StartupUiState.Error -> StartupErrorScreen(
                    message = (startupUiState as StartupUiState.Error).message,
                    onRetry = { viewModel.retryStartup() }
                )

                !bootstrapped || startupUiState is StartupUiState.Loading -> BrandedStartupLoadingScreen()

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
internal fun BrandedStartupLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("startup_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NavyDeep,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.size(80.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_logo),
                    contentDescription = "Sound Box India icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = "Sound Box India",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFF6C343)
            )
            Text(
                text = "100% Offline • Local Payment Ledger",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA7F3D0),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            CircularProgressIndicator(
                color = Color(0xFF22C55E),
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
internal fun StartupErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    val palette = SoundboxTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("startup_error_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(28.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "Startup error",
                tint = palette.saffron,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "Unable to Open Sound Box India",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
            SaffronButton(
                text = "Retry",
                onClick = onRetry,
                modifier = Modifier.testTag("startup_retry_button")
            )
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
    val listenerEnabled by viewModel.listenerEnabled.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val startupWarnings by viewModel.startupWarnings.collectAsStateWithLifecycle()
    val activePopup by viewModel.activePopup.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI

    var selectedTxId by rememberSaveable { mutableStateOf<Long?>(null) }
    var verifiedBackupDialog by remember { mutableStateOf<EncryptedBackupSummary?>(null) }
    var pendingRestore by remember { mutableStateOf<Pair<SavedLocalFile, BackupRestorePayload>?>(null) }
    var showCreatePortablePassphraseDialog by remember { mutableStateOf(false) }
    var pendingPortablePassphrase by remember { mutableStateOf<CharArray?>(null) }
    var pendingPassphraseUnlock by remember { mutableStateOf<Triple<Uri, String, Boolean>?>(null) }
    var passphraseUnlockError by remember { mutableStateOf<String?>(null) }
    var dismissedUpdateTag by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            pendingPortablePassphrase?.fill('\u0000')
            pendingPortablePassphrase = null
        }
    }

    fun resolveDisplayName(uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "selected_backup.sbx"
    }

    val exportPortableBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val passphrase = pendingPortablePassphrase
        pendingPortablePassphrase = null
        if (uri == null || passphrase == null) {
            passphrase?.fill('\u0000')
            return@rememberLauncherForActivityResult
        }
        viewModel.exportPortableBackupToUri(uri, passphrase) { result ->
            result.onSuccess {
                Toast.makeText(
                    context,
                    "Portable encrypted backup (.sbx) saved ✓",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    err.message ?: "Could not export portable backup",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val importBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val (fileName, result) = withContext(Dispatchers.IO) {
                val resolvedName = resolveDisplayName(uri)
                resolvedName to LocalStorageManager.readBackupFromUri(
                    context = context,
                    uri = uri,
                    fileName = resolvedName
                )
            }
            result.onSuccess { payload ->
                pendingRestore = SavedLocalFile(
                    id = uri.toString(),
                    name = fileName,
                    uri = uri,
                    sizeBytes = 0L,
                    modifiedMs = System.currentTimeMillis(),
                    mimeType = "application/octet-stream"
                ) to payload
            }.onFailure { err ->
                if (err is BackupPassphraseRequiredException) {
                    passphraseUnlockError = null
                    pendingPassphraseUnlock = Triple(uri, fileName, true)
                } else {
                    Toast.makeText(
                        context,
                        err.message ?: "Selected backup file is corrupted or unsupported",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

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
                LocalStorageManager.readBackupFromUri(
                    context = context,
                    uri = file.uri,
                    fileName = file.name,
                    fallbackModifiedMs = file.modifiedMs
                )
            }
            result.onSuccess { payload ->
                pendingRestore = file to payload
            }.onFailure { err ->
                if (err is BackupPassphraseRequiredException) {
                    passphraseUnlockError = null
                    pendingPassphraseUnlock = Triple(file.uri, file.name, true)
                } else {
                    Toast.makeText(
                        context,
                        err.message ?: "Encrypted backup could not be verified on this device",
                        Toast.LENGTH_LONG
                    ).show()
                }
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
        } else if (LocalStorageManager.isRestoreBackupFile(file.name)) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    LocalStorageManager.verifyEncryptedBackup(context, file)
                }
                result.onSuccess { summary -> verifiedBackupDialog = summary }
                    .onFailure { err ->
                        if (err is BackupPassphraseRequiredException) {
                            passphraseUnlockError = null
                            pendingPassphraseUnlock = Triple(file.uri, file.name, false)
                        } else {
                            Toast.makeText(
                                context,
                                err.message ?: "Encrypted backup could not be verified on this device",
                                Toast.LENGTH_LONG
                            ).show()
                        }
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

    fun handleExportCsvTransactions(list: List<com.soundbox.india.core.model.Transaction>) {
        scope.launch {
            exportCsvTransactions(
                context = context,
                transactions = list,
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
                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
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
                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                        val savedFiles by viewModel.savedFiles.collectAsStateWithLifecycle()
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
                            onShareCsv = { handleExportCsvTransactions(it) },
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
                        val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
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
                            onOpenAbout = { navController.navigate("about") },
                            onSelectTheme = { viewModel.setTheme(it) },
                            networkStatus = networkStatus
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
                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                        val savedFiles by viewModel.savedFiles.collectAsStateWithLifecycle()
                        ReportsScreen(
                            transactions = transactions,
                            savedFiles = savedFiles,
                            shopName = settings.shopName.ifBlank { settings.profileName },
                            uiLanguage = settings.uiLanguage,
                            use24HourTime = settings.use24HourTime,
                            onExportPdf = { label, list -> handleExportPdf(label, list) },
                            onExportCsv = { handleExportCsvTransactions(it) },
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
                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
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
                        val listenerConnected by viewModel.listenerConnected.collectAsStateWithLifecycle()
                        val monitorServiceRunning by viewModel.monitorServiceRunning.collectAsStateWithLifecycle()
                        val batteryExempt by viewModel.batteryExempt.collectAsStateWithLifecycle()
                        val lastEvent by viewModel.lastEvent.collectAsStateWithLifecycle()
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
                        val audioOutput by viewModel.audioOutput.collectAsStateWithLifecycle()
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
                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                        val savedFiles by viewModel.savedFiles.collectAsStateWithLifecycle()
                        val storageSizeLabel by viewModel.storageSizeLabel.collectAsStateWithLifecycle()
                        val storageBreakdown by viewModel.storageBreakdown.collectAsStateWithLifecycle()
                        val encryptionStatus by viewModel.encryptionStatus.collectAsStateWithLifecycle()
                        val offlineVoiceStatus by viewModel.offlineVoiceStatus.collectAsStateWithLifecycle()
                        val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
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
                            onResetApp = { viewModel.resetEverything() },
                            encryptionStatus = encryptionStatus,
                            storageBreakdown = storageBreakdown,
                            networkStatus = networkStatus,
                            offlineVoiceStatus = offlineVoiceStatus,
                            onToggleScreenPrivacy = { viewModel.setScreenPrivacyEnabled(it) },
                            onToggleHideLockscreenAmounts = { viewModel.setHideLockscreenAmounts(it) },
                            onToggleOfflineModeOnly = { viewModel.setOfflineModeOnly(it) },
                            onClearCache = {
                                viewModel.clearCache { removed ->
                                    Toast.makeText(
                                        context,
                                        "Cleared cache ($removed temporary files removed)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onClearDownloadedUpdates = {
                                viewModel.clearDownloadedUpdates { removed ->
                                    Toast.makeText(
                                        context,
                                        if (removed > 0) "Removed $removed legacy update file(s)" else "No legacy update cache files found",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }
                    composable("privacy-security") { privacyComposable() }
                    composable("privacy") { privacyComposable() }

                    composable("backup-restore") {
                        val transactions by viewModel.transactions.collectAsStateWithLifecycle()
                        val savedFiles by viewModel.savedFiles.collectAsStateWithLifecycle()
                        val storageSizeLabel by viewModel.storageSizeLabel.collectAsStateWithLifecycle()
                        val storageBreakdown by viewModel.storageBreakdown.collectAsStateWithLifecycle()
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
                            onExportCsvAll = { handleExportCsvTransactions(it) },
                            onRefreshSavedFiles = { viewModel.refreshSavedFiles() },
                            onOpenSavedFile = { handleOpenSavedFile(it) },
                            onDeleteSavedFile = { handleDeleteSavedFile(it) },
                            storageBreakdown = storageBreakdown,
                            onExportPortableBackup = { showCreatePortablePassphraseDialog = true },
                            onImportBackupFromPicker = {
                                runCatching {
                                    importBackupLauncher.launch(arrayOf("*/*"))
                                }.onFailure {
                                    Toast.makeText(context, "Could not open file picker", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onClearCache = {
                                viewModel.clearCache { removed ->
                                    Toast.makeText(
                                        context,
                                        "Cleared cache ($removed temporary files removed)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onClearDownloadedUpdates = {
                                viewModel.clearDownloadedUpdates { removed ->
                                    Toast.makeText(
                                        context,
                                        if (removed > 0) "Removed $removed legacy update file(s)" else "No legacy update cache files found",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    }

                    composable("app-preferences") {
                        val batteryExempt by viewModel.batteryExempt.collectAsStateWithLifecycle()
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
                        val customApps by viewModel.customApps.collectAsStateWithLifecycle()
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
                        val ttsVoices by viewModel.ttsVoices.collectAsStateWithLifecycle()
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
                        val staff by viewModel.staff.collectAsStateWithLifecycle()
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
                        val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
                        UpdateScreen(
                            state = updateState,
                            installedVersion = viewModel.installedAppVersion(),
                            onBack = { navController.popBackStack() },
                            onCheck = { viewModel.checkForUpdates() },
                            onStartDownload = { viewModel.startDownloadUpdate(it) },
                            onCancelDownload = { viewModel.cancelUpdateDownload() },
                            onInstallApk = { viewModel.installReadyApk(it) },
                            onOpenReleasesPage = { viewModel.openOfficialReleasesPage() },
                            onDismiss = { viewModel.dismissUpdate() },
                            networkStatus = networkStatus,
                            offlineModeOnly = settings.offlineModeOnly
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

    if (showCreatePortablePassphraseDialog) {
        BackupPassphraseCreateDialog(
            onConfirm = { chars ->
                showCreatePortablePassphraseDialog = false
                pendingPortablePassphrase?.fill('\u0000')
                pendingPortablePassphrase = chars
                val suggestedName = "SoundBoxIndia_Backup_${Formatters.dayKey(System.currentTimeMillis())}.sbx"
                runCatching {
                    exportPortableBackupLauncher.launch(suggestedName)
                }.onFailure {
                    pendingPortablePassphrase?.fill('\u0000')
                    pendingPortablePassphrase = null
                    Toast.makeText(context, "Could not open save dialog", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showCreatePortablePassphraseDialog = false }
        )
    }

    pendingPassphraseUnlock?.let { (uri, fileName, forRestore) ->
        BackupPassphraseUnlockDialog(
            fileName = fileName,
            errorMessage = passphraseUnlockError,
            onUnlock = { passphrase ->
                scope.launch {
                    val result = try {
                        withContext(Dispatchers.IO) {
                            LocalStorageManager.readBackupFromUri(
                                context = context,
                                uri = uri,
                                fileName = fileName,
                                passphrase = passphrase
                            )
                        }
                    } finally {
                        passphrase.fill('\u0000')
                    }
                    result.onSuccess { payload ->
                        passphraseUnlockError = null
                        pendingPassphraseUnlock = null
                        if (forRestore) {
                            pendingRestore = SavedLocalFile(
                                id = uri.toString(),
                                name = fileName,
                                uri = uri,
                                sizeBytes = 0L,
                                modifiedMs = System.currentTimeMillis(),
                                mimeType = "application/octet-stream"
                            ) to payload
                        } else {
                            verifiedBackupDialog = payload.summary
                        }
                    }.onFailure { err ->
                        passphraseUnlockError = err.message ?: "Incorrect backup passphrase or corrupted backup file"
                    }
                }
            },
            onDismiss = {
                passphraseUnlockError = null
                pendingPassphraseUnlock = null
            }
        )
    }

    pendingRestore?.let { (file, payload) ->
        RestoreBackupConfirmDialog(
            file = file,
            summary = payload.summary,
            onConfirm = { _ ->
                viewModel.restoreBackupPayload(payload) { result ->
                    result.onSuccess { (_, counts) ->
                        Toast.makeText(
                            context,
                            "Restored ${counts.added} new payment${if (counts.added == 1) "" else "s"} (${counts.skippedDuplicates} duplicate${if (counts.skippedDuplicates == 1) "" else "s"} skipped)",
                            Toast.LENGTH_LONG
                        ).show()
                    }.onFailure { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "Could not restore encrypted backup on this device",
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
                viewModel.openOfficialReleasesPage()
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
