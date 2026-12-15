package com.soundbox.india.parsing

import com.soundbox.india.core.model.TransactionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PaymentParserTest {

    private fun parser(): PaymentParser {
        val config = ParsingConfig(
            version = 1,
            creditKeywords = listOf("credited", "received", "sent you", "paid you"),
            debitKeywords = listOf("debited", "withdrawn", "spent", "paid to"),
            spamKeywords = listOf("otp", "loan", "offer", "cashback"),
            templates = listOf(
                PaymentTemplate(
                    appName = "PhonePe",
                    packages = listOf("com.phonepe.app"),
                    patterns = listOf(
                        TemplatePattern(
                            regex = Regex(
                                "([A-Za-z][A-Za-z .'-]{1,59}?)\\s+has sent you\\s+₹\\s?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
                                RegexOption.IGNORE_CASE
                            ),
                            amountGroup = 2,
                            payerGroup = 1
                        )
                    )
                )
            ),
            bankSenders = listOf("HDFCBK", "ICICIB")
        )
        return PaymentParser(config)
    }

    @Test
    fun templateMatchExtractsAmountAndPayer() {
        val result = parser().parse(
            packageName = "com.phonepe.app",
            rawText = "Rahul Sharma has sent you ₹ 250.50",
            customApps = emptyMap()
        )
        assertNotNull(result)
        assertEquals(BigDecimal("250.50"), result!!.amount)
        assertEquals("Rahul Sharma", result.payerName)
        assertEquals("PhonePe", result.appName)
        assertEquals(Confidence.HIGH, result.confidence)
    }

    @Test
    fun genericCreditFromUnknownAppUsesCustomName() {
        val result = parser().parse(
            packageName = "com.example.upi",
            rawText = "You have received Rs 1,200 from Amazon",
            customApps = mapOf("com.example.upi" to "Example UPI")
        )
        assertNotNull(result)
        assertEquals(BigDecimal("1200"), result!!.amount)
        assertEquals("Amazon", result.payerName)
        assertEquals("Example UPI", result.appName)
        assertEquals(Confidence.MEDIUM, result.confidence)
    }

    @Test
    fun spamIsRejected() {
        assertNull(
            parser().parse(
                packageName = "com.phonepe.app",
                rawText = "OTP 4821 for your payment of ₹ 500. Do not share.",
                customApps = emptyMap()
            )
        )
    }

    @Test
    fun debitOnlyMessageIsRejected() {
        assertNull(
            parser().parse(
                packageName = "com.example.upi",
                rawText = "Rs 500 debited from your account",
                customApps = mapOf("com.example.upi" to "Example UPI")
            )
        )
    }

    @Test
    fun smsCreditParses() {
        val result = parser().parseSms(
            "Your a/c XX1234 credited with Rs 1,000 from Rahul via UPI"
        )
        assertNotNull(result)
        assertEquals(BigDecimal("1000"), result!!.amount)
        assertEquals("Bank SMS", result.appName)
    }

    @Test
    fun smsDebitCreditedToPayeeIsRejected() {
        // Outward transfer / bill-payment confirmation contains BOTH "debited" and "credited".
        assertNull(
            parser().parseSms(
                "Rs 500.00 debited from A/c XX1234 and credited to JOHN. UPI Ref 123456789."
            )
        )
    }

    @Test
    fun nonCreditPaymentShapedTextIsRejected() {
        assertNull(
            parser().parseSms("Rs 500.00 debited from A/c XX1234. UPI payment from JOHN.")
        )
        assertNull(
            parser().parse(
                packageName = "com.example.upi",
                rawText = "₹1000 not received in your account",
                customApps = mapOf("com.example.upi" to "Example UPI")
            )
        )
        assertNull(
            parser().parse(
                packageName = "com.example.upi",
                rawText = "Payment failed, ₹1000 was not received",
                customApps = mapOf("com.example.upi" to "Example UPI")
            )
        )
    }

    @Test
    fun bankSenderIsRecognised() {
        assertTrue(parser().isKnownBankSender("HDFCBK"))
        assertTrue(parser().isKnownBankSender("AD-ICICIB"))
        assertTrue(!parser().isKnownBankSender("RANDOM"))
    }

    @Test
    fun bankSenderRejectsPersonalPhoneNumbersAndBodySpoofing() {
        assertFalse(parser().isKnownBankSender("+91 9876543210"))
        assertFalse(parser().isKnownBankSender("9876543210"))
        assertFalse(parser().isKnownBankSender("+919876543210 HDFCBK"))
        assertFalse(
            parser().isKnownBankSender(
                "+91 9876543210 HDFCBK Rs 5000 credited to your account via UPI"
            )
        )
        assertFalse(parser().isKnownBankSender(""))
    }

    @Test
    fun unsupportedPackageIsReported() {
        assertTrue(parser().isSupported("com.phonepe.app", emptySet()))
        assertTrue(parser().isSupported("com.example.upi", setOf("com.example.upi")))
        assertTrue(!parser().isSupported("com.other.app", emptySet()))
    }

    @Test
    fun groupSummaryIsRejected() {
        assertNull(
            parser().parse(
                packageName = "com.phonepe.app",
                rawText = "You received ₹ 1,500 from 3 payments today",
                customApps = emptyMap()
            )
        )
    }

    @Test
    fun zeroAndExcessiveAmountsAreRejected() {
        assertNull(
            parser().parse(
                packageName = "com.phonepe.app",
                rawText = "Rahul has sent you ₹ 0",
                customApps = emptyMap()
            )
        )
        assertNull(
            parser().parse(
                packageName = "com.phonepe.app",
                rawText = "Rahul has sent you ₹ 99,99,99,999",
                customApps = emptyMap()
            )
        )
    }

    // --- Merchant announcement detection cases ---

    @Test
    fun merchantSampleAmountsParse() {
        val cases = mapOf(
            "1" to BigDecimal("1"),
            "100" to BigDecimal("100"),
            "250" to BigDecimal("250"),
            "500" to BigDecimal("500"),
            "1,000" to BigDecimal("1000")
        )
        for ((text, expected) in cases) {
            val result = parser().parse(
                packageName = "com.phonepe.app",
                rawText = "Rahul Sharma has sent you ₹ $text",
                customApps = emptyMap()
            )
            assertNotNull("amount $text", result)
            assertEquals(expected, result!!.amount)
        }
    }

    @Test
    fun failedPendingDeclinedAndReversedAreRejectedEvenForTemplates() {
        val rejected = listOf(
            "Rahul Sharma has sent you ₹ 250. Payment failed.",
            "Rahul Sharma has sent you ₹ 250. Transaction pending.",
            "Rahul Sharma has sent you ₹ 250. Payment declined by bank.",
            "Rahul Sharma has sent you ₹ 250. Transaction reversed.",
            "Rahul Sharma has sent you ₹ 250. Amount refunded to sender.",
            "Rahul Sharma has sent you ₹ 250. Payment cancelled."
        )
        for (text in rejected) {
            assertNull(
                text,
                parser().parse("com.phonepe.app", text, emptyMap())
            )
        }
    }

    @Test
    fun missingAmountIsRejectedSafely() {
        assertNull(
            parser().parse(
                packageName = "com.example.upi",
                rawText = "You have received a payment from Amazon",
                customApps = mapOf("com.example.upi" to "Example UPI")
            )
        )
        assertNull(parser().parseSms("Your account has been credited. Thank you for banking with us."))
    }

    @Test
    fun ambiguousAmountsAreRejectedButCreditAmountWinsOverBalance() {
        // Two unrelated amounts with no credit-word anchor: never guess.
        assertNull(
            parser().parse(
                packageName = "com.example.upi",
                rawText = "Account alert: ₹ 2,000. Balance is ₹ 3,000. Your account was credited yesterday.",
                customApps = mapOf("com.example.upi" to "Example UPI")
            )
        )
        // Balance elsewhere in the message must not override the credited amount.
        val result = parser().parseSms(
            "Rs 1,000 credited to your account from Rahul. Avl Bal Rs 5,000."
        )
        assertNotNull(result)
        assertEquals(BigDecimal("1000"), result!!.amount)
    }

    @Test
    fun hindiReceivedWordingParsesAmountWithUnit() {
        val hindiConfig = ParsingConfig(
            version = 1,
            creditKeywords = listOf("credited", "received", "आपको", "प्राप्त"),
            debitKeywords = listOf("debited"),
            spamKeywords = listOf("otp"),
            templates = emptyList(),
            bankSenders = listOf("HDFCBK")
        )
        val result = PaymentParser(hindiConfig).parse(
            packageName = "com.example.upi",
            rawText = "आपको 500 रुपये प्राप्त हुए हैं",
            customApps = mapOf("com.example.upi" to "Example UPI")
        )
        assertNotNull(result)
        assertEquals(BigDecimal("500"), result!!.amount)
    }

    @Test
    fun unrelatedAndUnsupportedFormatsAreIgnored() {
        assertNull(
            parser().parse("com.phonepe.app", "Good morning! Your payment link expires soon.", emptyMap())
        )
        // Unsupported packages are gated before parsing by DetectionPipeline.isSupportedPackage.
        assertTrue(!parser().isSupported("com.other.app", emptySet()))
        assertNull(
            parser().parseSms("Your OTP is 4821. Do not share it with anyone.")
        )
    }

    @Test
    fun duplicateDetectionWindowRejectsRepeats() {
        val deduplicator = Deduplicator(windowMs = 120_000L)
        assertTrue(deduplicator.accept("com.phonepe.app|250|rahul|1", 1_000_000L))
        assertTrue(!deduplicator.accept("com.phonepe.app|250|rahul|1", 1_060_000L))
    }

    @Test
    fun allDefaultUpiAndBusinessAppsAreSupportedOutOfTheBox() {
        val p = parser()
        val expectedPackages = listOf(
            "com.phonepe.app",
            "com.phonepe.app.business",
            "com.google.android.apps.nbu.paisa.user",
            "com.google.android.apps.nbu.paisa.merchant",
            "net.one97.paytm",
            "com.paytm.business",
            "com.bharatpe.app",
            "in.amazon.mShop.android.shopping",
            "com.dreamplug.androidapp",
            "com.snapwork.hdfc",
            "com.sbi.lotusintouch"
        )
        for (pkg in expectedPackages) {
            assertTrue("Expected built-in UPI app to be supported: $pkg", p.isSupported(pkg, emptySet()))
        }
    }

    @Test
    fun realWorldIndianUpiFormatsWithRsInrAndClickTextParseCleanly() {
        val p = parser()
        val cases = listOf(
            Triple("com.phonepe.app.business", "Received Rs. 500/- from Rahul Sharma. Click to view details", BigDecimal("500")),
            Triple("com.google.android.apps.nbu.paisa.merchant", "Premi Traders paid you INR 1,250.50", BigDecimal("1250.50")),
            Triple("com.paytm.business", "Payment of Rs 750 received from Amit Verma", BigDecimal("750")),
            Triple("com.bharatpe.app", "₹ 320 credited to your BharatPe account", BigDecimal("320"))
        )
        for ((pkg, text, expected) in cases) {
            val parsed = p.parse(pkg, text, emptyMap())
            assertNotNull("Expected to parse: $text", parsed)
            assertEquals(expected, parsed!!.amount)
        }
    }

    @Test
    fun truncatedPreviewWithFullBigTextDoesNotCauseAmbiguousAmount() {
        val combined = com.soundbox.india.detection.NotificationTextExtractor.combine(
            title = "Payment Received",
            text = "You received ₹50...",
            bigText = "You received ₹500.00 from Priya Singh via UPI",
            subText = "PhonePe Business"
        )
        val parsed = parser().parse("com.phonepe.app.business", combined, emptyMap())
        assertNotNull("Combined text should parse cleanly: $combined", parsed)
        assertEquals(BigDecimal("500.00"), parsed!!.amount)
        assertEquals("Priya Singh", parsed.payerName)
    }

    @Test
    fun subTextAndTextLinesAndTickerFallbackCombineSafely() {
        val fromLines = com.soundbox.india.detection.NotificationTextExtractor.combine(
            title = "Paytm for Business",
            text = null,
            bigText = null,
            textLines = listOf("Received ₹150 from Kiran")
        )
        val parsedLines = parser().parse("com.paytm.business", fromLines, emptyMap())
        assertNotNull(parsedLines)
        assertEquals(BigDecimal("150"), parsedLines!!.amount)

        val fromTicker = com.soundbox.india.detection.NotificationTextExtractor.combine(
            title = null,
            text = null,
            bigText = null,
            tickerText = "You received Rs. 99 from Neha"
        )
        val parsedTicker = parser().parse("com.bharatpe.app", fromTicker, emptyMap())
        assertNotNull(parsedTicker)
        assertEquals(BigDecimal("99"), parsedTicker!!.amount)
    }

    @Test
    fun looksLikePaymentAttemptFlagsMissingAmountWithoutFlaggingNoise() {
        val p = parser()
        assertTrue(p.looksLikePaymentAttempt("You received a payment from Rahul"))
        assertTrue(!p.looksLikePaymentAttempt("Good morning! Check out new features"))
        assertTrue(!p.looksLikePaymentAttempt("Rs 500 debited from your account"))
        assertTrue(!p.looksLikePaymentAttempt("OTP 123456 for payment received"))
        assertTrue(!p.looksLikePaymentAttempt("Payment failed, ₹500 not received"))
    }

    @Test
    fun bankSmsWithFriendlySenderLabelsAndCurrenciesParseAndRejectDebits() {
        val p = parser()
        val cases = listOf(
            Triple("VM-HDFCBK", "Rs. 500.00 credited to A/c XX1234 via UPI Ref 412345678901 from RAHUL", "HDFC Bank SMS" to BigDecimal("500.00")),
            Triple("AD-SBIINB", "Your A/c X4321 is credited with INR 1,250.50 by UPI/412398765432", "SBI Bank SMS" to BigDecimal("1250.50")),
            Triple("JM-ICICIB", "Acct XX9988 credited with ₹ 320 on 14-Dec. UPI Ref 412300001111", "ICICI Bank SMS" to BigDecimal("320")),
            Triple("AX-AXISBK", "INR 850 credited to your Axis Bank A/c via UPI", "Axis Bank SMS" to BigDecimal("850")),
            Triple("VK-KOTAKB", "Received Rs 199 in your Kotak A/c via UPI", "Kotak Bank SMS" to BigDecimal("199"))
        )
        for ((sender, body, expected) in cases) {
            val parsed = p.parseSms(body, sender)
            assertNotNull("Expected Bank SMS to parse for $sender", parsed)
            assertEquals(expected.first, parsed!!.appName)
            assertEquals(expected.second, parsed.amount)
        }

        // Debit & OTP SMS must always be rejected
        assertNull(p.parseSms("Rs. 500 debited from your HDFC A/c XX1234", "VM-HDFCBK"))
        assertNull(p.parseSms("Your OTP is 445566 for Rs 500 credited offer", "VM-HDFCBK"))
    }

    @Test
    fun crossChannelDeduplicatorSuppressesNotificationAndSmsDuplicatesWithoutBlockingDistinctCustomers() {
        val dedup = Deduplicator()
        val baseTime = 1_700_000_000_000L

        // 1. Notification ₹500 followed by Bank SMS ₹500 within 90s -> SMS rejected as duplicate
        assertTrue(dedup.acceptCrossChannel(TransactionSource.NOTIFICATION, "500.00", "412345678901", baseTime))
        assertFalse(dedup.acceptCrossChannel(TransactionSource.SMS, "500.00", null, baseTime + 15_000L))

        // 2. Two distinct customers paying ₹500 via Notification within 90s -> both allowed
        assertTrue(dedup.acceptCrossChannel(TransactionSource.NOTIFICATION, "500.00", "412345678902", baseTime + 20_000L))

        // 3. Bank SMS ₹750 arrives first, delayed UPI notification arrives 30s later -> notification rejected
        assertTrue(dedup.acceptCrossChannel(TransactionSource.SMS, "750.00", null, baseTime + 30_000L))
        assertFalse(dedup.acceptCrossChannel(TransactionSource.NOTIFICATION, "750.00", null, baseTime + 60_000L))

        // 4. Matching UTR/reference ID across channels within 5 min -> rejected even after 90s
        assertTrue(dedup.acceptCrossChannel(TransactionSource.NOTIFICATION, "999.00", "UTR9988776655", baseTime + 100_000L))
        assertFalse(dedup.acceptCrossChannel(TransactionSource.SMS, "999.00", "utr9988776655", baseTime + 250_000L))
    }
}
