package com.soundbox.india.ui.screens

import android.os.SystemClock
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.PopupAutoDismiss
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.components.SectionLabel
import com.soundbox.india.ui.components.StatusDot
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme

@Composable
fun PaymentAlertsScreen(
    settings: AppSettings,
    listenerEnabled: Boolean,
    listenerConnected: Boolean,
    monitorServiceRunning: Boolean,
    batteryExempt: Boolean,
    fullScreenIntentAllowed: Boolean,
    lastEvent: String?,
    onBack: () -> Unit,
    onEnableMonitoring: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onToggleAnnouncementSound: (Boolean) -> Unit,
    onToggleBankSmsBackup: (Boolean) -> Unit,
    onToggleFullScreenPopup: (Boolean) -> Unit,
    onSelectPopupAutoDismiss: (PopupAutoDismiss) -> Unit,
    onOpenFullScreenIntentSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppInfoSettings: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenCustomTemplates: () -> Unit,
    onTestSound: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI
    val smsActive = settings.smsMode && listenerEnabled
    val soundOn = settings.alertsEnabled && !settings.muted && settings.merchantEnabled
    val live = (listenerEnabled || smsActive) && soundOn
    var lastTestMs by remember { mutableLongStateOf(0L) }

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
                    modifier = Modifier.testTag("payment_alerts_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHindiUi) "पेमेंट अलर्ट" else "Payment Alerts",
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
                // Status Card
                item(key = "alerts_status") {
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
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (listenerConnected) "Listener Connected ✓" else if (listenerEnabled) "Reconnecting..." else "Permission Needed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (live) palette.emeraldSoft else palette.saffronSoft,
                                border = BorderStroke(1.dp, if (live) palette.emeraldBorder else palette.saffronBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusDot(active = live)
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (live) "Active" else "Setup Needed",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (live) palette.emerald else palette.saffron
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Background Monitor: ${if (monitorServiceRunning) "Running ✓" else "Standby"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        if (!lastEvent.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Last alert: $lastEvent",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        SaffronButton(
                            text = "Test Announcement (₹500)",
                            onClick = {
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastTestMs >= 1000L) {
                                    lastTestMs = now
                                    onTestSound()
                                }
                            },
                            icon = Icons.Filled.PlayArrow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("alerts_test_sound_button")
                        )
                        if (!listenerEnabled || !monitorServiceRunning) {
                            Spacer(Modifier.height(8.dp))
                            NeonOutlineButton(
                                text = if (!listenerEnabled) "Enable Notification Access" else "Start Monitoring Service",
                                onClick = onEnableMonitoring,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("alerts_enable_service_button")
                            )
                        }
                    }
                }

                // Toggles
                item(key = "alerts_toggles") {
                    SectionLabel("Alert Controls", modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(6.dp))
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = palette.emerald)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Payment Announcement Sound", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("Announce every incoming UPI payment aloud", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Box(Modifier.testTag("announcement_sound_switch")) {
                                NeonSwitch(
                                    checked = soundOn,
                                    onCheckedChange = onToggleAnnouncementSound
                                )
                            }
                        }
                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Sms, contentDescription = null, tint = palette.infoText)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Bank SMS Notification Backup", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("Reads Messages notifications via Notification Access (zero SMS permission)", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Box(Modifier.testTag("bank_sms_detector_switch")) {
                                NeonSwitch(
                                    checked = settings.smsMode,
                                    onCheckedChange = onToggleBankSmsBackup
                                )
                            }
                        }
                    }
                }

                // Full-screen popup
                item(key = "alerts_popup") {
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = null, tint = palette.emerald)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Full-Screen Payment Pop-Up", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("Show alert screen automatically on payment", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Box(Modifier.testTag("fullscreen_popup_switch")) {
                                NeonSwitch(
                                    checked = settings.fullScreenPopupEnabled,
                                    onCheckedChange = onToggleFullScreenPopup
                                )
                            }
                        }

                        if (settings.fullScreenPopupEnabled) {
                            Spacer(Modifier.height(12.dp))
                            Text("Auto-Dismiss Timer", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PopupAutoDismiss.entries.forEach { option ->
                                    val selected = settings.popupAutoDismiss == option
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) palette.primaryAction else palette.surfaceMuted,
                                        border = BorderStroke(1.dp, if (selected) palette.primaryAction else palette.cardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectPopupAutoDismiss(option) }
                                            .testTag("popup_dismiss_${option.code}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = option.labelEn,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else palette.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                            if (!fullScreenIntentAllowed) {
                                Spacer(Modifier.height(10.dp))
                                NeonOutlineButton(
                                    text = "Allow Full-Screen Alert Notifications",
                                    onClick = onOpenFullScreenIntentSettings,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Battery & App Controls
                item(key = "alerts_apps_battery") {
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenApps)
                                .padding(vertical = 8.dp)
                                .testTag("alerts_manage_apps_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Apps, contentDescription = null, tint = palette.infoText)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Manage UPI Apps", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("GPay, PhonePe, Paytm, BHIM & Custom Apps", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textSecondary)
                        }
                        HorizontalDivider(color = palette.cardBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenCustomTemplates)
                                .padding(vertical = 8.dp)
                                .testTag("alerts_custom_templates_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = palette.emerald)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Custom Announcement Templates", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text("Advanced {amount}, {shop}, {app} variables", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textSecondary)
                        }
                        HorizontalDivider(color = palette.cardBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenListenerSettings)
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = palette.saffron)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Android Notification Access", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text(if (listenerEnabled) "Allowed ✓" else "Tap to grant permission", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textSecondary)
                        }
                        HorizontalDivider(color = palette.cardBorder)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenBatterySettings)
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = if (batteryExempt) palette.emerald else palette.saffron)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Battery Optimization", fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                Text(if (batteryExempt) "Unrestricted ✓" else "Tap to set Unrestricted", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.textSecondary)
                        }
                        if (!batteryExempt) {
                            Spacer(Modifier.height(6.dp))
                            NeonOutlineButton(
                                text = "Open App Info → Battery",
                                onClick = onOpenAppInfoSettings,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
