package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AppLockTimeout
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.ui.components.ConfirmDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SectionLabel
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SoundboxTheme

/**
 * Privacy & Security screen matching the clean Sound Box India fintech layout:
 * Emerald shield banner, App Lock + AES-256-GCM + Encrypted Backup indicators,
 * Backup / Restore picker / Clear Data actions, and Privacy Policy dialog.
 */
@Composable
fun PrivacyScreen(
    settings: AppSettings,
    transactionCount: Int,
    storageSizeLabel: String,
    savedFiles: List<SavedLocalFile>,
    onBack: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onSelectAppLockTimeout: (AppLockTimeout) -> Unit = {},
    onBackupNow: () -> Unit,
    onRestoreBackupFile: (SavedLocalFile) -> Unit,
    onClearTransactionHistory: () -> Unit,
    onClearAlertHistory: () -> Unit,
    onResetApp: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI

    val backupFiles = remember(savedFiles) {
        savedFiles.filter { LocalStorageManager.isRestoreBackupFile(it.name) }
    }

    var showRestorePicker by remember { mutableStateOf(false) }
    var showClearOptions by remember { mutableStateOf(false) }
    var confirmClearTx by remember { mutableStateOf(false) }
    var confirmClearAlerts by remember { mutableStateOf(false) }
    var confirmResetAll by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("privacy_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHindiUi) "प्राइवेसी और सुरक्षा" else "Privacy & Security",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Emerald Shield Hero Banner
                item(key = "privacy_shield_banner") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.emeraldSoft,
                        border = BorderStroke(1.dp, palette.emeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(palette.emeraldBright),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = "Privacy shield",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (isHindiUi) "आपकी प्राइवेसी हमारी प्राथमिकता है" else "Your Privacy is Our Priority",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.emerald,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isHindiUi) "कोई लॉगिन नहीं • 100% ऑफ़लाइन और सुरक्षित" else "No Login, 100% Offline & On-Device",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Security Features Card
                item(key = "privacy_security_features") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel(
                            text = if (isHindiUi) "सुरक्षा सुविधाएं" else "Security Features",
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        GlassCard(contentPadding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconBox(
                                    icon = Icons.Filled.Fingerprint,
                                    tint = if (settings.appLockEnabled) palette.emeraldBright else palette.textSecondary,
                                    bg = if (settings.appLockEnabled) palette.emeraldSoft else palette.surfaceMuted
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = if (isHindiUi) "ऐप लॉक (फिंगरप्रिंट / पिन)" else "App Lock (Fingerprint / PIN)",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (isHindiUi) "फ़ोन स्क्रीन लॉक से ऐप सुरक्षित रखें" else "Protect shop data with device biometrics or PIN",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Box(Modifier.testTag("privacy_app_lock_switch")) {
                                    NeonSwitch(
                                        checked = settings.appLockEnabled,
                                        onCheckedChange = onToggleAppLock
                                    )
                                }
                            }

                            if (settings.appLockEnabled) {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (isHindiUi) "लॉक टाइमआउट (बैकग्राउंड के बाद)" else "Auto-lock Timeout",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textSecondary
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AppLockTimeout.entries.forEach { option ->
                                        val selected = settings.appLockTimeout == option
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) palette.primaryAction else palette.surfaceMuted,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.primaryAction else palette.cardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { onSelectAppLockTimeout(option) }
                                                .testTag("app_lock_timeout_${option.name.lowercase()}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isHindiUi) option.labelHi else option.labelEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Color.White else palette.textPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 12.dp))

                            SecurityStatusLine(
                                icon = Icons.Filled.Lock,
                                title = "AES-256-GCM Encryption",
                                subtitle = "Android Keystore active for local storage"
                            )

                            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 12.dp))

                            SecurityStatusLine(
                                icon = Icons.Filled.VerifiedUser,
                                title = "Encrypted Backup",
                                subtitle = "Backups in Documents/SoundBoxIndia/ use AES-256"
                            )
                        }
                    }
                }

                // Data Actions Card
                item(key = "privacy_data_actions") {
                    GlassCard(contentPadding = 6.dp) {
                        PrivacyActionRow(
                            icon = Icons.Filled.Backup,
                            iconTint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                            badgeBg = palette.infoBg,
                            title = if (isHindiUi) "बैकअप डेटा" else "Backup Data",
                            subtitle = if (isHindiUi) "Documents में नया एन्क्रिप्टेड बैकअप बनाएं" else "Save encrypted backup to Documents/SoundBoxIndia",
                            onClick = onBackupNow,
                            testTag = "privacy_backup_data_row"
                        )
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 12.dp))
                        PrivacyActionRow(
                            icon = Icons.Filled.Restore,
                            iconTint = palette.emeraldBright,
                            badgeBg = palette.emeraldSoft,
                            title = if (isHindiUi) "डेटा रीस्टोर करें" else "Restore Data",
                            subtitle = if (backupFiles.isEmpty()) {
                                "No local .enc backup files found yet"
                            } else {
                                "${backupFiles.size} encrypted backup file${if (backupFiles.size == 1) "" else "s"} ready"
                            },
                            onClick = { showRestorePicker = true },
                            testTag = "privacy_restore_data_row"
                        )
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 12.dp))
                        PrivacyActionRow(
                            icon = Icons.Filled.DeleteForever,
                            iconTint = palette.danger,
                            badgeBg = palette.dangerSoft,
                            title = if (isHindiUi) "डेटा साफ़ करें" else "Clear Data",
                            subtitle = "$transactionCount payments • $storageSizeLabel on device",
                            onClick = { showClearOptions = true },
                            testTag = "privacy_clear_data_row"
                        )
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(horizontal = 12.dp))
                        PrivacyActionRow(
                            icon = Icons.Filled.Policy,
                            iconTint = palette.textPrimary,
                            badgeBg = palette.surfaceMuted,
                            title = if (isHindiUi) "प्राइवेसी पॉलिसी" else "Privacy Policy",
                            subtitle = "Zero login, zero telemetry, 100% local",
                            onClick = { showPolicyDialog = true },
                            testTag = "privacy_policy_row"
                        )
                    }
                }

                // Local-only footer pill
                item(key = "privacy_footer_banner") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.infoBg,
                        border = BorderStroke(1.dp, palette.infoBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isHindiUi) {
                                "आपका सारा डेटा केवल आपके फ़ोन में ही सुरक्षित रहता है"
                            } else {
                                "Your data stays on your device only"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.infoText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }

    if (showRestorePicker) {
        AlertDialog(
            onDismissRequest = { showRestorePicker = false },
            containerColor = palette.card,
            title = {
                Text(
                    text = "Restore Encrypted Backup",
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                if (backupFiles.isEmpty()) {
                    Text(
                        text = "No encrypted backup (.enc) files were found in Documents/SoundBoxIndia/. Tap 'Backup Data' first to create one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(backupFiles, key = { it.uri.toString() }) { file ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceMuted,
                                border = BorderStroke(1.dp, palette.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showRestorePicker = false
                                        onRestoreBackupFile(file)
                                    }
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${Formatters.dateTime(file.modifiedMs, false)} • ${(file.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRestorePicker = false }) {
                    Text("Close", color = palette.primaryAction, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showClearOptions) {
        AlertDialog(
            onDismissRequest = { showClearOptions = false },
            containerColor = palette.card,
            title = {
                Text("Clear Local Data", fontWeight = FontWeight.Bold, color = palette.textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClearOptionTile(
                        title = "Clear Transaction History",
                        subtitle = "Removes $transactionCount saved payments; keeps settings",
                        onClick = {
                            showClearOptions = false
                            confirmClearTx = true
                        }
                    )
                    ClearOptionTile(
                        title = "Clear Alert Logs",
                        subtitle = "Clears recent notification session logs",
                        onClick = {
                            showClearOptions = false
                            confirmClearAlerts = true
                        }
                    )
                    ClearOptionTile(
                        title = "Reset App Completely",
                        subtitle = "Erases all history, staff, custom apps, and settings",
                        isDanger = true,
                        onClick = {
                            showClearOptions = false
                            confirmResetAll = true
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showClearOptions = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (confirmClearTx) {
        ConfirmDialog(
            title = "Clear transaction history?",
            message = "This permanently removes all $transactionCount stored payments from this device.",
            confirmLabel = "Clear",
            onConfirm = onClearTransactionHistory,
            onDismiss = { confirmClearTx = false }
        )
    }

    if (confirmClearAlerts) {
        ConfirmDialog(
            title = "Clear alert logs?",
            message = "Clears recent session alert timestamps without touching your saved payments.",
            confirmLabel = "Clear",
            onConfirm = onClearAlertHistory,
            onDismiss = { confirmClearAlerts = false }
        )
    }

    if (confirmResetAll) {
        ConfirmDialog(
            title = "Reset Sound Box India?",
            message = "All local payments, custom apps, team list, and settings will be wiped.",
            confirmLabel = "Reset All",
            onConfirm = onResetApp,
            onDismiss = { confirmResetAll = false }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            containerColor = palette.card,
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Text(
                    text = "Sound Box India operates 100% locally on your device. No login, bank credentials, analytics SDKs, or cloud servers are used. Notification content is parsed in memory and stored locally using Android Keystore AES-256-GCM encryption.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = false }) {
                    Text("Got it", color = palette.primaryAction, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun IconBox(icon: ImageVector, tint: Color, bg: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SecurityStatusLine(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = SoundboxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(icon = icon, tint = palette.emeraldBright, bg = palette.emeraldSoft)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Active",
            tint = palette.emeraldBright,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun PrivacyActionRow(
    icon: ImageVector,
    iconTint: Color,
    badgeBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = SoundboxTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(icon = icon, tint = iconTint, bg = badgeBg)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textSecondary
        )
    }
}

@Composable
private fun ClearOptionTile(
    title: String,
    subtitle: String,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    val palette = SoundboxTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDanger) palette.dangerSoft else palette.surfaceMuted,
        border = BorderStroke(1.dp, if (isDanger) palette.dangerBorder else palette.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (isDanger) palette.danger else palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}
