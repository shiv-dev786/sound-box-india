package dev.soundbox.local.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.soundbox.local.R
import dev.soundbox.local.core.common.Formatters
import dev.soundbox.local.core.model.AppSettings
import dev.soundbox.local.core.model.Transaction
import dev.soundbox.local.domain.Analytics
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.NeonIconBadge
import dev.soundbox.local.ui.components.SectionLabel
import dev.soundbox.local.ui.components.StatusPill
import dev.soundbox.local.ui.components.TransactionRow
import dev.soundbox.local.ui.theme.ElectricBlue
import dev.soundbox.local.ui.theme.ErrorPink
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.NeonPurple
import dev.soundbox.local.ui.theme.SuccessMint
import dev.soundbox.local.ui.theme.TextPrimary
import dev.soundbox.local.ui.theme.TextSecondary
import dev.soundbox.local.ui.theme.WarningAmber

@Composable
fun HomeScreen(
    settings: AppSettings,
    transactions: List<Transaction>,
    listenerEnabled: Boolean,
    lastEvent: String?,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenUpdate: () -> Unit,
    onTestSound: () -> Unit,
    onEnableMonitoring: () -> Unit,
    onReplay: (Transaction) -> Unit
) {
    val today = remember(transactions) {
        val now = System.currentTimeMillis()
        Analytics.inRange(transactions, Formatters.startOfDay(now), Formatters.endOfDay(now))
    }
    val summary = remember(today) { Analytics.summary(today) }
    val week = remember(transactions) { Analytics.dailyTotals(transactions, 7) }
    val recent = remember(transactions) { transactions.take(5) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "SOUND BOX INDIA",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            Text(
                                text = settings.profileName.ifBlank { "Namaste" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = NeonCyan)
                }
            }
        }

        item {
            HeroCard(
                total = Formatters.money(summary.total),
                count = summary.count,
                largest = Formatters.money(summary.largest),
                listening = listenerEnabled,
                week = week.map { it.total.toFloat() },
                onTestSound = onTestSound
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile("Voice", Icons.Filled.PlayArrow, NeonPurple, Modifier.weight(1f), onOpenVoice)
                QuickTile("Apps", Icons.Filled.List, ElectricBlue, Modifier.weight(1f), onOpenApps)
                QuickTile("Alerts", Icons.Filled.Notifications, NeonCyan, Modifier.weight(1f), onOpenAlerts)
                QuickTile("Update", Icons.Filled.Refresh, WarningAmber, Modifier.weight(1f), onOpenUpdate)
            }
        }

        if (!listenerEnabled) {
            item {
                GlassCard(glow = ErrorPink) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = ErrorPink)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Payment alerts need permission",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Grant notification access to hear payments.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        TextButton(onClick = onEnableMonitoring) {
                            Text("Enable", color = NeonCyan)
                        }
                    }
                }
            }
        }

        if (!lastEvent.isNullOrBlank()) {
            item {
                GlassCard(glow = ElectricBlue, contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NeonIconBadge(Icons.Filled.Notifications, tint = NeonCyan, size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = lastEvent,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel("Recent payments")
                TextButton(onClick = onOpenHistory) { Text("View all", color = NeonCyan) }
            }
        }

        if (recent.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeonIconBadge(Icons.Filled.Notifications, size = 48.dp)
                        Text(
                            text = "No payments recorded yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "When a UPI payment notification arrives, the amount is announced and saved here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        dev.soundbox.local.ui.components.NeonOutlineButton(
                            text = "Hear a sample",
                            onClick = onTestSound
                        )
                    }
                }
            }
        } else {
            item {
                GlassCard(contentPadding = 12.dp) {
                    recent.forEach { transaction ->
                        TransactionRow(
                            transaction = transaction,
                            onReplay = { onReplay(transaction) }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "All data stays on this device. No sign-in, no cloud, no analytics.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HeroCard(
    total: String,
    count: Int,
    largest: String,
    listening: Boolean,
    week: List<Float>,
    onTestSound: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "hero")
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer"
    )
    GlassCard(glow = NeonCyan, contentPadding = 20.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECEIVED TODAY",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            StatusPill(text = if (listening) "Listening" else "Alerts off", active = listening)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = total,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$count payment${if (count == 1) "" else "s"} · largest $largest",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val max = (week.maxOrNull() ?: 0f).coerceAtLeast(1f)
            week.forEach { value ->
                val fraction = (value / max).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((8 + 40 * fraction).dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    NeonCyan.copy(alpha = 0.55f + 0.35f * shimmer),
                                    NeonPurple.copy(alpha = 0.55f)
                                )
                            )
                        )
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        dev.soundbox.local.ui.components.NeonOutlineButton(
            text = "Test announcement",
            onClick = onTestSound,
            icon = Icons.Filled.PlayArrow
        )
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        glow = tint,
        onClick = onClick,
        contentPadding = 12.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NeonIconBadge(icon = icon, tint = tint, size = 38.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
        }
    }
}

/** Compact status line reused by the privacy dashboard. */
@Composable
fun SecurityStatusRow(
    title: String,
    detail: String,
    ok: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(50))
                .background(if (ok) SuccessMint else WarningAmber)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
