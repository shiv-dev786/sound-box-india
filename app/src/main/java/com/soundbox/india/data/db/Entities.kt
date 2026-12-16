package com.soundbox.india.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.soundbox.india.core.security.SecretText

/**
 * Local payment history. The columns marked [SecretText] are encrypted at rest by
 * [SecretTextConverter]; `transaction_id` is a one-way dedup hash, never raw notification text.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index("timestamp"),
        Index(value = ["transaction_id"], unique = true)
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "amount") val amount: SecretText,
    @ColumnInfo(name = "payer_name") val payerName: SecretText,
    @ColumnInfo(name = "upi_app") val upiApp: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "reference_id") val referenceId: String? = null,
    @ColumnInfo(name = "payment_type", defaultValue = "RECEIVED") val paymentType: String = "RECEIVED",
    @ColumnInfo(name = "validation_status", defaultValue = "PARSED") val validationStatus: String = "PARSED",
    @ColumnInfo(name = "announcement_status", defaultValue = "SPOKEN") val announcementStatus: String = "SPOKEN"
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name") val name: SecretText,
    @ColumnInfo(name = "phone") val phone: SecretText,
    @ColumnInfo(name = "role") val role: String,
    @ColumnInfo(name = "joined_at") val joinedAt: Long
)

@Entity(tableName = "custom_upi_apps")
data class CustomAppEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "name") val name: String
)
