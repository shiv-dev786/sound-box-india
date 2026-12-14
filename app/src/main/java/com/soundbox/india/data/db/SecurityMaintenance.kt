package com.soundbox.india.data.db

import com.soundbox.india.core.common.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Retries the Keystore-backed encryption of any sensitive column that was persisted in
 * plaintext (for example when the Keystore was temporarily unavailable). Idempotent and
 * non-destructive: rows are rewritten through the encrypting type converter.
 */
object SecurityMaintenance {

    suspend fun encryptPlaintextSecrets(db: SoundboxDatabase) = withContext(Dispatchers.IO) {
        runCatching {
            val transactions = db.transactionDao().rowsWithPlaintextSecrets()
            if (transactions.isNotEmpty()) db.transactionDao().update(transactions)
            val staff = db.staffDao().rowsWithPlaintextSecrets()
            if (staff.isNotEmpty()) db.staffDao().update(staff)
        }.onFailure { error ->
            AppLog.warn("security", "Could not finish encrypting stored secrets", error)
        }
        Unit
    }
}
