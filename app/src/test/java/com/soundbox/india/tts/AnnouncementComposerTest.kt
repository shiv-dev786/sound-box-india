package com.soundbox.india.tts

import com.soundbox.india.core.model.Language
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class AnnouncementComposerTest {

    @Test
    fun englishPhraseHasNoDuplicatePrefix() {
        assertEquals(
            "500 rupees received in your account",
            AnnouncementComposer.compose(
                BigDecimal("500.00"),
                Language.ENGLISH,
                thankYouMessage = "",
                endingNote = ""
            )
        )
    }

    @Test
    fun hinglishPhraseUsesConfiguredSuffix() {
        assertEquals(
            "1250 rupees aapke account mein receive hue hain",
            AnnouncementComposer.compose(
                BigDecimal("1250"),
                Language.HINGLISH,
                thankYouMessage = "",
                endingNote = ""
            )
        )
    }

    @Test
    fun extrasAreAppendedInOrder() {
        assertEquals(
            "99 rupees received in your account. Thank you. Visit again",
            AnnouncementComposer.compose(
                BigDecimal("99"),
                Language.ENGLISH,
                thankYouMessage = "Thank you",
                endingNote = "Visit again"
            )
        )
    }

    @Test
    fun blankExtrasAreSkipped() {
        assertEquals(
            "99 rupees received in your account",
            AnnouncementComposer.compose(
                BigDecimal("99"),
                Language.ENGLISH,
                thankYouMessage = "   ",
                endingNote = ""
            )
        )
    }
}
