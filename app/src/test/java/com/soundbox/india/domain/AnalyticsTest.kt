package com.soundbox.india.domain

import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AnalyticsTest {

    private fun tx(
        id: Long,
        amount: String,
        timestamp: Long,
        app: String = "PhonePe",
        payer: String = "Customer",
        source: TransactionSource = TransactionSource.NOTIFICATION
    ) = Transaction(
        id = id,
        transactionId = "tx-$id",
        amount = BigDecimal(amount),
        payerName = payer,
        upiApp = app,
        timestamp = timestamp,
        source = source
    )

    private val day = 24 * 60 * 60 * 1000L

    @Test
    fun summaryComputesTotalAverageAndLargest() {
        val items = listOf(
            tx(1, "100", 1_700_000_000_000),
            tx(2, "250", 1_700_000_100_000),
            tx(3, "50", 1_700_000_200_000)
        )
        val summary = Analytics.summary(items)
        assertEquals(BigDecimal("400"), summary.total)
        assertEquals(3, summary.count)
        assertEquals(BigDecimal("133.33"), summary.average)
        assertEquals(BigDecimal("250"), summary.largest)
    }

    @Test
    fun emptySummaryIsZero() {
        val summary = Analytics.summary(emptyList())
        assertEquals(BigDecimal.ZERO, summary.total)
        assertEquals(0, summary.count)
    }

    @Test
    fun rangeFilterKeepsOnlyWindow() {
        val base = 1_700_000_000_000
        val items = listOf(
            tx(1, "10", base),
            tx(2, "20", base + day),
            tx(3, "30", base + 3 * day)
        )
        val within = Analytics.inRange(items, base, base + day)
        assertEquals(2, within.size)
    }

    @Test
    fun groupingOrdersDaysNewestFirst() {
        val base = 1_700_000_000_000
        val items = listOf(
            tx(1, "10", base),
            tx(2, "20", base + day),
            tx(3, "30", base + day + 1000)
        )
        val groups = Analytics.groupByDay(items)
        assertEquals(2, groups.size)
        assertEquals(2, groups.first().second.size)
        assertEquals(3L, groups.first().second.first().id)
    }

    @Test
    fun byAppAggregatesAndSorts() {
        val items = listOf(
            tx(1, "100", 1_700_000_000_000, app = "PhonePe"),
            tx(2, "300", 1_700_000_100_000, app = "Google Pay"),
            tx(3, "50", 1_700_000_200_000, app = "PhonePe")
        )
        val totals = Analytics.byApp(items)
        assertEquals("Google Pay", totals.first().appName)
        assertEquals(BigDecimal("300"), totals.first().total)
        assertEquals(2, totals[1].count)
    }

    @Test
    fun csvEscapesCommas() {
        val rows = Analytics.csv(
            listOf(tx(1, "100", 1_700_000_000_000, payer = "Sharma, Rahul"))
        )
        assertEquals(true, rows.contains("\"Sharma, Rahul\""))
    }

    @Test
    fun csvNeutralisesSpreadsheetFormulaPrefixes() {
        val rows = Analytics.csv(
            listOf(
                tx(1, "100", 1_700_000_000_000, app = "=HYPERLINK(\"http://example\")"),
                tx(2, "200", 1_700_000_001_000, payer = " =CMD|' /C calc'!A0")
            )
        )
        assertTrue(rows.contains("'=HYPERLINK"))
        assertTrue(rows.contains("' =CMD"))
        assertFalse(rows.contains("\n=HYPERLINK"))
    }

    @Test
    fun csvQuotesMultilineCells() {
        val rows = Analytics.csv(
            listOf(tx(1, "100", 1_700_000_000_000, payer = "Line one\nLine two"))
        )
        assertTrue(rows.contains("\"Line one\nLine two\""))
    }

    @Test
    fun dailyTotalsHasOneEntryPerDay() {
        val now = System.currentTimeMillis()
        val totals = Analytics.dailyTotals(listOf(tx(1, "100", now)), 7)
        assertEquals(7, totals.size)
        assertEquals(BigDecimal("100"), totals.last().total)
    }
}
