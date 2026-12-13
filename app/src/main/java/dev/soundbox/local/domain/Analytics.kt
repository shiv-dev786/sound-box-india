package dev.soundbox.local.domain

import dev.soundbox.local.core.common.Formatters
import dev.soundbox.local.core.model.Transaction
import java.math.BigDecimal
import java.math.RoundingMode

data class PeriodSummary(
    val total: BigDecimal,
    val count: Int,
    val average: BigDecimal,
    val largest: BigDecimal
)

data class DailyTotal(
    val dayStart: Long,
    val total: BigDecimal,
    val count: Int
)

data class AppTotal(
    val appName: String,
    val total: BigDecimal,
    val count: Int
)

object Analytics {

    fun summary(transactions: List<Transaction>): PeriodSummary {
        if (transactions.isEmpty()) {
            return PeriodSummary(BigDecimal.ZERO, 0, BigDecimal.ZERO, BigDecimal.ZERO)
        }
        val total = transactions.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount }
        val largest = transactions.maxOf { it.amount }
        val average = total.divide(
            BigDecimal(transactions.size),
            2,
            RoundingMode.HALF_UP
        )
        return PeriodSummary(total, transactions.size, average, largest)
    }

    fun inRange(transactions: List<Transaction>, from: Long, to: Long): List<Transaction> =
        transactions.filter { it.timestamp in from..to }

    fun dailyTotals(transactions: List<Transaction>, days: Int): List<DailyTotal> {
        val today = Formatters.startOfDay(System.currentTimeMillis())
        val result = mutableListOf<DailyTotal>()
        for (offset in days - 1 downTo 0) {
            val start = today - offset * DAY_MS
            val end = start + DAY_MS - 1
            val dayItems = transactions.filter { it.timestamp in start..end }
            result += DailyTotal(
                dayStart = start,
                total = dayItems.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount },
                count = dayItems.size
            )
        }
        return result
    }

    fun byApp(transactions: List<Transaction>): List<AppTotal> =
        transactions.groupBy { it.upiApp }
            .map { (name, items) ->
                AppTotal(
                    appName = name,
                    total = items.fold(BigDecimal.ZERO) { acc, t -> acc + t.amount },
                    count = items.size
                )
            }
            .sortedByDescending { it.total }

    fun groupByDay(transactions: List<Transaction>): List<Pair<Long, List<Transaction>>> =
        transactions
            .groupBy { Formatters.startOfDay(it.timestamp) }
            .toSortedMap(compareByDescending { it })
            .map { (day, items) -> day to items.sortedByDescending { it.timestamp } }

    fun csv(transactions: List<Transaction>): String {
        val header = "Date,Time,Amount,Payer,App,Source,Transaction ID"
        val rows = transactions.joinToString("\n") { t ->
            listOf(
                Formatters.dayKey(t.timestamp),
                Formatters.time(t.timestamp),
                t.amount.toPlainString(),
                escape(t.payerName),
                escape(t.upiApp),
                escape(t.source.label),
                t.transactionId
            ).joinToString(",")
        }
        return "$header\n$rows"
    }

    /**
     * Escapes a CSV cell and neutralises spreadsheet formula prefixes (`=`, `+`, `-`, `@`) so a
     * hostile app label or payer string cannot execute as a formula when the export is opened.
     */
    private fun escape(value: String): String {
        val guarded = if (value.isNotEmpty() && value.first() in FORMULA_PREFIXES) {
            "'$value"
        } else {
            value
        }
        val needsQuotes = guarded.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"" + guarded.replace("\"", "\"\"") + "\""
        } else {
            guarded
        }
    }

    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    const val DAY_MS = 24 * 60 * 60 * 1000L
}
