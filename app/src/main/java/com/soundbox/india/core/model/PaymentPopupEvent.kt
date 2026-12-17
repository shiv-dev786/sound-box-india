package com.soundbox.india.core.model

import androidx.compose.runtime.Immutable
import java.math.BigDecimal

/**
 * Represents a real incoming UPI payment event displayed on the full-screen payment pop-up.
 * Contains strictly parsed runtime notification values — never hardcoded or sample records.
 */
@Immutable
data class PaymentPopupEvent(
    val eventId: String,
    val amount: BigDecimal,
    val payerName: String,
    val upiApp: String,
    val timestamp: Long,
    val referenceId: String?,
    val announcementText: String,
    val language: Language,
    val ultraLoudMode: Boolean,
    val soundPlayed: Boolean
) {
    val displayPayerName: String
        get() {
            val cleaned = payerName.trim()
            return if (cleaned.isBlank() ||
                cleaned.equals("Customer", ignoreCase = true) ||
                cleaned.equals("Unknown", ignoreCase = true)
            ) {
                "UPI Customer"
            } else {
                cleaned
            }
        }

    val payerInitials: String
        get() {
            val words = displayPayerName.split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
                words.size == 1 -> words[0].take(2).uppercase()
                else -> "UC"
            }
        }
}
