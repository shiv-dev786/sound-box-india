package com.soundbox.india.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.ui.components.ConfirmDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonChip
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.NeonIconBadge
import com.soundbox.india.ui.components.SettingRow
import com.soundbox.india.ui.components.TextEditDialog
import com.soundbox.india.ui.theme.ElectricBlue
import com.soundbox.india.ui.theme.GlassBorder
import com.soundbox.india.ui.theme.NeonCyan
import com.soundbox.india.ui.theme.NeonPurple
import com.soundbox.india.ui.theme.TextPrimary
import com.soundbox.india.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: AppSettings,
    listenerEnabled: Boolean,
    customAppsCount: Int,
    updateConfigured: Boolean,
    onSaveName: (String) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenPaymentAnnouncement: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenAbout: () -> Unit,
    onClearTransactions: () -> Unit,
    onReset: () -> Unit
) {
    var editingName by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(
                title = "Settings",
                subtitle = "Voice, detection, security and updates"
            )
        }

        item {
            GlassCard(glow = NeonCyan) {
                SettingRow(
                    title = settings.profileName.ifBlank { "Set your name" },
                    subtitle = "Business or your name"
                ) {
                    NeonIconBadge(
                        icon = Icons.Filled.Edit,
                        tint = NeonCyan,
                        size = 38.dp
                    )
                }
                Spacer(Modifier.height(2.dp))
                com.soundbox.india.ui.components.NeonOutlineButton(
                    text = "Edit profile",
                    onClick = { editingName = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard {
                SettingRow(
                    title = "Voice customization",
                    subtitle = "${settings.language.displayName} · " +
                        (if (settings.muted) "muted" else "speaking"),
                    onClick = onOpenVoice
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = NeonPurple)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Payment Announcement",
                    subtitle = (settings.shopName.ifBlank { settings.profileName }
                        .ifBlank { "Merchant voice" }) + " · " +
                        (if (settings.merchantEnabled) "on" else "off"),
                    onClick = onOpenPaymentAnnouncement
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = NeonCyan)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Notification manager",
                    subtitle = if (listenerEnabled) "Access granted" else "Access needed",
                    onClick = onOpenAlerts
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = NeonCyan)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "App-wise controls",
                    subtitle = "$customAppsCount custom app" +
                        (if (customAppsCount == 1) "" else "s"),
                    onClick = onOpenApps
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Privacy & security",
                    subtitle = "Local storage, encryption, signing",
                    onClick = onOpenPrivacy
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = NeonCyan)
                }
            }
        }

        item {
            GlassCard(glow = ElectricBlue) {
                SettingRow(
                    title = "Reports",
                    subtitle = "Daily, weekly and monthly totals",
                    onClick = onOpenReports
                ) {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = ElectricBlue)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Team",
                    subtitle = "Local staff list",
                    onClick = onOpenTeam
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = ElectricBlue)
                }
            }
        }

        item {
            GlassCard(glow = NeonPurple) {
                SettingRow(
                    title = "Check update",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    onClick = onOpenUpdate
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = NeonPurple)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "About application",
                    subtitle = "What this app is and is not",
                    onClick = onOpenAbout
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = NeonPurple)
                }
                Spacer(Modifier.height(8.dp))
                NeonChip(
                    text = if (updateConfigured) "Update channel configured" else "Update channel not configured",
                    color = if (updateConfigured) NeonCyan else TextSecondary
                )
            }
        }

        item {
            GlassCard(glow = MaterialTheme.colorScheme.error) {
                SettingRow(
                    title = "Clear payment history",
                    subtitle = "Keeps settings, team and custom apps"
                ) {
                    com.soundbox.india.ui.components.NeonOutlineButton(
                        text = "Clear",
                        onClick = { confirmClear = true }
                    )
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Reset app data",
                    subtitle = "Everything stored by the app"
                ) {
                    com.soundbox.india.ui.components.NeonOutlineButton(
                        text = "Reset",
                        onClick = { confirmReset = true }
                    )
                }
            }
        }

        item {
            Text(
                text = "All data stays on this device. No account, no cloud sync, no analytics.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (editingName) {
        TextEditDialog(
            title = "Your name",
            initial = settings.profileName,
            label = "Business or your name",
            onDismiss = { editingName = false },
            onSave = {
                onSaveName(it)
                editingName = false
            }
        )
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear payment history?",
            message = "All locally stored payments will be deleted. This cannot be undone.",
            confirmLabel = "Clear",
            onConfirm = onClearTransactions,
            onDismiss = { confirmClear = false }
        )
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset app data?",
            message = "Payment history, team members, custom apps and settings will be removed.",
            confirmLabel = "Reset",
            onConfirm = onReset,
            onDismiss = { confirmReset = false }
        )
    }
}
