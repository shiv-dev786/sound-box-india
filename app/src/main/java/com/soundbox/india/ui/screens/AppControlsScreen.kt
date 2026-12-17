package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.CustomUpiApp
import com.soundbox.india.core.model.DefaultUpiApps
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.InstalledAppPicker
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SettingRow
import com.soundbox.india.ui.theme.SoundboxTheme

@Composable
fun AppControlsScreen(
    settings: AppSettings,
    customApps: List<CustomUpiApp>,
    onBack: () -> Unit,
    onAppEnabled: (String, Boolean) -> Unit,
    onAddCustomApp: (String, String) -> Unit,
    onRemoveCustomApp: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    var adding by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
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
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    DefaultUpiApps.apps.forEachIndexed { index, app ->
                        if (index > 0) HorizontalDivider(color = palette.cardBorder)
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
                        color = palette.textPrimary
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
                    GlassCard {
                        Text(
                            text = "PhonePe, Google Pay, Paytm, BHIM and WhatsApp have built-in " +
                                "templates. Any other app that shows a readable payment " +
                                "notification can be added here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                items(customApps, key = { it.packageName }, contentType = { "custom_app" }) { app ->
                    GlassCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(app.name, color = palette.textPrimary)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            IconButton(onClick = { onRemoveCustomApp(app.packageName) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove ${app.name}",
                                    tint = palette.danger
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
                    color = palette.textSecondary
                )
            }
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
