package com.soundbox.india.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.soundbox.india.BuildConfig
import com.soundbox.india.R
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.LabeledValue
import com.soundbox.india.ui.components.NeonHeader
import com.soundbox.india.ui.components.PaymentVerificationDisclaimer
import com.soundbox.india.ui.theme.ElectricBlue
import com.soundbox.india.ui.theme.GlassBorder
import com.soundbox.india.ui.theme.NeonCyan
import com.soundbox.india.ui.theme.NeonPurple
import com.soundbox.india.ui.theme.TextPrimary
import com.soundbox.india.ui.theme.TextSecondary

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    signerSha256: String?
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NeonHeader(title = "About", subtitle = "Sound Box India", onBack = onBack)
        }

        item {
            GlassCard(glow = NeonPurple) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "Sound Box India logo",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "SOUND BOX INDIA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Local-only payment announcement companion",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Made by Shiv Dev",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item {
            GlassCard {
                Text(
                    text = "What it does",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                AboutLine("Listens for UPI payment notifications you allow")
                AboutLine("Announces the amount in 13 Indian languages")
                AboutLine("Stores history, team and settings only on this phone")
                AboutLine("Shows daily, weekly and monthly reports")
                AboutLine("Checks for verified app updates")
            }
        }

        item {
            GlassCard(glow = ElectricBlue) {
                Text(
                    text = "Privacy snapshot",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                LabeledValue("Cloud services", "None")
                LabeledValue("Analytics", "None")
                LabeledValue("Advertisements", "None")
                LabeledValue("Data storage", "Room + DataStore (on device)")
                LabeledValue("Encryption", "Android Keystore AES-256-GCM")
                HorizontalDivider(color = GlassBorder)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Signing certificate SHA-256",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = signerSha256 ?: "Unavailable",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            PaymentVerificationDisclaimer()
        }

        item {
            Text(
                text = "Sound Box India is an independent app. It is not affiliated with any bank, " +
                    "UPI app, NPCI or the original A1 Soundbox service. It does not process payments " +
                    "and does not verify that money reached your account.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AboutLine(text: String) {
    Text(
        text = "◆  $text",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    )
}
