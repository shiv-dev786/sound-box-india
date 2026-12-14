package com.soundbox.india.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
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
import com.soundbox.india.data.SavedLocalFile
import com.soundbox.india.domain.Analytics
import com.soundbox.india.ui.components.ConfirmDialog
import com.soundbox.india.ui.components.GlassCard
import com.soundbox.india.ui.components.SavedFilesSection
import com.soundbox.india.ui.theme.CardBorder
import com.soundbox.india.ui.theme.CardWhite
import com.soundbox.india.ui.theme.DangerRed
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
import com.soundbox.india.ui.theme.SurfaceMuted
import java.math.BigDecimal

private enum class HistoryRange(val label: String, val bannerTitle: String) {
    TODAY("Today", "Today's Total Collection"),
    WEEK("Last 7 Days", "7-Day Total Collection"),
    MONTH("Last 30 Days", "30-Day Total Collection"),
    ALL("All Time", "All-Time Collection")
}

private enum class HistoryChipFilter(val label: String) {
    ALL("All"),
    RECEIVED("Received"),
    SOUND_PLAYED("Sound Played"),
    GPAY("G Pay"),
    PHONEPE("PhonePe"),
    PAYTM("Paytm")
}

@Composable
fun HistoryScreen(
    transactions: List<Transaction>,
    savedFiles: List<SavedLocalFile>,
    onDelete: (Long) -> Unit,
    onShareCsv: (String) -> Unit,
    onExportPdf: (periodLabel: String, List<Transaction>) -> Unit,
    onReplay: (Transaction) -> Unit,
    onBackupNow: () -> Unit,
    onRefreshSavedFiles: () -> Unit,
    onOpenSavedFile: (SavedLocalFile) -> Unit,
    onDeleteSavedFile: (SavedLocalFile) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var selectedRange by remember { mutableStateOf(HistoryRange.TODAY) }
    var selectedChip by remember { mutableStateOf(HistoryChipFilter.ALL) }
    var rangeMenuOpen by remember { mutableStateOf(false) }
    var exportMenuOpen by remember { mutableStateOf(false) }
    var sortDescending by remember { mutableStateOf(true) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }

    val rangeTransactions = remember(transactions, selectedRange) {
        val now = System.currentTimeMillis()
        when (selectedRange) {
            HistoryRange.TODAY -> Analytics.inRange(transactions, Formatters.startOfDay(now), Formatters.endOfDay(now))
            HistoryRange.WEEK -> Analytics.inRange(transactions, Formatters.startOfDay(now) - 6 * Analytics.DAY_MS, Formatters.endOfDay(now))
            HistoryRange.MONTH -> Analytics.inRange(transactions, Formatters.startOfDay(now) - 29 * Analytics.DAY_MS, Formatters.endOfDay(now))
            HistoryRange.ALL -> transactions
        }
    }

    val filtered = remember(rangeTransactions, query, selectedChip, sortDescending) {
        val q = query.trim().lowercase()
        val list = rangeTransactions.filter { tx ->
            val appLower = tx.upiApp.lowercase()
            val matchesChip = when (selectedChip) {
                HistoryChipFilter.ALL, HistoryChipFilter.RECEIVED, HistoryChipFilter.SOUND_PLAYED -> true
                HistoryChipFilter.GPAY -> appLower.contains("gpay") || appLower.contains("google")
                HistoryChipFilter.PHONEPE -> appLower.contains("phonepe") || appLower.contains("phone pe")
                HistoryChipFilter.PAYTM -> appLower.contains("paytm")
            }
            val matchesQuery = q.isEmpty() ||
                tx.payerName.lowercase().contains(q) ||
                appLower.contains(q) ||
                tx.transactionId.lowercase().contains(q) ||
                tx.amount.toPlainString().contains(q)
            matchesChip && matchesQuery
        }
        if (sortDescending) list.sortedByDescending { it.timestamp } else list.sortedBy { it.timestamp }
    }

    val bannerSummary = remember(rangeTransactions) { Analytics.summary(rangeTransactions) }
    val grouped = remember(filtered) { Analytics.groupByDay(filtered) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OffWhiteBg),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header with Export (PDF / CSV)
        item(key = "history_header") {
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "History",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "All UPI payments received on this device",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { exportMenuOpen = true }
                                .testTag("history_export_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Export history",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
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
                            containerColor = CardWhite
                        ) {
                            DropdownMenuItem(
                                text = { Text("Download PDF Report", color = SlatePrimary, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    exportMenuOpen = false
                                    onExportPdf(selectedRange.label, filtered)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share as CSV", color = SlatePrimary, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    exportMenuOpen = false
                                    onShareCsv(Analytics.csv(filtered))
                                }
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("history_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Open Settings",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Collection Summary Banner (Royal Blue Gradient)
        item(key = "history_summary_banner") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 4.dp,
                color = Color.Transparent
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(RoyalBlue, Color(0xFF1D4ED8), NavyDeep),
                                start = Offset.Zero,
                                end = Offset(900f, 450f)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedRange.bannerTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Box {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { rangeMenuOpen = true }
                                    .testTag("history_date_selector")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedRange.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Select date range",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = rangeMenuOpen,
                                onDismissRequest = { rangeMenuOpen = false },
                                containerColor = CardWhite
                            ) {
                                HistoryRange.entries.forEach { range ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = range.label,
                                                fontWeight = if (range == selectedRange) FontWeight.Bold else FontWeight.Normal,
                                                color = if (range == selectedRange) RoyalBlue else SlatePrimary
                                            )
                                        },
                                        onClick = {
                                            selectedRange = range
                                            rangeMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = Formatters.money(bannerSummary.total),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BannerStat("Total Transactions", "${bannerSummary.count}", Modifier.weight(1f))
                        BannerStat("UPI Received", Formatters.money(bannerSummary.total), Modifier.weight(1f))
                        BannerStat("Sound Played", "${bannerSummary.count}", Modifier.weight(1f))
                    }
                }
            }
        }

        // Search & Filter Bar
        item(key = "history_search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            "Search name, UPI ID or amount...",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = SlateSecondary)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardWhite,
                        unfocusedContainerColor = CardWhite,
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = CardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_search_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!sortDescending) NavyDeep else CardWhite,
                    border = BorderStroke(1.dp, if (!sortDescending) NavyDeep else CardBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { sortDescending = !sortDescending }
                        .testTag("history_filter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = "Toggle sort order",
                            tint = if (!sortDescending) Color.White else NavyDeep
                        )
                    }
                }
            }
        }

        // Horizontal Filter Chips
        item(key = "history_filter_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HistoryChipFilter.entries, key = { it.name }) { chip ->
                    val selected = selectedChip == chip
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) NavyDeep else CardWhite,
                        border = BorderStroke(1.dp, if (selected) NavyDeep else CardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedChip = chip }
                            .testTag("history_chip_${chip.name.lowercase()}")
                    ) {
                        Text(
                            text = chip.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else SlatePrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Grouped Transaction List or Zero-Data Empty State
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
                                .background(InfoBlueBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "No payments recorded yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SlatePrimary
                        )
                        Text(
                            text = if (transactions.isEmpty()) {
                                "Your real incoming UPI payments will automatically appear here grouped by date."
                            } else {
                                "No payments match your current search or filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary
                        )
                    }
                }
            }
        } else {
            grouped.forEach { (dayStart, dayItems) ->
                val dayTotal = dayItems.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
                item(key = "header-$dayStart") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayLabel(dayStart),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SlateSecondary
                        )
                        Text(
                            text = Formatters.money(dayTotal),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldGreen
                        )
                    }
                }

                items(dayItems, key = { it.id }) { tx ->
                    HistoryTransactionCard(
                        transaction = tx,
                        onReplay = { onReplay(tx) },
                        onDelete = { pendingDelete = tx },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        // Saved Local Files section (Documents/SoundBoxIndia/)
        item(key = "history_saved_files") {
            SavedFilesSection(
                files = savedFiles,
                onBackupNow = onBackupNow,
                onRefresh = onRefreshSavedFiles,
                onOpenFile = onOpenSavedFile,
                onDeleteFile = onDeleteSavedFile,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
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
private fun BannerStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.74f),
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
private fun HistoryTransactionCard(
    transaction: Transaction,
    onReplay: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName = transaction.payerName.ifBlank { "UPI Customer" }
    val avatarColor = remember(displayName) { avatarColorFor(displayName) }
    val initials = remember(displayName) {
        displayName.split(Regex("\\s+")).filter { it.isNotBlank() }
            .take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "UP" }
    }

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
                Row {
                    IconButton(
                        onClick = onReplay,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Replay announcement",
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete transaction",
                            tint = DangerRed.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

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

private fun avatarColorFor(seed: String): Color {
    val palette = listOf(RoyalBlue, EmeraldGreen, SaffronOrange, NavyDeep, Color(0xFF7C3AED), Color(0xFF0284C7))
    return palette[(seed.hashCode() and 0x7FFFFFFF) % palette.size]
}

private fun dayLabel(dayStart: Long): String = when {
    Formatters.isSameDay(dayStart, System.currentTimeMillis()) -> "Today"
    Formatters.isYesterday(dayStart) -> "Yesterday"
    else -> Formatters.date(dayStart)
}
