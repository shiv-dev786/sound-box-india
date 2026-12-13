package dev.soundbox.local.tts

import dev.soundbox.local.core.common.Formatters
import dev.soundbox.local.core.model.Language
import java.math.BigDecimal

object AnnouncementComposer {

    fun compose(
        amount: BigDecimal,
        language: Language,
        thankYouMessage: String,
        endingNote: String
    ): String {
        // Hindi sounds clearer with number words ("पाँच सौ रुपये") than with digits.
        val base = if (language == Language.HINDI) {
            "${AmountWords.hindiAmount(amount)} आपके खाते में प्राप्त हुए"
        } else {
            "${Formatters.plain(amount)}${language.spokenSuffix}"
        }
        val extras = listOf(thankYouMessage, endingNote)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return (listOf(base) + extras).joinToString(". ")
    }
}
