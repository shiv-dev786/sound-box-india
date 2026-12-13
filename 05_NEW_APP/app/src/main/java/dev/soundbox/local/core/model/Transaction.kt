package dev.soundbox.local.core.model

import java.math.BigDecimal

enum class TransactionSource(val label: String) {
    NOTIFICATION("Notification"),
    SMS("Bank SMS"),
    MANUAL("Manual")
}

data class Transaction(
    val id: Long,
    val transactionId: String,
    val amount: BigDecimal,
    val payerName: String,
    val upiApp: String,
    val timestamp: Long,
    val source: TransactionSource
)
