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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.domain.Analytics
import com.soundbox.india.ui.components.EditShopProfileDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.MyQrCodeDialog
import com.soundbox.india.ui.components.StatusDot
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.CardWhite
import com.soundbox.india.ui.theme.EmeraldGreen
import com.soundbox.india.ui.theme.EmeraldSoft
import com.soundbox.india.ui.theme.InfoBlueBg
import com.soundbox.india.ui.theme.InfoBlueText
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.OffWhiteBg
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SlatePrimary
import com.soundbox.india.ui.theme.SlateSecondary

@Composable
fun HomeScreen(
    settings: AppSettings,
    transactions: List<Transaction>,
    listenerEnabled: Boolean,
    smsActive: Boolean = false,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onReplay: (Transaction) -> Unit,
    onSaveShopProfile: (shopName: String, location: String) -> Unit,
    onSaveUpiId: (String) -> Unit,
    onDownloadHighResQr: (upiId: String, shopName: String) -> Unit,
    onShareQr: (upiId: String, shopName: String) -> Unit,
    onDownloadTodayPdf: (List<Transaction>) -> Unit
) {
    val todayTransactions = remember(transactions) {
        val now = System.currentTimeMillis()
        Analytics.inRange(transactions, Formatters.startOfDay(now), Formatters.endOfDay(now))
            .sortedByDescending { it.timestamp }
    }
    val summary = remember(todayTransactions) { Analytics.summary(todayTransactions) }
    val hourlyTrend = remember(todayTransactions) { Analytics.hourlyTrendToday(todayTransactions) }
    val trendPercent = remember(transactions) { Analytics.todayVsYesterdayPercent(transactions) }

    val activeShopName = settings.shopName.ifBlank { settings.profileName }
    val shopInitials = remember(activeShopName) { computeInitials(activeShopName) }
    val isLive = (listenerEnabled || smsActive) && settings.alertsEnabled && !settings.muted

    var showEditShop by remember { mutableStateOf(false) }
    var showQrModal by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Deep Navy Top Header + Settings Gear Icon + Shop Greeting
        item(key = "home_top_header") {
            HomeTopHeader(
                shopName = activeShopName,
                shopLocation = settings.shopLocation,
                initials = shopInitials,
                needsSetupAttention = !listenerEnabled && !smsActive,
                onSettingsClick = onOpenSettings,
                onEditShopClick = { showEditShop = true }
            )
        }

        // 2. Hero Today's Collection Card (Blue-to-Emerald Gradient)
        item(key = "home_hero_card") {
            HeroCollectionCard(
                totalText = Formatters.money(summary.total),
                paymentCount = summary.count,
                averageText = Formatters.money(summary.average),
                trendPercent = trendPercent,
                hourlyTrend = hourlyTrend,
                isLive = isLive,
                onLiveClick = onOpenSettings,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 3. Primary Daily Shop Actions (My QR Code + Today PDF Download)
        item(key = "home_quick_actions_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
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
                QuickActionCard(
                    title = "Today's PDF",
                    subtitle = "Download Report",
                    icon = Icons.Filled.PictureAsPdf,
                    iconTint = RoyalBlue,
                    badgeBg = InfoBlueBg,
                    onClick = { onDownloadTodayPdf(todayTransactions) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_report_pdf_card")
                )
            }
        }

        // 4. Today's Payments Section Header
        item(key = "home_today_payments_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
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
                        text = "Today's Payments / आज के पेमेंट",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SlatePrimary
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenHistory)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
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
                        contentDescription = "View all payment history",
                        tint = RoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 5. Today's Payment Items (matching History items cleanly) or Clean Zero-Data Empty State
        if (todayTransactions.isEmpty()) {
            item(key = "home_today_empty") {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentPadding = 20.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "No payments received today yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SlatePrimary
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Incoming UPI & Bank SMS payments will announce aloud and appear here automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                    }
                }
            }
        } else {
            items(todayTransactions, key = { "home_tx_${it.id}" }) { tx ->
                HomePaymentItemCard(
                    transaction = tx,
                    onReplay = { onReplay(tx) },
                    modifier = Modifier.padding(horizontal = 16.dp)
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
    needsSetupAttention: Boolean,
    onSettingsClick: () -> Unit,
    onEditShopClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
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
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Open Settings",
                            tint = Color.White
                        )
                    }
                    if (needsSetupAttention) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(9.dp)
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
                        .size(40.dp)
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
                    text = if (shopName.isNotBlank()) "नमस्ते, $shopName" else "नमस्ते, अपनी दुकान का नाम लिखें",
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
                            text = if (isLive) "LIVE" else "SETUP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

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
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    badgeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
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

@Composable
private fun HomePaymentItemCard(
    transaction: Transaction,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName = transaction.payerName.ifBlank { "UPI Customer" }
    val avatarColor = remember(displayName) { homeAvatarColorFor(displayName) }
    val initials = remember(displayName) { computeInitials(displayName) }

    GlassCard(modifier = modifier, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = avatarColor
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SlatePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${transaction.upiApp.ifBlank { "UPI" }} • ${Formatters.time(transaction.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "+ ${Formatters.money(transaction.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldGreen
                )
                IconButton(
                    onClick = onReplay,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("home_replay_tx_${transaction.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Replay payment announcement",
                        tint = RoyalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = EmeraldGreen,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Received",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGreen
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = InfoBlueBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = InfoBlueText,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Sound Played",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InfoBlueText
                    )
                }
            }
        }
    }
}

private fun homeAvatarColorFor(seed: String): Color {
    val palette = listOf(RoyalBlue, EmeraldGreen, SaffronOrange, NavyDeep, Color(0xFF7C3AED), Color(0xFF0284C7))
    return palette[(seed.hashCode() and 0x7FFFFFFF) % palette.size]
}

private fun computeInitials(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "SB"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> "${words[0].first()}${words[1].first()}".uppercase()
    }
}
