package com.soundbox.india.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.R
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.security.SecurityAuditReport
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.components.SavedFilesSection
import com.soundbox.india.ui.components.SettingRow
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.DangerBorder
import com.soundbox.india.ui.theme.DangerRed
import com.soundbox.india.ui.theme.DangerSoft
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary
import com.soundbox.india.ui.theme.SurfaceMuted
import com.soundbox.india.update.UpdateState

@Composable
internal fun SettingsSecuritySection(
    settings: AppSettings,
    securityAudit: SecurityAuditReport,
    onToggleAppLock: (Boolean) -> Unit,
    onShareAnonymousUsage: (Boolean) -> Unit,
    onPersonalisedExperience: (Boolean) -> Unit,
    onDeviceOnlyBackup: (Boolean) -> Unit,
    onShowPrivacyPolicy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                Box(modifier = Modifier.testTag("settings_app_lock_switch")) {
                    NeonSwitch(
                        checked = settings.appLockEnabled,
                        onCheckedChange = onToggleAppLock,
                        activeColor = EmeraldGreen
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

        GlassCard(contentPadding = 16.dp) {
            SettingRow(
                title = "Backup to this device only",
                subtitle = "100% local encrypted Room storage, zero cloud upload"
            ) {
                NeonSwitch(
                    checked = settings.deviceOnlyBackup,
                    onCheckedChange = onDeviceOnlyBackup,
                    activeColor = EmeraldGreen
                )
            }
            HorizontalDivider(color = CardBorder)
            SettingRow(
                title = "Personalised experience",
                subtitle = "Keep local voice & language suggestions on device"
            ) {
                NeonSwitch(
                    checked = settings.personalisedExperience,
                    onCheckedChange = onPersonalisedExperience,
                    activeColor = EmeraldGreen
                )
            }
            HorizontalDivider(color = CardBorder)
            SettingRow(
                title = "Share anonymous usage data",
                subtitle = "Off by default — zero analytics SDKs included"
            ) {
                NeonSwitch(
                    checked = settings.shareAnonymousUsage,
                    onCheckedChange = onShareAnonymousUsage,
                    activeColor = EmeraldGreen
                )
            }
            HorizontalDivider(color = CardBorder)
            SettingRow(
                title = "Privacy Policy",
                subtitle = "How your local payment alerts are protected",
                onClick = onShowPrivacyPolicy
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

@Composable
internal fun SettingsStorageAndUpdatesSection(
    transactionCount: Int,
    storageSizeLabel: String,
    savedFiles: List<SavedLocalFile>,
    updateState: UpdateState,
    onBackupNow: () -> Unit,
    onRefreshSavedFiles: () -> Unit,
    onOpenSavedFile: (SavedLocalFile) -> Unit,
    onDeleteSavedFile: (SavedLocalFile) -> Unit,
    onRequestClearTransactions: () -> Unit,
    onRequestClearAlerts: () -> Unit,
    onRequestResetApp: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenReleasesPage: () -> Unit,
    onShowTerms: () -> Unit,
    onShareApp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Dedicated Local Storage Folder (Documents/SoundBoxIndia/)
        SavedFilesSection(
            files = savedFiles,
            onBackupNow = onBackupNow,
            onRefresh = onRefreshSavedFiles,
            onOpenFile = onOpenSavedFile,
            onDeleteFile = onDeleteSavedFile
        )

        // Clear History & Reset
        GlassCard(contentPadding = 16.dp) {
            SettingRow(
                title = "Transaction History",
                subtitle = "$transactionCount payment${if (transactionCount == 1) "" else "s"} • $storageSizeLabel"
            ) {
                SettingsDangerPill(
                    label = "Clear",
                    onClick = onRequestClearTransactions,
                    testTag = "clear_transaction_history_button"
                )
            }
            HorizontalDivider(color = CardBorder)
            SettingRow(
                title = "Alert Session Logs",
                subtitle = "Clears recent alert logs without resetting settings"
            ) {
                SettingsDangerPill(
                    label = "Delete",
                    onClick = onRequestClearAlerts,
                    testTag = "clear_alert_history_button"
                )
            }
            HorizontalDivider(color = CardBorder)
            SettingRow(
                title = "Reset All App Data",
                subtitle = "Clears payments, custom apps, and resets settings"
            ) {
                SettingsDangerPill(
                    label = "Reset",
                    onClick = onRequestResetApp,
                    testTag = "reset_app_data_button"
                )
            }
        }

        // In-App GitHub Update Check (shiv-dev786/sound-box-india)
        SettingsUpdateCard(
            updateState = updateState,
            onCheck = onCheckForUpdates,
            onOpenReleasesPage = onOpenReleasesPage
        )

        // About App
        GlassCard(contentPadding = 16.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_logo),
                    contentDescription = "Sound Box India logo",
                    modifier = Modifier
                        .size(46.dp)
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
                    Text(
                        text = "100% Local • No Login • Made by Shiv Dev",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsFooterLink(
                    text = "Terms of Use",
                    icon = Icons.Filled.Policy,
                    onClick = onShowTerms
                )
                Text(
                    text = "Made by Shiv Dev",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldGreen
                )
                SettingsFooterLink(
                    text = "Share App",
                    icon = Icons.Filled.Share,
                    onClick = onShareApp
                )
            }
        }
    }
}

@Composable
private fun SettingsUpdateCard(
    updateState: UpdateState,
    onCheck: () -> Unit,
    onOpenReleasesPage: () -> Unit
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
                    text = "App Updates / ऐप अपडेट चेक करें",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
                Text(
                    text = "GitHub: shiv-dev786/sound-box-india • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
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
                        text = "Checking GitHub Releases...",
                        style = MaterialTheme.typography.bodySmall,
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
                            text = "You are on the latest version of Sound Box India ✓",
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
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                    text = "Download Update in Browser",
                    onClick = onOpenReleasesPage,
                    icon = Icons.Filled.Download,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("download_install_update_button")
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
                        color = DangerRed,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                NeonOutlineButton(
                    text = "Try Again",
                    onClick = onCheck,
                    icon = Icons.Filled.Refresh,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SettingsDangerPill(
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
private fun SettingsFooterLink(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = RoyalBlue,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = RoyalBlue
        )
    }
}
