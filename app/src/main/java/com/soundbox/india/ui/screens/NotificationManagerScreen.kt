package com.soundbox.india.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.NeonIconBadge
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SettingRow
import com.soundbox.india.ui.components.StatusDot
import com.soundbox.india.ui.theme.ElectricBlue
import com.soundbox.india.ui.theme.ErrorPink
import com.soundbox.india.ui.theme.GlassBorder
import com.soundbox.india.ui.theme.NeonCyan
import com.soundbox.india.ui.theme.TextPrimary
import com.soundbox.india.ui.theme.TextSecondary
import com.soundbox.india.ui.theme.WarningAmber

@Composable
fun NotificationManagerScreen(
    settings: AppSettings,
    listenerEnabled: Boolean,
    listenerConnected: Boolean,
    batteryExempt: Boolean,
    lastEvent: String?,
    onAlerts: (Boolean) -> Unit,
    onMuted: (Boolean) -> Unit,
    onSmsMode: (Boolean) -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onTest: () -> Unit,
    onOpenApps: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(
                title = "Notification manager",
                subtitle = "Control what is read, recorded and spoken"
            )
        }

        item {
            GlassCard(glow = if (listenerEnabled) NeonCyan else ErrorPink) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeonIconBadge(Icons.Filled.Notifications, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Notification access",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusDot(active = listenerEnabled)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when {
                                    !listenerEnabled -> "Not granted"
                                    listenerConnected -> "Granted · service connected"
                                    else -> "Granted · service idle"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                NeonOutlineButton(
                    text = if (listenerEnabled) "Manage access" else "Grant access",
                    onClick = onOpenListenerSettings,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard {
                SettingRow(
                    title = "Payment alerts",
                    subtitle = "Record and announce incoming UPI payments"
                ) {
                    NeonSwitch(checked = settings.alertsEnabled, onCheckedChange = onAlerts)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Mute announcements",
                    subtitle = "Keep recording without speaking"
                ) {
                    NeonSwitch(checked = settings.muted, onCheckedChange = onMuted)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Bank SMS detection",
                    subtitle = "Also detect credits from bank SMS messages"
                ) {
                    NeonSwitch(checked = settings.smsMode, onCheckedChange = onSmsMode)
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Battery optimisation",
                    subtitle = if (batteryExempt) "Unrestricted" else "May pause alerts in background"
                ) {
                    if (!batteryExempt) {
                        NeonOutlineButton(text = "Allow", onClick = onOpenBatterySettings)
                    } else {
                        StatusDot(active = true)
                    }
                }
            }
        }

        item {
            GlassCard(glow = ElectricBlue) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeonIconBadge(Icons.AutoMirrored.Filled.List, tint = ElectricBlue, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "App-wise controls",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Choose exactly which UPI apps may trigger announcements.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                NeonOutlineButton(
                    text = "Manage apps",
                    onClick = onOpenApps,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(glow = WarningAmber) {
                Text(
                    text = "Last detected event",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint = if (lastEvent.isNullOrBlank()) TextSecondary else WarningAmber
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = lastEvent ?: "Nothing detected in this session",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        item {
            NeonButton(
                text = "Test announcement",
                onClick = onTest,
                icon = Icons.Filled.PlayArrow,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                text = "Notification content is parsed in memory and never logged or uploaded. " +
                    "Only the amount, payer label and app name are stored, encrypted, on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
