package com.soundbox.india.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.R
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AnnouncementBlock
import com.soundbox.india.core.model.AnnouncementPreset
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PopupAutoDismiss
import com.soundbox.india.core.model.VoiceGender
import com.soundbox.india.tts.MerchantAnnouncementComposer
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSlider
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.CardWhite
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.InfoBlueBg
import com.soundbox.india.ui.theme.InfoBlueBorder
import com.soundbox.india.ui.theme.InfoBlueText
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.OffWhiteBg
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronBorder
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SaffronSoft
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary
import com.soundbox.india.ui.theme.SurfaceMuted
import java.math.BigDecimal
import kotlin.math.roundToInt

private const val TEST_CLICK_DEBOUNCE_MS = 1_000L

@Composable
fun AlertScreen(
    settings: AppSettings,
    listenerEnabled: Boolean,
    batteryExempt: Boolean = true,
    fullScreenIntentAllowed: Boolean = true,
    onToggleAnnouncementSound: (Boolean) -> Unit,
    onToggleBankSms: (Boolean) -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onOpenAppInfoSettings: () -> Unit = {},
    onToggleFullScreenPopup: (Boolean) -> Unit,
    onSelectPopupAutoDismiss: (PopupAutoDismiss) -> Unit,
    onOpenFullScreenIntentSettings: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleUltraLoudMode: (Boolean) -> Unit,
    onLanguageSelect: (Language) -> Unit,
    onVoiceGenderSelect: (VoiceGender) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSelectPreset: (AnnouncementPreset) -> Unit,
    onToggleBlock: (AnnouncementBlock, Boolean) -> Unit,
    onMoveBlockUp: (AnnouncementBlock) -> Unit,
    onMoveBlockDown: (AnnouncementBlock) -> Unit,
    onSaveShopName: (String) -> Unit,
    onSaveThankYou: (String) -> Unit,
    onTestSound: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenCustomTemplates: () -> Unit
) {
    val soundOn = settings.alertsEnabled && !settings.muted && settings.merchantEnabled

    // Local slider draft states for buttery-smooth 60/120fps dragging (commits on release).
    var volumeDraft by remember { mutableFloatStateOf(settings.announcementVolume.toFloat()) }
    LaunchedEffect(settings.announcementVolume) {
        volumeDraft = settings.announcementVolume.toFloat()
    }

    var speedDraft by remember { mutableFloatStateOf(settings.speechRate.coerceIn(0.6f, 1.6f)) }
    LaunchedEffect(settings.speechRate) {
        speedDraft = settings.speechRate.coerceIn(0.6f, 1.6f)
    }

    // Editable Shop Name & Custom Thank You drafts for the phrase builder.
    val initialShop = settings.shopName.ifBlank { settings.profileName }
    var shopDraft by remember { mutableStateOf(initialShop) }
    LaunchedEffect(initialShop) {
        if (shopDraft != initialShop) shopDraft = initialShop
    }

    var thankYouDraft by remember { mutableStateOf(settings.thankYouMessage) }
    LaunchedEffect(settings.thankYouMessage) {
        if (thankYouDraft != settings.thankYouMessage) thankYouDraft = settings.thankYouMessage
    }

    // Strict 1000ms UI click debounce for all Test Sound buttons (paired with AnnouncementQueue debounce).
    var lastTestClickMs by remember { mutableLongStateOf(0L) }
    fun triggerDebouncedTest(commitDrafts: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTestClickMs < TEST_CLICK_DEBOUNCE_MS) return
        lastTestClickMs = now
        if (commitDrafts) {
            if (shopDraft.trim() != initialShop) onSaveShopName(shopDraft.trim())
            if (thankYouDraft.trim() != settings.thankYouMessage) onSaveThankYou(thankYouDraft.trim())
        }
        onTestSound()
    }

    val previewSettings = remember(settings, shopDraft, thankYouDraft) {
        settings.copy(
            shopName = shopDraft.trim(),
            thankYouMessage = thankYouDraft.trim()
        )
    }
    val samplePhrase = remember(previewSettings) {
        MerchantAnnouncementComposer.composeFromSettings(
            amount = BigDecimal("500"),
            settings = previewSettings,
            appName = "PhonePe",
            payerName = "",
            timestampMs = 0L
        )
    }

    val orderedBlocks = remember(settings.customBlockOrder) {
        AnnouncementBlock.normalizeOrder(settings.customBlockOrder)
    }
    val thankYouSuggestions = remember {
        listOf("धन्यवाद!", "फिर पधारें!", "Thank you!", "Visit again!")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: App branding + Bold Alert title + Compact Soundbox illustration
        item(key = "alert_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Sound Box India",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Spacer(Modifier.width(8.dp))
                            TricolorAccentBar()
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Alert",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Payment sound announcement settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.size(62.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_logo),
                            contentDescription = "Sound Box India icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Card 1 — Payment Announcement Sound
        item(key = "alert_master_toggle") {
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (soundOn) EmeraldSoft else SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = if (soundOn) EmeraldGreen else SlateSecondary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Payment Announcement Sound",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Text(
                            text = "भुगतान आवाज़ अलर्ट",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    NeonSwitch(
                        checked = soundOn,
                        onCheckedChange = onToggleAnnouncementSound,
                        activeColor = EmeraldGreen
                    )
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (soundOn) EmeraldSoft else SaffronSoft,
                    border = BorderStroke(1.dp, if (soundOn) EmeraldBorder else SaffronBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (soundOn) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (soundOn) EmeraldGreen else SaffronOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (soundOn) {
                                "Sound is ON — you will hear every payment instantly"
                            } else {
                                "Sound is OFF — payments will still be saved in History silently"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (soundOn) EmeraldGreen else SaffronOrange
                        )
                    }
                }

                if (!listenerEnabled) {
                    Spacer(Modifier.height(10.dp))
                    NeonOutlineButton(
                        text = "Grant Notification Access for Alerts",
                        onClick = onOpenListenerSettings,
                        tint = SaffronOrange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grant_notification_access_button")
                    )
                }
            }
        }

        // Card 1B — Full-Screen Payment Pop-Up & Auto-Dismiss Timer
        item(key = "alert_fullscreen_popup_card") {
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (settings.fullScreenPopupEnabled) EmeraldSoft else SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = null,
                            tint = if (settings.fullScreenPopupEnabled) EmeraldGreen else SlateSecondary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Full-Screen Payment Pop-Up",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Text(
                            text = "फुल-स्क्रीन पेमेंट पॉप-अप",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    Box(modifier = Modifier.testTag("fullscreen_popup_switch")) {
                        NeonSwitch(
                            checked = settings.fullScreenPopupEnabled,
                            onCheckedChange = onToggleFullScreenPopup,
                            activeColor = EmeraldGreen
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (settings.fullScreenPopupEnabled) {
                        "Shows an instant full-screen payment confirmation over the app or lock screen whenever a real UPI payment arrives."
                    } else {
                        "Pop-up screen is OFF — voice announcements and local history continue normally."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )

                if (settings.fullScreenPopupEnabled) {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Auto-Dismiss Timer / ऑटो-क्लोज़ टाइमर",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateSecondary
                        )
                    }
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PopupAutoDismiss.entries.forEach { option ->
                            val selected = settings.popupAutoDismiss == option
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) NavyDeep else SurfaceMuted,
                                border = if (selected) null else BorderStroke(1.dp, CardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectPopupAutoDismiss(option) }
                                    .testTag("popup_dismiss_${option.code}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = if (option == PopupAutoDismiss.MANUAL) {
                                            option.labelEn
                                        } else {
                                            "After ${option.labelEn}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else SlatePrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = option.labelHi,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White.copy(alpha = 0.78f) else SlateSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (!fullScreenIntentAllowed) {
                        Spacer(Modifier.height(12.dp))
                        NeonOutlineButton(
                            text = "Allow Payment Alert Notifications in Settings",
                            onClick = onOpenFullScreenIntentSettings,
                            tint = RoyalBlue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("allow_fullscreen_intent_button")
                        )
                    }
                }
            }
        }

        // Card 1C — Bank SMS Alert Detector (Optional Local Fallback, OFF by Default)
        item(key = "alert_bank_sms_card") {
            val bankSmsActive = settings.smsMode && listenerEnabled
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (bankSmsActive) EmeraldSoft else SurfaceMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sms,
                            contentDescription = null,
                            tint = if (bankSmsActive) EmeraldGreen else SlateSecondary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Bank SMS Notification Backup",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Text(
                            text = "बैंक मैसेज नोटिफ़िकेशन बैकअप",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    Box(modifier = Modifier.testTag("bank_sms_detector_switch")) {
                        NeonSwitch(
                            checked = bankSmsActive,
                            onCheckedChange = onToggleBankSms,
                            activeColor = EmeraldGreen
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (bankSmsActive) EmeraldSoft else OffWhiteBg,
                    border = BorderStroke(1.dp, if (bankSmsActive) EmeraldBorder else CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (bankSmsActive) Icons.Filled.CheckCircle else Icons.Filled.Info,
                            contentDescription = null,
                            tint = if (bankSmsActive) EmeraldGreen else RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (bankSmsActive) {
                                "Active — reads bank credit alerts from your Messages notifications locally as backup if GPay/PhonePe notifications are delayed (auto-skips duplicates)."
                            } else {
                                "OFF by default. Turn ON as a 100% local backup if UPI app notifications are missed. Uses existing Notification Access — zero SMS permissions needed."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (bankSmsActive) EmeraldGreen else SlateSecondary
                        )
                    }
                }
            }
        }

        // Card 1D — Battery & Background Protection
        item(key = "alert_battery_protection_card") {
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (batteryExempt) EmeraldSoft else SaffronSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BatteryChargingFull,
                            contentDescription = null,
                            tint = if (batteryExempt) EmeraldGreen else SaffronOrange
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Battery & Background Protection",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Text(
                            text = "बैटरी व बैकग्राउंड सेटिंग",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (batteryExempt) EmeraldSoft else SaffronSoft,
                        border = BorderStroke(1.dp, if (batteryExempt) EmeraldBorder else SaffronBorder)
                    ) {
                        Text(
                            text = if (batteryExempt) "Unrestricted ✓" else "Restricted",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (batteryExempt) EmeraldGreen else SaffronOrange,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = if (batteryExempt) {
                        "Background protection is enabled. Voice announcements continue reliably even with the screen locked or status-bar alerts cleared."
                    } else {
                        "Android battery saver may pause payment voice alerts in the background. Set Battery usage to Unrestricted so every payment announces."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )

                Spacer(Modifier.height(12.dp))

                NeonOutlineButton(
                    text = if (batteryExempt) {
                        "Manage Battery Optimization Settings"
                    } else {
                        "Disable Battery Restrictions (Recommended)"
                    },
                    onClick = onOpenBatterySettings,
                    tint = if (batteryExempt) RoyalBlue else SaffronOrange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_battery_settings_button")
                )

                if (!batteryExempt) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenAppInfoSettings)
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("alert_app_info_battery_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "MIUI / Samsung / Vivo? Open App Info → Battery",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = RoyalBlue
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Card 2 — Announcement Volume
        item(key = "alert_volume_card") {
            val displayVol = volumeDraft.roundToInt()
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = SaffronOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Announcement Volume",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SaffronSoft,
                        border = BorderStroke(1.dp, SaffronBorder)
                    ) {
                        Text(
                            text = "$displayVol%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SaffronOrange,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                NeonSlider(
                    value = volumeDraft,
                    onValueChange = { volumeDraft = it },
                    onValueChangeFinished = { onVolumeChange(volumeDraft.roundToInt()) },
                    range = 0f..100f,
                    activeColor = SaffronOrange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_volume_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Low", style = MaterialTheme.typography.labelSmall, color = SlateSecondary)
                    Text("High", style = MaterialTheme.typography.labelSmall, color = SlateSecondary)
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(50, 80, 100).forEach { preset ->
                        val selected = displayVol == preset
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) SaffronOrange else SurfaceMuted,
                            border = if (selected) null else BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    volumeDraft = preset.toFloat()
                                    onVolumeChange(preset)
                                }
                                .testTag("volume_preset_$preset")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$preset%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else SlatePrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(Modifier.height(12.dp))

                // 300% Ultra-Loud Audio Boost & System Volume Override Toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (settings.ultraLoudMode) SaffronSoft else OffWhiteBg,
                    border = BorderStroke(
                        1.dp,
                        if (settings.ultraLoudMode) SaffronBorder else CardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "300% Loud Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SlatePrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (settings.ultraLoudMode) SaffronOrange else SlateSecondary
                                ) {
                                    Text(
                                        text = "MAX BOOST",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "अल्ट्रा लाउड मोड • Auto-maxes speaker volume + 300% gain during alerts, then restores your volume",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        NeonSwitch(
                            checked = settings.ultraLoudMode,
                            onCheckedChange = onToggleUltraLoudMode,
                            activeColor = SaffronOrange
                        )
                    }
                }
            }
        }

        // Card 3 — Voice & Language Settings
        item(key = "alert_voice_language_card") {
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Voice & Language Settings",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SlatePrimary
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Announcement Language / भाषा",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateSecondary
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val primaryLanguages = remember {
                        listOf(
                            Language.HINDI to "हिंदी (Hindi)",
                            Language.ENGLISH to "English",
                            Language.HINGLISH to "Hinglish"
                        )
                    }
                    primaryLanguages.forEach { (lang, label) ->
                        val selected = settings.language == lang
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) NavyDeep else SurfaceMuted,
                            border = if (selected) null else BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { onLanguageSelect(lang) }
                                .testTag("lang_pill_${lang.code}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else SlatePrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(Modifier.height(14.dp))

                // Voice Type: Segmented Selector for Male & Female
                Text(
                    text = "Voice Type / आवाज़ का प्रकार",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateSecondary
                )
                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceMuted,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(
                            VoiceGender.MALE to Icons.Filled.Person,
                            VoiceGender.FEMALE to Icons.Filled.Face
                        ).forEach { (gender, icon) ->
                            val selected = settings.voiceGender == gender
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) NavyDeep else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onVoiceGenderSelect(gender) }
                                    .testTag("voice_gender_${gender.code}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else SlateSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = gender.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else SlatePrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(Modifier.height(14.dp))

                // Voice Speed Slider (Slow / Normal / Fast)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Voice Speed",
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateSecondary
                        )
                    }
                    Text(
                        text = when {
                            speedDraft < 0.85f -> "Slow (${"%.1f".format(speedDraft)}x)"
                            speedDraft > 1.15f -> "Fast (${"%.1f".format(speedDraft)}x)"
                            else -> "Normal (${"%.1f".format(speedDraft)}x)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                }

                NeonSlider(
                    value = speedDraft,
                    onValueChange = { speedDraft = it },
                    onValueChangeFinished = { onSpeechRateChange(speedDraft) },
                    range = 0.6f..1.6f,
                    activeColor = RoyalBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_speed_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Slow", style = MaterialTheme.typography.labelSmall, color = SlateSecondary)
                    Text("Normal", style = MaterialTheme.typography.labelSmall, color = SlateSecondary)
                    Text("Fast", style = MaterialTheme.typography.labelSmall, color = SlateSecondary)
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(Modifier.height(6.dp))

                // Links to existing UPI app controls & advanced templates
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenApps)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Apps, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Manage UPI Apps",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = SlatePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SlateSecondary)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenCustomTemplates)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Advanced Voice & Amount Format",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = SlatePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SlateSecondary)
                }
            }
        }

        // Card 4 — Customize Announcement Order & Phrase Builder
        item(key = "alert_customize_announcement_card") {
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SaffronSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = SaffronOrange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Customize Announcement",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Text(
                            text = "अनाउंसमेंट कस्टमाइज़ करें • ऑर्डर और संदेश बदलें",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Announcement Order / बोलने का क्रम",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateSecondary
                )
                Spacer(Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnnouncementPreset.entries.forEach { preset ->
                        val selected = settings.announcementPreset == preset
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) InfoBlueBg else OffWhiteBg,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) RoyalBlue else CardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectPreset(preset) }
                                .testTag("announcement_preset_${preset.code}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) RoyalBlue else Color.Transparent)
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Transparent,
                                            border = BorderStroke(1.5.dp, SlateSecondary),
                                            modifier = Modifier.fillMaxSize()
                                        ) {}
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = preset.titleEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) NavyDeep else SlatePrimary
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "• ${preset.titleHi}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) RoyalBlue else SlateSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = preset.subtitleEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Reorderable 4-block custom builder (always visible when Custom is selected, or toggleable)
                if (settings.announcementPreset == AnnouncementPreset.CUSTOM) {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Custom Block Order / क्रम ऊपर-नीचे करें",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = NavyDeep
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Toggle blocks ON/OFF and tap arrows to change speaking order.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary
                    )
                    Spacer(Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        orderedBlocks.forEachIndexed { index, block ->
                            val enabled = block in settings.enabledBlocks
                            val canMoveUp = index > 0
                            val canMoveDown = index < orderedBlocks.lastIndex

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (enabled) CardWhite else SurfaceMuted,
                                border = BorderStroke(1.dp, if (enabled) EmeraldBorder else CardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_block_${block.code}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Position pill
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (enabled) EmeraldSoft else CardBorder),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (enabled) EmeraldGreen else SlateSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = block.titleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (enabled) SlatePrimary else SlateSecondary
                                        )
                                        Text(
                                            text = block.titleHi,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateSecondary
                                        )
                                    }
                                    // Up/Down reorder buttons
                                    IconButton(
                                        onClick = { onMoveBlockUp(block) },
                                        enabled = canMoveUp,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .alpha(if (canMoveUp) 1f else 0.3f)
                                            .testTag("move_up_${block.code}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = "Move ${block.titleEn} up",
                                            tint = NavyDeep,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveBlockDown(block) },
                                        enabled = canMoveDown,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .alpha(if (canMoveDown) 1f else 0.3f)
                                            .testTag("move_down_${block.code}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "Move ${block.titleEn} down",
                                            tint = NavyDeep,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    NeonSwitch(
                                        checked = enabled,
                                        onCheckedChange = { onToggleBlock(block, it) },
                                        activeColor = EmeraldGreen
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(Modifier.height(12.dp))

                // Editable Shop Name & Custom Thank You / Closing Phrase
                Text(
                    text = "Shop Name / दुकान का नाम",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateSecondary
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = shopDraft,
                    onValueChange = {
                        shopDraft = it.take(60)
                        onSaveShopName(shopDraft.trim())
                    },
                    placeholder = {
                        Text(
                            text = "Enter your shop name (optional)",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OffWhiteBg,
                        unfocusedContainerColor = OffWhiteBg,
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customize_shop_name_input")
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Thank You / Closing Phrase / धन्यवाद संदेश",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SlateSecondary
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = thankYouDraft,
                    onValueChange = {
                        thankYouDraft = it.take(120)
                        onSaveThankYou(thankYouDraft.trim())
                    },
                    placeholder = {
                        Text(
                            text = if (settings.language == Language.HINDI) "धन्यवाद!" else "Thank you!",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OffWhiteBg,
                        unfocusedContainerColor = OffWhiteBg,
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customize_thank_you_input")
                )

                Spacer(Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(thankYouSuggestions, key = { it }) { chip ->
                        val selected = thankYouDraft.trim() == chip
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) NavyDeep else SurfaceMuted,
                            border = BorderStroke(1.dp, if (selected) NavyDeep else CardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    thankYouDraft = chip
                                    onSaveThankYou(chip)
                                }
                        ) {
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else SlatePrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Live Preview Box + Preview & Test Custom Voice Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "LIVE VOICE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "\"$samplePhrase\"",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SlatePrimary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                SaffronButton(
                    text = "Preview & Test Custom Voice",
                    onClick = { triggerDebouncedTest(commitDrafts = true) },
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preview_custom_voice_button")
                )
            }
        }

        // Card 5 — Test Sound Preview
        item(key = "alert_test_sound_card") {
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = 16.dp
            ) {
                Text(
                    text = "Test Sound Preview / आवाज़ टेस्ट करें",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OffWhiteBg,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("₹", fontWeight = FontWeight.Bold, color = EmeraldGreen)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "₹500 received • UPI",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SlatePrimary
                                    )
                                    Text(
                                        text = "${settings.voiceGender.label} • ${settings.language.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateSecondary
                                    )
                                }
                            }
                            AudioWaveformGraphic(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(26.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "\"$samplePhrase\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                SaffronButton(
                    text = "Test Sound — Play Sample Announcement",
                    onClick = { triggerDebouncedTest(commitDrafts = false) },
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_test_sound_button")
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = if (settings.lastTestedAt > 0L) {
                        "Last tested: ${Formatters.dateTime(settings.lastTestedAt)}"
                    } else {
                        "Last tested: Not tested yet"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary
                )
            }
        }

        // Bottom Tip Banner
        item(key = "alert_tip_banner") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(14.dp),
                color = InfoBlueBg,
                border = BorderStroke(1.dp, InfoBlueBorder)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = InfoBlueText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Tip: Keep volume high in a noisy shop. Sound also plays on connected Bluetooth speaker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InfoBlueText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioWaveformGraphic(modifier: Modifier = Modifier) {
    val heights = remember { listOf(0.35f, 0.7f, 1.0f, 0.55f, 0.88f, 0.45f, 0.75f, 0.95f, 0.5f, 0.3f) }
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val barWidth = size.width / (heights.size * 1.8f)
        val gap = (size.width - barWidth * heights.size) / (heights.size - 1).coerceAtLeast(1)
        heights.forEachIndexed { i, fraction ->
            val h = size.height * fraction
            val x = i * (barWidth + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = if (i % 2 == 0) SaffronOrange else EmeraldGreen,
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
