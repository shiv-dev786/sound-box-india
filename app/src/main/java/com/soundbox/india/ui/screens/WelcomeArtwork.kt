package com.soundbox.india.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundbox.india.ui.theme.DisplayFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val WelcomeNavyTop = Color(0xFF020E28)
private val WelcomeNavyMid = Color(0xFF072359)
private val WelcomeNavyGlow = Color(0xFF0B327A)
private val WelcomeNavyBottom = Color(0xFF03112E)
private val IndiaSaffron = Color(0xFFFF8C1A)
private val IndiaGreen = Color(0xFF139B3E)
private val ElectricCyan = Color(0xFF38BDF8)
private val DeepCyan = Color(0xFF0EA5E9)

@Composable
fun WelcomeBackground(
    eqPhase: Float,
    pulse: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Base deep night-navy gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(WelcomeNavyTop, WelcomeNavyMid, WelcomeNavyGlow, WelcomeNavyBottom)
            )
        )

        // Atmospheric radial glow behind top circular emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DeepCyan.copy(alpha = 0.24f + 0.08f * pulse),
                    Color(0xFF1D4ED8).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.17f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.5f, h * 0.17f)
        )

        // Atmospheric glow behind center devices
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricCyan.copy(alpha = 0.22f),
                    Color(0xFF1D4ED8).copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.58f),
                radius = w * 0.7f
            ),
            radius = w * 0.7f,
            center = Offset(w * 0.5f, h * 0.58f)
        )

        // Subtle sweeping silk curve waves
        val topWave = Path().apply {
            moveTo(0f, h * 0.12f)
            cubicTo(w * 0.25f, h * 0.02f, w * 0.60f, h * 0.24f, w, h * 0.14f)
            lineTo(w, 0f)
            lineTo(0f, 0f)
            close()
        }
        drawPath(
            path = topWave,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF113C8C).copy(alpha = 0.30f), Color.Transparent)
            )
        )

        val midWave = Path().apply {
            moveTo(0f, h * 0.34f)
            cubicTo(w * 0.32f, h * 0.26f, w * 0.68f, h * 0.43f, w, h * 0.31f)
            lineTo(w, h * 0.50f)
            lineTo(0f, h * 0.50f)
            close()
        }
        drawPath(
            path = midWave,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0D3884).copy(alpha = 0.24f), Color.Transparent)
            )
        )

        // Animated LED equalizer columns flanking the top emblem
        val eqTop = h * 0.08f
        val eqHeight = h * 0.21f
        val segH = 3.2.dp.toPx()
        val segGap = 2.4.dp.toPx()
        val stepY = segH + segGap
        val colWidth = (w * 0.024f).coerceIn(5.dp.toPx(), 11.dp.toPx())
        val colGap = colWidth * 0.45f
        val colsPerSide = 8
        val baseProfile = floatArrayOf(0.28f, 0.42f, 0.58f, 0.46f, 0.76f, 0.64f, 0.90f, 0.54f)

        for (i in 0 until colsPerSide) {
            val edgeFade = ((i + 1.5f) / (colsPerSide + 1f)).coerceIn(0.20f, 0.92f)
            val animWave = 0.80f + 0.20f * sin((eqPhase * 2.0 * PI) + i * 0.78).toFloat()
            val colMaxH = eqHeight * baseProfile[i] * animWave
            val numSegs = (colMaxH / stepY).toInt().coerceAtLeast(2)

            val leftX = w * 0.03f + i * (colWidth + colGap)
            val rightX = w * 0.97f - colWidth - i * (colWidth + colGap)
            val baseY = eqTop + eqHeight

            for (s in 0 until numSegs) {
                val verticalAlpha = (1f - (s.toFloat() / numSegs) * 0.35f) * edgeFade * 0.62f
                val segY = baseY - (s + 1) * stepY
                val segColor = if (s > numSegs - 3) ElectricCyan else DeepCyan

                drawRoundRect(
                    color = segColor.copy(alpha = verticalAlpha),
                    topLeft = Offset(leftX, segY),
                    size = Size(colWidth, segH),
                    cornerRadius = CornerRadius(segH / 2f, segH / 2f)
                )
                drawRoundRect(
                    color = segColor.copy(alpha = verticalAlpha),
                    topLeft = Offset(rightX, segY),
                    size = Size(colWidth, segH),
                    cornerRadius = CornerRadius(segH / 2f, segH / 2f)
                )
            }
        }
    }
}

@Composable
fun AnimatedBrandEmblem(
    size: Dp,
    pulse: Float,
    wavePhase: Float,
    modifier: Modifier = Modifier
) {
    val scale = 1f + 0.025f * pulse
    Box(
        modifier = modifier.size(size + 18.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer luminous breathing halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF22C55E).copy(alpha = 0.24f + 0.14f * pulse),
                        ElectricCyan.copy(alpha = 0.22f + 0.12f * pulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r
                ),
                radius = r
            )
        }

        // Main circular badge
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF0A2B6E), Color(0xFF051844), Color(0xFF030E29))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val d = this.size.minDimension
                val r = d / 2f

                // Bottom curved Indian Tricolor wave hugging the circular rim
                val bandBaseY = d * 0.875f
                drawTricolorBottomCurve(
                    width = d,
                    height = d,
                    baseY = bandBaseY
                )

                // Left Orange sound-wave arcs & Right Green sound-wave arcs flanking ₹
                val waveCenterY = d * 0.365f
                val leftAnchorX = d * 0.42f
                val rightAnchorX = d * 0.58f
                val strokeW = (d * 0.036f).coerceAtLeast(3.dp.toPx())

                for (ring in 0..2) {
                    val phaseVal = ((wavePhase * 3f - ring * 0.30f) % 1f + 1f) % 1f
                    val ringAlpha = 0.58f + 0.42f * sin(phaseVal * PI).toFloat()
                    val radius = d * (0.135f + ring * 0.068f)

                    // Left orange arc (spanning ~130deg to ~230deg)
                    drawArc(
                        color = Color(0xFFFF8800).copy(alpha = ringAlpha),
                        startAngle = 128f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(leftAnchorX - radius, waveCenterY - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Right green arc (spanning ~-52deg to ~52deg)
                    drawArc(
                        color = Color(0xFF16C64F).copy(alpha = ringAlpha),
                        startAngle = -52f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(rightAnchorX - radius, waveCenterY - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                // Glowing sweep border ring
                val borderW = (d * 0.022f).coerceAtLeast(2.2.dp.toPx())
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            ElectricCyan,
                            Color(0xFF22C55E),
                            Color(0xFF86EFAC),
                            ElectricCyan,
                            Color(0xFF60A5FA),
                            Color(0xFFF59E0B),
                            ElectricCyan
                        )
                    ),
                    radius = r - borderW / 2f,
                    style = Stroke(width = borderW)
                )
            }

            // Crisp typography inside emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = size * 0.07f)
            ) {
                Text(
                    text = "₹",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.34f).sp,
                    lineHeight = (size.value * 0.35f).sp,
                    color = Color.White
                )
                Text(
                    text = "SOUND BOX",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.112f).sp,
                    lineHeight = (size.value * 0.125f).sp,
                    letterSpacing = 0.6.sp,
                    color = Color.White
                )
                Text(
                    text = "INDIA",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.108f).sp,
                    lineHeight = (size.value * 0.12f).sp,
                    letterSpacing = 0.8.sp,
                    color = Color(0xFFFF8C1A)
                )
            }
        }
    }
}

private fun DrawScope.drawTricolorBottomCurve(
    width: Float,
    height: Float,
    baseY: Float
) {
    val bands = listOf(
        IndiaSaffron to -height * 0.030f,
        Color.White to -height * 0.010f,
        IndiaGreen to height * 0.010f
    )
    val bandThickness = height * 0.022f
    bands.forEach { (color, offsetY) ->
        val path = Path().apply {
            moveTo(width * 0.12f, baseY + offsetY - height * 0.055f)
            cubicTo(
                width * 0.36f, baseY + offsetY + height * 0.032f,
                width * 0.65f, baseY + offsetY - height * 0.035f,
                width * 0.88f, baseY + offsetY - height * 0.018f
            )
            lineTo(width * 0.88f, baseY + offsetY - height * 0.018f + bandThickness)
            cubicTo(
                width * 0.65f, baseY + offsetY - height * 0.035f + bandThickness,
                width * 0.36f, baseY + offsetY + height * 0.032f + bandThickness,
                width * 0.12f, baseY + offsetY - height * 0.055f + bandThickness
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
fun TricolorChakraDivider(
    chakraRotation: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f
            val midX = size.width / 2f
            val chakraRadius = 14.dp.toPx()

            // Left Saffron glowing beam
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        IndiaSaffron.copy(alpha = 0.65f),
                        Color(0xFFFFEDD5)
                    ),
                    startX = size.width * 0.06f,
                    endX = midX - chakraRadius
                ),
                start = Offset(size.width * 0.06f, midY),
                end = Offset(midX - chakraRadius, midY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White),
                    startX = size.width * 0.14f,
                    endX = midX - chakraRadius
                ),
                start = Offset(size.width * 0.14f, midY),
                end = Offset(midX - chakraRadius, midY),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Right Green glowing beam
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFDCFCE7),
                        Color(0xFF22C55E).copy(alpha = 0.72f),
                        Color.Transparent
                    ),
                    startX = midX + chakraRadius,
                    endX = size.width * 0.94f
                ),
                start = Offset(midX + chakraRadius, midY),
                end = Offset(size.width * 0.94f, midY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, Color.Transparent),
                    startX = midX + chakraRadius,
                    endX = size.width * 0.86f
                ),
                start = Offset(midX + chakraRadius, midY),
                end = Offset(size.width * 0.86f, midY),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Center Ashoka Chakra emblem
            val c = Offset(midX, midY)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricCyan.copy(alpha = 0.45f), Color.Transparent),
                    center = c,
                    radius = chakraRadius * 1.65f
                ),
                radius = chakraRadius * 1.65f,
                center = c
            )
            drawCircle(
                color = Color(0xFF0A245E),
                radius = chakraRadius,
                center = c
            )
            drawCircle(
                color = Color.White,
                radius = chakraRadius,
                center = c,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF93C5FD),
                radius = chakraRadius * 0.86f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )

            rotate(degrees = chakraRotation, pivot = c) {
                val innerR = chakraRadius * 0.22f
                val outerR = chakraRadius * 0.84f
                for (i in 0 until 24) {
                    val angle = (i * 15.0) * (PI / 180.0)
                    val sx = c.x + (innerR * cos(angle)).toFloat()
                    val sy = c.y + (innerR * sin(angle)).toFloat()
                    val ex = c.x + (outerR * cos(angle)).toFloat()
                    val ey = c.y + (outerR * sin(angle)).toFloat()
                    drawLine(
                        color = Color(0xFFE0F2FE),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 0.85.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            drawCircle(color = Color.White, radius = chakraRadius * 0.22f, center = c)
        }
    }
}

@Composable
fun WelcomeIllustrationScene(
    wavePhase: Float,
    pulse: Float,
    sceneHeight: Dp,
    modifier: Modifier = Modifier
) {
    val scaleFactor = (sceneHeight.value / 215f).coerceIn(0.75f, 1.25f)
    val phoneWidth = (106f * scaleFactor).dp
    val speakerWidth = (156f * scaleFactor).dp
    val speakerHeight = (94f * scaleFactor).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(sceneHeight),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Layer 1: Monument Skyline + Sweeping Tricolor Ribbons + Cyan Stage Floor
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawSkylineSilhouette(w = w, h = h)
            drawTricolorSweepingRibbons(w = w, h = h)

            // Cyan stage glow under devices
            val floorY = h * 0.89f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = 0.42f + 0.10f * pulse),
                        DeepCyan.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, floorY),
                    radius = w * 0.46f
                ),
                topLeft = Offset(w * 0.06f, floorY - h * 0.10f),
                size = Size(w * 0.88f, h * 0.20f)
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        ElectricCyan.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.80f),
                        ElectricCyan.copy(alpha = 0.65f),
                        Color.Transparent
                    )
                ),
                start = Offset(w * 0.08f, floorY + 2.dp.toPx()),
                end = Offset(w * 0.92f, floorY + 2.dp.toPx()),
                strokeWidth = 1.6.dp.toPx()
            )
        }

        // Layer 2: Foreground Devices Row (Smartphone on left + Sound Box Speaker on right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = (14f * scaleFactor).dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                PaymentReceivedPhone(
                    width = phoneWidth,
                    scaleFactor = scaleFactor
                )
                // Green celebration burst lines near top-right of phone
                Canvas(
                    modifier = Modifier
                        .offset(x = (14f * scaleFactor).dp, y = (2f * scaleFactor).dp)
                        .size((28f * scaleFactor).dp)
                ) {
                    val stroke = 2.6.dp.toPx()
                    val burst = Color(0xFF4ADE80)
                    drawLine(
                        color = burst,
                        start = Offset(size.width * 0.12f, size.height * 0.48f),
                        end = Offset(size.width * 0.45f, size.height * 0.08f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = burst,
                        start = Offset(size.width * 0.28f, size.height * 0.68f),
                        end = Offset(size.width * 0.88f, size.height * 0.36f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = burst,
                        start = Offset(size.width * 0.34f, size.height * 0.88f),
                        end = Offset(size.width * 0.82f, size.height * 0.88f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(Modifier.width((12f * scaleFactor).dp))

            SmartSoundBoxUnit(
                width = speakerWidth,
                height = speakerHeight,
                wavePhase = wavePhase,
                pulse = pulse,
                scaleFactor = scaleFactor,
                modifier = Modifier.padding(bottom = (4f * scaleFactor).dp)
            )
        }
    }
}

private fun DrawScope.drawSkylineSilhouette(w: Float, h: Float) {
    val skylineColor = Color(0xFF0C2B6B).copy(alpha = 0.72f)
    val baseLineY = h * 0.82f

    // Left foliage + domes
    val leftCluster = Path().apply {
        moveTo(0f, baseLineY)
        lineTo(0f, h * 0.56f)
        lineTo(w * 0.05f, h * 0.50f)
        lineTo(w * 0.08f, h * 0.57f)
        lineTo(w * 0.13f, h * 0.43f)
        lineTo(w * 0.17f, h * 0.57f)
        lineTo(w * 0.24f, h * 0.59f)
        lineTo(w * 0.24f, baseLineY)
        close()
    }
    drawPath(leftCluster, skylineColor)

    // India Gate silhouette (center-left)
    val gateLeft = w * 0.40f
    val gateRight = w * 0.54f
    val gateTop = h * 0.30f
    val gateArch = Path().apply {
        moveTo(gateLeft, baseLineY)
        lineTo(gateLeft, gateTop + h * 0.05f)
        lineTo(gateLeft + w * 0.02f, gateTop)
        lineTo(gateRight - w * 0.02f, gateTop)
        lineTo(gateRight, gateTop + h * 0.05f)
        lineTo(gateRight, baseLineY)
        lineTo(gateRight - w * 0.042f, baseLineY)
        lineTo(gateRight - w * 0.042f, h * 0.53f)
        cubicTo(
            gateRight - w * 0.042f, h * 0.44f,
            gateLeft + w * 0.042f, h * 0.44f,
            gateLeft + w * 0.042f, h * 0.53f
        )
        lineTo(gateLeft + w * 0.042f, baseLineY)
        close()
    }
    drawPath(gateArch, skylineColor)

    // Taj Mahal silhouette (center-right)
    val tajCx = w * 0.74f
    val tajBase = Path().apply {
        moveTo(w * 0.57f, baseLineY)
        lineTo(w * 0.57f, h * 0.56f)
        // Left minaret
        lineTo(w * 0.59f, h * 0.56f)
        lineTo(w * 0.595f, h * 0.35f)
        lineTo(w * 0.608f, h * 0.35f)
        lineTo(w * 0.612f, h * 0.56f)
        // Left side dome
        lineTo(w * 0.64f, h * 0.52f)
        cubicTo(w * 0.65f, h * 0.44f, w * 0.68f, h * 0.44f, w * 0.69f, h * 0.52f)
        // Central grand onion dome + spire
        lineTo(tajCx - w * 0.055f, h * 0.48f)
        cubicTo(
            tajCx - w * 0.068f, h * 0.36f,
            tajCx - w * 0.015f, h * 0.32f,
            tajCx, h * 0.25f
        )
        cubicTo(
            tajCx + w * 0.015f, h * 0.32f,
            tajCx + w * 0.068f, h * 0.36f,
            tajCx + w * 0.055f, h * 0.48f
        )
        // Right side dome
        lineTo(w * 0.80f, h * 0.52f)
        cubicTo(w * 0.81f, h * 0.44f, w * 0.84f, h * 0.44f, w * 0.85f, h * 0.52f)
        // Right minaret
        lineTo(w * 0.88f, h * 0.56f)
        lineTo(w * 0.885f, h * 0.35f)
        lineTo(w * 0.898f, h * 0.35f)
        lineTo(w * 0.903f, h * 0.56f)
        // Foliage toward right edge
        lineTo(w * 0.95f, h * 0.52f)
        lineTo(w, h * 0.58f)
        lineTo(w, baseLineY)
        close()
    }
    drawPath(tajBase, skylineColor)
}

private fun DrawScope.drawTricolorSweepingRibbons(w: Float, h: Float) {
    val bandH = h * 0.095f
    val leftBands = listOf(
        IndiaSaffron to 0f,
        Color(0xFFF8FAFC) to bandH,
        IndiaGreen to bandH * 2f
    )
    leftBands.forEach { (color, dy) ->
        val path = Path().apply {
            moveTo(0f, h * 0.53f + dy)
            cubicTo(w * 0.14f, h * 0.54f + dy, w * 0.22f, h * 0.64f + dy, w * 0.38f, h * 0.67f + dy)
            lineTo(w * 0.38f, h * 0.67f + dy + bandH)
            cubicTo(w * 0.22f, h * 0.64f + dy + bandH, w * 0.14f, h * 0.54f + dy + bandH, 0f, h * 0.53f + dy + bandH)
            close()
        }
        drawPath(path = path, color = color.copy(alpha = 0.95f))
    }

    val rightBands = listOf(
        IndiaSaffron to 0f,
        Color(0xFFF8FAFC) to bandH,
        IndiaGreen to bandH * 2f
    )
    rightBands.forEach { (color, dy) ->
        val path = Path().apply {
            moveTo(w * 0.64f, h * 0.69f + dy)
            cubicTo(w * 0.80f, h * 0.66f + dy, w * 0.90f, h * 0.57f + dy, w, h * 0.52f + dy)
            lineTo(w, h * 0.52f + dy + bandH)
            cubicTo(w * 0.90f, h * 0.57f + dy + bandH, w * 0.80f, h * 0.66f + dy + bandH, w * 0.64f, h * 0.69f + dy + bandH)
            close()
        }
        drawPath(path = path, color = color.copy(alpha = 0.95f))
    }
}

@Composable
private fun PaymentReceivedPhone(
    width: Dp,
    scaleFactor: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(width)
            .aspectRatio(0.54f)
            .graphicsLayer { rotationZ = -6.5f }
            .shadow(16.dp, RoundedCornerShape((18f * scaleFactor).dp)),
        shape = RoundedCornerShape((18f * scaleFactor).dp),
        color = Color(0xFF101C33),
        border = BorderStroke(1.5.dp, Color(0xFF64748B).copy(alpha = 0.75f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding((4f * scaleFactor).dp)
                .clip(RoundedCornerShape((14f * scaleFactor).dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFEAF3FF), Color(0xFFD5E9FF))
                    )
                )
        ) {
            // Top speaker/camera pill notch
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (5f * scaleFactor).dp)
                    .width((28f * scaleFactor).dp)
                    .height((4.5f * scaleFactor).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF0F172A))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = (8f * scaleFactor).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size((40f * scaleFactor).dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF22C55E), Color(0xFF059669))
                            )
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size((24f * scaleFactor).dp)
                    )
                }
                Spacer(Modifier.height((10f * scaleFactor).dp))
                Text(
                    text = "Payment\nReceived",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (13f * scaleFactor).sp,
                    lineHeight = (15.5f * scaleFactor).sp,
                    color = Color(0xFF0B1F43),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SmartSoundBoxUnit(
    width: Dp,
    height: Dp,
    wavePhase: Float,
    pulse: Float,
    scaleFactor: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top carry handle arch
        Box(
            modifier = Modifier
                .width(width * 0.60f)
                .height((13f * scaleFactor).dp)
                .offset(y = (5f * scaleFactor).dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .border(
                    width = (5f * scaleFactor).dp,
                    brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A))),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                )
        )

        // Speaker enclosure
        Surface(
            modifier = Modifier
                .width(width)
                .height(height)
                .shadow(18.dp, RoundedCornerShape((16f * scaleFactor).dp)),
            shape = RoundedCornerShape((16f * scaleFactor).dp),
            color = Color(0xFF0F172A),
            border = BorderStroke(1.2.dp, Color(0xFF475569).copy(alpha = 0.65f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF283548), Color(0xFF151E2E), Color(0xFF090F1A))
                        )
                    )
                    .padding((7f * scaleFactor).dp),
                contentAlignment = Alignment.Center
            ) {
                // Dotted speaker grille + glowing cyan speaker ring + animated sound waves
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gw = size.width
                    val gh = size.height
                    val corner = (10f * scaleFactor).dp.toPx()

                    drawRoundRect(
                        color = Color(0xFF0C1422),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(corner, corner)
                    )

                    // Subtle perforated speaker grille dots
                    val dotSpacing = (5.2f * scaleFactor).dp.toPx()
                    val dotRadius = (1.1f * scaleFactor).dp.toPx()
                    var y = dotSpacing
                    var row = 0
                    while (y < gh - dotSpacing * 0.5f) {
                        var x = dotSpacing + if (row % 2 == 0) 0f else dotSpacing * 0.45f
                        while (x < gw - dotSpacing * 0.5f) {
                            drawCircle(
                                color = Color(0xFF1F2D42),
                                radius = dotRadius,
                                center = Offset(x, y)
                            )
                            x += dotSpacing
                        }
                        y += dotSpacing
                        row++
                    }

                    // Glowing cyan circular ring
                    val ringRadius = gh * 0.36f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ElectricCyan.copy(alpha = 0.45f + 0.16f * pulse),
                                DeepCyan.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = ringRadius * 1.48f
                        ),
                        radius = ringRadius * 1.48f,
                        center = center
                    )
                    drawCircle(
                        color = Color(0xFF071A38),
                        radius = ringRadius,
                        center = center
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(ElectricCyan, Color(0xFF7DD3FC), DeepCyan, ElectricCyan)
                        ),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (2.6f * scaleFactor).dp.toPx())
                    )

                    // Animated white sound-wave bars inside speaker circle
                    val barOffsets = floatArrayOf(-0.34f, -0.17f, 0f, 0.17f, 0.34f)
                    val baseHeights = floatArrayOf(0.28f, 0.48f, 0.68f, 0.52f, 0.34f)
                    val barStroke = (2.2f * scaleFactor).dp.toPx()
                    barOffsets.forEachIndexed { idx, xRatio ->
                        val anim = 0.72f + 0.28f * sin((wavePhase * 2.0 * PI) + idx * 0.9).toFloat()
                        val halfBarH = ringRadius * baseHeights[idx] * anim
                        val bx = center.x + ringRadius * xRatio
                        drawLine(
                            color = Color.White,
                            start = Offset(bx, center.y - halfBarH),
                            end = Offset(bx, center.y + halfBarH),
                            strokeWidth = barStroke,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
