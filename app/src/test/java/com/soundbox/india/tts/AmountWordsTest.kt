package com.soundbox.india.tts

import com.soundbox.india.core.model.Language
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class AmountWordsTest {

    @Test
    fun smallNumbersUseIrregularForms() {
        assertEquals("पाँच", AmountWords.hindiNumber(5))
        assertEquals("उन्नीस", AmountWords.hindiNumber(19))
        assertEquals("इक्कीस", AmountWords.hindiNumber(21))
        assertEquals("निन्यानवे", AmountWords.hindiNumber(99))
    }

    @Test
    fun hundredsAndThousands() {
        assertEquals("एक सौ", AmountWords.hindiNumber(100))
        assertEquals("पाँच सौ", AmountWords.hindiNumber(500))
        assertEquals("एक हज़ार दो सौ पचास", AmountWords.hindiNumber(1250))
        assertEquals("पचास हज़ार", AmountWords.hindiNumber(50_000))
    }

    @Test
    fun lakhAndCrore() {
        assertEquals("एक लाख", AmountWords.hindiNumber(100_000))
        assertEquals("दस लाख", AmountWords.hindiNumber(1_000_000))
        assertEquals("एक करोड़", AmountWords.hindiNumber(10_000_000))
    }

    @Test
    fun amountsIncludeRupeeUnit() {
        assertEquals("एक रुपया", AmountWords.hindiAmount(BigDecimal("1")))
        assertEquals("पाँच सौ रुपये", AmountWords.hindiAmount(BigDecimal("500.00")))
        assertEquals(
            "पाँच सौ रुपये और पचास पैसे",
            AmountWords.hindiAmount(BigDecimal("500.50"))
        )
    }

    @Test
    fun hindiAnnouncementUsesWords() {
        assertEquals(
            "पाँच सौ रुपये आपके खाते में प्राप्त हुए",
            AnnouncementComposer.compose(
                BigDecimal("500"),
                Language.HINDI,
                thankYouMessage = "",
                endingNote = ""
            )
        )
    }
}
