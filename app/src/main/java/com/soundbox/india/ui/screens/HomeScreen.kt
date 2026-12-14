package com.soundbox.india.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soundbox.india.R
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.domain.Analytics
import com.soundbox.india.tts.MerchantAnnouncementComposer
import com.soundbox.india.ui.components.EditShopProfileDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.MyQrCodeDialog
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.NeonSlider
import com.soundbox.india.ui.components.StatusDot
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.CardWhite
import com.soundbox.india.ui.theme.EmeraldBorder
import com.soundbox.india.ui.theme.EmeraldBright
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.OffWhiteBg
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SaffronSoft
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary
import com.soundbox.india.ui.theme.SurfaceMuted
import java.math.BigDecimal
import kotlin.math.roundToInt

private const val HOME_TEST_DEBOUNCE_MS = 1_000L

@Composable
fun HomeScreen(
    settings: AppSettings,
    transactions: List<Transaction>,
    listenerEnabled: Boolean,
    listenerConnected: Boolean = listenerEnabled,
    lastEvent: String? = null,
    audioOutput: String,
    onOpenHistory: () -> Unit,
    onOpenAlerts: () -> Unit,
    onTestSound: () -> Unit,
    onEnableMonitoring: () -> Unit,
    onReplay: (Transaction) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onLanguageSelect: (Language) -> Unit,
    onSaveShopProfile: (shopName: String, location: String) -> Unit,
    onSaveUpiId: (String) -> Unit,
    onDownloadHighResQr: (upiId: String, shopName: String) -> Unit,
    onShareQr: (upiId: String, shopName: String) -> Unit,
    onDownloadTodayPdf: (List<Transaction>) -> Unit
) {
    val todayTransactions = remember(transactions) {
        val now = System.currentTimeMillis()
        Analytics.inRange(transactions, Formatters.startOfDay(now), Formatters.endOfDay(now))
    }
    val summary = remember(todayTransactions) { Analytics.summary(todayTransactions) }
    val hourlyTrend = remember(todayTransactions) { Analytics.hourlyTrendToday(todayTransactions) }
    val trendPercent = remember(transactions) { Analytics.todayVsYesterdayPercent(transactions) }
    val lastPayment = remember(transactions) { transactions.firstOrNull() }

    val activeShopName = settings.shopName.ifBlank { settings.profileName }
    val shopInitials = remember(activeShopName) { computeInitials(activeShopName) }

    var showEditShop by remember { mutableStateOf(false) }
    var showQrModal by remember { mutableStateOf(false) }
    var lastTestClickMs by remember { mutableLongStateOf(0L) }
    val debouncedTestSound: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTestClickMs >= HOME_TEST_DEBOUNCE_MS) {
            lastTestClickMs = now
            onTestSound()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Deep Navy Top Header + Bilingual Shop Greeting
        item(key = "home_top_header") {
            HomeTopHeader(
                shopName = activeShopName,
                shopLocation = settings.shopLocation,
                initials = shopInitials,
                listenerEnabled = listenerEnabled,
                onBellClick = onOpenAlerts,
                onEditShopClick = { showEditShop = true }
            )
        }

        // 2. Hero Collection Card (Blue-to-Emerald Gradient)
        item(key = "home_hero_card") {
            HeroCollectionCard(
                totalText = Formatters.money(summary.total),
                paymentCount = summary.count,
                averageText = Formatters.money(summary.average),
                trendPercent = trendPercent,
                hourlyTrend = hourlyTrend,
                isLive = listenerEnabled && settings.alertsEnabled,
                onLiveClick = onEnableMonitoring,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 3. Last Payment Received Card
        item(key = "home_last_payment_card") {
            LastPaymentCard(
                lastPayment = lastPayment,
                settings = settings,
                onViewAll = onOpenHistory,
                onReplay = { tx -> onReplay(tx) },
                onPlaySample = debouncedTestSound,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 4. Sound Box Status & Controls Card
        item(key = "home_soundbox_status_card") {
            SoundBoxStatusCard(
                settings = settings,
                listenerEnabled = listenerEnabled,
                listenerConnected = listenerConnected,
                lastEvent = lastEvent,
                audioOutput = audioOutput,
                onVolumeChange = onVolumeChange,
                onLanguageSelect = onLanguageSelect,
                onTestSound = debouncedTestSound,
                onOpenSoundSettings = onOpenAlerts,
                onEnableMonitoring = onEnableMonitoring,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 5. Quick Action Footer Row (Today's Report PDF + My QR Code)
        item(key = "home_quick_actions_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickFooterCard(
                    title = "Today's Report",
                    subtitle = "Download PDF",
                    icon = Icons.Filled.PictureAsPdf,
                    iconTint = RoyalBlue,
                    badgeBg = Color(0xFFEFF6FF),
                    onClick = { onDownloadTodayPdf(todayTransactions) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_report_pdf_card")
                )
                QuickFooterCard(
                    title = "My QR Code",
                    subtitle = "Show to Customers",
                    icon = Icons.Filled.QrCode2,
                    iconTint = EmeraldGreen,
                    badgeBg = EmeraldSoft,
                    onClick = { showQrModal = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("my_qr_code_card")
                )
            }
        }
    }

    if (showEditShop) {
        EditShopProfileDialog(
            initialShopName = activeShopName,
            initialLocation = settings.shopLocation,
            onDismiss = { showEditShop = false },
            onSave = onSaveShopProfile
        )
    }

    if (showQrModal) {
        MyQrCodeDialog(
            shopName = activeShopName,
            upiId = settings.upiId,
            onSaveUpiId = onSaveUpiId,
            onDownloadHighResQr = onDownloadHighResQr,
            onShareQr = onShareQr,
            onDismiss = { showQrModal = false }
        )
    }
}

@Composable
private fun HomeTopHeader(
    shopName: String,
    shopLocation: String,
    initials: String,
    listenerEnabled: Boolean,
    onBellClick: () -> Unit,
    onEditShopClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(
                Brush.verticalGradient(listOf(NavyDeep, NavyMid))
            )
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(42.dp)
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
                    Text(
                        text = "Sound Box India",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(2.dp))
                    TricolorAccentBar()
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "भारत का अपना पेमेंट साउंड बॉक्स",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(
                        onClick = onBellClick,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Alert settings",
                            tint = Color.White
                        )
                    }
                    if (!listenerEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(SaffronOrange)
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEditShopClick)
                        .testTag("shop_initials_badge")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable(onClick = onEditShopClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("shop_greeting_row"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (shopName.isNotBlank()) "नमस्ते, $shopName" else "नमस्ते, सेटअप पूरा करें",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = shopLocation.ifBlank { "Tap to set shop name & location" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Edit shop details",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun HeroCollectionCard(
    totalText: String,
    paymentCount: Int,
    averageText: String,
    trendPercent: Int?,
    hourlyTrend: List<Float>,
    isLive: Boolean,
    onLiveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 4.dp,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(RoyalBlue, Color(0xFF116178), EmeraldGreen),
                        start = Offset.Zero,
                        end = Offset(900f, 550f)
                    )
                )
                .padding(16.dp)
        ) {
            // Top Row: Calendar + Bilingual Title + LIVE Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Today's Collection / आज का कलेक्शन",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isLive) Color(0xFF16A34A).copy(alpha = 0.28f) else SaffronOrange.copy(alpha = 0.35f),
                    border = BorderStroke(
                        1.dp,
                        if (isLive) Color(0xFF4ADE80).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onLiveClick)
                        .testTag("hero_live_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusDot(
                            active = isLive,
                            activeColor = Color(0xFF4ADE80),
                            inactiveColor = SaffronOrange
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isLive) "LIVE" else "ENABLE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Center Split: Left Amount & Count + Right Smooth Area Chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1.15f)) {
                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Received in $paymentCount payment${if (paymentCount == 1) "" else "s"} today",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                contentDescription = null,
                                tint = Color(0xFF86EFAC),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when {
                                    trendPercent == null && paymentCount == 0 -> "Ready for payments"
                                    trendPercent == null -> "Active today"
                                    trendPercent >= 0 -> "+$trendPercent% vs yesterday"
                                    else -> "$trendPercent% vs yesterday"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                HourlyTrendChart(
                    values = hourlyTrend,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(86.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
            Spacer(Modifier.height(10.dp))

            // Bottom 3-Column Metrics Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroMetricCell(label = "UPI Received", value = totalText, modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(Color.White.copy(alpha = 0.2f))
                )
                HeroMetricCell(label = "Total Payments", value = "$paymentCount", modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(Color.White.copy(alpha = 0.2f))
                )
                HeroMetricCell(label = "Avg. Payment", value = averageText, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeroMetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f),
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun HourlyTrendChart(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (size.width <= 0f || size.height <= 0f || values.size < 2) return@Canvas
            val maxVal = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
            val hasData = values.any { it > 0f }
            val stepX = size.width / (values.size - 1)
            val topPad = 8.dp.toPx()
            val bottomPad = 6.dp.toPx()
            val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val points = values.mapIndexed { idx, v ->
                val ratio = if (hasData) (v / maxVal).coerceIn(0f, 1f) else 0.08f
                Offset(
                    x = idx * stepX,
                    y = size.height - bottomPad - (ratio * usableH)
                )
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF4ADE80).copy(alpha = 0.42f),
                        Color(0xFF4ADE80).copy(alpha = 0.02f)
                    )
                )
            )
            drawPath(
                path = linePath,
                color = Color(0xFF86EFAC),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Subtle endpoint dot
            val lastPt = points.last()
            drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = lastPt)
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("9 AM", "1 PM", "9 PM").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
private fun LastPaymentCard(
    lastPayment: Transaction?,
    settings: AppSettings,
    onViewAll: () -> Unit,
    onReplay: (Transaction) -> Unit,
    onPlaySample: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(SaffronOrange)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Last Payment Received / अंतिम भुगतान",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onViewAll)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("view_all_history_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "View All",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalBlue,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (lastPayment != null) {
            val spokenText = remember(lastPayment, settings) {
                MerchantAnnouncementComposer.composeFromSettings(
                    amount = lastPayment.amount,
                    settings = settings,
                    appName = lastPayment.upiApp,
                    payerName = lastPayment.payerName,
                    timestampMs = lastPayment.timestamp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(EmeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldGreen
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${Formatters.money(lastPayment.amount)} received",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SlatePrimary
                    )
                    Text(
                        text = "${Formatters.money(lastPayment.amount)} प्राप्त हुए",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${lastPayment.payerName.ifBlank { "UPI Customer" }} • ${Formatters.time(lastPayment.timestamp)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldSoft
                        ) {
                            Text(
                                text = lastPayment.upiApp.ifBlank { "UPI" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { onReplay(lastPayment) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EmeraldSoft)
                        .testTag("last_payment_speaker_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Replay payment announcement",
                        tint = EmeraldGreen
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Light Green Spoken Announcement Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldSoft,
                border = BorderStroke(1.dp, EmeraldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "\"$spokenText\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = EmeraldGreen,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldGreen,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onReplay(lastPayment) }
                            .testTag("play_last_sound_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Play Sound",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Zero-Data Fresh Install Empty State
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(EmeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = EmeraldGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "No payments received yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SlatePrimary
                    )
                    Text(
                        text = "Incoming UPI notifications will announce and appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldSoft,
                border = BorderStroke(1.dp, EmeraldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val previewText = remember(settings) {
                        MerchantAnnouncementComposer.composeFromSettings(
                            amount = BigDecimal("500"),
                            settings = settings,
                            appName = "PhonePe"
                        )
                    }
                    Text(
                        text = "\"$previewText\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = EmeraldGreen,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldGreen,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPlaySample)
                            .testTag("play_sample_sound_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Play Sound",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundBoxStatusCard(
    settings: AppSettings,
    listenerEnabled: Boolean,
    listenerConnected: Boolean,
    lastEvent: String?,
    audioOutput: String,
    onVolumeChange: (Int) -> Unit,
    onLanguageSelect: (Language) -> Unit,
    onTestSound: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onEnableMonitoring: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = listenerEnabled && settings.alertsEnabled && !settings.muted
    val reconnecting = active && !listenerConnected
    var langMenuExpanded by remember { mutableStateOf(false) }
    var volumeDraft by remember { mutableFloatStateOf(settings.announcementVolume.toFloat()) }
    LaunchedEffect(settings.announcementVolume) {
        volumeDraft = settings.announcementVolume.toFloat()
    }

    GlassCard(modifier = modifier, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Sound Box Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary
                )
                Text(
                    text = "साउंड बॉक्स स्थिति",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (active && !reconnecting) EmeraldSoft else SaffronSoft,
                border = BorderStroke(
                    1.dp,
                    if (active && !reconnecting) EmeraldBorder else SaffronOrange.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(
                        onClick = when {
                            !listenerEnabled || reconnecting -> onEnableMonitoring
                            else -> onOpenSoundSettings
                        }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusDot(
                        active = active && !reconnecting,
                        activeColor = EmeraldBright,
                        inactiveColor = SaffronOrange
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            reconnecting -> "Reconnect"
                            active -> "Active • चालू है"
                            !listenerEnabled -> "Enable Access"
                            else -> "Muted • बंद है"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (active && !reconnecting) EmeraldGreen else SaffronOrange
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyDeep,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.size(96.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_logo),
                    contentDescription = "Sound Box India icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Audio Output",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary
                    )
                    Text(
                        text = audioOutput,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SlatePrimary
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Volume",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary
                    )
                    Text(
                        text = "${volumeDraft.roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SaffronOrange
                    )
                }
                NeonSlider(
                    value = volumeDraft,
                    onValueChange = { volumeDraft = it },
                    onValueChangeFinished = { onVolumeChange(volumeDraft.roundToInt()) },
                    range = 0f..100f,
                    activeColor = SaffronOrange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("home_volume_slider")
                )

                Spacer(Modifier.height(6.dp))

                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { langMenuExpanded = true }
                            .testTag("home_language_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Language,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${settings.language.displayName} (${settings.language.nativeName})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SlatePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Select sound language",
                                tint = SlateSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = langMenuExpanded,
                        onDismissRequest = { langMenuExpanded = false },
                        containerColor = CardWhite
                    ) {
                        listOf(Language.HINDI, Language.ENGLISH, Language.HINGLISH).forEach { lang ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${lang.displayName} (${lang.nativeName})",
                                        fontWeight = if (lang == settings.language) FontWeight.Bold else FontWeight.Normal,
                                        color = if (lang == settings.language) RoyalBlue else SlatePrimary
                                    )
                                },
                                onClick = {
                                    onLanguageSelect(lang)
                                    langMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        if (!lastEvent.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            val isFallbackNotice = lastEvent.contains("could not", ignoreCase = true) ||
                lastEvent.contains("unsupported", ignoreCase = true)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isFallbackNotice) SaffronSoft else SurfaceMuted,
                border = BorderStroke(
                    1.dp,
                    if (isFallbackNotice) SaffronOrange.copy(alpha = 0.35f) else CardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_last_event_status")
            ) {
                Text(
                    text = lastEvent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isFallbackNotice) SaffronOrange else SlateSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeonButton(
                text = "Test Sound • टेस्ट",
                onClick = onTestSound,
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                containerColor = NavyDeep,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_test_sound_button")
            )
            NeonOutlineButton(
                text = "Sound Settings",
                onClick = onOpenSoundSettings,
                icon = Icons.Filled.Settings,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_sound_settings_button")
            )
        }
    }
}

@Composable
private fun QuickFooterCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    badgeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun computeInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "SB"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}
