package dev.soundbox.local.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.soundbox.local.core.model.AppSettings
import dev.soundbox.local.core.model.CustomUpiApp
import dev.soundbox.local.core.model.DefaultUpiApps
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.InstalledAppPicker
import dev.soundbox.local.ui.components.NeonHeader
import dev.soundbox.local.ui.components.NeonOutlineButton
import dev.soundbox.local.ui.components.NeonSwitch
import dev.soundbox.local.ui.components.SettingRow
import dev.soundbox.local.ui.theme.ElectricBlue
import dev.soundbox.local.ui.theme.GlassBorder
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.TextPrimary
import dev.soundbox.local.ui.theme.TextSecondary

@Composable
fun AppControlsScreen(
    settings: AppSettings,
    customApps: List<CustomUpiApp>,
    onBack: () -> Unit,
    onAppEnabled: (String, Boolean) -> Unit,
    onAddCustomApp: (String, String) -> Unit,
    onRemoveCustomApp: (String) -> Unit
) {
    var adding by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(
                title = "App-wise controls",
                subtitle = "Only enabled apps may trigger alerts",
                onBack = onBack
            )
        }

        item {
            GlassCard {
                Text(
                    text = "DISABLED APPS ARE IGNORED BEFORE ANY NOTIFICATION TEXT IS READ.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                DefaultUpiApps.apps.forEachIndexed { index, app ->
                    if (index > 0) HorizontalDivider(color = GlassBorder)
                    val enabled = app.packages.none { it in settings.disabledApps }
                    SettingRow(
                        title = app.name,
                        subtitle = app.packages.joinToString(" · ")
                    ) {
                        NeonSwitch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                app.packages.forEach { onAppEnabled(it, checked) }
                            }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Custom apps",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                NeonOutlineButton(
                    text = "Add",
                    onClick = { adding = true },
                    icon = Icons.Filled.Add
                )
            }
        }

        if (customApps.isEmpty()) {
            item {
                GlassCard(glow = ElectricBlue) {
                    Text(
                        text = "PhonePe, Google Pay, Paytm, BHIM and WhatsApp have built-in " +
                            "templates. Any other app that shows a readable payment " +
                            "notification can be added here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            items(customApps, key = { it.packageName }) { app ->
                GlassCard(glow = ElectricBlue, contentPadding = 8.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(app.name, color = TextPrimary)
                            Text(
                                app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = { onRemoveCustomApp(app.packageName) }) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove ${app.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Notifications from other apps are never opened or parsed. Disabling an " +
                    "app here also silences it without deleting its past payments. Apps without " +
                    "a parsing template are only announced after being added as a custom app.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }

    if (adding) {
        InstalledAppPicker(
            onDismiss = { adding = false },
            onPick = { label, pkg ->
                onAddCustomApp(pkg, label)
                adding = false
            }
        )
    }
}
