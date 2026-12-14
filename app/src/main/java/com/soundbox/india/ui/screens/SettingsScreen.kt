package com.soundbox.india.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.R
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AnnouncementBlock
import com.soundbox.india.core.model.AnnouncementPreset
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PopupAutoDismiss
import com.soundbox.india.core.model.VoiceGender
import com.soundbox.india.core.security.SecurityAuditReport
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.ui.components.ConfirmDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.components.SectionLabel
import com.soundbox.india.ui.components.StatusDot
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.CardWhite
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldBright
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.OffWhiteBg
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronBorder
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SaffronSoft
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary
import com.soundbox.india.ui.theme.SurfaceMuted
import com.soundbox.india.update.UpdateState
import kotlinx.coroutines.launch

private const val SETTINGS_TEST_DEBOUNCE_MS = 1_000L

private enum class SettingsAnchor(val label: String, val itemIndex: Int) {
    STATUS("Status", 2),
    PERMISSIONS("Permissions", 3),
    VOICE("Voice & Alerts", 4),
    SECURITY("Security", 5),
    STORAGE("Storage & Updates", 6)
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    listenerEnabled: Boolean,
    listenerConnected: Boolean,
    monitorServiceRunning: Boolean,
    smsPermissionGranted: Boolean,
    smsPermissionDeniedMessage: String?,
    batteryExempt: Boolean,
    fullScreenIntentAllowed: Boolean,
    audioOutput: String,
    lastEvent: String?,
    transactionCount: Int,
    storageSizeLabel: String,
    savedFiles: List<SavedLocalFile>,
    updateState: UpdateState,
    securityAudit: SecurityAuditReport,
    onBack: () -> Unit,
    onEnableMonitoring: () -> Unit,
    onTestSound: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onToggleBankSms: (Boolean) -> Unit,
    onOpenSmsAppSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfoSettings: () -> Unit,
    onToggleAnnouncementSound: (Boolean) -> Unit,
    onToggleFullScreenPopup: (Boolean) -> Unit,
    onSelectPopupAutoDismiss: (PopupAutoDismiss) -> Unit,
    onOpenFullScreenIntentSettings: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleUltraLoudMode: (Boolean) -> Unit,
    onLanguageSelect: (Language) -> Unit,
    onVoiceGenderSelect: (VoiceGender) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSelectPreset: (AnnouncementPreset) -> Unit,
    onToggleBlock: (AnnouncementBlock, Boolean) -> Unit,
    onMoveBlockUp: (AnnouncementBlock) -> Unit,
    onMoveBlockDown: (AnnouncementBlock) -> Unit,
    onSaveShopName: (String) -> Unit,
    onSaveThankYou: (String) -> Unit,
    onOpenApps: () -> Unit,
    onOpenCustomTemplates: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onShareAnonymousUsage: (Boolean) -> Unit,
    onPersonalisedExperience: (Boolean) -> Unit,
    onDeviceOnlyBackup: (Boolean) -> Unit,
    onBackupNow: () -> Unit,
    onRefreshSavedFiles: () -> Unit,
    onOpenSavedFile: (SavedLocalFile) -> Unit,
    onDeleteSavedFile: (SavedLocalFile) -> Unit,
    onClearTransactionHistory: () -> Unit,
    onClearAlertHistory: () -> Unit,
    onResetApp: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenReleasesPage: () -> Unit,
    onShareApp: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var activeAnchor by remember { mutableStateOf(SettingsAnchor.STATUS) }

    var confirmClearTx by remember { mutableStateOf(false) }
    var confirmClearAlerts by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    var lastTestClickMs by remember { mutableLongStateOf(0L) }
    val debouncedTestSound: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTestClickMs >= SETTINGS_TEST_DEBOUNCE_MS) {
            lastTestClickMs = now
            onTestSound()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Index 0: Deep Navy Settings Header
        item(key = "settings_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = Color.White
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.width(8.dp))
                            TricolorAccentBar()
                        }
                        Text(
                            text = "सेटिंग्स • स्टेटस, परमिशन, आवाज़, सुरक्षा व स्टोरेज",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(42.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_logo),
                            contentDescription = "Sound Box India icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Index 1: Quick Jump Section Chips
        item(key = "settings_jump_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SettingsAnchor.entries, key = { it.name }) { anchor ->
                    val selected = activeAnchor == anchor
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) NavyDeep else CardWhite,
                        border = BorderStroke(1.dp, if (selected) NavyDeep else CardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                activeAnchor = anchor
                                scope.launch { listState.animateScrollToItem(anchor.itemIndex) }
                            }
                            .testTag("settings_chip_${anchor.name.lowercase()}")
                    ) {
                        Text(
                            text = anchor.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else SlatePrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Index 2: Section 1 — Sound Box Status & Background Service
        item(key = "settings_section_status") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel(
                    "Sound Box Status & Background Service",
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                SettingsStatusCard(
                    settings = settings,
                    listenerEnabled = listenerEnabled,
                    listenerConnected = listenerConnected,
                    monitorServiceRunning = monitorServiceRunning,
                    smsActive = settings.smsMode && smsPermissionGranted,
                    audioOutput = audioOutput,
                    lastEvent = lastEvent,
                    onEnableMonitoring = onEnableMonitoring,
                    onTestSound = debouncedTestSound
                )
            }
        }

        // Index 3: Section 2 — Permissions & Battery
        item(key = "settings_section_permissions") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel(
                    "Permissions & Battery",
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                SettingsPermissionsCard(
                    settings = settings,
                    listenerEnabled = listenerEnabled,
                    smsPermissionGranted = smsPermissionGranted,
                    smsPermissionDeniedMessage = smsPermissionDeniedMessage,
                    batteryExempt = batteryExempt,
                    onOpenListenerSettings = onOpenListenerSettings,
                    onToggleBankSms = onToggleBankSms,
                    onOpenSmsAppSettings = onOpenSmsAppSettings,
                    onOpenBatterySettings = onOpenBatterySettings,
                    onOpenAppInfoSettings = onOpenAppInfoSettings
                )
            }
        }

        // Index 4: Section 3 — Alert & Voice Settings
        item(key = "settings_section_voice") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel(
                    "Alert & Voice Settings",
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                SettingsAlertAndVoiceSection(
                    settings = settings,
                    fullScreenIntentAllowed = fullScreenIntentAllowed,
                    onToggleAnnouncementSound = onToggleAnnouncementSound,
                    onToggleFullScreenPopup = onToggleFullScreenPopup,
                    onSelectPopupAutoDismiss = onSelectPopupAutoDismiss,
                    onOpenFullScreenIntentSettings = onOpenFullScreenIntentSettings,
                    onVolumeChange = onVolumeChange,
                    onToggleUltraLoudMode = onToggleUltraLoudMode,
                    onLanguageSelect = onLanguageSelect,
                    onVoiceGenderSelect = onVoiceGenderSelect,
                    onSpeechRateChange = onSpeechRateChange,
                    onSelectPreset = onSelectPreset,
                    onToggleBlock = onToggleBlock,
                    onMoveBlockUp = onMoveBlockUp,
                    onMoveBlockDown = onMoveBlockDown,
                    onSaveShopName = onSaveShopName,
                    onSaveThankYou = onSaveThankYou,
                    onTestSound = debouncedTestSound,
                    onOpenApps = onOpenApps,
                    onOpenCustomTemplates = onOpenCustomTemplates
                )
            }
        }

        // Index 5: Section 4 — Security & Encryption
        item(key = "settings_section_security") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel(
                    "Security & Encryption",
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                SettingsSecuritySection(
                    settings = settings,
                    securityAudit = securityAudit,
                    onToggleAppLock = onToggleAppLock,
                    onShareAnonymousUsage = onShareAnonymousUsage,
                    onPersonalisedExperience = onPersonalisedExperience,
                    onDeviceOnlyBackup = onDeviceOnlyBackup,
                    onShowPrivacyPolicy = { showPolicyDialog = true }
                )
            }
        }

        // Index 6: Section 5 — Local Storage, Files & Updates
        item(key = "settings_section_storage") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel(
                    "Local Storage, Files & Updates",
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                SettingsStorageAndUpdatesSection(
                    transactionCount = transactionCount,
                    storageSizeLabel = storageSizeLabel,
                    savedFiles = savedFiles,
                    updateState = updateState,
                    onBackupNow = onBackupNow,
                    onRefreshSavedFiles = onRefreshSavedFiles,
                    onOpenSavedFile = onOpenSavedFile,
                    onDeleteSavedFile = onDeleteSavedFile,
                    onRequestClearTransactions = { confirmClearTx = true },
                    onRequestClearAlerts = { confirmClearAlerts = true },
                    onRequestResetApp = { confirmReset = true },
                    onCheckForUpdates = onCheckForUpdates,
                    onOpenReleasesPage = onOpenReleasesPage,
                    onShowTerms = { showTermsDialog = true },
                    onShareApp = onShareApp
                )
            }
        }
    }

    if (confirmClearTx) {
        ConfirmDialog(
            title = "Clear transaction history?",
            message = "This permanently removes all $transactionCount stored payments from this device. Your settings remain intact.",
            confirmLabel = "Clear",
            onConfirm = onClearTransactionHistory,
            onDismiss = { confirmClearTx = false }
        )
    }

    if (confirmClearAlerts) {
        ConfirmDialog(
            title = "Delete alert logs?",
            message = "Clears recent alert session logs and test timestamps without resetting your voice or shop settings.",
            confirmLabel = "Delete",
            onConfirm = onClearAlertHistory,
            onDismiss = { confirmClearAlerts = false }
        )
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset app data?",
            message = "Payment history, custom apps, and settings on this device will be reset.",
            confirmLabel = "Reset",
            onConfirm = onResetApp,
            onDismiss = { confirmReset = false }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            containerColor = CardWhite,
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold, color = SlatePrimary) },
            text = {
                Text(
                    text = "Sound Box India operates 100% locally on your device. No login, bank credentials, or cloud accounts are used. Payment notifications and optional Bank SMS alerts are parsed strictly in memory and stored locally with AES-256 Android Keystore encryption.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = false }) {
                    Text("Got it", color = NavyDeep, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = CardWhite,
            title = { Text("Terms of Use", fontWeight = FontWeight.Bold, color = SlatePrimary) },
            text = {
                Text(
                    text = "Spoken alerts are generated locally from your phone's UPI app notifications (or opt-in bank credit SMS) for convenience only and are not bank-verified payment confirmations. Always confirm settlement inside your official bank or UPI app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Close", color = NavyDeep, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SettingsStatusCard(
    settings: AppSettings,
    listenerEnabled: Boolean,
    listenerConnected: Boolean,
    monitorServiceRunning: Boolean,
    smsActive: Boolean,
    audioOutput: String,
    lastEvent: String?,
    onEnableMonitoring: () -> Unit,
    onTestSound: () -> Unit
) {
    val active = (listenerEnabled || smsActive) && settings.alertsEnabled && !settings.muted
    val reconnecting = listenerEnabled && settings.alertsEnabled && !listenerConnected

    GlassCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Sound Box Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
                Text(
                    text = "साउंड बॉक्स व बैकग्राउंड सर्विस स्थिति",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (active && !reconnecting) EmeraldSoft else SaffronSoft,
                border = BorderStroke(1.dp, if (active && !reconnecting) EmeraldBorder else SaffronBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusDot(
                        active = active && !reconnecting,
                        activeColor = EmeraldBright,
                        inactiveColor = SaffronOrange
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            reconnecting -> "Reconnecting"
                            active -> "Active • चालू है"
                            !listenerEnabled && !smsActive -> "Setup Needed"
                            else -> "Muted • बंद है"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active && !reconnecting) EmeraldGreen else SaffronOrange
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(Modifier.height(10.dp))

        StatusInfoRow(
            label = "Notification Listener",
            value = when {
                listenerEnabled && listenerConnected -> "Connected ✓"
                listenerEnabled -> "Reconnecting..."
                else -> "Not Enabled"
            },
            positive = listenerEnabled && listenerConnected
        )
        Spacer(Modifier.height(6.dp))
        StatusInfoRow(
            label = "Background Service",
            value = if (monitorServiceRunning) "Running ✓" else "Standby",
            positive = monitorServiceRunning
        )
        Spacer(Modifier.height(6.dp))
        StatusInfoRow(
            label = "Audio Output",
            value = audioOutput,
            positive = true
        )
        if (!lastEvent.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Last event: $lastEvent",
                style = MaterialTheme.typography.labelSmall,
                color = SlateSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        SaffronButton(
            text = "Test Announcement (₹500)",
            onClick = onTestSound,
            icon = Icons.Filled.PlayArrow,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_test_sound_button")
        )

        if (!listenerEnabled || reconnecting || !monitorServiceRunning) {
            Spacer(Modifier.height(8.dp))
            NeonOutlineButton(
                text = if (!listenerEnabled) "Enable Notification Access" else "Start / Reconnect Background Service",
                onClick = onEnableMonitoring,
                tint = NavyDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_enable_service_button")
            )
        }

        if (settings.lastTestedAt > 0L) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Last tested: ${Formatters.dateTime(settings.lastTestedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = SlateSecondary
            )
        }
    }
}

@Composable
private fun StatusInfoRow(label: String, value: String, positive: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SlateSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (positive) EmeraldGreen else SaffronOrange
        )
    }
}

@Composable
private fun SettingsPermissionsCard(
    settings: AppSettings,
    listenerEnabled: Boolean,
    smsPermissionGranted: Boolean,
    smsPermissionDeniedMessage: String?,
    batteryExempt: Boolean,
    onOpenListenerSettings: () -> Unit,
    onToggleBankSms: (Boolean) -> Unit,
    onOpenSmsAppSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfoSettings: () -> Unit
) {
    val bankSmsActive = settings.smsMode && smsPermissionGranted

    GlassCard(contentPadding = 16.dp) {
        // 1. Notification Access
        SettingsPermissionRow(
            icon = Icons.Filled.Notifications,
            title = "Notification Access",
            subtitle = "Primary — reads incoming GPay, PhonePe, Paytm, BharatPe alerts",
            allowed = listenerEnabled,
            allowedLabel = "Allowed ✓",
            deniedLabel = "Enable",
            onClick = onOpenListenerSettings,
            testTag = "perm_notifications_row"
        )

        HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 8.dp))

        // 2. Bank SMS Alert Detector (Default OFF + Runtime Request + App Info Fallback)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (bankSmsActive) EmeraldSoft else SurfaceMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Sms,
                    contentDescription = null,
                    tint = if (bankSmsActive) EmeraldGreen else SlateSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Bank SMS Alert Detector",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlatePrimary
                    )
                }
                Text(
                    text = "बैंक मैसेज से पेमेंट अलर्ट • Backup when UPI notifications delay (OFF by default)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        bankSmsActive -> "Status: Active ✓ (SMS permission allowed)"
                        smsPermissionGranted -> "Status: Permission Allowed • Toggle OFF"
                        else -> "Status: OFF • SMS permission requested only when enabled"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (bankSmsActive || smsPermissionGranted) EmeraldGreen else SlateSecondary
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.testTag("bank_sms_detector_switch")) {
                NeonSwitch(
                    checked = bankSmsActive,
                    onCheckedChange = onToggleBankSms,
                    activeColor = EmeraldGreen
                )
            }
        }

        if (!smsPermissionDeniedMessage.isNullOrBlank() && !smsPermissionGranted) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SaffronSoft,
                border = BorderStroke(1.dp, SaffronBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sms_permission_denied_banner")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = SaffronOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = smsPermissionDeniedMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlatePrimary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    NeonOutlineButton(
                        text = "Open App Info → Permissions",
                        onClick = onOpenSmsAppSettings,
                        icon = Icons.Filled.Settings,
                        tint = SaffronOrange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_app_info_sms_permissions_button")
                    )
                }
            }
        }

        HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 8.dp))

        // 3. Battery & Background Protection
        SettingsPermissionRow(
            icon = Icons.Filled.BatteryChargingFull,
            title = "Battery & Background Protection",
            subtitle = "बैटरी व बैकग्राउंड सेटिंग • Keep alerts alive with screen off",
            allowed = batteryExempt,
            allowedLabel = "Unrestricted ✓",
            deniedLabel = "Restricted",
            onClick = onOpenBatterySettings,
            testTag = "perm_battery_protection_row"
        )

        Spacer(Modifier.height(8.dp))
        NeonOutlineButton(
            text = if (batteryExempt) {
                "Manage Battery Optimization Settings"
            } else {
                "Set Battery to Unrestricted (Recommended)"
            },
            onClick = onOpenBatterySettings,
            tint = if (batteryExempt) RoyalBlue else SaffronOrange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_battery_button")
        )

        if (!batteryExempt) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenAppInfoSettings)
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .testTag("settings_app_info_battery_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "MIUI / Samsung / Vivo? Open App Info → Battery",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = RoyalBlue
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    allowed: Boolean,
    allowedLabel: String,
    deniedLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (allowed) EmeraldSoft else SaffronSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (allowed) EmeraldGreen else SaffronOrange,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = SlatePrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SlateSecondary
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = if (allowed) EmeraldSoft else SaffronSoft,
            border = BorderStroke(1.dp, if (allowed) EmeraldBorder else SaffronBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (allowed) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = if (allowed) allowedLabel else deniedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (allowed) EmeraldGreen else SaffronOrange
                )
            }
        }
    }
}
