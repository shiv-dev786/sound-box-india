package com.soundbox.india.tts

import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AmountFormat
import com.soundbox.india.core.model.AnnouncementBlock
import com.soundbox.india.core.model.AnnouncementPreset
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class MerchantAnnouncementComposerTest {

    private fun compose(
        amount: String = "100",
        language: Language = Language.HINDI,
        shopName: String = "",
        profileName: String = "",
        opening: String = "",
        payment: String = "",
        ending: String = "",
        thankYou: String = "",
        endingNote: String = "",
        format: AmountFormat = AmountFormat.DIGITS,
        app: String = "PhonePe",
        timestamp: Long = 1_700_000_000_000L
    ): String = MerchantAnnouncementComposer.compose(
        amount = BigDecimal(amount),
        language = language,
        shopName = shopName,
        profileName = profileName,
        openingSentence = opening,
        paymentTemplate = payment,
        endingSentence = ending,
        thankYouMessage = thankYou,
        endingNote = endingNote,
        amountFormat = format,
        appName = app,
        timestampMs = timestamp
    )

    @Test
    fun hindiExampleWithOpeningAndShop() {
        assertEquals(
            "ध्यान दीजिए! ऑटो वर्कशॉप पर 100 रुपये प्राप्त हुए हैं।",
            compose(
                shopName = "ऑटो वर्कशॉप",
                opening = "ध्यान दीजिए!"
            )
        )
    }

    @Test
    fun hindiExampleWithoutOpening() {
        assertEquals(
            "ऑटो वर्कशॉप पर 250 रुपये प्राप्त हुए हैं।",
            compose(amount = "250", shopName = "ऑटो वर्कशॉप")
        )
    }

    @Test
    fun hindiExampleWithoutShopUsesYouWording() {
        assertEquals(
            "आपको 500 रुपये प्राप्त हुए हैं। धन्यवाद!",
            compose(amount = "500", ending = "धन्यवाद!")
        )
    }

    @Test
    fun englishDefaultTemplates() {
        assertEquals(
            "Auto Workshop received 100 rupees.",
            compose(language = Language.ENGLISH, shopName = "Auto Workshop")
        )
        assertEquals(
            "You received 500 rupees.",
            compose(amount = "500", language = Language.ENGLISH)
        )
    }

    @Test
    fun shopFallsBackToProfileName() {
        assertEquals(
            "Rahul Store received 100 rupees.",
            compose(language = Language.ENGLISH, profileName = "Rahul Store")
        )
    }

    @Test
    fun customTemplateVariablesAreSubstituted() {
        val time = Formatters.time(1_700_000_000_000L)
        assertEquals(
            "Store received 1,000 rupees via PhonePe at $time.",
            compose(
                amount = "1000",
                language = Language.ENGLISH,
                shopName = "Store",
                payment = "{shop} received {amount} rupees via {app} at {time}.",
                format = AmountFormat.INDIAN_GROUPED
            )
        )
    }

    @Test
    fun variablesWorkInOpeningAndEndingToo() {
        assertEquals(
            "Attention please! Store received 100 rupees. Thanks from Store!",
            compose(
                language = Language.ENGLISH,
                shopName = "Store",
                opening = "Attention please!",
                ending = "Thanks from {shop}!"
            )
        )
    }

    @Test
    fun amountFormats() {
        assertEquals("1000", MerchantAnnouncementComposer.formatAmount(BigDecimal("1000"), AmountFormat.DIGITS, Language.ENGLISH))
        assertEquals("1,000", MerchantAnnouncementComposer.formatAmount(BigDecimal("1000"), AmountFormat.INDIAN_GROUPED, Language.ENGLISH))
        assertEquals("12,34,567.50", MerchantAnnouncementComposer.formatAmount(BigDecimal("1234567.50"), AmountFormat.INDIAN_GROUPED, Language.ENGLISH))
        assertEquals("एक हज़ार", MerchantAnnouncementComposer.formatAmount(BigDecimal("1000"), AmountFormat.WORDS, Language.HINDI))
        assertEquals("one thousand", MerchantAnnouncementComposer.formatAmount(BigDecimal("1000"), AmountFormat.WORDS, Language.ENGLISH))
        assertEquals("five hundred", MerchantAnnouncementComposer.formatAmount(BigDecimal("500"), AmountFormat.WORDS, Language.ENGLISH))
    }

    @Test
    fun hindiWordsFitTheDefaultTemplate() {
        assertEquals(
            "ऑटो वर्कशॉप पर एक सौ रुपये प्राप्त हुए हैं।",
            compose(shopName = "ऑटो वर्कशॉप", format = AmountFormat.WORDS)
        )
    }

    @Test
    fun legacyThankYouAndEndingNoteAreUsedWhenEndingSentenceBlank() {
        assertEquals(
            "You received 99 rupees. Thank you. Visit again",
            compose(
                amount = "99",
                language = Language.ENGLISH,
                thankYou = "Thank you",
                endingNote = "Visit again"
            )
        )
    }

    @Test
    fun unknownPlaceholdersAndStrayBracesAreRemoved() {
        val result = compose(
            language = Language.ENGLISH,
            shopName = "Store {amount}",
            payment = "{shop} received {amount} rupees {unknown} {"
        )
        assertEquals("Store amount received 100 rupees", result)
        assertFalse(result.contains("{"))
        assertFalse(result.contains("}"))
    }

    @Test
    fun shopValueCannotInjectVariables() {
        val result = compose(
            language = Language.ENGLISH,
            shopName = "{amount} Hacker",
            payment = "{shop} received {amount} rupees."
        )
        assertEquals("amount Hacker received 100 rupees.", result)
    }

    @Test
    fun sentencesAreJoinedWithoutDuplicatePunctuation() {
        val result = compose(
            language = Language.ENGLISH,
            shopName = "Store",
            opening = "Attention please",
            ending = "धन्यवाद!"
        )
        assertEquals("Attention please. Store received 100 rupees. धन्यवाद!", result)
        assertTrue(!result.contains(".."))
        assertTrue(!result.contains(". ."))
    }

    @Test
    fun resultIsCapped() {
        val longOpening = "word ".repeat(300)
        val result = compose(language = Language.ENGLISH, opening = longOpening)
        assertTrue(result.length <= MerchantAnnouncementComposer.MAX_LENGTH)
    }

    @Test
    fun hinglishUsesDedicatedMerchantDefaultTemplate() {
        assertEquals(
            "Aapko 1,000 rupaye prapt hue hain.",
            compose(amount = "1000", language = Language.HINGLISH, format = AmountFormat.INDIAN_GROUPED)
        )
        assertEquals(
            "Sharma Store par 250 rupaye prapt hue hain.",
            compose(amount = "250", language = Language.HINGLISH, shopName = "Sharma Store")
        )
    }

    @Test
    fun otherLanguagesKeepLocalizedPhraseButRespectAmountFormat() {
        assertEquals(
            "1,000${Language.MARATHI.spokenSuffix}",
            compose(amount = "1000", language = Language.MARATHI, format = AmountFormat.INDIAN_GROUPED)
        )
    }

    @Test
    fun composeFromSettingsHonorsPresetAndCustomOrder() {
        val base = AppSettings(
            language = Language.HINDI,
            shopName = "शर्मा स्टोर",
            thankYouMessage = "धन्यवाद!",
            amountFormat = AmountFormat.DIGITS
        )

        assertEquals(
            "₹500 प्राप्त हुए, शर्मा स्टोर, धन्यवाद!",
            MerchantAnnouncementComposer.composeFromSettings(
                BigDecimal("500"),
                base.copy(announcementPreset = AnnouncementPreset.PAYMENT_FIRST)
            )
        )

        assertEquals(
            "शर्मा स्टोर में ₹500 प्राप्त हुए, धन्यवाद!",
            MerchantAnnouncementComposer.composeFromSettings(
                BigDecimal("500"),
                base.copy(announcementPreset = AnnouncementPreset.SHOP_FIRST)
            )
        )

        assertEquals(
            "₹500 प्राप्त हुए",
            MerchantAnnouncementComposer.composeFromSettings(
                BigDecimal("500"),
                base.copy(announcementPreset = AnnouncementPreset.PAYMENT_ONLY)
            )
        )

        assertEquals(
            "₹500 प्राप्त हुए, PhonePe द्वारा, धन्यवाद!",
            MerchantAnnouncementComposer.composeFromSettings(
                BigDecimal("500"),
                base.copy(
                    announcementPreset = AnnouncementPreset.CUSTOM,
                    customBlockOrder = listOf(
                        AnnouncementBlock.AMOUNT,
                        AnnouncementBlock.APP_NAME,
                        AnnouncementBlock.THANK_YOU,
                        AnnouncementBlock.SHOP_NAME
                    ),
                    enabledBlocks = setOf(
                        AnnouncementBlock.AMOUNT,
                        AnnouncementBlock.APP_NAME,
                        AnnouncementBlock.THANK_YOU
                    )
                ),
                appName = "PhonePe"
            )
        )
    }

    @Test
    fun englishNumberWordsCoverParserRange() {
        assertEquals("one", AmountWords.englishNumber(1))
        assertEquals("twenty-one", AmountWords.englishNumber(21))
        assertEquals("one hundred twenty-five thousand", AmountWords.englishNumber(125_000))
        assertEquals("ten million", AmountWords.englishNumber(10_000_000))
        assertEquals("five hundred and fifty paise", AmountWords.englishNumberWords(BigDecimal("500.50")))
    }
}
