package com.soundbox.india.data

import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.AnnouncementStatus
import com.soundbox.india.core.model.PaymentType
import com.soundbox.india.core.model.Transaction
import com.soundbox.india.core.model.TransactionSource
import com.soundbox.india.core.model.ValidationStatus
import com.soundbox.india.core.security.SecretText
import com.soundbox.india.data.db.TransactionDao
import com.soundbox.india.data.db.TransactionEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.math.BigDecimal

enum class TransactionInsertResult {
    INSERTED,
    DUPLICATE,
    FAILED
}

class TransactionRepository(
    private val dao: TransactionDao,
    scope: CoroutineScope
) {
    /** Room re-emits on every write, so there is no manual cache to refresh. */
    val transactions: StateFlow<List<Transaction>> = dao.observeAll()
        .map { rows -> rows.map(TransactionEntity::toModel) }
        .catch { error ->
            if (error is CancellationException) throw error
            AppLog.warn("db", "Failed observing transactions; emitting safe empty list", error)
            emit(emptyList())
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun insert(transaction: Transaction): TransactionInsertResult = withContext(Dispatchers.IO) {
        try {
            if (dao.insert(transaction.toEntity()) != -1L) {
                TransactionInsertResult.INSERTED
            } else {
                TransactionInsertResult.DUPLICATE
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("db", "Failed inserting transaction", t)
            TransactionInsertResult.FAILED
        }
    }

    suspend fun add(transaction: Transaction): Boolean =
        insert(transaction) == TransactionInsertResult.INSERTED

    /**
     * Imports transactions decrypted from a local encrypted backup into Room without duplicating
     * existing rows (enforced by the unique `transaction_id` index and `OnConflictStrategy.IGNORE`).
     * Returns the count of newly added records.
     */
    suspend fun importBackup(items: List<Transaction>): Int = withContext(Dispatchers.IO) {
        var added = 0
        for (item in items) {
            try {
                if (dao.insert(item.toEntity()) != -1L) {
                    added++
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                AppLog.warn("db", "Skipped invalid backup transaction row", t)
            }
        }
        added
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        try {
            dao.delete(id)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("db", "Failed deleting transaction", t)
        }
    }

    suspend fun clearTransactions() = withContext(Dispatchers.IO) {
        try {
            dao.clear()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("db", "Failed clearing transactions", t)
        }
    }
}

internal fun TransactionEntity.toModel(): Transaction = Transaction(
    id = id,
    transactionId = transactionId,
    amount = amount.value.toBigDecimalOrNull() ?: BigDecimal.ZERO,
    payerName = payerName.value,
    upiApp = upiApp,
    timestamp = timestamp,
    source = runCatching { TransactionSource.valueOf(source) }
        .getOrDefault(TransactionSource.NOTIFICATION),
    referenceId = referenceId,
    paymentType = runCatching { PaymentType.valueOf(paymentType) }
        .getOrDefault(PaymentType.RECEIVED),
    validationStatus = runCatching { ValidationStatus.valueOf(validationStatus) }
        .getOrDefault(ValidationStatus.PARSED),
    announcementStatus = runCatching { AnnouncementStatus.valueOf(announcementStatus) }
        .getOrDefault(AnnouncementStatus.SPOKEN)
)

internal fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    transactionId = transactionId,
    amount = SecretText(amount.toPlainString()),
    payerName = SecretText(payerName),
    upiApp = upiApp,
    timestamp = timestamp,
    source = source.name,
    referenceId = referenceId,
    paymentType = paymentType.name,
    validationStatus = validationStatus.name,
    announcementStatus = announcementStatus.name
)
