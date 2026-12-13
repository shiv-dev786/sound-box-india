package dev.soundbox.local.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.soundbox.local.core.model.AppSettings
import dev.soundbox.local.ui.components.ConfirmDialog
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.LabeledValue
import dev.soundbox.local.ui.components.NeonHeader
import dev.soundbox.local.ui.components.NeonIconBadge
import dev.soundbox.local.ui.components.NeonOutlineButton
import dev.soundbox.local.ui.components.SettingRow
import dev.soundbox.local.ui.components.StatusDot
import dev.soundbox.local.ui.theme.ElectricBlue
import dev.soundbox.local.ui.theme.ErrorPink
import dev.soundbox.local.ui.theme.GlassBorder
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.NeonPurple
import dev.soundbox.local.ui.theme.SuccessMint
import dev.soundbox.local.ui.theme.TextPrimary
import dev.soundbox.local.ui.theme.TextSecondary
import dev.soundbox.local.ui.theme.WarningAmber

@Composable
fun PrivacyScreen(
    settings: AppSettings,
    listenerEnabled: Boolean,
    batteryExempt: Boolean,
    signerSha256: String?,
    updateConfigured: Boolean,
    onClearHistory: () -> Unit,
    onReset: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(
                title = "Privacy & security",
                subtitle = "What is stored, what leaves the phone"
            )
        }

        item {
            GlassCard(glow = SuccessMint) {
                NeonIconBadge(Icons.Filled.Lock, tint = SuccessMint, size = 46.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "100% local storage",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Payment history lives in an app-private Room database. " +
                        "Settings live in Preferences DataStore. Neither is synced anywhere.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            GlassCard {
                Text(
                    text = "Protection status",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                SecurityRow("Encrypted database columns", "AES-256-GCM via Android Keystore", true)
                HorizontalDivider(color = GlassBorder)
                SecurityRow("Cloud backup & device transfer", "Excluded by manifest and rules", true)
                HorizontalDivider(color = GlassBorder)
                SecurityRow("Analytics / telemetry / ads", "None included", true)
                HorizontalDivider(color = GlassBorder)
                SecurityRow("Screenshot protection", "FLAG_SECURE on the whole app", true)
                HorizontalDivider(color = GlassBorder)
                SecurityRow("Notification access", if (listenerEnabled) "Granted" else "Not granted", listenerEnabled)
                HorizontalDivider(color = GlassBorder)
                SecurityRow("Bank SMS mode", if (settings.smsMode) "Enabled by you" else "Off", true)
                HorizontalDivider(color = GlassBorder)
                SecurityRow("Battery optimisation", if (batteryExempt) "Unrestricted" else "May pause alerts", batteryExempt)
            }
        }

        item {
            GlassCard(glow = ElectricBlue) {
                Text(
                    text = "Network use",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "The app has INTERNET permission only for the optional update check " +
                        "and APK download from GitHub. Payment data, notification text and " +
                        "settings are never part of those requests.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                LabeledValue("Update channel", if (updateConfigured) "Configured" else "Not configured", valueColor = NeonCyan)
                LabeledValue("Allowed hosts", "api.github.com · github.com")
                LabeledValue("HTTPS only", "Enforced, including redirects")
            }
        }

        item {
            GlassCard(glow = NeonPurple) {
                Text(
                    text = "App signature",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = signerSha256 ?: "Unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Updates are accepted only when the downloaded APK is signed by this same certificate.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        item {
            GlassCard(glow = WarningAmber) {
                Text(
                    text = "Realistic limitations",
                    style = MaterialTheme.typography.titleSmall,
                    color = WarningAmber
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "No app is unhackable. This app reduces exposure but cannot guarantee that " +
                        "a payment notification is genuine: any app with notification access can post a " +
                        "fake alert, and a rooted or compromised device can read app-private data. " +
                        "Treat announcements as convenience, never as bank confirmation. There is no " +
                        "server-side component and no account, so there is no cloud account to breach.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            GlassCard(glow = ErrorPink) {
                SettingRow(
                    title = "Clear payment history",
                    subtitle = "Keeps settings, team and custom apps"
                ) {
                    NeonOutlineButton(
                        text = "Clear",
                        onClick = { confirmClear = true },
                        icon = Icons.Filled.Delete
                    )
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Reset all app data",
                    subtitle = "History, settings, team and custom apps"
                ) {
                    NeonOutlineButton(text = "Reset", onClick = { confirmReset = true })
                }
            }
        }

        item {
            Text(
                text = "No data is sent to the developer. There is no account, no cloud database and no upload of notification content.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear payment history?",
            message = "All locally stored payments will be deleted. This cannot be undone.",
            confirmLabel = "Clear",
            onConfirm = onClearHistory,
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

@Composable
private fun SecurityRow(title: String, detail: String, ok: Boolean) {
    SettingRow(title = title, subtitle = detail) {
        StatusDot(active = ok, activeColor = SuccessMint, inactiveColor = WarningAmber)
    }
}
