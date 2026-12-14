package com.soundbox.india.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class FormattersTest {

    @Test
    fun moneyUsesRupeeSymbolAndThousands() {
        assertEquals("₹1,500", Formatters.money(BigDecimal("1500")))
        assertEquals("₹250.50", Formatters.money(BigDecimal("250.50")))
    }

    @Test
    fun moneyUsesIndianLakhGrouping() {
        assertEquals("₹12,34,567", Formatters.money(BigDecimal("1234567")))
        assertEquals("₹12,34,567.89", Formatters.money(BigDecimal("1234567.89")))
    }

    @Test
    fun plainRemovesTrailingZeros() {
        assertEquals("123", Formatters.plain(BigDecimal("123.00")))
        assertEquals("123.45", Formatters.plain(BigDecimal("123.450")))
    }

    @Test
    fun dayKeyIsStableForSameDay() {
        val now = System.currentTimeMillis()
        assertEquals(Formatters.dayKey(now), Formatters.dayKey(now + 1000))
        assertTrue(Formatters.dayKey(now).matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
    }

    @Test
    fun sha256IsDeterministic() {
        assertEquals(sha256("soundbox"), sha256("soundbox"))
        assertEquals(64, sha256("soundbox").length)
        assertTrue(sha256("a") != sha256("b"))
    }
}
