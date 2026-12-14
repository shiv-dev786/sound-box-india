package com.soundbox.india.parsing

import java.math.BigDecimal
import java.util.Locale

enum class Confidence { HIGH, MEDIUM }

data class ParsedPayment(
    val amount: BigDecimal,
    val payerName: String,
    val appName: String,
    val confidence: Confidence,
    val referenceId: String? = null
)

class PaymentParser(private val config: ParsingConfig) {

    private val templatePackages: Set<String> =
        config.templates.flatMap { it.packages }.toSet()

    private val currencyAmount = Regex(
        "(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE
    )

    private val receivedAmount = Regex(
        "(?:received|credited|deposited|added)(?:\\s+with)?\\s+(?:rs\\.?|inr|₹)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE
    )

    /** Amount followed shortly by a credit word, e.g. "₹500 credited to your account". */
    private val amountBeforeCredit = Regex(
        "(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)[^.;]{0,40}?(?:credited|received|deposited)",
        RegexOption.IGNORE_CASE
    )

    /** Amount written with its unit but no symbol, e.g. "500 रुपये प्राप्त हुए" / "500 rupees received". */
    private val amountWithUnit = Regex(
        "([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:रुपये|रुपया|रुपियों|rupees|rupaye)",
        RegexOption.IGNORE_CASE
    )

    private val payerPatterns = listOf(
        Regex("(?:from|by)\\s+([A-Za-z][A-Za-z .'-]{1,40})", RegexOption.IGNORE_CASE),
        Regex("([A-Za-z][A-Za-z .'-]{1,40})\\s+(?:has sent|sent you|paid you)", RegexOption.IGNORE_CASE)
    )

    fun isSupported(packageName: String, customPackages: Set<String>): Boolean =
        packageName in templatePackages || packageName in customPackages

    fun parse(
        packageName: String,
        rawText: String,
        customApps: Map<String, String>
    ): ParsedPayment? {
        val text = TextNormalizer.normalize(rawText)
        if (text.length < 4) return null
        val lower = text.lowercase(Locale.ROOT)

        if (config.spamKeywords.any { lower.contains(it) }) return null
        if (GROUP_SUMMARY.containsMatchIn(text)) return null
        // Failed/pending/declined/reversed wording rejects everything, including template
        // matches: a template amount inside a failed-payment message must never be announced
        // as money received.
        if (REJECTED_STATUS.containsMatchIn(text) || NEGATED_CREDIT.any { lower.contains(it) }) {
            return null
        }

        val referenceId = extractReferenceId(text)
        val template = config.templates.firstOrNull { packageName in it.packages }
        if (template != null) {
            for (pattern in template.patterns) {
                val match = pattern.regex.find(text) ?: continue
                val amount = parseAmount(match.groupValues.getOrNull(pattern.amountGroup)) ?: continue
                val payer = pattern.payerGroup
                    ?.let { match.groupValues.getOrNull(it) }
                    ?.let { cleanPayer(it) }
                    ?: "Customer"
                return ParsedPayment(amount, payer, template.appName, Confidence.HIGH, referenceId)
            }
        }

        val hasCredit = config.creditKeywords.any { lower.contains(it) }
        if (!hasCredit) return null

        // Reject any outgoing/failed transaction; never let the word "credited" (often the
        // credited payee) override a debit keyword.
        val hasDebit = config.debitKeywords.any { lower.contains(it) }
        if (hasDebit) return null
        if (NEGATED_CREDIT.any { lower.contains(it) }) return null

        val amount = extractGenericAmount(text) ?: return null
        val payer = extractGenericPayer(text)
        val appName = customApps[packageName]
            ?: com.soundbox.india.core.model.DefaultUpiApps.nameFor(packageName)
            ?: "UPI"
        return ParsedPayment(amount, payer, appName, Confidence.MEDIUM, referenceId)
    }

    fun parseSms(rawText: String): ParsedPayment? {
        val text = TextNormalizer.normalize(rawText)
        val lower = text.lowercase(Locale.ROOT)
        if (config.spamKeywords.any { lower.contains(it) }) return null
        if (GROUP_SUMMARY.containsMatchIn(text)) return null
        if (REJECTED_STATUS.containsMatchIn(text)) return null
        if (config.creditKeywords.none { lower.contains(it) }) return null
        // Reject any outgoing/failed transaction; never let the word "credited" (often the
        // credited payee) override a debit keyword.
        if (config.debitKeywords.any { lower.contains(it) }) return null
        if (NEGATED_CREDIT.any { lower.contains(it) }) return null
        val amount = extractGenericAmount(text) ?: return null
        return ParsedPayment(amount, extractGenericPayer(text), "Bank SMS", Confidence.MEDIUM, extractReferenceId(text))
    }

    fun isKnownBankSender(sender: String): Boolean {
        val normalized = sender.uppercase(Locale.ROOT).replace("*", "")
        return config.bankSenders.any { normalized.contains(it.uppercase(Locale.ROOT)) }
    }

    private fun extractGenericAmount(text: String): BigDecimal? {
        // 1) Amount tied directly to a credit word ("received ₹500", "₹500 credited").
        //    This wins over stray amounts elsewhere in the message (e.g. the balance).
        receivedAmount.find(text)?.let { match ->
            parseAmount(match.groupValues.getOrNull(1))?.let { return it }
        }
        amountBeforeCredit.find(text)?.let { match ->
            parseAmount(match.groupValues.getOrNull(1))?.let { return it }
        }
        // 2) Amount written with its unit ("500 रुपये प्राप्त हुए हैं").
        val unitAmounts = amountWithUnit.findAll(text)
            .mapNotNull { parseAmount(it.groupValues.getOrNull(1)) }
            .toList()
        val distinctUnit = unitAmounts.distinctBy { it.stripTrailingZeros().toPlainString() }
        if (distinctUnit.size == 1) return distinctUnit.single()
        if (distinctUnit.size > 1) return null // ambiguous: never guess which amount was paid
        // 3) Any remaining ₹/Rs amount: only trust it when every amount mentioned agrees.
        val allAmounts = currencyAmount.findAll(text)
            .mapNotNull { parseAmount(it.groupValues.getOrNull(1)) }
            .toList()
        val distinct = allAmounts.distinctBy { it.stripTrailingZeros().toPlainString() }
        return distinct.singleOrNull()
    }

    private fun extractGenericPayer(text: String): String {
        for (pattern in payerPatterns) {
            val candidate = pattern.find(text)?.groupValues?.getOrNull(1) ?: continue
            val cleaned = cleanPayer(candidate)
            if (cleaned.isNotBlank() && cleaned.lowercase(Locale.ROOT) !in STOP_WORDS) {
                return cleaned
            }
        }
        return "Customer"
    }

    private fun parseAmount(raw: String?): BigDecimal? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.replace(",", "").trim()
        val value = cleaned.toBigDecimalOrNull() ?: return null
        if (value <= BigDecimal.ZERO) return null
        if (value > BigDecimal("10000000")) return null
        return value
    }

    private fun cleanPayer(raw: String): String {
        var value = raw.trim()
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[.,:;]+$"), "")
            .trim()
        value = value
            .replace(Regex("\\s+via\\s+.*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+using\\s+.*$", RegexOption.IGNORE_CASE), "")
            .trim()
        if (value.length > 60) value = value.take(60).trim()
        return value.ifBlank { "Customer" }
    }

    private fun extractReferenceId(text: String): String? {
        for (pattern in REFERENCE_PATTERNS) {
            val match = pattern.find(text)?.groupValues?.getOrNull(1)?.trim()
            if (!match.isNullOrBlank() && match.any { it.isDigit() }) {
                return match.take(28)
            }
        }
        return null
    }

    companion object {
        private val REFERENCE_PATTERNS = listOf(
            Regex("(?:upi\\s*ref(?:erence)?(?:\\s*(?:no\\.?|id|#))?|utr(?:\\s*(?:no\\.?|id|#))?)\\s*[:#-]?\\s*([A-Za-z0-9]{8,28})", RegexOption.IGNORE_CASE),
            Regex("(?:txn(?:\\s*id)?|transaction\\s*id|ref(?:erence)?\\s*(?:no\\.?|id))\\s*[:#-]?\\s*([A-Za-z0-9]{8,28})", RegexOption.IGNORE_CASE)
        )

        private val GROUP_SUMMARY = Regex(
            "\\b\\d{1,3}\\s+(payments?|transactions?|people|customers)\\b",
            RegexOption.IGNORE_CASE
        )

        private val STOP_WORDS = setOf(
            "your", "the", "account", "bank", "upi", "a/c", "ac", "you", "customer"
        )

        /** Phrases indicating a credit keyword appears in a negated/failed context. */
        private val NEGATED_CREDIT = listOf(
            "not received", "not been received", "not credited", "not been credited",
            "not received in your", "not credited to your", "payment failed", "payment failure",
            "transaction failed", "reversed", "reversal", "refunded", "refund", "not successful"
        )

        /**
         * Transaction states that must never be announced as received money. Word boundaries
         * avoid false hits inside other words ("depending" contains "pending").
         */
        private val REJECTED_STATUS = Regex(
            "\\b(failed|failure|pending|declined|reversed|reversal|refunded|refund|" +
                "cancelled|canceled|bounced|disputed|unsuccessful|on hold)\\b",
            RegexOption.IGNORE_CASE
        )
    }
}
