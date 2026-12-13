package dev.soundbox.local.data

import dev.soundbox.local.core.model.Transaction
import dev.soundbox.local.core.model.TransactionSource
import dev.soundbox.local.core.security.SecretText
import dev.soundbox.local.data.db.TransactionDao
import dev.soundbox.local.data.db.TransactionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.math.BigDecimal

class TransactionRepository(
    private val dao: TransactionDao,
    scope: CoroutineScope
) {
    /** Room re-emits on every write, so there is no manual cache to refresh. */
    val transactions: StateFlow<List<Transaction>> = dao.observeAll()
        .map { rows -> rows.map(TransactionEntity::toModel) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun add(transaction: Transaction): Boolean = withContext(Dispatchers.IO) {
        dao.insert(transaction.toEntity()) != -1L
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.delete(id)
    }

    suspend fun clearTransactions() = withContext(Dispatchers.IO) {
        dao.clear()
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
        .getOrDefault(TransactionSource.NOTIFICATION)
)

internal fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    transactionId = transactionId,
    amount = SecretText(amount.toPlainString()),
    payerName = SecretText(payerName),
    upiApp = upiApp,
    timestamp = timestamp,
    source = source.name
)
