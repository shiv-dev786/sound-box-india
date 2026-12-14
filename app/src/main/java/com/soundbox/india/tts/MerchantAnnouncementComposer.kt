package com.soundbox.india.tts

import com.soundbox.india.core.common.Formatters
import com.soundbox.india.core.model.AmountFormat
import com.soundbox.india.core.model.AnnouncementBlock
import com.soundbox.india.core.model.AnnouncementPreset
import com.soundbox.india.core.model.AppSettings
import com.soundbox.india.core.model.Language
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

    /**
     * Composes a structured voice announcement honoring the user's selected
     * [AnnouncementPreset], custom block order, enabled blocks, shop name, and thank-you message.
     * Always uses the real [amount] supplied by the parser (or explicit test amount).
     */
    fun composeFromSettings(
        amount: BigDecimal,
        settings: AppSettings,
        appName: String = "UPI",
        payerName: String = "",
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val language = settings.language
        val shop = sanitizeValue(settings.shopName, MAX_SHOP)
            .ifBlank { sanitizeValue(settings.profileName, MAX_SHOP) }
        val cleanApp = sanitizeValue(appName, MAX_APP).ifBlank { "UPI" }
        val cleanPayer = sanitizeValue(payerName, MAX_SHOP)
            .takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) && !it.equals("UPI Customer", ignoreCase = true) }
            .orEmpty()

        val formattedAmount = formatAmount(amount, settings.amountFormat, language)
        val isWords = settings.amountFormat == AmountFormat.WORDS

        val defaultThankYou = when (language) {
            Language.HINDI -> "धन्यवाद!"
            Language.HINGLISH -> "Dhanyavaad!"
            else -> "Thank you!"
        }
        val thankYou = sanitizeValue(settings.thankYouMessage, MAX_THANK_YOU)
            .ifBlank { sanitizeValue(settings.endingSentence, MAX_THANK_YOU) }
            .ifBlank { defaultThankYou }

        val amountPhrase = formatAmountPhrase(formattedAmount, isWords, language)

        val composed = when (settings.announcementPreset) {
            AnnouncementPreset.PAYMENT_FIRST -> {
                val parts = mutableListOf(amountPhrase)
                if (shop.isNotBlank()) parts += shop
                if (thankYou.isNotBlank()) parts += thankYou
                parts.joinToString(", ")
            }

            AnnouncementPreset.SHOP_FIRST -> {
                val core = if (shop.isNotBlank()) {
                    when (language) {
                        Language.HINDI -> "$shop में $amountPhrase"
                        Language.HINGLISH -> "$shop mein $amountPhrase"
                        Language.ENGLISH -> "$shop received ${formatEnglishAmountOnly(formattedAmount, isWords)}"
                        else -> "$shop, $amountPhrase"
                    }
                } else {
                    amountPhrase
                }
                if (thankYou.isNotBlank()) "$core, $thankYou" else core
            }

            AnnouncementPreset.PAYMENT_ONLY -> amountPhrase

            AnnouncementPreset.CUSTOM -> {
                val ordered = AnnouncementBlock.normalizeOrder(settings.customBlockOrder)
                val enabled = settings.enabledBlocks.ifEmpty { setOf(AnnouncementBlock.AMOUNT) }
                val activeBlocks = ordered.filter { it in enabled }
                val parts = mutableListOf<String>()

                activeBlocks.forEachIndexed { index, block ->
                    when (block) {
                        AnnouncementBlock.SHOP_NAME -> {
                            if (shop.isNotBlank()) {
                                val nextIsAmount = activeBlocks.getOrNull(index + 1) == AnnouncementBlock.AMOUNT
                                val shopText = when {
                                    language == Language.HINDI && nextIsAmount -> "$shop में"
                                    language == Language.HINGLISH && nextIsAmount -> "$shop mein"
                                    else -> shop
                                }
                                parts += shopText
                            }
                        }

                        AnnouncementBlock.AMOUNT -> {
                            parts += amountPhrase
                        }

                        AnnouncementBlock.APP_NAME -> {
                            val sourceText = formatSourcePhrase(cleanApp, cleanPayer, language)
                            if (sourceText.isNotBlank()) parts += sourceText
                        }

                        AnnouncementBlock.THANK_YOU -> {
                            if (thankYou.isNotBlank()) parts += thankYou
                        }
                    }
                }
                if (parts.isEmpty()) amountPhrase else parts.joinToString(", ")
            }
        }

        return composed
            .replace(Regex(",\\s*([!?.।])"), "$1")
            .replace(WHITESPACE, " ")
            .trim()
            .take(MAX_LENGTH)
    }

    private fun formatAmountPhrase(
        formattedAmount: String,
        isWords: Boolean,
        language: Language
    ): String = when (language) {
        Language.HINDI -> if (isWords) "$formattedAmount रुपये प्राप्त हुए" else "₹$formattedAmount प्राप्त हुए"
        Language.HINGLISH -> if (isWords) "$formattedAmount rupaye prapt hue" else "₹$formattedAmount prapt hue"
        Language.ENGLISH -> if (isWords) "$formattedAmount rupees received" else "₹$formattedAmount received"
        else -> "$formattedAmount${language.spokenSuffix}"
    }

    private fun formatEnglishAmountOnly(formattedAmount: String, isWords: Boolean): String =
        if (isWords) "$formattedAmount rupees" else "₹$formattedAmount"

    private fun formatSourcePhrase(appName: String, payerName: String, language: Language): String {
        return when (language) {
            Language.HINDI -> if (payerName.isNotBlank()) "$payerName से, $appName द्वारा" else "$appName द्वारा"
            Language.HINGLISH -> if (payerName.isNotBlank()) "$payerName se, $appName par" else "$appName par"
            else -> if (payerName.isNotBlank()) "from $payerName via $appName" else "via $appName"
        }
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
    private const val MAX_THANK_YOU = 120
}
