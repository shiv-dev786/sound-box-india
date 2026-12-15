package com.soundbox.india.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.CardWhite
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.InfoBlueBg
import com.soundbox.india.ui.theme.NavyDeep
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

@Composable
internal fun SettingsAlertAndVoiceSection(
    settings: AppSettings,
    fullScreenIntentAllowed: Boolean,
    onToggleAnnouncementSound: (Boolean) -> Unit,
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
    onOpenApps: () -> Unit,
    onOpenCustomTemplates: () -> Unit
) {
    val soundOn = settings.alertsEnabled && !settings.muted && settings.merchantEnabled

    var volumeDraft by remember { mutableFloatStateOf(settings.announcementVolume.toFloat()) }
    LaunchedEffect(settings.announcementVolume) { volumeDraft = settings.announcementVolume.toFloat() }

    var speedDraft by remember { mutableFloatStateOf(settings.speechRate.coerceIn(0.6f, 1.6f)) }
    LaunchedEffect(settings.speechRate) { speedDraft = settings.speechRate.coerceIn(0.6f, 1.6f) }

    val initialShop = settings.shopName.ifBlank { settings.profileName }
    var shopDraft by remember { mutableStateOf(initialShop) }
    LaunchedEffect(initialShop) { if (shopDraft != initialShop) shopDraft = initialShop }

    var thankYouDraft by remember { mutableStateOf(settings.thankYouMessage) }
    LaunchedEffect(settings.thankYouMessage) {
        if (thankYouDraft != settings.thankYouMessage) thankYouDraft = settings.thankYouMessage
    }

    val previewSettings = remember(settings, shopDraft, thankYouDraft) {
        settings.copy(shopName = shopDraft.trim(), thankYouMessage = thankYouDraft.trim())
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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Master Payment Announcement Sound
        GlassCard(contentPadding = 16.dp) {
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
                Box(modifier = Modifier.testTag("settings_announcement_sound_switch")) {
                    NeonSwitch(
                        checked = soundOn,
                        onCheckedChange = onToggleAnnouncementSound,
                        activeColor = EmeraldGreen
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (soundOn) EmeraldSoft else SaffronSoft,
                border = BorderStroke(1.dp, if (soundOn) EmeraldBorder else SaffronBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (soundOn) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = if (soundOn) EmeraldGreen else SaffronOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (soundOn) {
                            "Sound is ON — every incoming payment announces immediately"
                        } else {
                            "Sound is OFF — payments are still saved silently in History"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (soundOn) EmeraldGreen else SaffronOrange
                    )
                }
            }
        }

        // 2. Volume & 300% Loud Mode
        GlassCard(contentPadding = 16.dp) {
            val displayVol = volumeDraft.roundToInt()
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
                    .testTag("settings_volume_slider")
            )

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
                            modifier = Modifier.padding(vertical = 9.dp),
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

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (settings.ultraLoudMode) SaffronSoft else OffWhiteBg,
                border = BorderStroke(1.dp, if (settings.ultraLoudMode) SaffronBorder else CardBorder),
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
                            text = "अल्ट्रा लाउड मोड • Auto-maxes speaker + 300% gain during payment alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.testTag("ultra_loud_mode_switch")) {
                        NeonSwitch(
                            checked = settings.ultraLoudMode,
                            onCheckedChange = onToggleUltraLoudMode,
                            activeColor = SaffronOrange
                        )
                    }
                }
            }
        }

        // 3. Voice Language, Gender & Speed
        GlassCard(contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Voice Language & Type",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Language.HINDI to "हिंदी (Hindi)",
                    Language.ENGLISH to "English",
                    Language.HINGLISH to "Hinglish"
                ).forEach { (lang, label) ->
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

            Spacer(Modifier.height(14.dp))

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

            Spacer(Modifier.height(14.dp))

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

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(Modifier.height(4.dp))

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

        // 4. Custom Announcement Order & Phrase Builder
        GlassCard(contentPadding = 16.dp) {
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
                        text = "Custom Announcement Order",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SlatePrimary
                    )
                    Text(
                        text = "बोलने का क्रम और धन्यवाद संदेश बदलें",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnnouncementPreset.entries.forEach { preset ->
                    val selected = settings.announcementPreset == preset
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) InfoBlueBg else OffWhiteBg,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) RoyalBlue else CardBorder),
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

            if (settings.announcementPreset == AnnouncementPreset.CUSTOM) {
                Spacer(Modifier.height(12.dp))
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

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CardBorder)
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = shopDraft,
                onValueChange = {
                    shopDraft = it.take(60)
                    onSaveShopName(shopDraft.trim())
                },
                label = { Text("Shop Name / दुकान का नाम") },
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

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = thankYouDraft,
                onValueChange = {
                    thankYouDraft = it.take(120)
                    onSaveThankYou(thankYouDraft.trim())
                },
                label = { Text("Thank You Phrase / धन्यवाद संदेश") },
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

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Spacer(Modifier.height(12.dp))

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

            Spacer(Modifier.height(10.dp))

            SaffronButton(
                text = "Preview & Test Custom Voice",
                onClick = onTestSound,
                icon = Icons.Filled.PlayArrow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preview_custom_voice_button")
            )
        }

        // 5. Full-Screen Payment Pop-Up & Auto-Dismiss Timer
        GlassCard(contentPadding = 16.dp) {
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

            if (settings.fullScreenPopupEnabled) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(Modifier.height(10.dp))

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
                    Spacer(Modifier.height(10.dp))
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
}
