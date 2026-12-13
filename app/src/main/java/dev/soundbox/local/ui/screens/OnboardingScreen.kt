package dev.soundbox.local.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.soundbox.local.core.model.Language
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.LanguageDropdown
import dev.soundbox.local.ui.components.NeonButton
import dev.soundbox.local.ui.components.NeonIconBadge
import dev.soundbox.local.ui.components.NeonOutlineButton
import dev.soundbox.local.ui.components.PaymentVerificationDisclaimer
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.SuccessMint
import dev.soundbox.local.ui.theme.TextPrimary
import dev.soundbox.local.ui.theme.TextSecondary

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
    val canFinish = name.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        NeonIconBadge(Icons.Filled.Notifications, tint = NeonCyan, size = 64.dp)
        Text(
            text = "SOUND BOX INDIA",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Text(
            text = "Get a spoken alert for every UPI payment you receive. Everything stays on this phone.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )

        GlassCard {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(48) },
                label = { Text("Business or your name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            LanguageDropdown(
                selected = language,
                onSelect = { language = it }
            )
        }

        GlassCard(glow = if (listenerEnabled) SuccessMint else NeonCyan) {
            Text(
                text = "Allow payment alerts",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Android needs notification access so the app can read payment alerts from your UPI apps.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(12.dp))
            NeonOutlineButton(
                text = if (listenerEnabled) "Notification access is on" else "Open notification access",
                onClick = onOpenNotificationSettings,
                modifier = Modifier.fillMaxWidth()
            )
            if (listenerEnabled) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = SuccessMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "  Ready to listen",
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessMint
                    )
                }
            }
        }

        NeonButton(
            text = "Start using Sound Box India",
            onClick = { onFinish(name.trim(), language) },
            enabled = canFinish,
            modifier = Modifier.fillMaxWidth()
        )

        PaymentVerificationDisclaimer()

        Text(
            text = "No account, no cloud sync, no payment processing. Data is stored only on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
