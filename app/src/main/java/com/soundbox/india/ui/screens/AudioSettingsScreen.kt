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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonSlider
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.SoundboxTheme
import kotlin.math.roundToInt

/**
 * Audio Settings screen: volume presets, Safe Loud Mode (+15 dB clamped LoudnessEnhancer with honest
 * speaker hardware limits), call-pause control, and active audio output indicator.
 */
@Composable
fun AudioSettingsScreen(
    settings: AppSettings,
    audioOutput: String,
    onBack: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleSafeLoudMode: (Boolean) -> Unit,
    onTogglePauseOnCall: (Boolean) -> Unit,
    onTestSound: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI

    var volumeDraft by remember { mutableFloatStateOf(settings.announcementVolume.toFloat()) }
    LaunchedEffect(settings.announcementVolume) { volumeDraft = settings.announcementVolume.toFloat() }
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
                    modifier = Modifier.testTag("audio_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHindiUi) "ऑडियो सेटिंग्स" else "Audio Settings",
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
                // Output Device Card
                item(key = "audio_output_card") {
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.emeraldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Speaker, contentDescription = null, tint = palette.emerald)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isHindiUi) "वर्तमान ऑडियो आउटपुट" else "Active Audio Output",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = audioOutput,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.emerald,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Volume Control + Presets
                item(key = "audio_volume_card") {
                    val displayVol = volumeDraft.roundToInt()
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = palette.saffron)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isHindiUi) "घोषणा वॉल्यूम" else "Announcement Volume",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.saffronSoft,
                                border = BorderStroke(1.dp, palette.saffronBorder)
                            ) {
                                Text(
                                    text = "$displayVol%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.saffron,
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
                            activeColor = palette.saffron,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_volume_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(50, 80, 100).forEach { preset ->
                                val selected = displayVol == preset
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.saffron else palette.surfaceMuted,
                                    border = if (selected) null else BorderStroke(1.dp, palette.cardBorder),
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
                                            color = if (selected) Color.White else palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Safe Loud Mode & Pause on Call
                item(key = "audio_safety_toggles") {
                    GlassCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (settings.ultraLoudMode) palette.saffronSoft else palette.surfaceMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = if (settings.ultraLoudMode) palette.saffron else palette.textSecondary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isHindiUi) "सेफ लाउड मोड" else "Safe Loud Mode",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (settings.ultraLoudMode) palette.saffron else palette.textSecondary
                                    ) {
                                        Text(
                                            text = "SAFE BOOST",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (isHindiUi) {
                                        "पेमेंट अलर्ट के समय स्पीकर को सुरक्षित अधिकतम स्तर (+15 dB तक) पर रखता है। वास्तविक आवाज़ आपके फोन के स्पीकर पर निर्भर करती है।"
                                    } else {
                                        "Applies a clamped +15 dB clarity boost during alerts and temporarily raises media volume, then restores it. Actual max output depends on device hardware."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.testTag("safe_loud_mode_switch")) {
                                NeonSwitch(
                                    checked = settings.ultraLoudMode,
                                    onCheckedChange = onToggleSafeLoudMode,
                                    activeColor = palette.saffron
                                )
                            }
                        }

                        HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (settings.pauseOnCall) palette.emeraldSoft else palette.surfaceMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhoneInTalk,
                                    contentDescription = null,
                                    tint = if (settings.pauseOnCall) palette.emerald else palette.textSecondary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindiUi) "कॉल के दौरान आवाज़ रोकें" else "Pause Voice During Calls",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (isHindiUi) {
                                        "फोन कॉल के दौरान आवाज़ रोकता है; पेमेंट फिर भी रिकॉर्ड होता है।"
                                    } else {
                                        "Skips voice playback while on an active phone call; payments are still recorded safely."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.testTag("pause_on_call_switch")) {
                                NeonSwitch(
                                    checked = settings.pauseOnCall,
                                    onCheckedChange = onTogglePauseOnCall
                                )
                            }
                        }
                    }
                }

                item(key = "audio_test_button") {
                    SaffronButton(
                        text = if (isHindiUi) "टेस्ट साउंड चलाएं (₹500)" else "Test Sound (₹500)",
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
                            .testTag("audio_test_sound_button")
                    )
                }
            }
        }
    }
}
