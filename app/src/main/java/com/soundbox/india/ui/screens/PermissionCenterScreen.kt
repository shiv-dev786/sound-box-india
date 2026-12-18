package com.soundbox.india.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.soundbox.india.R
import com.soundbox.india.detection.DeviceCompatibilityHelper
import com.soundbox.india.detection.PermissionCenterSnapshot
import com.soundbox.india.detection.PermissionState
import com.soundbox.india.detection.PermissionStatusHelper
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.DevanagariFontFamily
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SoundboxTheme

/**
 * Unified Permission Center ("ऐप को तैयार करें") used both at the end of onboarding
 * and inside Settings > Permission Center.
 * Evaluates real Android permissions honestly, explains why each permission is needed before
 * opening official OS dialogs/settings, handles Granted/Denied/Permanently Denied/Unavailable,
 * and never blocks entry into the Home Dashboard.
 */
@Composable
fun PermissionCenterScreen(
    snapshot: PermissionCenterSnapshot,
    isOnboarding: Boolean,
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onToggleSmsNotificationBackup: (Boolean) -> Unit,
    onRequestPostNotifications: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onContinueToDashboard: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Top Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("permission_center_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isOnboarding) {
                                stringResource(R.string.perm_center_title)
                            } else {
                                "Permission Center"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(2.dp))
                        TricolorAccentBar()
                    }
                    if (isOnboarding) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "2 / 2",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding()
                    .testTag("permission_center_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "perm_subtitle") {
                    Text(
                        text = stringResource(R.string.perm_center_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = DevanagariFontFamily,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }

                // A. Notification Access Card
                item(key = "perm_notification_access") {
                    PermissionCard(
                        icon = Icons.Filled.NotificationsActive,
                        iconTint = palette.emerald,
                        iconBg = palette.emeraldSoft,
                        title = "Notification Access",
                        purpose = "Supported UPI payment notifications (PhonePe, GPay, Paytm, BHIM) पढ़ने और तुरंत आवाज़ में बोलने के लिए।",
                        state = snapshot.notificationAccess,
                        ctaText = if (snapshot.notificationAccess == PermissionState.GRANTED) {
                            "Notification Access Settings"
                        } else {
                            stringResource(R.string.perm_notif_access_cta)
                        },
                        ctaPrimary = snapshot.notificationAccess != PermissionState.GRANTED,
                        onActionClick = onOpenNotificationAccess,
                        testTag = "perm_notification_access_card",
                        buttonTestTag = "perm_notification_access_button"
                    )
                }

                // B. Policy-Safe Bank SMS Notification Backup Card (via Notification Access, zero READ_SMS)
                item(key = "perm_sms") {
                    GlassCard(
                        contentPadding = 16.dp,
                        modifier = Modifier.testTag("perm_sms_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.infoBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sms,
                                        contentDescription = null,
                                        tint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "Bank SMS Notification Backup",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                }
                                PermissionStatusChip(
                                    state = if (snapshot.smsNotificationBackupEnabled) {
                                        PermissionState.GRANTED
                                    } else {
                                        PermissionState.UNAVAILABLE
                                    },
                                    grantedLabel = "Active",
                                    deniedLabel = "Off",
                                    unavailableLabel = "Off",
                                    testTag = "perm_sms_status"
                                )
                            }

                            Text(
                                text = "न्यूनतम-अनुमति डिज़ाइन: ऐप कभी READ_SMS अनुमति नहीं मांगता। जब यह विकल्प चालू हो और Notification Access सक्रिय हो, तो बैंक क्रेडिट SMS अलर्ट भी सुरक्षित रूप से बोले जा सकते हैं।",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = DevanagariFontFamily,
                                color = palette.textSecondary
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceMuted)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "Bank SMS Alerts (Notification-Based)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (snapshot.smsNotificationBackupEnabled) {
                                            "Notification Access से बैंक अलर्ट सक्रिय हैं"
                                        } else {
                                            "SMS नोटिफिकेशन द्वारा पेमेंट पहचान चालू करें"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = DevanagariFontFamily,
                                        color = palette.textSecondary
                                    )
                                }
                                Box(Modifier.testTag("perm_sms_backup_switch")) {
                                    NeonSwitch(
                                        checked = snapshot.smsNotificationBackupEnabled,
                                        onCheckedChange = onToggleSmsNotificationBackup
                                    )
                                }
                            }
                        }
                    }
                }

                // C. Other Permissions (Notification Alerts + Battery Optimization)
                item(key = "perm_other") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionCard(
                            icon = Icons.Filled.Notifications,
                            iconTint = palette.saffron,
                            iconBg = palette.saffronSoft,
                            title = "Alert Notifications (Android 13+)",
                            purpose = "पेमेंट मॉनिटर सर्विस और तुरंत पेमेंट रसीद पॉप-अप दिखाने के लिए।",
                            state = snapshot.postNotifications,
                            ctaText = when (snapshot.postNotifications) {
                                PermissionState.GRANTED -> "Notification Settings"
                                PermissionState.PERMANENTLY_DENIED -> stringResource(R.string.perm_open_settings)
                                else -> stringResource(R.string.perm_post_notif_cta)
                            },
                            ctaPrimary = snapshot.postNotifications == PermissionState.DENIED,
                            onActionClick = {
                                when (snapshot.postNotifications) {
                                    PermissionState.PERMANENTLY_DENIED -> onOpenAppSettings()
                                    PermissionState.GRANTED -> onOpenAppSettings()
                                    else -> onRequestPostNotifications()
                                }
                            },
                            testTag = "perm_post_notifications_card",
                            buttonTestTag = "perm_post_notifications_button"
                        )

                        PermissionCard(
                            icon = Icons.Filled.BatteryChargingFull,
                            iconTint = if (snapshot.batteryUnrestricted) palette.emeraldBright else palette.saffron,
                            iconBg = if (snapshot.batteryUnrestricted) palette.emeraldSoft else palette.saffronSoft,
                            title = "Battery Optimization",
                            purpose = "फ़ोन स्क्रीन बंद होने पर भी आवाज़ घोषणा को बिना रुके चलाने के लिए 'Unrestricted' चुनें।",
                            state = if (snapshot.batteryUnrestricted) PermissionState.GRANTED else PermissionState.DENIED,
                            grantedLabel = "Unrestricted",
                            deniedLabel = "Standard",
                            ctaText = "Battery Settings",
                            ctaPrimary = false,
                            onActionClick = onOpenBatterySettings,
                            testTag = "perm_battery_card",
                            buttonTestTag = "perm_battery_button"
                        )

                        val context = LocalContext.current
                        val (brandTitle, brandInstructions) = remember { DeviceCompatibilityHelper.getManufacturerInstructions() }
                        val autostartIntent = remember { DeviceCompatibilityHelper.getManufacturerAutostartIntent(context) }

                        GlassCard(contentPadding = 16.dp, modifier = Modifier.testTag("perm_manufacturer_card")) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.saffronSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Settings,
                                            contentDescription = null,
                                            tint = palette.saffron,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = "Background Execution ($brandTitle)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Manufacturer Optimization",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                }

                                Text(
                                    text = brandInstructions,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = DevanagariFontFamily,
                                    color = palette.textSecondary
                                )

                                if (autostartIntent != null) {
                                    NeonButton(
                                        text = "Open Autostart / Battery Settings",
                                        onClick = { runCatching { context.startActivity(autostartIntent) } },
                                        containerColor = palette.primaryAction,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("perm_manufacturer_autostart_button")
                                    )
                                } else {
                                    NeonOutlineButton(
                                        text = "App Info Settings",
                                        onClick = onOpenAppSettings,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("perm_manufacturer_settings_button")
                                    )
                                }
                            }
                        }
                    }
                }

                if (isOnboarding) {
                    item(key = "perm_finish_cta") {
                        Spacer(Modifier.height(4.dp))
                        NeonButton(
                            text = stringResource(R.string.perm_go_dashboard),
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            containerColor = palette.emerald,
                            onClick = onContinueToDashboard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("permission_center_continue_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    purpose: String,
    state: PermissionState,
    ctaText: String,
    ctaPrimary: Boolean,
    onActionClick: () -> Unit,
    testTag: String,
    buttonTestTag: String,
    grantedLabel: String = "Granted",
    deniedLabel: String = "Denied"
) {
    val palette = SoundboxTheme.colors
    GlassCard(
        contentPadding = 16.dp,
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                PermissionStatusChip(
                    state = state,
                    grantedLabel = grantedLabel,
                    deniedLabel = deniedLabel
                )
            }

            Text(
                text = purpose,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = DevanagariFontFamily,
                color = palette.textSecondary
            )

            if (ctaPrimary) {
                NeonButton(
                    text = ctaText,
                    onClick = onActionClick,
                    containerColor = palette.emerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(buttonTestTag)
                )
            } else {
                NeonOutlineButton(
                    text = ctaText,
                    onClick = onActionClick,
                    tint = if (state == PermissionState.PERMANENTLY_DENIED) palette.saffron else palette.headerIconTint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(buttonTestTag)
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusChip(
    state: PermissionState,
    grantedLabel: String = "Granted",
    deniedLabel: String = "Denied",
    unavailableLabel: String = "Unavailable",
    testTag: String? = null
) {
    val palette = SoundboxTheme.colors
    val (label, bg, border, fg) = when (state) {
        PermissionState.GRANTED -> Quad(
            grantedLabel,
            palette.emeraldSoft,
            palette.emeraldBorder,
            palette.emerald
        )
        PermissionState.DENIED -> Quad(
            deniedLabel,
            palette.saffronSoft,
            palette.saffronBorder,
            palette.saffron
        )
        PermissionState.PERMANENTLY_DENIED -> Quad(
            "Permanently Denied",
            palette.dangerSoft,
            palette.dangerBorder,
            palette.danger
        )
        PermissionState.UNAVAILABLE -> Quad(
            unavailableLabel,
            palette.surfaceMuted,
            palette.cardBorder,
            palette.textSecondary
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun rememberPermissionSnapshot(
    notificationAskedOnce: Boolean,
    smsModeEnabled: Boolean
): PermissionCenterSnapshot {
    val context = LocalContext.current
    val activity = context as? Activity
    return PermissionStatusHelper.snapshot(
        context = context,
        activity = activity,
        notificationAskedOnce = notificationAskedOnce,
        smsModeEnabled = smsModeEnabled
    )
}
