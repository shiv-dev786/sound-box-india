package dev.soundbox.local.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.soundbox.local.core.common.Formatters
import dev.soundbox.local.core.model.Transaction
import dev.soundbox.local.core.model.TransactionSource
import dev.soundbox.local.domain.Analytics
import dev.soundbox.local.ui.components.ConfirmDialog
import dev.soundbox.local.ui.components.GlassCard
import dev.soundbox.local.ui.components.NeonHeader
import dev.soundbox.local.ui.components.TransactionRow
import dev.soundbox.local.ui.theme.GlassBorder
import dev.soundbox.local.ui.theme.NeonCyan
import dev.soundbox.local.ui.theme.NeonPurple
import dev.soundbox.local.ui.theme.TextPrimary
import dev.soundbox.local.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    transactions: List<Transaction>,
    onDelete: (Long) -> Unit,
    onShareCsv: (String) -> Unit,
    onReplay: (Transaction) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }
    var sourceFilter by remember { mutableStateOf<TransactionSource?>(null) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }

    val filtered = remember(transactions, query, sourceFilter) {
        transactions.filter { transaction ->
            val matchesSource = sourceFilter == null || transaction.source == sourceFilter
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                transaction.payerName.lowercase().contains(q) ||
                transaction.upiApp.lowercase().contains(q) ||
                transaction.amount.toPlainString().contains(q)
            matchesSource && matchesQuery
        }
    }
    val grouped = remember(filtered) { Analytics.groupByDay(filtered) }
    val summary = remember(filtered) { Analytics.summary(filtered) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NeonHeader(
                title = "Announcement history",
                subtitle = "${summary.count} payments · ${Formatters.money(summary.total)}",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = { onShareCsv(Analytics.csv(filtered)) },
                        enabled = filtered.isNotEmpty()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share as CSV", tint = NeonCyan)
                    }
                }
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search payer, app or amount") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryFilterChip("All", sourceFilter == null) { sourceFilter = null }
                TransactionSource.entries.forEach { source ->
                    HistoryFilterChip(source.label, sourceFilter == source) {
                        sourceFilter = source
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No matching announcements",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Payments appear here after they are announced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            grouped.forEach { (dayStart, dayItems) ->
                item(key = "header-$dayStart") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dayLabel(dayStart),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        Text(
                            text = Formatters.money(
                                dayItems.fold(java.math.BigDecimal.ZERO) { acc, t -> acc + t.amount }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = NeonPurple
                        )
                    }
                }
                items(dayItems, key = { it.id }) { transaction ->
                    GlassCard(contentPadding = 10.dp) {
                        TransactionRow(
                            transaction = transaction,
                            showDate = true,
                            onReplay = { onReplay(transaction) },
                            onDelete = { pendingDelete = transaction }
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { transaction ->
        ConfirmDialog(
            title = "Delete payment?",
            message = "Remove ${Formatters.money(transaction.amount)} from " +
                "${transaction.payerName.ifBlank { "Customer" }}? This only deletes it from this device.",
            confirmLabel = "Delete",
            onConfirm = { onDelete(transaction.id) },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = NeonCyan.copy(alpha = 0.18f),
            selectedLabelColor = NeonCyan,
            labelColor = TextSecondary,
            containerColor = GlassBorder.copy(alpha = 0.35f)
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassBorder,
            selectedBorderColor = NeonCyan.copy(alpha = 0.6f)
        )
    )
}

private fun dayLabel(dayStart: Long): String = when {
    Formatters.isSameDay(dayStart, System.currentTimeMillis()) -> "Today"
    Formatters.isYesterday(dayStart) -> "Yesterday"
    else -> Formatters.date(dayStart)
}
