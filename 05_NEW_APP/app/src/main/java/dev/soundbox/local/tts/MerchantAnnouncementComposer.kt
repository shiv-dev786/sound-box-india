package dev.soundbox.local.tts

import dev.soundbox.local.core.common.Formatters
import dev.soundbox.local.core.model.AmountFormat
import dev.soundbox.local.core.model.Language
import java.math.BigDecimal

/**
 * Builds the merchant-style spoken announcement from the user's own sentences.
 *
 * Templates (opening, payment and ending) may use these variables anywhere:
 * `{amount}`, `{shop}`, `{app}`, `{time}`. Unknown `{placeholders}` are removed, values are
 * sanitized (braces stripped so a shop name cannot inject new variables), and the result is
 * capped so a pasted template can never produce an unbounded utterance.
 *
 * The amount always comes from the parser's explicitly extracted amount; this composer never
 * invents one. If no custom payment template is set, a built-in merchant sentence is used for
 * Hindi/English/Hinglish and the existing localized phrase for the other languages.
 */
object MerchantAnnouncementComposer {

    const val MAX_LENGTH = 500

    private val AMOUNT_VAR = Regex("\\{amount\\}", RegexOption.IGNORE_CASE)
    private val SHOP_VAR = Regex("\\{shop\\}", RegexOption.IGNORE_CASE)
    private val APP_VAR = Regex("\\{app\\}", RegexOption.IGNORE_CASE)
    private val TIME_VAR = Regex("\\{time\\}", RegexOption.IGNORE_CASE)
    private val ANY_VAR = Regex("\\{[^{}]*\\}")
    private val SPACE_BEFORE_PUNCT = Regex("\\s+([.,।!?])")
    private val WHITESPACE = Regex("\\s+")

    /** Formats [amount] for speech according to [format] and [language]. No currency symbol. */
    fun formatAmount(amount: BigDecimal, format: AmountFormat, language: Language): String =
        when (format) {
            AmountFormat.DIGITS -> Formatters.plain(amount)
            AmountFormat.INDIAN_GROUPED -> Formatters.grouped(amount)
            AmountFormat.WORDS -> when (language) {
                Language.HINDI -> AmountWords.hindiNumberWords(amount)
                Language.ENGLISH, Language.HINGLISH -> AmountWords.englishNumberWords(amount)
                // No word table for the other languages: grouped digits are unambiguous.
                else -> Formatters.grouped(amount)
            }
        }

    /** Built-in payment sentence shown as the hint when no custom template is saved. */
    fun defaultTemplate(language: Language, hasShop: Boolean): String = when (language) {
        Language.HINDI -> if (hasShop) {
            "{shop} पर {amount} रुपये प्राप्त हुए हैं।"
        } else {
            "आपको {amount} रुपये प्राप्त हुए हैं।"
        }
        Language.HINGLISH -> if (hasShop) {
            "{shop} par {amount} rupaye prapt hue hain."
        } else {
            "Aapko {amount} rupaye prapt hue hain."
        }
        Language.ENGLISH -> if (hasShop) {
            "{shop} received {amount} rupees."
        } else {
            "You received {amount} rupees."
        }
        // Other languages keep their localized account phrase (see AnnouncementComposer).
        else -> "{amount}${language.spokenSuffix}"
    }

    fun compose(
        amount: BigDecimal,
        language: Language,
        shopName: String,
        profileName: String,
        openingSentence: String,
        paymentTemplate: String,
        endingSentence: String,
        thankYouMessage: String,
        endingNote: String,
        amountFormat: AmountFormat,
        appName: String,
        timestampMs: Long
    ): String {
        val shop = sanitizeValue(shopName, MAX_SHOP).ifBlank { sanitizeValue(profileName, MAX_SHOP) }
        val shopForTemplate = shop.ifBlank {
            if (language == Language.HINDI) "आपकी दुकान" else "your shop"
        }
        val values = Values(
            amount = formatAmount(amount, amountFormat, language),
            shop = shopForTemplate,
            app = sanitizeValue(appName, MAX_APP).ifBlank { "UPI" },
            time = Formatters.time(timestampMs)
        )

        val opening = if (openingSentence.isBlank()) "" else render(openingSentence, values)

        val payment = if (paymentTemplate.isNotBlank()) {
            render(paymentTemplate, values)
        } else {
            // For languages without a merchant default, render() on the localized phrase keeps
            // the amount formatting choice while preserving the established wording.
            render(defaultTemplate(language, shop.isNotBlank()), values)
        }

        val customEnding = if (endingSentence.isBlank()) "" else render(endingSentence, values)
        val ending = if (customEnding.isNotBlank()) {
            customEnding
        } else {
            // Preserve the pre-merchant behaviour: thank-you message, then ending note.
            listOf(thankYouMessage, endingNote)
                .map { if (it.isBlank()) "" else render(it, values) }
                .filter { it.isNotBlank() }
                .joinToString(". ")
                .trim()
        }

        return joinSentences(listOf(opening, payment, ending), language).take(MAX_LENGTH).trim()
    }

    /** Replaces known variables, removes unknown placeholders and stray braces, tidies spacing. */
    fun render(template: String, values: Values): String {
        var result = template.replace(Regex("[\r\n\t]+"), " ")
        result = AMOUNT_VAR.replace(result) { values.amount }
        result = SHOP_VAR.replace(result) { values.shop }
        result = APP_VAR.replace(result) { values.app }
        result = TIME_VAR.replace(result) { values.time }
        result = ANY_VAR.replace(result, "")
        result = result.replace("{", "").replace("}", "")
        result = SPACE_BEFORE_PUNCT.replace(result, "$1")
        return result.replace(WHITESPACE, " ").trim()
    }

    data class Values(
        val amount: String,
        val shop: String,
        val app: String,
        val time: String
    )

    /**
     * Joins sentences without duplicating punctuation: parts already ending in `.`, `।`, `!`
     * or `?` are separated by a space, others get the language's sentence separator.
     */
    private fun joinSentences(parts: List<String>, language: Language): String {
        val separator = if (language == Language.HINDI) "। " else ". "
        val builder = StringBuilder()
        for (part in parts) {
            val clean = part.trim()
            if (clean.isEmpty()) continue
            if (builder.isEmpty()) {
                builder.append(clean)
            } else {
                val last = builder[builder.length - 1]
                if (last == '.' || last == '।' || last == '!' || last == '?') {
                    builder.append(' ')
                } else {
                    builder.append(separator)
                }
                builder.append(clean)
            }
        }
        return builder.toString()
    }

    /** Shop/app values must not be able to inject template variables or line breaks. */
    private fun sanitizeValue(raw: String, maxLength: Int): String =
        raw.replace("{", "")
            .replace("}", "")
            .replace(Regex("[\r\n\t]+"), " ")
            .replace(WHITESPACE, " ")
            .trim()
            .take(maxLength)
            .trim()

    private const val MAX_SHOP = 60
    private const val MAX_APP = 40
}
