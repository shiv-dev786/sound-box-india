package com.soundbox.india.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundbox.india.R
import com.soundbox.india.ui.theme.BodyFontFamily
import com.soundbox.india.ui.theme.DevanagariFontFamily
import com.soundbox.india.ui.theme.DisplayFontFamily

@Composable
fun WelcomeScreen(
    onStartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entranceProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    val infinite = rememberInfiniteTransition(label = "welcome_motion")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave"
    )
    val eqPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq"
    )
    val chakraRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chakra"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val screenHeight = maxHeight
        val isCompact = screenHeight < 680.dp
        val isRoomy = screenHeight > 820.dp

        val emblemSize: Dp = when {
            isCompact -> 136.dp
            isRoomy -> 182.dp
            else -> 162.dp
        }
        val sceneHeight: Dp = when {
            isCompact -> 168.dp
            isRoomy -> 236.dp
            else -> 206.dp
        }
        val heroHeadingSize = if (isCompact) 22.sp else 26.sp
        val heroTaglineSize = if (isCompact) 14.sp else 16.sp

        WelcomeBackground(
            eqPhase = eqPhase,
            pulse = pulse
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .graphicsLayer {
                    val t = entranceProgress.value
                    alpha = t
                    val s = 0.94f + 0.06f * t
                    scaleX = s
                    scaleY = s
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = (screenHeight - 40.dp).coerceAtLeast(560.dp))
                    .padding(top = if (isCompact) 10.dp else 18.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Original Logo + Animated ₹ + Sound Waves + Brand + Hindi Heading & Tagline
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedBrandEmblem(
                        size = emblemSize,
                        pulse = pulse,
                        wavePhase = wavePhase
                    )

                    Spacer(Modifier.height(if (isCompact) 10.dp else 14.dp))

                    Text(
                        text = "Sound Box India",
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (isCompact) 18.sp else 21.sp,
                            letterSpacing = 0.6.sp,
                            color = Color(0xFFF6C343)
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(if (isCompact) 6.dp else 8.dp))

                    Text(
                        text = stringResource(R.string.welcome_greeting_full),
                        style = TextStyle(
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = heroHeadingSize,
                            lineHeight = heroHeadingSize * 1.25f,
                            color = Color.White,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.50f),
                                offset = Offset(0f, 4f),
                                blurRadius = 8f
                            )
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("welcome_heading_text")
                    )

                    Spacer(Modifier.height(if (isCompact) 6.dp else 8.dp))

                    TricolorChakraDivider(
                        chakraRotation = chakraRotation,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(Modifier.height(if (isCompact) 6.dp else 8.dp))

                    Text(
                        text = stringResource(R.string.welcome_tagline_hindi),
                        style = TextStyle(
                            fontFamily = DevanagariFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = heroTaglineSize,
                            lineHeight = heroTaglineSize * 1.3f,
                            color = Color(0xFFA7F3D0)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("welcome_tagline_text")
                    )
                }

                // 2. Center Native Compose Sound Box Illustration
                WelcomeIllustrationScene(
                    wavePhase = wavePhase,
                    pulse = pulse,
                    sceneHeight = sceneHeight
                )

                // 3. Primary Emerald "शुरू करें" CTA + Credit Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WelcomeStartButton(
                        pulse = pulse,
                        onClick = onStartClick
                    )

                    Spacer(Modifier.height(if (isCompact) 14.dp else 20.dp))

                    WelcomeFooterCredit()
                }
            }
        }
    }
}

@Composable
private fun WelcomeStartButton(
    pulse: Float,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 550f),
        label = "welcome_start_press"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccentBurstRays(isRight = false, pulse = pulse)

        Spacer(Modifier.width(10.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 216.dp, max = 276.dp)
                    .fillMaxWidth(0.60f)
                    .height(54.dp)
                    .shadow(
                        elevation = (12f + 6f * pulse).dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = Color(0xFF078B59),
                        spotColor = Color(0xFF22C55E)
                    )
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.90f)),
                modifier = Modifier
                    .widthIn(min = 216.dp, max = 276.dp)
                    .fillMaxWidth(0.60f)
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        onClick = onClick
                    )
                    .testTag("welcome_start_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF22C55E),
                                    Color(0xFF12A152),
                                    Color(0xFF078B59)
                                )
                            )
                        )
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.welcome_cta_start),
                        fontFamily = DevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        lineHeight = 25.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.welcome_cta_start),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        AccentBurstRays(isRight = true, pulse = pulse)
    }
}

@Composable
private fun AccentBurstRays(
    isRight: Boolean,
    pulse: Float
) {
    Canvas(modifier = Modifier.size(28.dp, 40.dp)) {
        val rayColor = Color(0xFFFACC15).copy(alpha = 0.72f + 0.28f * pulse)
        val strokeW = 2.8.dp.toPx()
        val w = size.width
        val h = size.height

        if (!isRight) {
            drawLine(rayColor, Offset(w * 0.85f, h * 0.28f), Offset(w * 0.25f, h * 0.14f), strokeW, StrokeCap.Round)
            drawLine(rayColor, Offset(w * 0.78f, h * 0.50f), Offset(w * 0.10f, h * 0.50f), strokeW, StrokeCap.Round)
            drawLine(rayColor, Offset(w * 0.85f, h * 0.72f), Offset(w * 0.25f, h * 0.86f), strokeW, StrokeCap.Round)
        } else {
            drawLine(rayColor, Offset(w * 0.15f, h * 0.28f), Offset(w * 0.75f, h * 0.14f), strokeW, StrokeCap.Round)
            drawLine(rayColor, Offset(w * 0.22f, h * 0.50f), Offset(w * 0.90f, h * 0.50f), strokeW, StrokeCap.Round)
            drawLine(rayColor, Offset(w * 0.15f, h * 0.72f), Offset(w * 0.75f, h * 0.86f), strokeW, StrokeCap.Round)
        }
    }
}

@Composable
private fun WelcomeFooterCredit() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = Color.White.copy(alpha = 0.22f)
        )
        Text(
            text = stringResource(R.string.welcome_footer_credit),
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = Color(0xFFCBD5E1),
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = Color.White.copy(alpha = 0.22f)
        )
    }
}
