package dev.soundbox.local.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dev.soundbox.local.BuildConfig
import dev.soundbox.local.R
import dev.soundbox.local.core.model.AppSettings
import dev.soundbox.local.core.security.SecurityAuditReport
import dev.soundbox.local.data.SavedLocalFile
import dev.soundbox.local.ui.components.ConfirmDialog
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.NeonButton
import dev.soundbox.local.ui.components.NeonOutlineButton
import dev.soundbox.local.ui.components.NeonProgress
import dev.soundbox.local.ui.components.NeonSwitch
import dev.soundbox.local.ui.components.SaffronButton
import dev.soundbox.local.ui.components.SavedFilesSection
import dev.soundbox.local.ui.components.SectionLabel
import dev.soundbox.local.ui.components.SettingRow
import dev.soundbox.local.update.UpdateLogic
import dev.soundbox.local.update.UpdateState
import dev.soundbox.local.ui.theme.CardBorder
import dev.soundbox.local.ui.theme.CardWhite
import dev.soundbox.local.ui.theme.DangerBorder
import dev.soundbox.local.ui.theme.DangerRed
import dev.soundbox.local.ui.theme.DangerSoft
import dev.soundbox.local.ui.theme.EmeraldBorder
import dev.soundbox.local.ui.theme.EmeraldGreen
import dev.soundbox.local.ui.theme.EmeraldSoft
import dev.soundbox.local.ui.theme.NavyDeep
import dev.soundbox.local.ui.theme.NavyMid
import dev.soundbox.local.ui.theme.OffWhiteBg
import dev.soundbox.local.ui.theme.RoyalBlue
import dev.soundbox.local.ui.theme.SlatePrimary
import dev.soundbox.local.ui.theme.SlateSecondary
import dev.soundbox.local.ui.theme.SurfaceMuted

@Composable
fun PrivacyScreen(
    settings: AppSettings,
    transactionCount: Int,
    storageSizeLabel: String,
    listenerEnabled: Boolean,
    savedFiles: List<SavedLocalFile>,
    updateState: UpdateState,
    securityAudit: SecurityAuditReport,
    onBack: () -> Unit,
    onShareAnonymousUsage: (Boolean) -> Unit,
    onPersonalisedExperience: (Boolean) -> Unit,
    onDeviceOnlyBackup: (Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onClearTransactionHistory: () -> Unit,
    onClearAlertHistory: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onBackupNow: () -> Unit,
    onRefreshSavedFiles: () -> Unit,
    onOpenSavedFile: (SavedLocalFile) -> Unit,
    onDeleteSavedFile: (SavedLocalFile) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onShareApp: () -> Unit
) {
    val context = LocalContext.current
    var confirmClearTx by remember { mutableStateOf(false) }
    var confirmClearAlerts by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    val cameraGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
    val micGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    fun openAppDetailsSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBg),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Back Arrow + Privacy Settings + Green Shield Icon
        item(key = "privacy_header") {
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
                        modifier = Modifier.testTag("privacy_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = Color.White
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Privacy Settings",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Your data. Your control. No login needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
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

        // Hero Trust Banner (Soft Mint Green Gradient + 3D Security Shield)
        item(key = "privacy_hero_banner") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EmeraldBorder),
                shadowElevation = 2.dp,
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(EmeraldSoft, Color(0xFFD1FAE5))
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_privacy_shield_1797222674214),
                        contentDescription = "Security privacy shield",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "We respect your privacy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Sound Box India works without login. Your shop data stays on this device unless you choose to share it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlatePrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldGreen
                        ) {
                            Text(
                                text = "• No Login  • No Account Needed",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // DATA PRIVACY Section
        item(key = "privacy_data_section") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel("Data Privacy", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GlassCard(contentPadding = 16.dp) {
                    SettingRow(
                        title = "Share anonymous usage data",
                        subtitle = "Off by default — no analytics SDKs included"
                    ) {
                        NeonSwitch(
                            checked = settings.shareAnonymousUsage,
                            onCheckedChange = onShareAnonymousUsage
                        )
                    }
                    HorizontalDivider(color = CardBorder)
                    SettingRow(
                        title = "Personalised experience",
                        subtitle = "Keep local voice & language suggestions on device"
                    ) {
                        NeonSwitch(
                            checked = settings.personalisedExperience,
                            onCheckedChange = onPersonalisedExperience
                        )
                    }
                    HorizontalDivider(color = CardBorder)
                    SettingRow(
                        title = "Backup to this device only",
                        subtitle = "Encrypted AES-256 local Room storage, no cloud sync"
                    ) {
                        NeonSwitch(
                            checked = settings.deviceOnlyBackup,
                            onCheckedChange = onDeviceOnlyBackup
                        )
                    }
                    HorizontalDivider(color = CardBorder)
                    SettingRow(
                        title = "Privacy Policy",
                        subtitle = "How your local payment alerts are protected",
                        onClick = { showPolicyDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Privacy Policy",
                            tint = SlateSecondary
                        )
                    }
                }
            }
        }

        // APP SECURITY & ENCRYPTION Section (AES-256-GCM + App Lock + Integrity Awareness)
        item(key = "privacy_security_section") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel("App Security & Encryption", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GlassCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (settings.appLockEnabled) EmeraldSoft else SurfaceMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = null,
                                tint = if (settings.appLockEnabled) EmeraldGreen else NavyDeep,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Unlock with Phone Screen Lock",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SlatePrimary
                            )
                            Text(
                                text = "फ़ोन स्क्रीन लॉक से खोलें • Fingerprint, Face, or Phone PIN",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        NeonSwitch(
                            checked = settings.appLockEnabled,
                            onCheckedChange = onToggleAppLock,
                            activeColor = EmeraldGreen
                        )
                    }

                    HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "End-to-End Local Encryption",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SlatePrimary
                            )
                            Text(
                                text = securityAudit.encryptionLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, EmeraldBorder)
                        ) {
                            Text(
                                text = "AES-256 ✓",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGreen,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (securityAudit.isTrustedEnvironment) EmeraldSoft else DangerSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = if (securityAudit.isTrustedEnvironment) EmeraldGreen else DangerRed,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Device Security Check",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SlatePrimary
                            )
                            Text(
                                text = securityAudit.integrityLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (securityAudit.isTrustedEnvironment) EmeraldSoft else DangerSoft,
                            border = BorderStroke(
                                1.dp,
                                if (securityAudit.isTrustedEnvironment) EmeraldBorder else DangerBorder
                            )
                        ) {
                            Text(
                                text = if (securityAudit.isTrustedEnvironment) "Verified ✓" else "Notice",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (securityAudit.isTrustedEnvironment) EmeraldGreen else DangerRed,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // CLEAR HISTORY Section
        item(key = "privacy_clear_history") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel("Clear History", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GlassCard(contentPadding = 16.dp) {
                    SettingRow(
                        title = "Transaction History",
                        subtitle = "$transactionCount payment${if (transactionCount == 1) "" else "s"} • $storageSizeLabel"
                    ) {
                        DangerPillButton(
                            label = "Clear",
                            onClick = { confirmClearTx = true },
                            testTag = "clear_transaction_history_button"
                        )
                    }
                    HorizontalDivider(color = CardBorder)
                    SettingRow(
                        title = "Alert History",
                        subtitle = "Clears recent alert logs without resetting settings"
                    ) {
                        DangerPillButton(
                            label = "Delete",
                            onClick = { confirmClearAlerts = true },
                            testTag = "clear_alert_history_button"
                        )
                    }
                }
            }
        }

        // SAVED FILES / LOCAL STORAGE FOLDER Section
        item(key = "privacy_saved_files") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel("Local Storage Folder", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                SavedFilesSection(
                    files = savedFiles,
                    onBackupNow = onBackupNow,
                    onRefresh = onRefreshSavedFiles,
                    onOpenFile = onOpenSavedFile,
                    onDeleteFile = onDeleteSavedFile
                )
            }
        }

        // APP PERMISSIONS Section
        item(key = "privacy_permissions") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel("App Permissions", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GlassCard(contentPadding = 16.dp) {
                    PermissionStatusRow(
                        icon = Icons.Filled.Notifications,
                        title = "Notifications",
                        subtitle = "For payment sound alerts (primary permission)",
                        allowed = listenerEnabled,
                        onClick = onOpenListenerSettings,
                        testTag = "perm_notifications_row"
                    )
                    HorizontalDivider(color = CardBorder)
                    PermissionStatusRow(
                        icon = Icons.Filled.CameraAlt,
                        title = "Camera",
                        subtitle = "For QR code scanning (optional)",
                        allowed = cameraGranted,
                        onClick = ::openAppDetailsSettings,
                        testTag = "perm_camera_row"
                    )
                    HorizontalDivider(color = CardBorder)
                    PermissionStatusRow(
                        icon = Icons.Filled.Mic,
                        title = "Microphone",
                        subtitle = "Optional",
                        allowed = micGranted,
                        onClick = ::openAppDetailsSettings,
                        testTag = "perm_mic_row"
                    )
                    HorizontalDivider(color = CardBorder)
                    PermissionStatusRow(
                        icon = Icons.Filled.Storage,
                        title = "Storage",
                        subtitle = "Scoped folder: Documents/SoundBoxIndia/ (no restricted permissions)",
                        allowed = true,
                        onClick = ::openAppDetailsSettings,
                        testTag = "perm_storage_row"
                    )
                }
            }
        }

        // APP UPDATES Section (Clean UI, zero raw URLs or code)
        item(key = "privacy_app_updates") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel("App Updates", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                AppUpdateCard(
                    updateState = updateState,
                    onCheck = onCheckForUpdates,
                    onDownload = onDownloadUpdate,
                    onInstall = onInstallUpdate
                )
            }
        }

        // ABOUT APP Section
        item(key = "privacy_about") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SectionLabel("About App", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                GlassCard(contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_logo),
                            contentDescription = "Sound Box India logo",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Sound Box India",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SlatePrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldSoft,
                                    border = BorderStroke(1.dp, EmeraldBorder)
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Made for Bharat's Shopkeepers 🇮🇳",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FooterLink(
                            text = "Terms of Use",
                            icon = Icons.Filled.Policy,
                            onClick = { showTermsDialog = true }
                        )
                        Text(
                            text = "Made in India",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldGreen
                        )
                        FooterLink(
                            text = "Share App",
                            icon = Icons.Filled.Share,
                            onClick = onShareApp
                        )
                    }
                }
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
            title = "Delete alert history?",
            message = "Clears recent alert session logs and test timestamps without resetting your voice or shop settings.",
            confirmLabel = "Delete",
            onConfirm = onClearAlertHistory,
            onDismiss = { confirmClearAlerts = false }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            containerColor = CardWhite,
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold, color = SlatePrimary) },
            text = {
                Text(
                    text = "Sound Box India operates 100% locally on your device. No login, bank credentials, or cloud accounts are used. Payment notifications are parsed in memory and stored locally with AES-256 Android Keystore encryption. Nothing is ever uploaded to any server.",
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
                    text = "Spoken alerts are generated from your phone's UPI app notifications for convenience only and are not bank-verified payment confirmations. Always confirm settlement inside your official bank or UPI app before handing over goods.",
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
private fun DangerPillButton(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DangerSoft,
        border = BorderStroke(1.dp, DangerBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = DangerRed,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    allowed: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (allowed) EmeraldSoft else SurfaceMuted),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (allowed) EmeraldGreen else SlateSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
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
            color = if (allowed) EmeraldSoft else SurfaceMuted,
            border = BorderStroke(1.dp, if (allowed) EmeraldBorder else CardBorder)
        ) {
            Text(
                text = if (allowed) "Allowed" else "Not Given",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (allowed) EmeraldGreen else SlateSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun AppUpdateCard(
    updateState: UpdateState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit
) {
    GlassCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = EmeraldGreen,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Check for Updates / ऐप अपडेट चेक करें",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
                Text(
                    text = "Current version: v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = SurfaceMuted,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = NavyDeep,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (updateState) {
            is UpdateState.Idle, is UpdateState.NotConfigured -> {
                NeonButton(
                    text = "Check for Update",
                    onClick = onCheck,
                    icon = Icons.Filled.Refresh,
                    containerColor = NavyDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_for_update_button")
                )
            }

            is UpdateState.Checking -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = RoyalBlue,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Checking for the latest version...",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = SlateSecondary
                    )
                }
            }

            is UpdateState.UpToDate -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "You are using the latest version of Sound Box India ✓",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldGreen
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                NeonOutlineButton(
                    text = "Check Again",
                    onClick = onCheck,
                    icon = Icons.Filled.Refresh,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            is UpdateState.Available -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "New Update Available! (v${updateState.release.versionName})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen
                        )
                        if (updateState.release.notes.isNotBlank()) {
                            Text(
                                text = updateState.release.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlatePrimary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SaffronButton(
                    text = "Download & Install",
                    onClick = onDownload,
                    icon = Icons.Filled.Download,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("download_install_update_button")
                )
            }

            is UpdateState.Downloading -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Downloading v${updateState.release.versionName}...",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SlatePrimary
                        )
                        Text(
                            text = "${UpdateLogic.formatBytes(updateState.bytes)} / ${UpdateLogic.formatBytes(updateState.total)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSecondary
                        )
                    }
                    NeonProgress(progress = updateState.progress)
                }
            }

            is UpdateState.Verifying -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = EmeraldGreen,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Preparing update...",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = SlateSecondary
                    )
                }
            }

            is UpdateState.ReadyToInstall -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Update v${updateState.release.versionName} downloaded and ready to install.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                SaffronButton(
                    text = "Install Update Now",
                    onClick = onInstall,
                    icon = Icons.Filled.SystemUpdate,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            is UpdateState.Failed -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DangerSoft,
                    border = BorderStroke(1.dp, DangerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = updateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = DangerRed,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                NeonOutlineButton(
                    text = "Try Again",
                    onClick = if (updateState.release != null) onDownload else onCheck,
                    icon = Icons.Filled.Refresh,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FooterLink(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = RoyalBlue
        )
    }
}
