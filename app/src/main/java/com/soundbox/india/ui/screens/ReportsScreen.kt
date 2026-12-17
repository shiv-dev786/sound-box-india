package com.soundbox.india.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.R
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.domain.Analytics
import com.soundbox.india.domain.DailyTotal
import com.soundbox.india.domain.PeriodSummary
import com.soundbox.india.ui.components.CustomDateRangeDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.NeonButton
import com.soundbox.india.ui.components.NeonOutlineButton
import com.soundbox.india.ui.components.SavedFilesSection
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SoundboxTheme
import java.math.BigDecimal
import java.math.RoundingMode

private enum class ReportPeriod(val labelEn: String, val labelHi: String, val days: Int) {
    TODAY("Today", "आज", 1),
    YESTERDAY("Yesterday", "कल", 1),
    WEEK("Week", "सप्ताह", 7),
    MONTH("Month", "माह", 30),
    CUSTOM("Custom", "कस्टम", 7)
}

@Composable
fun ReportsScreen(
    transactions: List<Transaction>,
    savedFiles: List<SavedLocalFile>,
    shopName: String,
    uiLanguage: UiLanguage,
    use24HourTime: Boolean,
    onExportPdf: (periodLabel: String, List<Transaction>) -> Unit,
    onExportCsv: (List<Transaction>) -> Unit,
    onShareSummary: (String) -> Unit,
    onBackupNow: () -> Unit,
    onRefreshSavedFiles: () -> Unit,
    onOpenSavedFile: (SavedLocalFile) -> Unit,
    onRestoreBackupFile: (SavedLocalFile) -> Unit,
    onDeleteSavedFile: (SavedLocalFile) -> Unit,
    onBack: (() -> Unit)? = null
) {
    BackHandler(enabled = onBack != null) { onBack?.invoke() }
    val palette = SoundboxTheme.colors
    val isHindiUi = uiLanguage == UiLanguage.HINDI

    var period by remember { mutableStateOf(ReportPeriod.TODAY) }
    var customStartMs by remember { mutableStateOf<Long?>(null) }
    var customEndMs by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val scoped = remember(transactions, period, customStartMs, customEndMs) {
        val now = System.currentTimeMillis()
        when (period) {
            ReportPeriod.TODAY -> Analytics.inRange(transactions, Formatters.startOfDay(now), Formatters.endOfDay(now))
            ReportPeriod.YESTERDAY -> {
                val yStart = Formatters.startOfDay(now) - Analytics.DAY_MS
                Analytics.inRange(transactions, yStart, Formatters.endOfDay(yStart))
            }
            ReportPeriod.WEEK -> Analytics.inRange(transactions, Formatters.startOfDay(now) - 6 * Analytics.DAY_MS, Formatters.endOfDay(now))
            ReportPeriod.MONTH -> Analytics.inRange(transactions, Formatters.startOfDay(now) - 29 * Analytics.DAY_MS, Formatters.endOfDay(now))
            ReportPeriod.CUSTOM -> {
                val s = customStartMs
                val e = customEndMs
                if (s != null && e != null) Analytics.inRange(transactions, s, e) else transactions
            }
        }.sortedByDescending { it.timestamp }
    }

    val summary = remember(scoped) { Analytics.summary(scoped) }
    val daily = remember(transactions, period) { Analytics.dailyTotals(transactions, period.days) }
    val byApp = remember(scoped) { Analytics.byApp(scoped) }

    val periodDisplay = remember(period, customStartMs, customEndMs) {
        val now = System.currentTimeMillis()
        when (period) {
            ReportPeriod.TODAY -> "${Formatters.fullDate(now)} (Today)"
            ReportPeriod.YESTERDAY -> "${Formatters.fullDate(now - Analytics.DAY_MS)} (Yesterday)"
            ReportPeriod.WEEK -> "Last 7 Days"
            ReportPeriod.MONTH -> "Last 30 Days"
            ReportPeriod.CUSTOM -> {
                val s = customStartMs
                val e = customEndMs
                if (s != null && e != null) "${Formatters.fullDate(s)} - ${Formatters.fullDate(e)}" else "All Dates"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
        ) {
            // Navy Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("pdf_report_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isHindiUi) "PDF रिपोर्ट" else "PDF Report",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                IconButton(
                    onClick = { onShareSummary(shareText(periodDisplay, summary, byApp)) },
                    enabled = summary.count > 0,
                    modifier = Modifier.testTag("pdf_share_summary_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share summary", tint = Color.White)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Period Tabs
                item(key = "pdf_period_tabs") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReportPeriod.entries, key = { it.name }, contentType = { "report_period_chip" }) { option ->
                            val selected = period == option
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.emeraldBright else palette.card,
                                border = BorderStroke(1.dp, if (selected) palette.emeraldBright else palette.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        if (option == ReportPeriod.CUSTOM) {
                                            showDatePicker = true
                                        } else {
                                            period = option
                                        }
                                    }
                                    .testTag("report_period_${option.name.lowercase()}")
                            ) {
                                Text(
                                    text = if (isHindiUi) option.labelHi else option.labelEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Crisp White Live Report Preview Card matching the PDF Report mockup
                item(key = "pdf_preview_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = NavyDeep,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_brand_logo),
                                        contentDescription = "Sound Box India",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = shopName.ifBlank { "Sound Box India" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0B1F43)
                                    )
                                    Text(
                                        text = "Payment Report",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RoyalBlue
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0xFFE2E8F0))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Report Period:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF64748B)
                                )
                                Text(
                                    text = periodDisplay,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF15233B)
                                )
                            }

                            HorizontalDivider(color = Color(0xFFE2E8F0))

                            PreviewMetric("Total Collection", Formatters.money(summary.total))
                            PreviewMetric("Total Payments", "${summary.count}")
                            PreviewMetric("Average Payment", Formatters.money(summary.average))

                            HorizontalDivider(color = Color(0xFFE2E8F0))

                            Text(
                                text = "Transaction Details:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15233B)
                            )

                            if (scoped.isEmpty()) {
                                Text(
                                    text = "No payments recorded for this period yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B)
                                )
                            } else {
                                Row(Modifier.fillMaxWidth()) {
                                    Text("#", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), modifier = Modifier.width(24.dp))
                                    Text("Amount", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), modifier = Modifier.weight(1f))
                                    Text("Time", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), modifier = Modifier.weight(1f))
                                    Text("Source", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), modifier = Modifier.weight(0.9f))
                                }
                                scoped.take(8).forEachIndexed { idx, tx ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${idx + 1}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF475569), modifier = Modifier.width(24.dp))
                                        Text(Formatters.money(tx.amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF078B59), modifier = Modifier.weight(1f))
                                        Text(Formatters.time(tx.timestamp, use24HourTime), style = MaterialTheme.typography.bodySmall, color = Color(0xFF15233B), modifier = Modifier.weight(1f))
                                        Text(tx.upiApp.ifBlank { tx.source.label }, style = MaterialTheme.typography.bodySmall, color = Color(0xFF15233B), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.9f))
                                    }
                                }
                                if (scoped.size > 8) {
                                    Text(
                                        text = "+ ${scoped.size - 8} more entries included in downloaded PDF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalBlue
                                    )
                                }
                            }
                        }
                    }
                }

                // Download PDF & Share Report Actions
                item(key = "pdf_actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeonButton(
                            text = if (isHindiUi) "PDF डाउनलोड करें" else "Download PDF",
                            onClick = { onExportPdf(periodDisplay, scoped) },
                            icon = Icons.Filled.Download,
                            containerColor = NavyDeep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("download_pdf_report_button")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonOutlineButton(
                                text = if (isHindiUi) "शेयर करें" else "Share Report",
                                onClick = { onExportPdf(periodDisplay, scoped) },
                                icon = Icons.Filled.Share,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_pdf_report_button")
                            )
                            NeonOutlineButton(
                                text = "Export CSV",
                                onClick = { onExportCsv(scoped) },
                                icon = Icons.Filled.TableChart,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_csv_report_button")
                            )
                        }
                    }
                }

                // Daily Collection Bar Chart
                item(key = "pdf_daily_chart") {
                    GlassCard(contentPadding = 16.dp) {
                        Text(
                            text = "Daily Collection Trend",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(12.dp))
                        BarChart(
                            daily = daily,
                            barColor = palette.emerald,
                            trackColor = palette.emerald.copy(alpha = 0.14f)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = Formatters.date(daily.firstOrNull()?.dayStart ?: System.currentTimeMillis()),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                if (byApp.isNotEmpty()) {
                    item(key = "pdf_by_app") {
                        GlassCard(contentPadding = 16.dp) {
                            Text(
                                text = "By UPI App",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Spacer(Modifier.height(10.dp))
                            val max = byApp.first().total.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
                            byApp.forEach { row ->
                                Column(modifier = Modifier.padding(vertical = 5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${row.appName} (${row.count})", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                        Text(Formatters.money(row.total), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = palette.emerald)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { row.total.divide(max, 4, RoundingMode.HALF_UP).toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = palette.emerald,
                                        trackColor = palette.emerald.copy(alpha = 0.14f)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "pdf_saved_files") {
                    SavedFilesSection(
                        files = savedFiles,
                        use24HourTime = use24HourTime,
                        onBackupNow = onBackupNow,
                        onRefresh = onRefreshSavedFiles,
                        onOpenFile = onOpenSavedFile,
                        onRestoreFile = onRestoreBackupFile,
                        onDeleteFile = onDeleteSavedFile
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        CustomDateRangeDialog(
            onDismiss = { showDatePicker = false },
            onRangeSelected = { startMs, endMs ->
                customStartMs = startMs
                customEndMs = endMs
                period = ReportPeriod.CUSTOM
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun PreviewMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF64748B)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0B1F43)
        )
    }
}

@Composable
private fun BarChart(
    daily: List<DailyTotal>,
    barColor: Color,
    trackColor: Color
) {
    val values = daily.map { it.total.toFloat() }
    val max = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
    ) {
        if (values.isEmpty()) return@Canvas
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (values.size - 1)) / values.size).coerceAtLeast(2f)
        values.forEachIndexed { index, value ->
            val fraction = (value / max).coerceIn(0f, 1f)
            val height = (size.height * fraction).coerceAtLeast(3f)
            val x = index * (barWidth + gap)
            val y = size.height - height
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(x, 0f),
                size = Size(barWidth, size.height),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2, barWidth / 2)
            )
        }
    }
}

private fun shareText(
    periodLabel: String,
    summary: PeriodSummary,
    byApp: List<com.soundbox.india.domain.AppTotal>
): String = buildString {
    appendLine("SOUND BOX INDIA - $periodLabel report")
    appendLine("Total: ${Formatters.money(summary.total)}")
    appendLine("Payments: ${summary.count}")
    appendLine("Average: ${Formatters.money(summary.average)}")
    appendLine("Largest: ${Formatters.money(summary.largest)}")
    if (byApp.isNotEmpty()) {
        appendLine()
        appendLine("By app:")
        byApp.forEach { appendLine("• ${it.appName}: ${Formatters.money(it.total)} (${it.count})") }
    }
    appendLine()
    append("Generated locally on device from payment notifications.")
}
