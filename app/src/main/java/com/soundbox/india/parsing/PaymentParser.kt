package com.soundbox.india.parsing

import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.DefaultUpiApps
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

class PaymentParser(private val configLoader: () -> ParsingConfig) {

    constructor(config: ParsingConfig) : this({ config })

    private val config: ParsingConfig by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        configLoader()
    }

    private val templatePackages: Set<String> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        config.templates.flatMap { it.packages }.toSet()
    }

    private val builtInPackages: Set<String> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DefaultUpiApps.apps.flatMap { it.packages }.toSet() + templatePackages
    }

    private val spamMatchers: List<Regex> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        config.spamKeywords
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .map { keyword -> buildKeywordRegex(keyword) }
    }

    private val hardSecuritySpamMatchers: List<Regex> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        HARD_SECURITY_SPAM.map { keyword -> buildKeywordRegex(keyword) }
    }

    private val currencyAmount: Regex by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Regex(
            "(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?:\\s*/-)?",
            RegexOption.IGNORE_CASE
        )
    }

    private val receivedAmount: Regex by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Regex(
            "(?:received|credited|deposited|added|paid\\s+you|sent\\s+you|you\\s+got)" +
                "(?:\\s+(?:with|by|of|payment\\s+of|a\\s+payment\\s+of|money\\s+of))?" +
                "\\s+(?:rs\\.?|inr|₹)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?:\\s*/-)?",
            RegexOption.IGNORE_CASE
        )
    }

    /** Amount followed shortly by a credit word, e.g. "₹500 credited to your account" or "₹500 प्राप्त हुए". */
    private val amountBeforeCredit: Regex by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Regex(
            "(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?:\\s*/-)?[^.;]{0,48}?" +
                "(?:credited|received|deposited|प्राप्त|जमा|பெற்ற|లభించ|ಪಡೆದ|পেয়েছেন)",
            RegexOption.IGNORE_CASE
        )
    }

    /** Amount written with its unit but no symbol, e.g. "500 रुपये प्राप्त हुए" / "500 rupees received". */
    private val amountWithUnit: Regex by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Regex(
            "([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:रुपये|रुपया|रुपियों|rupees|rupaye)",
            RegexOption.IGNORE_CASE
        )
    }

    private val payerPatterns: List<Regex> by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        listOf(
            Regex("(?:from|by)\\s+([\\p{L}][\\p{L}\\p{N} .&'-]{1,45})", RegexOption.IGNORE_CASE),
            Regex("([\\p{L}][\\p{L}\\p{N} .&'-]{1,45})\\s+(?:has sent|sent you|paid you|sent\\s+(?:₹|rs\\.?|inr))", RegexOption.IGNORE_CASE)
        )
    }

    /** Pre-warms parsing templates and regex matchers on a background thread at startup. */
    fun warmUp() {
        builtInPackages
        spamMatchers
        hardSecuritySpamMatchers
    }

    fun isSupported(packageName: String, customPackages: Set<String>): Boolean =
        packageName in builtInPackages || packageName in customPackages

    fun isSmsMessagingPackage(packageName: String): Boolean =
        packageName in SMS_MESSAGING_PACKAGES

    fun appDisplayName(packageName: String, customApps: Map<String, String>): String =
        customApps[packageName]
            ?: config.templates.firstOrNull { packageName in it.packages }?.appName
            ?: DefaultUpiApps.nameFor(packageName)
            ?: "UPI"

    /**
     * Returns true when a notification from a supported app clearly looks like an incoming payment
     * alert (contains a credit phrase and is not spam/debit/failed) so the pipeline can show a
     * non-crashing status note if the amount could not be parsed.
     */
    fun looksLikePaymentAttempt(rawText: String): Boolean = runCatching {
        val text = TextNormalizer.normalize(rawText)
        if (text.length < 4) return@runCatching false
        val lower = text.lowercase(Locale.ROOT)
        if (matchesAny(hardSecuritySpamMatchers, lower)) return@runCatching false
        if (matchesAny(spamMatchers, lower)) return@runCatching false
        if (GROUP_SUMMARY.containsMatchIn(text)) return@runCatching false
        if (REJECTED_STATUS.containsMatchIn(text) || NEGATED_CREDIT.any { lower.contains(it) }) {
            return@runCatching false
        }
        if (config.debitKeywords.any { lower.contains(it) }) return@runCatching false
        config.creditKeywords.any { lower.contains(it) }
    }.getOrDefault(false)

    fun parse(
        packageName: String,
        rawText: String,
        customApps: Map<String, String>
    ): ParsedPayment? = runCatching {
        val text = TextNormalizer.normalize(rawText)
        if (text.length < 4) return@runCatching null
        val lower = text.lowercase(Locale.ROOT)

        // Security-sensitive spam (OTP / verification codes) is always rejected first.
        if (matchesAny(hardSecuritySpamMatchers, lower)) return@runCatching null
        if (GROUP_SUMMARY.containsMatchIn(text)) return@runCatching null
        // Failed/pending/declined/reversed wording rejects everything, including template
        // matches: a template amount inside a failed-payment message must never be announced
        // as money received.
        if (REJECTED_STATUS.containsMatchIn(text) || NEGATED_CREDIT.any { lower.contains(it) }) {
            return@runCatching null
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
                return@runCatching ParsedPayment(amount, payer, template.appName, Confidence.HIGH, referenceId)
            }
        }

        // Promotional/bill spam blocks generic fallback matches so marketing notifications
        // never announce as payments.
        if (matchesAny(spamMatchers, lower)) return@runCatching null

        val hasCredit = config.creditKeywords.any { lower.contains(it) }
        if (!hasCredit) return@runCatching null

        // Reject any outgoing/failed transaction; never let the word "credited" (often the
        // credited payee) override a debit keyword.
        val hasDebit = config.debitKeywords.any { lower.contains(it) }
        if (hasDebit) return@runCatching null
        if (NEGATED_CREDIT.any { lower.contains(it) }) return@runCatching null

        val amount = extractGenericAmount(text) ?: return@runCatching null
        val payer = extractGenericPayer(text)
        val appName = appDisplayName(packageName, customApps)
        ParsedPayment(amount, payer, appName, Confidence.MEDIUM, referenceId)
    }.onFailure { error ->
        AppLog.warn("parser", "Safe parse failure for $packageName", error)
    }.getOrNull()

    fun parseSms(rawText: String, sender: String = ""): ParsedPayment? = runCatching {
        val text = TextNormalizer.normalize(rawText)
        if (text.length < 4) return@runCatching null
        val lower = text.lowercase(Locale.ROOT)
        if (matchesAny(hardSecuritySpamMatchers, lower)) return@runCatching null
        if (matchesAny(spamMatchers, lower)) return@runCatching null
        if (GROUP_SUMMARY.containsMatchIn(text)) return@runCatching null
        if (REJECTED_STATUS.containsMatchIn(text)) return@runCatching null
        if (config.creditKeywords.none { lower.contains(it) }) return@runCatching null
        // Reject any outgoing/failed transaction; never let the word "credited" (often the
        // credited payee) override a debit keyword.
        if (config.debitKeywords.any { lower.contains(it) }) return@runCatching null
        if (NEGATED_CREDIT.any { lower.contains(it) }) return@runCatching null
        val amount = extractGenericAmount(text) ?: return@runCatching null
        val bankLabel = bankDisplayName(sender)
        ParsedPayment(amount, extractGenericPayer(text), bankLabel, Confidence.MEDIUM, extractReferenceId(text))
    }.onFailure { error ->
        AppLog.warn("parser", "Safe SMS parse failure", error)
    }.getOrNull()

    fun bankDisplayName(sender: String): String {
        val normalized = sender.uppercase(Locale.ROOT).replace("*", "").trim()
        if (normalized.isEmpty()) return "Bank SMS"
        return when {
            normalized.contains("HDFC") -> "HDFC Bank SMS"
            normalized.contains("ICICI") -> "ICICI Bank SMS"
            normalized.contains("SBI") -> "SBI Bank SMS"
            normalized.contains("AXIS") -> "Axis Bank SMS"
            normalized.contains("KOTAK") || normalized.contains("KMBL") -> "Kotak Bank SMS"
            normalized.contains("YESB") -> "Yes Bank SMS"
            normalized.contains("INDUS") || normalized.contains("INDBNK") -> "IndusInd Bank SMS"
            normalized.contains("IDFC") -> "IDFC Bank SMS"
            normalized.contains("PNB") -> "PNB Bank SMS"
            normalized.contains("BOB") || normalized.contains("BARODA") -> "Bank of Baroda SMS"
            normalized.contains("CANB") || normalized.contains("CANARA") -> "Canara Bank SMS"
            normalized.contains("UNION") || normalized.contains("UBIN") -> "Union Bank SMS"
            normalized.contains("BOI") -> "Bank of India SMS"
            normalized.contains("FED") -> "Federal Bank SMS"
            normalized.contains("RBL") -> "RBL Bank SMS"
            normalized.contains("AUBANK") || normalized.contains("AUSFBL") -> "AU Bank SMS"
            normalized.contains("AIRBNK") -> "Airtel Bank SMS"
            normalized.contains("PAYTM") || normalized.contains("PYTM") -> "Paytm Bank SMS"
            normalized.contains("PHNPAY") || normalized.contains("PHONEPE") -> "PhonePe SMS"
            normalized.contains("GPAY") || normalized.contains("GOOGLEPAY") -> "Google Pay SMS"
            normalized.contains("BHIM") -> "BHIM UPI SMS"
            normalized.contains("BHARATPE") || normalized.contains("BHRTPE") -> "BharatPe SMS"
            else -> "Bank SMS"
        }
    }

    fun isKnownBankSender(sender: String): Boolean {
        val trimmed = sender.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_BANK_SENDER_LENGTH) return false
        // Reject personal phone numbers (e.g. +91 9876543210, 9876543210); TRAI/DLT bank sender
        // headers are short alphanumeric codes (e.g. VM-HDFCBK, AD-ICICIB, CP-SBIUPI-S).
        val digitCount = trimmed.count { it.isDigit() }
        if (digitCount >= 7) return false
        val normalized = trimmed.uppercase(Locale.ROOT).replace("*", "")
        return config.bankSenders.any { normalized.contains(it.uppercase(Locale.ROOT)) }
    }

    private fun extractGenericAmount(text: String): BigDecimal? {
        // 1) Amount tied directly to a credit word ("received ₹500", "paid you ₹500", "₹500 credited").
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
        // 3) Any remaining ₹/Rs/INR amount: only trust it when every amount mentioned agrees.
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
            .replace(Regex("[.,:;!]+$"), "")
            .trim()
        value = value
            .replace(Regex("\\s+(?:via|using|on|in\\s+your|to\\s+your|at|for|click\\s+to|tap\\s+to|upi\\s+ref|utr|ref\\s+no)\\b.*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[.,:;!]+$"), "")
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

    private fun matchesAny(matchers: List<Regex>, lowerText: String): Boolean =
        matchers.any { it.containsMatchIn(lowerText) }

    private fun buildKeywordRegex(keyword: String): Regex {
        val escaped = Regex.escape(keyword)
        val asciiWord = keyword.all { it in 'a'..'z' || it in '0'..'9' || it == ' ' }
        val pattern = if (asciiWord) "\\b$escaped\\b" else escaped
        return Regex(pattern, RegexOption.IGNORE_CASE)
    }

    companion object {
        val SMS_MESSAGING_PACKAGES: Set<String> = setOf(
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms",
            "com.miui.mms",
            "com.oneplus.mms",
            "com.oplus.mms",
            "com.coloros.mms",
            "com.vivo.message",
            "com.motorola.messaging",
            "com.asus.message",
            "com.sonyericsson.conversations",
            "com.htc.sense.mms",
            "com.truecaller",
            "com.microsoft.android.smsorganizer"
        )

        private const val MAX_BANK_SENDER_LENGTH = 32

        private val HARD_SECURITY_SPAM = listOf(
            "otp",
            "one time password",
            "verification code",
            "do not share"
        )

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
