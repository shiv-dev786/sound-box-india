package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.PaymentPopupEvent
import com.soundbox.india.tts.AmountWords
import com.soundbox.india.ui.theme.EmeraldBright
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronBorder
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SaffronSoft
import com.soundbox.india.ui.theme.SoundboxTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-screen celebratory payment received pop-up rendered for real incoming UPI payment events.
 * Matches the Payment Alert screen design with Safe Loud Mode compatibility.
 */
@Composable
fun PaymentReceivedPopup(
    event: PaymentPopupEvent,
    autoDismissSeconds: Int,
    onDismiss: () -> Unit,
    onViewHistory: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = SoundboxTheme.colors

    var remainingSeconds by remember(event.eventId, autoDismissSeconds) {
        mutableIntStateOf(autoDismissSeconds)
    }

    LaunchedEffect(event.eventId, autoDismissSeconds) {
        if (autoDismissSeconds <= 0) return@LaunchedEffect
        var secondsLeft = autoDismissSeconds
        remainingSeconds = secondsLeft
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft -= 1
            remainingSeconds = secondsLeft
        }
        onDismiss()
    }

    var badgeVisible by remember(event.eventId) { mutableStateOf(false) }
    LaunchedEffect(event.eventId) {
        badgeVisible = true
    }
    val badgeScale by animateFloatAsState(
        targetValue = if (badgeVisible) 1f else 0.55f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "popup_badge_scale"
    )

    val formattedAmount = remember(event.amount) { Formatters.money(event.amount) }
    val spokenSubtitle = remember(event.amount, event.language) {
        when (event.language) {
            Language.HINDI -> "${AmountWords.hindiAmount(event.amount)} प्राप्त हुए"
            Language.ENGLISH -> "${AmountWords.englishNumberWords(event.amount).replaceFirstChar { it.uppercase() }} Rupees Received"
            else -> "₹${Formatters.grouped(event.amount)} Received"
        }
    }
    val dateTimeText = remember(event.timestamp) { Formatters.dateTime(event.timestamp) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyMid, Color(0xFF0A1A36))
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(EmeraldBright.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.26f),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.5f, size.height * 0.26f)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("payment_received_popup_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Back / Title Bar matching reference design
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("popup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close Payment Alert",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Payment Alert",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(14.dp))

            // 2. Animated Emerald Success Seal
            AnimatedSuccessSeal(
                modifier = Modifier
                    .size(118.dp)
                    .scale(badgeScale)
            )

            Spacer(Modifier.height(14.dp))

            // 3. Headline, Large Emerald Amount & Spoken Subtitle
            Text(
                text = "Payment Received!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 54.sp,
                    lineHeight = 60.sp,
                    letterSpacing = (-1.0).sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF22C55E),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("popup_amount_text")
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = spokenSubtitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.90f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            // 4. White / Adaptive Details Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.cardBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("popup_details_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.infoBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = event.upiApp.ifBlank { "UPI" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = event.displayPayerName,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("popup_payer_name")
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = palette.cardBorder)
                    Spacer(Modifier.height(12.dp))

                    if (!event.referenceId.isNullOrBlank()) {
                        Text(
                            text = "Transaction ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = event.referenceId,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    Text(
                        text = "Date & Time",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = dateTimeText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // 5. Voice & Safe Loud Mode Status Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("popup_voice_strip")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = SaffronOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (event.soundPlayed) "Voice Announcement Played" else "Voice Muted",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        if (event.soundPlayed && event.ultraLoudMode) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SaffronSoft.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, SaffronBorder.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Safe Loud Mode",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFFED7AA),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (event.announcementText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "\"${event.announcementText}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1FAE5)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 6. Primary Emerald OK Button
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldBright,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("popup_done_button")
            ) {
                Text(
                    text = if (autoDismissSeconds > 0 && remainingSeconds > 0) {
                        "OK (${remainingSeconds}s)"
                    } else {
                        "OK"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(10.dp))

            // 7. Secondary View History Button
            OutlinedButton(
                onClick = onViewHistory,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("popup_view_history_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "View History",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(14.dp))

            LiveAnimatedSoundwaveBars(
                active = event.soundPlayed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            )

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.60f),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Detected from device notification • Stored locally only",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AnimatedSuccessSeal(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "success_seal_pulse")
    val ring1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring_1"
    )
    val ring2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, delayMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring_2"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = size.minDimension / 2f
            val baseRadius = maxRadius * 0.54f
            drawCircle(
                color = EmeraldBright.copy(alpha = (1f - ring1) * 0.55f),
                radius = baseRadius + (maxRadius - baseRadius) * ring1,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF4ADE80).copy(alpha = (1f - ring2) * 0.35f),
                radius = baseRadius + (maxRadius - baseRadius) * ring2,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(EmeraldGreen.copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(EmeraldBright, EmeraldGreen))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Payment received",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveAnimatedSoundwaveBars(
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "popup_soundwave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val barCount = 24
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val barWidth = size.width / (barCount * 2.1f)
        val gap = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        for (i in 0 until barCount) {
            val fraction = if (active) {
                val wave = (sin(phase + i * 0.52f) + 1f) / 2f
                0.24f + wave * 0.76f
            } else {
                0.18f
            }
            val barHeight = size.height * fraction
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            val color = if (i % 3 == 0) SaffronOrange else EmeraldBright
            drawRoundRect(
                color = if (active) color.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.3f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
