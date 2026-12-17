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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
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
import com.soundbox.india.core.network.NetworkStatus
import com.soundbox.india.core.security.EncryptionStatus
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.data.StorageBreakdown
import com.soundbox.india.tts.OfflineVoiceStatus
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
 * Emerald shield banner, App Lock, Screen Privacy (`FLAG_SECURE`), Lockscreen Redaction,
 * verified AES-256-GCM status, Strict Offline Mode, Storage Breakdown, and Clear Data actions.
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
    onResetApp: () -> Unit,
    encryptionStatus: EncryptionStatus = EncryptionStatus(
        verifiedReady = true,
        hardwareBacked = false,
        fallbackActive = false
    ),
    storageBreakdown: StorageBreakdown = StorageBreakdown(),
    networkStatus: NetworkStatus = NetworkStatus(),
    offlineVoiceStatus: OfflineVoiceStatus = OfflineVoiceStatus(),
    onToggleScreenPrivacy: (Boolean) -> Unit = {},
    onToggleHideLockscreenAmounts: (Boolean) -> Unit = {},
    onToggleOfflineModeOnly: (Boolean) -> Unit = {},
    onClearCache: () -> Unit = {},
    onClearDownloadedUpdates: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI

    val backupFiles = remember(savedFiles) {
        savedFiles.filter { LocalStorageManager.isRestoreBackupFile(it.name) }
    }

    var showRestorePicker by remember { mutableStateOf(false) }
    var showClearOptions by remember { mutableStateOf(false) }
    var confirmClearCache by remember { mutableStateOf(false) }
    var confirmClearUpdates by remember { mutableStateOf(false) }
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
                    .navigationBarsPadding()
                    .testTag("privacy_list"),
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

                            PrivacyToggleLine(
                                icon = Icons.Filled.ScreenshotMonitor,
                                checked = settings.screenPrivacyEnabled,
                                title = if (isHindiUi) "रीसेंट ऐप्स व स्क्रीनशॉट गोपनीयता" else "Screen & Recents Privacy",
                                subtitle = if (isHindiUi) "रीसेंट ऐप्स प्रिव्यू, स्क्रीन रिकॉर्डिंग और वर्चुअल डिस्प्ले पर स्क्रीन छिपाएं" else "Hide amounts in Recents, block screenshots & screen mirroring",
                                onCheckedChange = onToggleScreenPrivacy,
                                testTag = "privacy_screen_privacy_switch"
                            )

                            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 12.dp))

                            PrivacyToggleLine(
                                icon = Icons.Filled.NotificationsOff,
                                checked = settings.hideLockscreenAmounts,
                                title = if (isHindiUi) "लॉकस्क्रीन नोटिफिकेशन गोपनीयता" else "Hide Amounts on Lockscreen",
                                subtitle = if (isHindiUi) "लॉक स्क्रीन पर भुगतान राशि और नाम छिपाएं" else "Mask payment amounts and payer names while locked",
                                onCheckedChange = onToggleHideLockscreenAmounts,
                                testTag = "privacy_lockscreen_privacy_switch"
                            )

                            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 12.dp))

                            PrivacyToggleLine(
                                icon = Icons.Filled.CloudOff,
                                checked = settings.offlineModeOnly,
                                title = if (isHindiUi) "पूर्ण ऑफ़लाइन मोड (Strict Offline)" else "Strict Offline Mode",
                                subtitle = if (isHindiUi) "अपडेट चेक सहित सभी नेटवर्क अनुरोध बंद रखें" else "Block all optional network requests (including update checks)",
                                onCheckedChange = onToggleOfflineModeOnly,
                                testTag = "privacy_offline_mode_switch"
                            )

                            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 12.dp))

                            SecurityStatusLine(
                                icon = Icons.Filled.Lock,
                                title = "AES-256-GCM Encryption",
                                subtitle = when {
                                    encryptionStatus.verifiedReady && encryptionStatus.hardwareBacked ->
                                        "Verified hardware-backed Android Keystore active"
                                    encryptionStatus.verifiedReady ->
                                        "Verified Android Keystore active for local storage"
                                    else ->
                                        "Keystore verification unavailable — plaintext writes blocked"
                                },
                                verified = encryptionStatus.verifiedReady,
                                statusTag = "privacy_encryption_status_line"
                            )

                            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 12.dp))

                            SecurityStatusLine(
                                icon = Icons.Filled.VerifiedUser,
                                title = "Encrypted Backup & Offline Voice",
                                subtitle = buildString {
                                    append("Backups use AES-256-GCM (.enc / .sbx) • ")
                                    append(
                                        if (offlineVoiceStatus.languageInstalledOffline) {
                                            "Offline voice ready"
                                        } else {
                                            "Voice check pending"
                                        }
                                    )
                                    append(" • ")
                                    append(if (settings.offlineModeOnly) "Strict Offline" else networkStatus.transportLabel)
                                },
                                verified = encryptionStatus.verifiedReady,
                                statusTag = "privacy_offline_voice_status_line"
                            )
                        }
                    }
                }

                // Local Storage Usage Breakdown Card
                item(key = "privacy_storage_breakdown") {
                    GlassCard(contentPadding = 16.dp, modifier = Modifier.testTag("privacy_storage_card")) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBox(
                                icon = Icons.Filled.Storage,
                                tint = if (storageBreakdown.isLowStorage) palette.saffron else palette.infoText,
                                bg = if (storageBreakdown.isLowStorage) palette.saffronSoft else palette.infoBg
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindiUi) "स्थानीय डिवाइस स्टोरेज" else "Local Device Storage",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Ledger: ${LocalStorageManager.formatFileSize(storageBreakdown.databaseBytes)} • Settings: ${LocalStorageManager.formatFileSize(storageBreakdown.settingsBytes)} • Cache: ${LocalStorageManager.formatFileSize(storageBreakdown.cacheBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = "Updates: ${LocalStorageManager.formatFileSize(storageBreakdown.updatesBytes)} • Saved Docs (${storageBreakdown.exportedFileCount}): ${LocalStorageManager.formatFileSize(storageBreakdown.exportedDocsBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        if (storageBreakdown.isLowStorage) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.saffronSoft,
                                border = BorderStroke(1.dp, palette.saffronBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Low device storage (${LocalStorageManager.formatFileSize(storageBreakdown.availableDiskBytes)} free). Clear cache or downloaded updates to prevent backup write errors.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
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
                        items(backupFiles, key = { it.uri.toString() }, contentType = { "backup_file" }) { file ->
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
                        title = "Clear Cache",
                        subtitle = "Removes ${LocalStorageManager.formatFileSize(storageBreakdown.cacheBytes)} temporary preview/share files; keeps all records",
                        onClick = {
                            showClearOptions = false
                            confirmClearCache = true
                        }
                    )
                    ClearOptionTile(
                        title = "Clear Legacy Update Cache",
                        subtitle = "Removes ${LocalStorageManager.formatFileSize(storageBreakdown.updatesBytes)} legacy update cache files",
                        onClick = {
                            showClearOptions = false
                            confirmClearUpdates = true
                        }
                    )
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
                        subtitle = "Erases all history, staff, custom apps, cache, updates, and settings",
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

    if (confirmClearCache) {
        ConfirmDialog(
            title = "Clear app cache?",
            message = "Deletes ${LocalStorageManager.formatFileSize(storageBreakdown.cacheBytes)} of temporary report share previews and cache files. Your saved ledger and settings remain untouched.",
            confirmLabel = "Clear Cache",
            onConfirm = onClearCache,
            onDismiss = { confirmClearCache = false }
        )
    }

    if (confirmClearUpdates) {
        ConfirmDialog(
            title = "Clear legacy update cache?",
            message = "Deletes ${LocalStorageManager.formatFileSize(storageBreakdown.updatesBytes)} of legacy update files from private app storage.",
            confirmLabel = "Delete Files",
            onConfirm = onClearDownloadedUpdates,
            onDismiss = { confirmClearUpdates = false }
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
            message = "All local payments, custom apps, team list, cache, downloaded updates, and settings will be wiped.",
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
private fun PrivacyToggleLine(
    icon: ImageVector,
    checked: Boolean,
    title: String,
    subtitle: String,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = SoundboxTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(
            icon = icon,
            tint = if (checked) palette.emeraldBright else palette.textSecondary,
            bg = if (checked) palette.emeraldSoft else palette.surfaceMuted
        )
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
        Box(Modifier.testTag(testTag)) {
            NeonSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun SecurityStatusLine(
    icon: ImageVector,
    title: String,
    subtitle: String,
    verified: Boolean = true,
    statusTag: String = "security_status_line"
) {
    val palette = SoundboxTheme.colors
    val tint = if (verified) palette.emeraldBright else palette.saffron
    val bg = if (verified) palette.emeraldSoft else palette.saffronSoft
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(statusTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(icon = icon, tint = tint, bg = bg)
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
            imageVector = if (verified) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
            contentDescription = if (verified) "Verified active" else "Verification warning",
            tint = tint,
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
