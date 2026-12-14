package com.soundbox.india.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soundbox.india.R
import com.soundbox.india.core.model.Language
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.PaymentVerificationDisclaimer
import com.soundbox.india.ui.components.SaffronButton
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.OffWhiteBg
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary
import com.soundbox.india.ui.theme.SurfaceMuted

@Composable
fun OnboardingScreen(
    initialName: String,
    initialLanguage: Language,
    listenerEnabled: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onFinish: (String, Language) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var language by remember { mutableStateOf(initialLanguage) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBg)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Deep Navy Brand Hero
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(68.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "Sound Box India icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "Sound Box India",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    TricolorAccentBar()
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "भारत का अपना पेमेंट साउंड बॉक्स",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Instant voice alerts for every UPI payment you receive. Works 100% locally on your phone — no login required.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCard {
                Text(
                    text = "Your Shop Setup / दुकान की जानकारी",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(48) },
                    label = { Text("Shop or Owner Name") },
                    placeholder = { Text("Enter your shop name (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Announcement Language / आवाज़ की भाषा",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Language.HINDI to "हिंदी",
                        Language.ENGLISH to "English",
                        Language.HINGLISH to "Hinglish"
                    ).forEach { (lang, label) ->
                        val selected = language == lang
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) NavyDeep else SurfaceMuted,
                            border = if (selected) null else BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { language = lang }
                                .testTag("onboarding_lang_${lang.code}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else SlatePrimary
                                )
                            }
                        }
                    }
                }
            }

            GlassCard(
                containerColor = if (listenerEnabled) EmeraldSoft else Color.White,
                borderColor = if (listenerEnabled) EmeraldBorder else CardBorder
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (listenerEnabled) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = if (listenerEnabled) EmeraldGreen else NavyDeep,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Allow Payment Alerts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Text(
                            text = "Grant notification access so Sound Box India can announce incoming UPI payments.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                NeonOutlineButton(
                    text = if (listenerEnabled) "Notification Access Enabled ✓" else "Open Notification Access",
                    onClick = onOpenNotificationSettings,
                    tint = if (listenerEnabled) EmeraldGreen else NavyDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_notification_access_button")
                )
            }

            SaffronButton(
                text = "Start Sound Box India",
                onClick = { onFinish(name.trim(), language) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_start_button")
            )

            PaymentVerificationDisclaimer()

            Text(
                text = "No account, no cloud sync, no fake data. Everything stays encrypted on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = SlateSecondary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
    }
}
