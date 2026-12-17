package com.soundbox.india.core.model

import androidx.compose.runtime.Immutable
import java.math.BigDecimal

enum class TransactionSource(val label: String) {
    NOTIFICATION("Notification"),
    SMS("Bank SMS"),
    MANUAL("Manual")
}

enum class PaymentType(val label: String) {
    RECEIVED("Received"),
    REFUND("Refund"),
    REVERSAL("Reversal")
}

enum class ValidationStatus(val label: String) {
    HIGH_CONFIDENCE("Verified Format"),
    PARSED("Parsed Alert"),
    MANUAL("Manual")
}

enum class AnnouncementStatus(val label: String) {
    SPOKEN("Spoken"),
    MUTED("Muted"),
    SKIPPED("Skipped")
}

@Immutable
data class Transaction(
    val id: Long,
    val transactionId: String,
    val amount: BigDecimal,
    val payerName: String,
    val upiApp: String,
    val timestamp: Long,
    val source: TransactionSource,
    val referenceId: String? = null,
    val paymentType: PaymentType = PaymentType.RECEIVED,
    val validationStatus: ValidationStatus = ValidationStatus.PARSED,
    val announcementStatus: AnnouncementStatus = AnnouncementStatus.SPOKEN
)
