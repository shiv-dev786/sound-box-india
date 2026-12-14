package com.soundbox.india.tts

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Hindi number words for announcements. UPI amounts are usually short rupees amounts, so a compact
 * 0-99 table plus lakh/crore grouping covers the parser's 1 crore ceiling exactly.
 *
 * Example: 500 -> "पाँच सौ", 1250 -> "एक हज़ार दो सौ पचास".
 */
object AmountWords {

    private val UNITS = listOf(
        "शून्य", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ",
        "दस", "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस"
    )

    private val TENS = listOf(
        "", "", "बीस", "तीस", "चालीस", "पचास", "साठ", "सत्तर", "अस्सी", "नब्बे"
    )

    /** 21-99 do not follow a single pattern in Hindi, so they are listed explicitly. */
    private val IRREGULAR = mapOf(
        21 to "इक्कीस", 22 to "बाईस", 23 to "तेईस", 24 to "चौबीस", 25 to "पच्चीस",
        26 to "छब्बीस", 27 to "सत्ताईस", 28 to "अट्ठाईस", 29 to "उनतीस",
        31 to "इकतीस", 32 to "बत्तीस", 33 to "तैंतीस", 34 to "चौंतीस", 35 to "पैंतीस",
        36 to "छत्तीस", 37 to "सैंतीस", 38 to "अड़तीस", 39 to "उनतालीस",
        41 to "इकतालीस", 42 to "बयालीस", 43 to "तैंतालीस", 44 to "चवालीस", 45 to "पैंतालीस",
        46 to "छियालीस", 47 to "सैंतालीस", 48 to "अड़तालीस", 49 to "उनचास",
        51 to "इक्यावन", 52 to "बावन", 53 to "तिरेपन", 54 to "चौवन", 55 to "पचपन",
        56 to "छप्पन", 57 to "सत्तावन", 58 to "अट्ठावन", 59 to "उनसठ",
        61 to "इकसठ", 62 to "बासठ", 63 to "तिरेसठ", 64 to "चौंसठ", 65 to "पैंसठ",
        66 to "छियासठ", 67 to "सड़सठ", 68 to "अड़सठ", 69 to "उनहत्तर",
        71 to "इकहत्तर", 72 to "बहत्तर", 73 to "तिहत्तर", 74 to "चौहत्तर", 75 to "पचहत्तर",
        76 to "छिहत्तर", 77 to "सतहत्तर", 78 to "अठहत्तर", 79 to "उनासी",
        81 to "इक्यासी", 82 to "बयासी", 83 to "तिरासी", 84 to "चौरासी", 85 to "पचासी",
        86 to "छियासी", 87 to "सत्तासी", 88 to "अट्ठासी", 89 to "नवासी",
        91 to "इक्यानवे", 92 to "बानवे", 93 to "तिरानवे", 94 to "चौरानवे", 95 to "पचानवे",
        96 to "छियानवे", 97 to "सत्तानवे", 98 to "अट्ठानवे", 99 to "निन्यानवे"
    )

    /** Integer words only, without a currency unit. */
    fun hindiNumber(value: Long): String {
        if (value <= 0L) return UNITS[0]
        if (value < 100L) return belowHundred(value.toInt())

        val parts = mutableListOf<String>()
        var remaining = value

        val crore = remaining / 10_000_000L
        remaining %= 10_000_000L
        val lakh = remaining / 100_000L
        remaining %= 100_000L
        val thousand = remaining / 1_000L
        remaining %= 1_000L
        val hundred = remaining / 100L
        val rest = remaining % 100L

        if (crore > 0L) parts += "${group(crore)} करोड़"
        if (lakh > 0L) parts += "${group(lakh)} लाख"
        if (thousand > 0L) parts += "${group(thousand)} हज़ार"
        if (hundred > 0L) parts += "${belowHundred(hundred.toInt())} सौ"
        if (rest > 0L) parts += belowHundred(rest.toInt())

        return parts.joinToString(" ")
    }

    /** Full spoken amount, for example "पाँच सौ रुपये" or "पाँच सौ रुपये और पचास पैसे". */
    fun hindiAmount(amount: BigDecimal): String {        val normalized = amount.abs().setScale(2, RoundingMode.HALF_UP)
        val rupees = normalized.toBigInteger().toLong()
        val paise = normalized.remainder(BigDecimal.ONE).movePointRight(2).toInt()
        val rupeeUnit = if (rupees == 1L) "रुपया" else "रुपये"
        val base = "${hindiNumber(rupees)} $rupeeUnit"
        return if (paise == 0) {
            base
        } else {
            "$base और ${hindiNumber(paise.toLong())} पैसे"
        }
    }

    // --- English number words (for the WORDS amount format outside Hindi) ---

    private val EN_ONES = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen"
    )
    private val EN_TENS = listOf(
        "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
    )

    /** Integer words only, without a currency unit. Covers the parser's 1-crore ceiling. */
    fun englishNumber(value: Long): String {
        if (value <= 0L) return EN_ONES[0]
        if (value < 100L) return belowHundredEn(value.toInt())

        val parts = mutableListOf<String>()
        var remaining = value
        val million = remaining / 1_000_000L
        remaining %= 1_000_000L
        val thousand = remaining / 1_000L
        remaining %= 1_000L
        val hundred = remaining / 100L
        val rest = remaining % 100L

        if (million > 0L) parts += "${groupEn(million)} million"
        if (thousand > 0L) parts += "${groupEn(thousand)} thousand"
        if (hundred > 0L) parts += "${EN_ONES[hundred.toInt()]} hundred"
        if (rest > 0L) parts += belowHundredEn(rest.toInt())
        return parts.joinToString(" ")
    }

    /**
     * Number words for a decimal amount without the rupee unit, so a template such as
     * "{amount} rupees received" does not duplicate the unit. Paise are appended in words.
     */
    fun englishNumberWords(amount: BigDecimal): String {
        val normalized = amount.abs().setScale(2, RoundingMode.HALF_UP)
        val rupees = normalized.toBigInteger().toLong()
        val paise = normalized.remainder(BigDecimal.ONE).movePointRight(2).toInt()
        val base = englishNumber(rupees)
        return if (paise == 0) base else "$base and ${englishNumber(paise.toLong())} paise"
    }

    /** Number words for a decimal amount without the rupee unit (Hindi). */
    fun hindiNumberWords(amount: BigDecimal): String {
        val normalized = amount.abs().setScale(2, RoundingMode.HALF_UP)
        val rupees = normalized.toBigInteger().toLong()
        val paise = normalized.remainder(BigDecimal.ONE).movePointRight(2).toInt()
        val base = hindiNumber(rupees)
        return if (paise == 0) base else "$base और ${hindiNumber(paise.toLong())} पैसे"
    }

    private fun groupEn(value: Long): String =
        if (value < 100L) belowHundredEn(value.toInt()) else englishNumber(value)

    private fun belowHundredEn(value: Int): String = when {
        value < 20 -> EN_ONES[value]
        value % 10 == 0 -> EN_TENS[value / 10]
        else -> "${EN_TENS[value / 10]}-${EN_ONES[value % 10]}"
    }

    private fun group(value: Long): String =
        if (value < 100L) belowHundred(value.toInt()) else hindiNumber(value)

    private fun belowHundred(value: Int): String = when {
        value < 20 -> UNITS[value]
        value % 10 == 0 -> TENS[value / 10]
        else -> IRREGULAR[value] ?: "${TENS[value / 10]} ${UNITS[value % 10]}"
    }
}
