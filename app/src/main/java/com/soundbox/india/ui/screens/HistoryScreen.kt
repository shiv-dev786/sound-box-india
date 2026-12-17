package com.soundbox.india.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AnnouncementStatus
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.model.UiLanguage
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.domain.Analytics
import com.soundbox.india.ui.components.ConfirmDialog
import com.soundbox.india.ui.components.CustomDateRangeDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.SavedFilesSection
import com.soundbox.india.ui.theme.NavyDeep
import com.soundbox.india.ui.theme.NavyMid
import com.soundbox.india.ui.theme.RoyalBlue
import com.soundbox.india.ui.theme.SaffronOrange
import com.soundbox.india.ui.theme.SoundboxTheme
import java.math.BigDecimal

private enum class HistoryRange(val labelEn: String, val labelHi: String) {
    ALL("All", "सभी"),
    TODAY("Today", "आज"),
    YESTERDAY("Yesterday", "कल"),
    WEEK("This Week", "इस सप्ताह"),
    MONTH("This Month", "इस माह"),
    CUSTOM("Custom", "कस्टम")
}

private enum class HistoryChipFilter(val label: String) {
    ALL("All Apps"),
    SPOKEN("Spoken"),
    GPAY("Google Pay"),
    PHONEPE("PhonePe"),
    PAYTM("Paytm"),
    SMS("Bank SMS")
}

@Composable
fun HistoryScreen(
    transactions: List<Transaction>,
    savedFiles: List<SavedLocalFile>,
    uiLanguage: UiLanguage,
    use24HourTime: Boolean,
    onSelectTransaction: (Transaction) -> Unit,
    onDelete: (Long) -> Unit,
    onShareCsv: (List<Transaction>) -> Unit,
    onExportPdf: (periodLabel: String, List<Transaction>) -> Unit,
    onReplay: (Transaction) -> Unit,
    onBackupNow: () -> Unit,
    onRefreshSavedFiles: () -> Unit,
    onOpenSavedFile: (SavedLocalFile) -> Unit,
    onRestoreBackupFile: (SavedLocalFile) -> Unit,
    onDeleteSavedFile: (SavedLocalFile) -> Unit,
    onOpenSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null
) {
    val palette = SoundboxTheme.colors
    val isHindiUi = uiLanguage == UiLanguage.HINDI

    var query by remember { mutableStateOf("") }
    var selectedRange by remember { mutableStateOf(HistoryRange.ALL) }
    var customStartMs by remember { mutableStateOf<Long?>(null) }
    var customEndMs by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    var selectedChip by remember { mutableStateOf(HistoryChipFilter.ALL) }
    var exportMenuOpen by remember { mutableStateOf(false) }
    var sortDescending by remember { mutableStateOf(true) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }

    val rangeTransactions = remember(transactions, selectedRange, customStartMs, customEndMs) {
        val now = System.currentTimeMillis()
        when (selectedRange) {
            HistoryRange.ALL -> transactions
            HistoryRange.TODAY -> Analytics.inRange(transactions, Formatters.startOfDay(now), Formatters.endOfDay(now))
            HistoryRange.YESTERDAY -> {
                val yStart = Formatters.startOfDay(now) - Analytics.DAY_MS
                Analytics.inRange(transactions, yStart, Formatters.endOfDay(yStart))
            }
            HistoryRange.WEEK -> Analytics.inRange(transactions, Formatters.startOfDay(now) - 6 * Analytics.DAY_MS, Formatters.endOfDay(now))
            HistoryRange.MONTH -> Analytics.inRange(transactions, Formatters.startOfDay(now) - 29 * Analytics.DAY_MS, Formatters.endOfDay(now))
            HistoryRange.CUSTOM -> {
                val s = customStartMs
                val e = customEndMs
                if (s != null && e != null) Analytics.inRange(transactions, s, e) else transactions
            }
        }
    }

    val filtered = remember(rangeTransactions, query, selectedChip, sortDescending) {
        val q = query.trim().lowercase()
        val list = rangeTransactions.filter { tx ->
            val appLower = tx.upiApp.lowercase()
            val matchesChip = when (selectedChip) {
                HistoryChipFilter.ALL -> true
                HistoryChipFilter.SPOKEN -> tx.announcementStatus == AnnouncementStatus.SPOKEN
                HistoryChipFilter.GPAY -> appLower.contains("gpay") || appLower.contains("google")
                HistoryChipFilter.PHONEPE -> appLower.contains("phonepe") || appLower.contains("phone pe")
                HistoryChipFilter.PAYTM -> appLower.contains("paytm")
                HistoryChipFilter.SMS -> tx.source == TransactionSource.SMS
            }
            val matchesQuery = q.isEmpty() ||
                tx.payerName.lowercase().contains(q) ||
                appLower.contains(q) ||
                tx.transactionId.lowercase().contains(q) ||
                (tx.referenceId?.lowercase()?.contains(q) == true) ||
                tx.amount.toPlainString().contains(q)
            matchesChip && matchesQuery
        }
        if (sortDescending) list.sortedByDescending { it.timestamp } else list.sortedBy { it.timestamp }
    }

    val summary = remember(filtered) { Analytics.summary(filtered) }
    val summaryTotalText = remember(summary) { Formatters.money(summary.total) }
    val grouped = remember(filtered) { Analytics.groupByDay(filtered) }
    val dayTotals = remember(grouped) {
        grouped.associate { (dayStart, dayItems) ->
            dayStart to Formatters.money(dayItems.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount })
        }
    }
    val todayStart = remember(transactions, selectedRange) {
        Formatters.startOfDay(System.currentTimeMillis())
    }
    val yesterdayStart = remember(todayStart) { todayStart - Analytics.DAY_MS }

    val rangePeriodLabel = remember(selectedRange, customStartMs, customEndMs) {
        if (selectedRange == HistoryRange.CUSTOM && customStartMs != null && customEndMs != null) {
            "${Formatters.date(customStartMs!!)} - ${Formatters.date(customEndMs!!)}"
        } else {
            selectedRange.labelEn
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Navy Top Header + Search Bar integrated cleanly (matching Payment History mockup)
            item(key = "history_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                        .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid)))
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onBack != null) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("history_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White
                                    )
                                }
                            }
                            Text(
                                text = if (isHindiUi) "पेमेंट इतिहास" else "Payment History",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(start = if (onBack == null) 4.dp else 0.dp)
                            )
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { exportMenuOpen = true }
                                    .testTag("history_export_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = "Export",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Export",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = exportMenuOpen,
                                onDismissRequest = { exportMenuOpen = false },
                                containerColor = palette.card
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Download PDF Report", color = palette.textPrimary) },
                                    onClick = {
                                        exportMenuOpen = false
                                        onExportPdf(rangePeriodLabel, filtered)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share as CSV", color = palette.textPrimary) },
                                    onClick = {
                                        exportMenuOpen = false
                                        onShareCsv(filtered)
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("history_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(
                                    text = if (isHindiUi) "राशि, नाम या ID से खोजें..." else "Search by amount, ID...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.78f))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF1A3462),
                                unfocusedContainerColor = Color(0xFF162D57),
                                focusedBorderColor = palette.emeraldBright,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("history_search_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (!sortDescending) palette.emerald else Color(0xFF162D57),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { sortDescending = !sortDescending }
                                .testTag("history_filter_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.SwapVert,
                                    contentDescription = "Sort order",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Date Range Pills matching mockup
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(HistoryRange.entries, key = { it.name }, contentType = { "range_chip" }) { range ->
                            val selected = selectedRange == range
                            val text = if (range == HistoryRange.CUSTOM && selected && customStartMs != null && customEndMs != null) {
                                "${Formatters.date(customStartMs!!)} - ${Formatters.date(customEndMs!!)}"
                            } else if (isHindiUi) range.labelHi else range.labelEn

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.emeraldBright else Color(0xFF1A3462),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        if (range == HistoryRange.CUSTOM) {
                                            showDatePicker = true
                                        } else {
                                            selectedRange = range
                                        }
                                    }
                                    .testTag("history_range_${range.name.lowercase()}")
                            ) {
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Two Summary Stat Cards matching Payment History mockup
            item(key = "history_summary_cards") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HistorySummaryTile(
                        icon = Icons.Filled.CurrencyRupee,
                        iconTint = RoyalBlue,
                        badgeBg = palette.infoBg,
                        value = summaryTotalText,
                        label = if (isHindiUi) "कुल कलेक्शन" else "Total Collection",
                        modifier = Modifier.weight(1f)
                    )
                    HistorySummaryTile(
                        icon = Icons.Filled.Check,
                        iconTint = palette.emeraldBright,
                        badgeBg = palette.emeraldSoft,
                        value = "${summary.count}",
                        label = if (isHindiUi) "कुल पेमेंट" else "Total Payments",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // App & Status Filter Chips
            item(key = "history_filter_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(HistoryChipFilter.entries, key = { it.name }, contentType = { "filter_chip" }) { chip ->
                        val selected = selectedChip == chip
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) palette.primaryAction else palette.card,
                            border = BorderStroke(1.dp, if (selected) palette.primaryAction else palette.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedChip = chip }
                                .testTag("history_chip_${chip.name.lowercase()}")
                        ) {
                            Text(
                                text = chip.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Transaction List or Empty State
            if (filtered.isEmpty()) {
                item(key = "history_empty_state") {
                    GlassCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentPadding = 24.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(palette.infoBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = palette.infoText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = if (isHindiUi) "कोई पेमेंट रिकॉर्ड नहीं मिला" else "No payments recorded yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (transactions.isEmpty()) {
                                    "Your real incoming UPI payments will automatically appear here grouped by date."
                                } else {
                                    "No payments match your current search or filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (dayStart, dayItems) ->
                    val dayTotalText = dayTotals[dayStart] ?: Formatters.money(BigDecimal.ZERO)
                    val headerLabel = dayLabel(dayStart, todayStart, yesterdayStart)
                    item(key = "header-$dayStart", contentType = "day_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = headerLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.textSecondary
                            )
                            Text(
                                text = dayTotalText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.emerald
                            )
                        }
                    }

                    items(dayItems, key = { it.id }, contentType = { "history_tx" }) { tx ->
                        HistoryTransactionCard(
                            transaction = tx,
                            todayStart = todayStart,
                            yesterdayStart = yesterdayStart,
                            use24HourTime = use24HourTime,
                            onClick = { onSelectTransaction(tx) },
                            onReplay = { onReplay(tx) },
                            onDelete = { pendingDelete = tx },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            item(key = "history_saved_files") {
                SavedFilesSection(
                    files = savedFiles,
                    use24HourTime = use24HourTime,
                    onBackupNow = onBackupNow,
                    onRefresh = onRefreshSavedFiles,
                    onOpenFile = onOpenSavedFile,
                    onRestoreFile = onRestoreBackupFile,
                    onDeleteFile = onDeleteSavedFile,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }

    if (showDatePicker) {
        CustomDateRangeDialog(
            onDismiss = { showDatePicker = false },
            onRangeSelected = { startMs, endMs ->
                customStartMs = startMs
                customEndMs = endMs
                selectedRange = HistoryRange.CUSTOM
                showDatePicker = false
            }
        )
    }

    pendingDelete?.let { tx ->
        ConfirmDialog(
            title = "Delete payment?",
            message = "Remove ${Formatters.money(tx.amount)} from ${tx.payerName.ifBlank { "UPI Customer" }}? This deletes it only from this device.",
            confirmLabel = "Delete",
            onConfirm = { onDelete(tx.id) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun HistorySummaryTile(
    icon: ImageVector,
    iconTint: Color,
    badgeBg: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = SoundboxTheme.colors
    GlassCard(modifier = modifier, contentPadding = 14.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun HistoryTransactionCard(
    transaction: Transaction,
    todayStart: Long,
    yesterdayStart: Long,
    use24HourTime: Boolean,
    onClick: () -> Unit,
    onReplay: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = SoundboxTheme.colors
    val displayName = transaction.payerName.takeIf {
        it.isNotBlank() && !it.equals("Customer", ignoreCase = true)
    }
    val appName = transaction.upiApp.ifBlank { "UPI" }
    val avatarColor = remember(appName) { avatarColorFor(appName) }
    val appInitial = remember(appName) { appName.take(1).uppercase() }
    val amountText = remember(transaction.amount) { Formatters.money(transaction.amount) }
    val timestampText = remember(transaction.timestamp, todayStart, yesterdayStart, use24HourTime) {
        val dayStart = Formatters.startOfDay(transaction.timestamp)
        "${dayLabel(dayStart, todayStart, yesterdayStart)}, ${Formatters.time(transaction.timestamp, use24HourTime)}"
    }

    GlassCard(
        modifier = modifier.testTag("history_tx_card_${transaction.id}"),
        onClick = onClick,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = appInitial,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = avatarColor
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = if (displayName != null) "$appName • $displayName" else appName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timestampText,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.emeraldSoft,
                    border = BorderStroke(1.dp, palette.emeraldBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = palette.emeraldBright,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Success",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.emerald
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row {
                    IconButton(onClick = onReplay, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Replay voice",
                            tint = palette.infoText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete record",
                            tint = palette.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun avatarColorFor(seed: String): Color {
    val palette = listOf(RoyalBlue, Color(0xFF078B59), SaffronOrange, NavyDeep, Color(0xFF7C3AED), Color(0xFF0284C7))
    return palette[(seed.hashCode() and 0x7FFFFFFF) % palette.size]
}

private fun dayLabel(dayStart: Long, todayStart: Long, yesterdayStart: Long): String = when (dayStart) {
    todayStart -> "Today"
    yesterdayStart -> "Yesterday"
    else -> Formatters.date(dayStart)
}
