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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.ThemeMode
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.core.network.NetworkStatus
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.StatusDot
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SoundboxTheme

/**
 * Organized Settings Hub with the exact 9 merchant settings entries:
 * 1. Payment Alerts
 * 2. Voice & Language
 * 3. Volume Controls
 * 4. Permission Center
 * 5. My Shop Information
 * 6. UPI & QR Management
 * 7. Privacy & Security
 * 8. Backup & Restore
 * 9. About Sound Box India
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    listenerEnabled: Boolean,
    onBack: () -> Unit,
    onOpenPaymentAlerts: () -> Unit,
    onOpenVoiceLanguage: () -> Unit,
    onOpenVolumeControls: () -> Unit,
    onOpenPermissionCenter: () -> Unit,
    onOpenShopInformation: () -> Unit,
    onOpenQrManagement: () -> Unit,
    onOpenPrivacySecurity: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenAbout: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit = {},
    networkStatus: NetworkStatus = NetworkStatus()
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI
    val activeShop = settings.shopName.ifBlank { settings.profileName }
    val soundActive = listenerEnabled && settings.alertsEnabled && !settings.muted
    var showThemeDialog by remember { mutableStateOf(false) }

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
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHindiUi) "सेटिंग्स" else "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                val badgeText = when {
                    settings.offlineModeOnly -> if (isHindiUi) "ऑफलाइन लॉक" else "Strict Offline"
                    networkStatus.isOnline -> networkStatus.transportLabel
                    else -> if (isHindiUi) "ऑफलाइन" else "Offline"
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("settings_network_badge")
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Shop Summary Header Card -> opens My Shop Information
                item(key = "settings_shop_card") {
                    GlassCard(
                        onClick = onOpenShopInformation,
                        contentPadding = 16.dp,
                        modifier = Modifier.testTag("settings_shop_profile_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.infoBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = "Shop Profile",
                                    tint = if (palette.isDark) Color(0xFF60A5FA) else NavyDeep,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = activeShop.ifBlank {
                                        if (isHindiUi) "अपनी दुकान का नाम जोड़ें" else "Set Your Shop Name"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = settings.shopLocation.ifBlank {
                                        if (isHindiUi) "लोकेशन जोड़ने के लिए टैप करें" else "Tap to edit shop name & location"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (soundActive) palette.emeraldSoft else palette.saffronSoft,
                                border = BorderStroke(
                                    1.dp,
                                    if (soundActive) palette.emeraldBorder else palette.saffronBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusDot(active = soundActive)
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (soundActive) "Live" else "Setup",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (soundActive) palette.emerald else palette.saffron
                                    )
                                }
                            }
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.textSecondary
                            )
                        }
                    }
                }

                // 1. Payment Alerts
                item(key = "cat_payment_alerts") {
                    SettingsHubRow(
                        icon = Icons.Filled.Notifications,
                        iconTint = palette.saffron,
                        badgeBg = palette.saffronSoft,
                        title = if (isHindiUi) "पेमेंट अलर्ट" else "Payment Alerts",
                        subtitle = if (isHindiUi) "नोटिफिकेशन, SMS बैकअप व UPI ऐप्स" else "Manage alerts, SMS backup & UPI apps",
                        onClick = onOpenPaymentAlerts,
                        testTag = "settings_cat_payment_alerts"
                    )
                }

                // 2. Voice & Language
                item(key = "cat_voice_language") {
                    SettingsHubRow(
                        icon = Icons.Filled.RecordVoiceOver,
                        iconTint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                        badgeBg = palette.infoBg,
                        title = if (isHindiUi) "आवाज़ और भाषा" else "Voice & Language",
                        subtitle = if (isHindiUi) "13 आवाज़ भाषाएं, ऐप भाषा, थीम व क्रम" else "Voice language, announcement order & app theme",
                        onClick = onOpenVoiceLanguage,
                        testTag = "settings_cat_voice"
                    )
                }

                // 3. Volume Controls
                item(key = "cat_volume_controls") {
                    SettingsHubRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        iconTint = palette.emeraldBright,
                        badgeBg = palette.emeraldSoft,
                        title = if (isHindiUi) "वॉल्यूम नियंत्रण" else "Volume Controls",
                        subtitle = if (isHindiUi) "वॉल्यूम, सेफ लाउड मोड व कॉल पॉज़" else "Volume, Safe Loud Mode & call controls",
                        onClick = onOpenVolumeControls,
                        testTag = "settings_cat_audio"
                    )
                }

                // 4. Permission Center
                item(key = "cat_permission_center") {
                    SettingsHubRow(
                        icon = Icons.Filled.AdminPanelSettings,
                        iconTint = if (listenerEnabled) palette.emerald else palette.saffron,
                        badgeBg = if (listenerEnabled) palette.emeraldSoft else palette.saffronSoft,
                        title = if (isHindiUi) "अनुमति केंद्र (Permissions)" else "Permission Center",
                        subtitle = if (listenerEnabled) {
                            if (isHindiUi) "Notification Access चालू है" else "Notification Access, SMS & Battery status"
                        } else {
                            if (isHindiUi) "ज़रूरी अनुमतियाँ जांचें व चालू करें" else "Review & enable Notification Access & alerts"
                        },
                        onClick = onOpenPermissionCenter,
                        testTag = "settings_cat_permissions"
                    )
                }

                // 5. My Shop Information
                item(key = "cat_shop_information") {
                    SettingsHubRow(
                        icon = Icons.Filled.Storefront,
                        iconTint = if (palette.isDark) Color(0xFF60A5FA) else NavyDeep,
                        badgeBg = palette.infoBg,
                        title = if (isHindiUi) "मेरी दुकान की जानकारी" else "My Shop Information",
                        subtitle = activeShop.ifBlank {
                            if (isHindiUi) "दुकान का नाम और लोकेशन बदलें" else "Shop name & location"
                        },
                        onClick = onOpenShopInformation,
                        testTag = "settings_cat_shop_info"
                    )
                }

                // 6. UPI & QR Management
                item(key = "cat_upi_qr_management") {
                    SettingsHubRow(
                        icon = Icons.Filled.QrCode2,
                        iconTint = palette.emerald,
                        badgeBg = palette.emeraldSoft,
                        title = if (isHindiUi) "UPI और QR प्रबंधन" else "UPI & QR Management",
                        subtitle = settings.upiId.takeIf { it.isNotBlank() }
                            ?: if (isHindiUi) "UPI ID जोड़ें, QR देखें या हटाएं" else "Add, share or delete UPI ID & QR code",
                        onClick = onOpenQrManagement,
                        testTag = "settings_cat_upi_qr"
                    )
                }

                // 7. Privacy & Security
                item(key = "cat_privacy_security") {
                    SettingsHubRow(
                        icon = Icons.Filled.Lock,
                        iconTint = if (palette.isDark) Color(0xFF60A5FA) else NavyDeep,
                        badgeBg = palette.infoBg,
                        title = if (isHindiUi) "प्राइवेसी और सुरक्षा" else "Privacy & Security",
                        subtitle = if (isHindiUi) "ऐप लॉक, टाइमआउट व AES-256 सुरक्षा" else "App lock, timeout, encryption & local security",
                        onClick = onOpenPrivacySecurity,
                        testTag = "settings_cat_privacy"
                    )
                }

                // 8. Backup & Restore
                item(key = "cat_backup_restore") {
                    SettingsHubRow(
                        icon = Icons.Filled.Backup,
                        iconTint = palette.saffron,
                        badgeBg = palette.saffronSoft,
                        title = if (isHindiUi) "बैकअप और रीस्टोर" else "Backup & Restore",
                        subtitle = if (isHindiUi) "Documents में एन्क्रिप्टेड बैकअप" else "Encrypted backup & restore in Documents",
                        onClick = onOpenBackupRestore,
                        testTag = "settings_cat_backup"
                    )
                }

                // Theme selector (Light Mode / Dark Mode / System Default)
                item(key = "cat_theme") {
                    val activeModeLabel = themeModeDisplayName(settings.theme)
                    SettingsHubRow(
                        icon = Icons.Filled.Palette,
                        iconTint = palette.saffron,
                        badgeBg = palette.saffronSoft,
                        title = "Theme",
                        subtitle = "Choose your preferred appearance.",
                        trailingBadge = activeModeLabel,
                        onClick = { showThemeDialog = true },
                        testTag = "settings_cat_theme"
                    )
                }

                // 9. About Sound Box India
                item(key = "cat_about") {
                    SettingsHubRow(
                        icon = Icons.Filled.Info,
                        iconTint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                        badgeBg = palette.infoBg,
                        title = if (isHindiUi) "Sound Box India के बारे में" else "About Sound Box India",
                        subtitle = if (isHindiUi) {
                            "वर्ज़न ${BuildConfig.VERSION_NAME}, बदलाव व अपडेट"
                        } else {
                            "Version ${BuildConfig.VERSION_NAME}, changelog & updates"
                        },
                        onClick = onOpenAbout,
                        testTag = "settings_cat_about"
                    )
                }

                item(key = "settings_credit_footer") {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Sound Box India • Made by Shiv Dev • 100% Offline & Local",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            selectedMode = settings.theme,
            onSelectMode = { mode ->
                onSelectTheme(mode)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }
}

@Composable
fun ThemeSelectionDialog(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = SoundboxTheme.colors
    val options = listOf(
        Triple(ThemeMode.LIGHT, "Light Mode", Icons.Filled.LightMode),
        Triple(ThemeMode.DARK, "Dark Mode", Icons.Filled.DarkMode),
        Triple(ThemeMode.SYSTEM, "System Default", Icons.Filled.BrightnessAuto)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = {
            Column {
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Choose your preferred appearance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_selector_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (mode, label, icon) ->
                    val selected = selectedMode == mode
                    val modeKey = mode.name.lowercase()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.infoBg else palette.secondaryBackground,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) palette.primaryAction else palette.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("theme_option_$modeKey")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) palette.primaryAction else palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = when (mode) {
                                        ThemeMode.LIGHT -> "Bright fintech day theme"
                                        ThemeMode.DARK -> "Comfortable dark mode (#121212)"
                                        ThemeMode.SYSTEM -> "Matches your phone display setting"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "$label selected",
                                    tint = palette.emeraldBright,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .testTag("theme_selected_check_$modeKey")
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.primaryAction, fontWeight = FontWeight.Bold)
            }
        }
    )
}

private fun themeModeDisplayName(mode: ThemeMode): String = when (mode) {
    ThemeMode.LIGHT -> "Light Mode"
    ThemeMode.DARK -> "Dark Mode"
    ThemeMode.SYSTEM -> "System Default"
}

@Composable
private fun SettingsHubRow(
    icon: ImageVector,
    iconTint: Color,
    badgeBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    trailingBadge: String? = null
) {
    val palette = SoundboxTheme.colors
    GlassCard(
        onClick = onClick,
        contentPadding = 14.dp,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!trailingBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.secondaryBackground,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("${testTag}_badge")
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = palette.textSecondary
            )
        }
    }
}
