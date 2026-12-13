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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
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
import dev.soundbox.local.core.model.Language
import dev.soundbox.local.tts.AnnouncementComposer
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.LanguageDropdown
import dev.soundbox.local.ui.components.NeonButton
import dev.soundbox.local.ui.components.NeonHeader
import dev.soundbox.local.ui.components.NeonSlider
import dev.soundbox.local.ui.components.NeonSwitch
import dev.soundbox.local.ui.components.SettingRow
import dev.soundbox.local.ui.components.TextEditDialog
import dev.soundbox.local.ui.theme.GlassBorder
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.NeonPurple
import dev.soundbox.local.ui.theme.TextPrimary
import dev.soundbox.local.ui.theme.TextSecondary
import java.math.BigDecimal

@Composable
fun VoiceScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onLanguage: (Language) -> Unit,
    onMuted: (Boolean) -> Unit,
    onThankYou: (String) -> Unit,
    onEndingNote: (String) -> Unit,
    onSpeechRate: (Float) -> Unit,
    onSpeechPitch: (Float) -> Unit,
    onTest: () -> Unit,
    onOpenPaymentAnnouncement: () -> Unit = {}
) {
    var editingThankYou by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(
                title = "Voice customization",
                subtitle = "Language, tone and spoken extras",
                onBack = onBack
            )
        }

        item {
            GlassCard(glow = NeonPurple) {
                LanguageDropdown(selected = settings.language, onSelect = onLanguage)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Example: " + AnnouncementComposer.compose(
                        BigDecimal("123"),
                        settings.language,
                        thankYouMessage = "",
                        endingNote = ""
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            GlassCard {
                SettingRow(
                    title = "Mute announcements",
                    subtitle = "Payments are still recorded"
                ) {
                    NeonSwitch(checked = settings.muted, onCheckedChange = onMuted)
                }
                HorizontalDivider(color = GlassBorder)
                Spacer(Modifier.height(10.dp))
                Text("Speech rate · ${"%.2f".format(settings.speechRate)}×", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                NeonSlider(
                    value = settings.speechRate,
                    onValueChange = onSpeechRate,
                    range = AppSettings.MIN_SPEECH..AppSettings.MAX_SPEECH,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text("Pitch · ${"%.2f".format(settings.speechPitch)}×", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                NeonSlider(
                    value = settings.speechPitch,
                    onValueChange = onSpeechPitch,
                    range = AppSettings.MIN_SPEECH..AppSettings.MAX_SPEECH,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(glow = NeonCyan) {
                SettingRow(
                    title = "Thank-you message",
                    subtitle = settings.thankYouMessage.ifBlank { "None" }
                ) {
                    dev.soundbox.local.ui.components.NeonOutlineButton(
                        text = "Edit",
                        onClick = { editingThankYou = true },
                        icon = Icons.Filled.Edit
                    )
                }
                HorizontalDivider(color = GlassBorder)
                SettingRow(
                    title = "Ending note",
                    subtitle = settings.endingNote.ifBlank { "None" }
                ) {
                    dev.soundbox.local.ui.components.NeonOutlineButton(
                        text = "Edit",
                        onClick = { editingNote = true },
                        icon = Icons.Filled.Edit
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
            dev.soundbox.local.ui.components.NeonOutlineButton(
                text = "Payment Announcement settings",
                onClick = onOpenPaymentAnnouncement,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                text = "Speech uses your phone's text-to-speech engine. If the selected Indian " +
                    "language is not installed, the announcement falls back to English. Nothing " +
                    "is sent to a speech server by this app.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }

    if (editingThankYou) {
        TextEditDialog(
            title = "Thank-you message",
            initial = settings.thankYouMessage,
            label = "Spoken after the amount",
            allowEmpty = true,
            maxLength = 200,
            onDismiss = { editingThankYou = false },
            onSave = {
                onThankYou(it)
                editingThankYou = false
            }
        )
    }

    if (editingNote) {
        TextEditDialog(
            title = "Ending note",
            initial = settings.endingNote,
            label = "Spoken last",
            allowEmpty = true,
            maxLength = 200,
            onDismiss = { editingNote = false },
            onSave = {
                onEndingNote(it)
                editingNote = false
            }
        )
    }
}
