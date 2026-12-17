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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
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
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.domain.Analytics
import com.soundbox.india.ui.components.EditShopProfileDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.StatusDot
import com.soundbox.india.ui.components.TricolorAccentBar
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SoundboxTheme

@Composable
fun HomeScreen(
    settings: AppSettings,
    transactions: List<Transaction>,
    listenerEnabled: Boolean,
    smsActive: Boolean = false,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAlerts: () -> Unit = onOpenSettings,
    onOpenPermissionCenter: () -> Unit = onOpenAlerts,
    onOpenQr: () -> Unit,
    onOpenPdfReport: () -> Unit,
    onSelectTransaction: (Transaction) -> Unit,
    onReplay: (Transaction) -> Unit,
    onSaveShopProfile: (shopName: String, location: String) -> Unit
) {
    val palette = SoundboxTheme.colors
    val isHindiUi = settings.uiLanguage == UiLanguage.HINDI

    val todayTransactions = remember(transactions) {
        val now = System.currentTimeMillis()
        Analytics.inRange(transactions, Formatters.startOfDay(now), Formatters.endOfDay(now))
            .sortedByDescending { it.timestamp }
    }
    val recentTransactions = remember(todayTransactions, transactions) {
        if (todayTransactions.isNotEmpty()) {
            todayTransactions.take(5)
        } else {
            transactions.sortedByDescending { it.timestamp }.take(5)
        }
    }
    val summary = remember(todayTransactions) { Analytics.summary(todayTransactions) }
    val summaryTotalText = remember(summary) { Formatters.money(summary.total) }
    val summaryAverageText = remember(summary) { Formatters.money(summary.average) }
    val hourlyTrend = remember(todayTransactions) { Analytics.hourlyTrendToday(todayTransactions) }

    val activeShopName = settings.shopName.ifBlank { settings.profileName }
    val isLive = (listenerEnabled || smsActive) && settings.alertsEnabled && !settings.muted
    var showEditShop by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("home_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Deep Navy Branded Top Bar with Settings Gear & Notification Bell
            item(key = "home_top_header") {
                HomeTopBar(
                    needsSetupAttention = !listenerEnabled && !smsActive,
                    onSettingsClick = onOpenSettings,
                    onAlertsClick = onOpenAlerts
                )
            }

            // 2. Separate Merchant Info Card (matching reference collage)
            item(key = "home_merchant_card") {
                MerchantInfoCard(
                    shopName = activeShopName,
                    shopLocation = settings.shopLocation,
                    isHindiUi = isHindiUi,
                    onEditClick = { showEditShop = true },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // 3. Today's Collection Emerald/Teal Hero Card
            item(key = "home_hero_card") {
                HeroCollectionCard(
                    totalText = summaryTotalText,
                    paymentCount = summary.count,
                    averageText = summaryAverageText,
                    hourlyTrend = hourlyTrend,
                    isLive = isLive,
                    isHindiUi = isHindiUi,
                    onLiveClick = onOpenAlerts,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (!listenerEnabled) {
                item(key = "home_permission_indicator") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.saffronSoft,
                        border = BorderStroke(1.dp, palette.saffronBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenPermissionCenter)
                            .testTag("home_permission_status_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = palette.saffron,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isHindiUi) {
                                    "पेमेंट अलर्ट के लिए Notification Access चालू करें"
                                } else {
                                    "Notification Access off • Tap to open Permission Center"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.saffron,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 4. Primary Action Cards: My QR Code & Today's PDF
            item(key = "home_quick_actions_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        title = if (isHindiUi) "मेरा QR कोड" else "My QR Code",
                        subtitle = if (isHindiUi) "दिखाएं और शेयर करें" else "Show & Share",
                        icon = Icons.Filled.QrCode2,
                        iconTint = palette.emerald,
                        badgeBg = palette.emeraldSoft,
                        onClick = onOpenQr,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("my_qr_code_card")
                    )
                    QuickActionCard(
                        title = if (isHindiUi) "आज की PDF" else "Today's PDF",
                        subtitle = if (isHindiUi) "रिपोर्ट डाउनलोड" else "Download Report",
                        icon = Icons.Filled.PictureAsPdf,
                        iconTint = RoyalBlue,
                        badgeBg = palette.infoBg,
                        onClick = onOpenPdfReport,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("today_report_pdf_card")
                    )
                }
            }

            // 5. Recent Payments Section Header
            item(key = "home_recent_payments_header") {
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
                            text = if (isHindiUi) "हाल के पेमेंट" else "Recent Payments",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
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
                            text = if (isHindiUi) "सभी देखें" else "View All",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "View all payment history",
                            tint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 6. Recent Payment Rows or Clean Zero-Data Empty State
            if (recentTransactions.isEmpty()) {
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
                                    .background(palette.emeraldSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = palette.emerald,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindiUi) "अभी तक कोई पेमेंट नहीं आया" else "No payments received yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = if (isHindiUi) {
                                        "आने वाले UPI और बैंक नोटिफिकेशन अपने आप बोलकर सुनाए जाएंगे और यहाँ दिखेंगे।"
                                    } else {
                                        "Incoming UPI & Bank SMS notifications will announce aloud and appear here automatically."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = recentTransactions,
                    key = { "home_tx_${it.id}_${it.transactionId}" },
                    contentType = { "home_tx_row" }
                ) { tx ->
                    HomePaymentRow(
                        transaction = tx,
                        use24HourTime = settings.use24HourTime,
                        onClick = { onSelectTransaction(tx) },
                        onReplay = { onReplay(tx) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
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
}

@Composable
private fun HomeTopBar(
    needsSetupAttention: Boolean,
    onSettingsClick: () -> Unit,
    onAlertsClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "Sound Box India logo",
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
                        color = Color.White.copy(alpha = 0.80f)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }
                Box {
                    IconButton(
                        onClick = onAlertsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_alerts_bell_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Payment Alerts",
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
            }
        }
    }
}

@Composable
private fun MerchantInfoCard(
    shopName: String,
    shopLocation: String,
    isHindiUi: Boolean,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SoundboxTheme.colors
    GlassCard(
        modifier = modifier.testTag("shop_greeting_row"),
        onClick = onEditClick,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "नमस्ते, दुकानदार जी 👋",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (shopName.isNotBlank()) {
                        if (isHindiUi) "दुकान: $shopName" else "Shop: $shopName"
                    } else {
                        if (isHindiUi) "दुकान का नाम जोड़ें" else "Shop: Tap Edit to set shop name"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (shopLocation.isNotBlank()) {
                    Text(
                        text = if (isHindiUi) "स्थान: $shopLocation" else "Location: $shopLocation",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.emeraldBright,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onEditClick)
                    .testTag("home_edit_shop_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit shop profile",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isHindiUi) "बदलें" else "Edit",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCollectionCard(
    totalText: String,
    paymentCount: Int,
    averageText: String,
    hourlyTrend: List<Float>,
    isLive: Boolean,
    isHindiUi: Boolean,
    onLiveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 4.dp,
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0A4E47), Color(0xFF077E58), Color(0xFF078B59)),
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
                        text = if (isHindiUi) "आज का कलेक्शन" else "Today's Collection",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.95f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isLive) Color(0xFF16A36A).copy(alpha = 0.42f) else SaffronOrange.copy(alpha = 0.42f),
                    border = BorderStroke(
                        1.dp,
                        if (isLive) Color(0xFF86EFAC).copy(alpha = 0.75f) else Color.White.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onLiveClick)
                        .testTag("hero_live_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1.25f)) {
                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isHindiUi) {
                            "आज $paymentCount पेमेंट में प्राप्त"
                        } else {
                            "Received in $paymentCount payment${if (paymentCount == 1) "" else "s"} today"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                Spacer(Modifier.width(10.dp))

                HourlyTrendChart(
                    values = hourlyTrend,
                    modifier = Modifier
                        .weight(0.75f)
                        .height(58.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroMetricCell(
                    label = if (isHindiUi) "UPI प्राप्त" else "UPI Received",
                    value = totalText,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(Color.White.copy(alpha = 0.24f))
                )
                HeroMetricCell(
                    label = if (isHindiUi) "पेमेंट" else "Payments",
                    value = "$paymentCount",
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(Color.White.copy(alpha = 0.24f))
                )
                HeroMetricCell(
                    label = if (isHindiUi) "औसत" else "Average",
                    value = averageText,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f),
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
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f || values.size < 2) return@Canvas
        val maxVal = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
        val hasData = values.any { it > 0f }
        val stepX = size.width / (values.size - 1)
        val topPad = 4.dp.toPx()
        val bottomPad = 4.dp.toPx()
        val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        val points = values.mapIndexed { idx, v ->
            val ratio = if (hasData) (v / maxVal).coerceIn(0f, 1f) else 0.12f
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
                    Color(0xFF86EFAC).copy(alpha = 0.36f),
                    Color(0xFF86EFAC).copy(alpha = 0.02f)
                )
            )
        )
        drawPath(
            path = linePath,
            color = Color(0xFFA7F3D0),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(color = Color.White, radius = 3.dp.toPx(), center = points.last())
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
    val palette = SoundboxTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.cardBorder),
        shadowElevation = if (palette.isDark) 0.dp else 2.dp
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
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomePaymentRow(
    transaction: Transaction,
    use24HourTime: Boolean,
    onClick: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SoundboxTheme.colors
    val appLabel = transaction.upiApp.ifBlank { "UPI" }
    val payerLabel = transaction.payerName.takeIf {
        it.isNotBlank() && !it.equals("Customer", ignoreCase = true)
    }

    GlassCard(
        modifier = modifier.testTag("home_tx_card_${transaction.id}"),
        onClick = onClick,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.emeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Received",
                    tint = palette.emeraldBright,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = Formatters.money(transaction.amount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (payerLabel != null) "$appLabel · $payerLabel" else appLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = Formatters.time(transaction.timestamp, use24HourTime),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = onReplay,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("home_replay_tx_${transaction.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Replay voice announcement",
                    tint = if (palette.isDark) Color(0xFF60A5FA) else RoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
