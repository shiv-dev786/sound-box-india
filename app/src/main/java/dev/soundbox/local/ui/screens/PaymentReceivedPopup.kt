package dev.soundbox.local.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.soundbox.local.R
import dev.soundbox.local.core.common.Formatters
import dev.soundbox.local.core.model.Language
import dev.soundbox.local.core.model.PaymentPopupEvent
import dev.soundbox.local.ui.components.TricolorAccentBar
import dev.soundbox.local.ui.theme.CardBorder
import dev.soundbox.local.ui.theme.CardWhite
import dev.soundbox.local.ui.theme.EmeraldBorder
import dev.soundbox.local.ui.theme.EmeraldBright
import dev.soundbox.local.ui.theme.EmeraldGreen
import dev.soundbox.local.ui.theme.EmeraldSoft
import dev.soundbox.local.ui.theme.InfoBlueBg
import dev.soundbox.local.ui.theme.InfoBlueBorder
import dev.soundbox.local.ui.theme.InfoBlueText
import dev.soundbox.local.ui.theme.NavyDeep
import dev.soundbox.local.ui.theme.NavyMid
import dev.soundbox.local.ui.theme.RoyalBlue
import dev.soundbox.local.ui.theme.SaffronBorder
import dev.soundbox.local.ui.theme.SaffronOrange
import dev.soundbox.local.ui.theme.SaffronSoft
import dev.soundbox.local.ui.theme.SlatePrimary
import dev.soundbox.local.ui.theme.SlateSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-screen celebratory payment received pop-up rendered for real incoming UPI payment events.
 * Shared seamlessly between the in-app overlay ([dev.soundbox.local.MainActivity]) and the
 * background/lock-screen full-screen Activity ([dev.soundbox.local.PaymentPopupActivity]).
 */
@Composable
fun PaymentReceivedPopup(
    event: PaymentPopupEvent,
    autoDismissSeconds: Int,
    onDismiss: () -> Unit,
    onViewHistory: () -> Unit
) {
    BackHandler(onBack = onDismiss)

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
    val spokenAmountLine = remember(event.amount, event.language) {
        val grouped = Formatters.grouped(event.amount)
        when (event.language) {
            Language.ENGLISH -> "₹$grouped received"
            Language.HINGLISH -> "₹$grouped prapt hue • ₹$grouped प्राप्त हुए"
            else -> "₹$grouped प्राप्त हुए"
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
                // Celebratory subtle emerald glow behind badge and soft saffron glow near action CTA
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            EmeraldGreen.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.24f),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.5f, size.height * 0.24f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SaffronOrange.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.88f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.85f, size.height * 0.88f)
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Branding Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.testTag("popup_brand_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_brand_logo),
                            contentDescription = "Sound Box India icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Sound Box India",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.width(6.dp))
                            TricolorAccentBar()
                        }
                        Text(
                            text = "भारत का अपना पेमेंट साउंड बॉक्स",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 2. Animated Emerald Success Badge with Celebratory Pulse / Soundwave Rings
            AnimatedSuccessSeal(
                modifier = Modifier
                    .size(116.dp)
                    .scale(badgeScale)
            )

            Spacer(Modifier.height(14.dp))

            // 3. Headline & Huge Dynamic Amount
            Text(
                text = "Payment Received / भुगतान प्राप्त हुआ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = formattedAmount,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 52.sp,
                    lineHeight = 58.sp,
                    letterSpacing = (-1.0).sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("popup_amount_text")
            )

            Spacer(Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldGreen.copy(alpha = 0.24f),
                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
            ) {
                Text(
                    text = spokenAmountLine,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFD1FAE5),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            // 4. Crisp White Transaction Details Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, CardBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("popup_details_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Sender row with initials avatar + dynamic name + UPI app pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(RoyalBlue, EmeraldGreen))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = event.payerInitials,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Received from / प्राप्तकर्ता स्रोत",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateSecondary
                            )
                            Text(
                                text = event.displayPayerName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SlatePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("popup_payer_name")
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = InfoBlueBg,
                            border = BorderStroke(1.dp, InfoBlueBorder)
                        ) {
                            Text(
                                text = event.upiApp.ifBlank { "UPI" },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InfoBlueText,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(Modifier.height(12.dp))

                    // Date & Time row
                    DetailMetaRow(
                        label = "Date & Time / दिनांक व समय",
                        value = dateTimeText
                    )

                    // Optional real Reference / UTR ID row (strictly hidden if absent — zero fake IDs)
                    if (!event.referenceId.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        DetailMetaRow(
                            label = "UPI Ref / UTR ID",
                            value = event.referenceId
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Status row with green SUCCESSFUL • सफल pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Status / स्थिति",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, EmeraldBorder)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "SUCCESSFUL • सफल",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldGreen
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 5. Live Voice Announcement Strip with Animated Green/Saffron Soundwave Bars
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("popup_voice_strip")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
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
                                text = if (event.soundPlayed) {
                                    "Loud Voice Announcement Played"
                                } else {
                                    "Voice Announcement Muted"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        LiveAnimatedSoundwaveBars(
                            active = event.soundPlayed,
                            modifier = Modifier
                                .width(56.dp)
                                .height(22.dp)
                        )
                    }
                    if (event.announcementText.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "\"${event.announcementText}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFD1FAE5)
                        )
                    }
                    if (event.soundPlayed && event.ultraLoudMode) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SaffronSoft.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, SaffronBorder.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "300% Loud Mode Active",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFED7AA),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // 6. Primary Action Button (Vibrant Saffron Orange #F37021)
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SaffronOrange,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("popup_done_button")
            ) {
                Text(
                    text = if (autoDismissSeconds > 0 && remainingSeconds > 0) {
                        "DONE • ठीक है (${remainingSeconds}s)"
                    } else {
                        "DONE • ठीक है"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(8.dp))

            // Secondary View History link (minimum 48.dp touch target)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onViewHistory)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("popup_view_history_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "View History / इतिहास देखें",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            Spacer(Modifier.height(6.dp))

            // Footer privacy note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.62f),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Stored locally on your device • 100% Private",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DetailMetaRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SlateSecondary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = SlatePrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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

            // Ring 1 — emerald pulse
            val r1 = baseRadius + (maxRadius - baseRadius) * ring1
            drawCircle(
                color = EmeraldBright.copy(alpha = (1f - ring1) * 0.55f),
                radius = r1,
                style = Stroke(width = 3.dp.toPx())
            )

            // Ring 2 — subtle saffron/emerald harmonic wave
            val r2 = baseRadius + (maxRadius - baseRadius) * ring2
            drawCircle(
                color = SaffronOrange.copy(alpha = (1f - ring2) * 0.35f),
                radius = r2,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Outer soft halo
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(EmeraldGreen.copy(alpha = 0.28f)),
            contentAlignment = Alignment.Center
        ) {
            // Core glowing emerald seal
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(EmeraldBright, EmeraldGreen))
                    ),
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

    val barCount = 9
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val barWidth = size.width / (barCount * 1.85f)
        val gap = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        for (i in 0 until barCount) {
            val fraction = if (active) {
                val wave = (sin(phase + i * 0.72f) + 1f) / 2f
                0.28f + wave * 0.72f
            } else {
                0.22f
            }
            val barHeight = size.height * fraction
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            val color = if (i % 2 == 0) EmeraldBright else SaffronOrange
            drawRoundRect(
                color = if (active) color else Color.White.copy(alpha = 0.35f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
