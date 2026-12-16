package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.model.AmountFormat
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
import com.soundbox.india.tts.MerchantAnnouncementComposer
import com.soundbox.india.tts.TtsVoiceOption
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.LanguageDropdown
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSlider
import com.soundbox.india.ui.components.NeonSwitch
import com.soundbox.india.ui.components.PaymentVerificationDisclaimer
import com.soundbox.india.ui.components.SettingRow
import com.soundbox.india.ui.components.TextEditDialog
import com.soundbox.india.ui.theme.SoundboxTheme
import java.math.BigDecimal

/**
 * Advanced Custom Speech Templates screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentAnnouncementScreen(
    settings: AppSettings,
    voices: List<TtsVoiceOption>,
    onBack: () -> Unit,
    onMerchantEnabled: (Boolean) -> Unit,
    onShopName: (String) -> Unit,
    onOpeningSentence: (String) -> Unit,
    onPaymentTemplate: (String) -> Unit,
    onEndingSentence: (String) -> Unit,
    onAmountFormat: (AmountFormat) -> Unit,
    onLanguage: (Language) -> Unit,
    onVoiceName: (String) -> Unit,
    onSpeechRate: (Float) -> Unit,
    onSpeechPitch: (Float) -> Unit,
    onTestMerchant: () -> Unit,
    onRefreshVoices: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = SoundboxTheme.colors
    var editingShop by remember { mutableStateOf(false) }
    var editingOpening by remember { mutableStateOf(false) }
    var editingPayment by remember { mutableStateOf(false) }
    var editingEnding by remember { mutableStateOf(false) }
    var voiceExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(settings.language) { onRefreshVoices() }

    val previewTime = remember(
        settings.language, settings.shopName, settings.profileName, settings.openingSentence,
        settings.paymentTemplate, settings.endingSentence, settings.thankYouMessage,
        settings.endingNote, settings.amountFormat
    ) { System.currentTimeMillis() }

    val preview = MerchantAnnouncementComposer.compose(
        amount = BigDecimal("500"),
        language = settings.language,
        shopName = settings.shopName,
        profileName = settings.profileName,
        openingSentence = settings.openingSentence,
        paymentTemplate = settings.paymentTemplate,
        endingSentence = settings.endingSentence,
        thankYouMessage = settings.thankYouMessage,
        endingNote = settings.endingNote,
        amountFormat = settings.amountFormat,
        appName = "PhonePe",
        timestampMs = previewTime
    )

    val hasShop = settings.shopName.isNotBlank() || settings.profileName.isNotBlank()
    val selectedVoiceLabel = settings.voiceName.ifBlank { "System default voice" }
    val voiceOptions = remember(voices, settings.voiceName) {
        val withDefault = listOf(TtsVoiceOption("", "System default voice", "")) + voices
        if (settings.voiceName.isNotBlank() && voices.none { it.name == settings.voiceName }) {
            withDefault + TtsVoiceOption(settings.voiceName, settings.voiceName, "")
        } else {
            withDefault
        }
    }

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
                    title = "Payment Announcement",
                    subtitle = "Merchant-style voice for received payments",
                    onBack = onBack
                )
            }

            item { PaymentVerificationDisclaimer() }

            item {
                GlassCard {
                    SettingRow(
                        title = "Payment announcements",
                        subtitle = if (settings.merchantEnabled) {
                            "Spoken aloud when a payment notification is detected"
                        } else {
                            "Off — payments are still recorded in history"
                        }
                    ) {
                        NeonSwitch(checked = settings.merchantEnabled, onCheckedChange = onMerchantEnabled)
                    }
                    HorizontalDivider(color = palette.cardBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "This is a notification-based announcement, not bank-confirmed " +
                            "payment verification. Sound Box India only repeats the amount shown " +
                            "in the payment app's notification — always confirm the credit in " +
                            "your bank/UPI app before handing over goods or services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            item {
                GlassCard {
                    SettingRow(
                        title = "Shop / business name",
                        subtitle = settings.shopName.ifBlank {
                            settings.profileName.ifBlank { "Not set — used by {shop}" }
                        }
                    ) {
                        NeonOutlineButton(
                            text = "Edit",
                            onClick = { editingShop = true },
                            icon = Icons.Filled.Edit
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder)
                    SettingRow(
                        title = "Opening sentence",
                        subtitle = settings.openingSentence.ifBlank { "None — e.g. ध्यान दीजिए!" }
                    ) {
                        NeonOutlineButton(
                            text = "Edit",
                            onClick = { editingOpening = true },
                            icon = Icons.Filled.Edit
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder)
                    SettingRow(
                        title = "Payment announcement",
                        subtitle = settings.paymentTemplate.ifBlank {
                            "Built-in: " + MerchantAnnouncementComposer.defaultTemplate(
                                settings.language, hasShop
                            )
                        }
                    ) {
                        NeonOutlineButton(
                            text = "Edit",
                            onClick = { editingPayment = true },
                            icon = Icons.Filled.Edit
                        )
                    }
                    if (settings.paymentTemplate.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        NeonOutlineButton(
                            text = "Use built-in sentence",
                            onClick = { onPaymentTemplate("") },
                            icon = Icons.Filled.Refresh,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    HorizontalDivider(color = palette.cardBorder)
                    SettingRow(
                        title = "Ending sentence",
                        subtitle = settings.endingSentence.ifBlank {
                            "None — thank-you/ending note from Voice settings is used"
                        }
                    ) {
                        NeonOutlineButton(
                            text = "Edit",
                            onClick = { editingEnding = true },
                            icon = Icons.Filled.Edit
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Text(
                        text = "Smart variables you can use in any sentence:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "{amount}  — payment amount, e.g. 500\n" +
                            "{shop}  — your shop/business name\n" +
                            "{app}  — payment app, e.g. PhonePe\n" +
                            "{time}  — time of the payment, e.g. 05:30 PM",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Hindi example: ध्यान दीजिए! {shop} पर {amount} रुपये प्राप्त हुए हैं।\n" +
                            "English example: Attention please! {shop} received {amount} rupees.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.infoText
                    )
                }
            }

            item {
                GlassCard {
                    Text(
                        text = "Amount formatting",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    AmountFormat.entries.forEach { format ->
                        val selected = settings.amountFormat == format
                        val example = MerchantAnnouncementComposer.formatAmount(
                            BigDecimal("1000"), format, settings.language
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.infoBg else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (selected) palette.primaryAction else palette.cardBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onAmountFormat(format) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = format.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = "₹1,000 spoken as: $example",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = palette.primaryAction)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            item {
                GlassCard {
                    LanguageDropdown(
                        selected = settings.language,
                        onSelect = onLanguage,
                        label = "Announcement language"
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Speech rate · ${"%.2f".format(settings.speechRate)}×",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    NeonSlider(
                        value = settings.speechRate,
                        onValueChange = onSpeechRate,
                        range = AppSettings.MIN_SPEECH..AppSettings.MAX_SPEECH,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Pitch · ${"%.2f".format(settings.speechPitch)}×",
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    NeonSlider(
                        value = settings.speechPitch,
                        onValueChange = onSpeechPitch,
                        range = AppSettings.MIN_SPEECH..AppSettings.MAX_SPEECH,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Voice",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    ExposedDropdownMenuBox(
                        expanded = voiceExpanded,
                        onExpandedChange = { voiceExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = voiceOptions.firstOrNull { it.name == settings.voiceName }?.label
                                ?: selectedVoiceLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Text-to-speech voice") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = voiceExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = voiceExpanded,
                            onDismissRequest = { voiceExpanded = false }
                        ) {
                            voiceOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        onVoiceName(option.name)
                                        voiceExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (voices.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Only the system default voice is available for this language " +
                                "on this device. Install a text-to-speech voice for the language " +
                                "in Android Settings to choose more.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Text(
                        text = "LIVE PREVIEW · SAMPLE ₹500",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.saffron,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Preview only — this sample is not a real payment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }

            item {
                NeonButton(
                    text = "Test announcement · ₹500 sample",
                    onClick = onTestMerchant,
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(
                    text = "Only notifications from supported payment apps with an explicit amount " +
                        "and payment-confirmation wording are announced. Failed, pending, declined " +
                        "and reversed transactions are ignored, and the same payment is never " +
                        "announced twice. Shop name and sentences stay on this device only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }

    if (editingShop) {
        TextEditDialog(
            title = "Shop / business name",
            initial = settings.shopName,
            label = "Used by {shop}",
            allowEmpty = true,
            maxLength = 60,
            onDismiss = { editingShop = false },
            onSave = {
                onShopName(it)
                editingShop = false
            }
        )
    }

    if (editingOpening) {
        TextEditDialog(
            title = "Opening sentence",
            initial = settings.openingSentence,
            label = "Spoken first, e.g. ध्यान दीजिए!",
            allowEmpty = true,
            maxLength = 200,
            onDismiss = { editingOpening = false },
            onSave = {
                onOpeningSentence(it)
                editingOpening = false
            }
        )
    }

    if (editingPayment) {
        TextEditDialog(
            title = "Payment announcement",
            initial = settings.paymentTemplate,
            label = "Use {amount}, {shop}, {app}, {time}",
            allowEmpty = true,
            maxLength = 300,
            onDismiss = { editingPayment = false },
            onSave = {
                onPaymentTemplate(it)
                editingPayment = false
            }
        )
    }

    if (editingEnding) {
        TextEditDialog(
            title = "Ending sentence",
            initial = settings.endingSentence,
            label = "Spoken last, e.g. धन्यवाद!",
            allowEmpty = true,
            maxLength = 200,
            onDismiss = { editingEnding = false },
            onSave = {
                onEndingSentence(it)
                editingEnding = false
            }
        )
    }
}
