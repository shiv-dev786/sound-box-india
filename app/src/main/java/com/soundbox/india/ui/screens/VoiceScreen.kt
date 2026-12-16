package com.soundbox.india.ui.screens

import android.os.SystemClock
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.model.AnnouncementBlock
import com.soundbox.india.core.model.AnnouncementPreset
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.core.model.VoiceGender
import com.soundbox.india.tts.MerchantAnnouncementComposer
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.LanguageDropdown
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSlider
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme
import java.math.BigDecimal

/**
 * Voice Settings screen matching the fintech Voice Settings design:
 * Voice Language pills + All 13 Languages dropdown, Male/Female Voice Type, Announcement Order
 * toggles & up/down reorder, Speech Speed, Live Preview, Test Sound, and Save Settings.
 */
@Composable
fun VoiceScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onLanguage: (Language) -> Unit,
    onVoiceGender: (VoiceGender) -> Unit,
    onSelectPreset: (AnnouncementPreset) -> Unit,
    onToggleBlock: (AnnouncementBlock, Boolean) -> Unit,
    onMoveBlockUp: (AnnouncementBlock) -> Unit,
    onMoveBlockDown: (AnnouncementBlock) -> Unit,
    onSaveShopName: (String) -> Unit,
    onSaveThankYou: (String) -> Unit,
    onSpeechRate: (Float) -> Unit,
    onTest: () -> Unit,
    onOpenPaymentAnnouncement: () -> Unit = {},
    onOpenAppPreferences: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI
    val context = LocalContext.current

    var speedDraft by remember { mutableFloatStateOf(settings.speechRate.coerceIn(0.5f, 2.0f)) }
    LaunchedEffect(settings.speechRate) { speedDraft = settings.speechRate.coerceIn(0.5f, 2.0f) }

    val initialShop = settings.shopName.ifBlank { settings.profileName }
    var shopDraft by remember { mutableStateOf(initialShop) }
    LaunchedEffect(initialShop) { if (shopDraft != initialShop) shopDraft = initialShop }

    var thankYouDraft by remember { mutableStateOf(settings.thankYouMessage) }
    LaunchedEffect(settings.thankYouMessage) { if (thankYouDraft != settings.thankYouMessage) thankYouDraft = settings.thankYouMessage }

    var lastTestMs by remember { mutableLongStateOf(0L) }
    val orderedBlocks = remember(settings.customBlockOrder) {
        AnnouncementBlock.normalizeOrder(settings.customBlockOrder)
    }
    val previewPhrase = remember(settings, shopDraft, thankYouDraft, speedDraft) {
        MerchantAnnouncementComposer.composeFromSettings(
            amount = BigDecimal("500"),
            settings = settings.copy(shopName = shopDraft.trim(), thankYouMessage = thankYouDraft.trim()),
            appName = "PhonePe",
            payerName = "",
            timestampMs = 0L
        )
    }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("voice_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHindiUi) "आवाज़ और भाषा" else "Voice & Language",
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
                // Voice Language Pills + All Languages
                item(key = "voice_language") {
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            text = if (isHindiUi) "आवाज़ की भाषा" else "Voice Language",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Language.HINDI to "Hindi",
                                Language.ENGLISH to "English",
                                Language.HINGLISH to "Hinglish"
                            ).forEach { (lang, label) ->
                                val selected = settings.language == lang
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) palette.emeraldBright else palette.surfaceMuted,
                                    border = if (selected) null else BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onLanguage(lang) }
                                        .testTag("lang_pill_${lang.code}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) Color.White else palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        LanguageDropdown(
                            selected = settings.language,
                            onSelect = onLanguage,
                            label = if (isHindiUi) "सभी 13 भारतीय भाषाएँ" else "All 13 Regional Languages"
                        )
                    }
                }

                // Voice Type (Male / Female)
                item(key = "voice_type") {
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            text = if (isHindiUi) "आवाज़ का प्रकार" else "Voice Type",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                VoiceGender.MALE to Icons.Filled.Person,
                                VoiceGender.FEMALE to Icons.Filled.Face
                            ).forEach { (gender, icon) ->
                                val selected = settings.voiceGender == gender
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) palette.emerald else palette.surfaceMuted,
                                    border = if (selected) null else BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onVoiceGender(gender) }
                                        .testTag("voice_gender_${gender.code}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(icon, contentDescription = null, tint = if (selected) Color.White else palette.textSecondary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = gender.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) Color.White else palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Announcement Order
                item(key = "voice_order") {
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            text = if (isHindiUi) "घोषणा का क्रम" else "Announcement Order",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnnouncementPreset.entries.forEach { preset ->
                                val selected = settings.announcementPreset == preset
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.primaryAction else palette.surfaceMuted,
                                    border = BorderStroke(1.dp, if (selected) palette.primaryAction else palette.cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectPreset(preset) }
                                        .testTag("announcement_preset_${preset.code}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset.titleEn.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Color.White else palette.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            orderedBlocks.forEachIndexed { idx, block ->
                                val enabled = block in settings.enabledBlocks
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surfaceMuted)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (enabled) palette.emeraldBright else palette.cardBorder),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (isHindiUi) block.titleHi else block.titleEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (enabled) palette.textPrimary else palette.textSecondary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onMoveBlockUp(block) },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(30.dp).alpha(if (idx > 0) 1f else 0.3f)
                                    ) {
                                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up", tint = palette.headerIconTint)
                                    }
                                    IconButton(
                                        onClick = { onMoveBlockDown(block) },
                                        enabled = idx < orderedBlocks.lastIndex,
                                        modifier = Modifier.size(30.dp).alpha(if (idx < orderedBlocks.lastIndex) 1f else 0.3f)
                                    ) {
                                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down", tint = palette.headerIconTint)
                                    }
                                    NeonSwitch(
                                        checked = enabled,
                                        onCheckedChange = { onToggleBlock(block, it) }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = shopDraft,
                            onValueChange = { shopDraft = it.take(60) },
                            label = { Text("Shop Name in Voice") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = thankYouDraft,
                            onValueChange = { thankYouDraft = it.take(120) },
                            label = { Text("Thank You Message") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Speed & Preview
                item(key = "voice_speed_preview") {
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Speed, contentDescription = null, tint = palette.saffron)
                                Spacer(Modifier.width(8.dp))
                                Text("Speech Speed", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            }
                            Text("${"%.1f".format(speedDraft)}x", fontWeight = FontWeight.Bold, color = palette.saffron)
                        }
                        NeonSlider(
                            value = speedDraft,
                            onValueChange = { speedDraft = it },
                            onValueChangeFinished = { onSpeechRate(speedDraft) },
                            range = 0.5f..2.0f,
                            activeColor = palette.saffron,
                            modifier = Modifier.fillMaxWidth().testTag("voice_speed_slider")
                        )

                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.emeraldSoft,
                            border = BorderStroke(1.dp, palette.emeraldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text("LIVE PREVIEW", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.emerald)
                                Spacer(Modifier.height(3.dp))
                                Text("\"$previewPhrase\"", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            }
                        }
                    }
                }

                // Actions
                item(key = "voice_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SaffronButton(
                            text = if (isHindiUi) "टेस्ट साउंड सुनें (₹500)" else "Test Sound",
                            onClick = {
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastTestMs >= 1000L) {
                                    lastTestMs = now
                                    onSaveShopName(shopDraft.trim())
                                    onSaveThankYou(thankYouDraft.trim())
                                    onTest()
                                }
                            },
                            icon = Icons.Filled.PlayArrow,
                            modifier = Modifier.fillMaxWidth().testTag("voice_test_sound_button")
                        )
                        NeonButton(
                            text = if (isHindiUi) "सेटिंग्स सेव करें" else "Save Settings",
                            onClick = {
                                onSaveShopName(shopDraft.trim())
                                onSaveThankYou(thankYouDraft.trim())
                                onSpeechRate(speedDraft)
                                Toast.makeText(context, "Voice settings saved ✓", Toast.LENGTH_SHORT).show()
                            },
                            containerColor = palette.emeraldBright,
                            modifier = Modifier.fillMaxWidth().testTag("voice_save_settings_button")
                        )
                        NeonOutlineButton(
                            text = "Advanced Custom Templates & Pitch",
                            onClick = onOpenPaymentAnnouncement,
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            modifier = Modifier.fillMaxWidth()
                        )
                        NeonOutlineButton(
                            text = if (isHindiUi) "ऐप भाषा, लाइट/डार्क थीम व समय" else "App Display, UI Language & Theme",
                            onClick = onOpenAppPreferences,
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_open_app_preferences")
                        )
                    }
                }
            }
        }
    }
}
