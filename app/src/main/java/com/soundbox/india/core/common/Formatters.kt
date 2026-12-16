package com.soundbox.india.core.common

import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Formatters {

    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM")
    private val fullDateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")
    private val timeFmt = DateTimeFormatter.ofPattern("hh:mm a")
    private val time24Fmt = DateTimeFormatter.ofPattern("HH:mm")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd MMM, hh:mm a")
    private val dateTime24Fmt = DateTimeFormatter.ofPattern("dd MMM, HH:mm")
    private val dayKeyFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val weekdayFmt = DateTimeFormatter.ofPattern("EEE")

    private fun zoned(ts: Long) = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault())

    fun money(amount: BigDecimal): String {
        val negative = amount.signum() < 0
        return (if (negative) "-₹" else "₹") + grouped(amount)
    }

    /** Indian-grouped amount without the ₹ symbol, e.g. 1234567.5 -> "12,34,567.50". */
    fun grouped(amount: BigDecimal): String {
        val plain = amount.abs().stripTrailingZeros().toPlainString()
        val pieces = plain.split('.')
        val integer = pieces[0].ifEmpty { "0" }
        val fraction = pieces.getOrNull(1)?.take(2)?.padEnd(2, '0')
        val grouped = indianGroup(integer)
        return if (fraction != null && fraction != "00") "$grouped.$fraction" else grouped
    }

    /**
     * Indian digit grouping: the last three digits are one group, then groups of two.
     * Example: 1234567 -> 12,34,567.
     */
    private fun indianGroup(digits: String): String {
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        var rest = digits.dropLast(3)
        val groups = ArrayDeque<String>()
        while (rest.length > 2) {
            groups.addFirst(rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) groups.addFirst(rest)
        return groups.joinToString(",") + "," + lastThree
    }

    fun plain(amount: BigDecimal): String = amount.stripTrailingZeros().toPlainString()

    fun date(ts: Long): String = zoned(ts).format(dateFmt)

    fun fullDate(ts: Long): String = zoned(ts).format(fullDateFmt)

    fun time(ts: Long): String = zoned(ts).format(timeFmt)

    fun time(ts: Long, use24Hour: Boolean): String =
        zoned(ts).format(if (use24Hour) time24Fmt else timeFmt)

    fun dateTime(ts: Long): String = zoned(ts).format(dateTimeFmt)

    fun dateTime(ts: Long, use24Hour: Boolean): String =
        zoned(ts).format(if (use24Hour) dateTime24Fmt else dateTimeFmt)

    fun dayKey(ts: Long): String = zoned(ts).format(dayKeyFmt)

    fun dayLabel(ts: Long): String = zoned(ts).format(weekdayFmt)

    fun startOfDay(ts: Long): Long =
        zoned(ts).toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun endOfDay(ts: Long): Long =
        zoned(ts).toLocalDate().plusDays(1)
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1

    fun isSameDay(a: Long, b: Long): Boolean = dayKey(a) == dayKey(b)

    fun isYesterday(ts: Long): Boolean {
        val yesterday = zoned(System.currentTimeMillis()).toLocalDate().minusDays(1)
        return zoned(ts).toLocalDate() == yesterday
    }
}
