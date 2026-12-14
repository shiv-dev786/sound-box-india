package com.soundbox.india.data.db

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.security.SecretText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * One-time, idempotent import of the pre-Room database (`soundbox_local.db`, SQLiteOpenHelper v4).
 *
 * The legacy file is only read, never modified, and is deleted after every table has been copied
 * inside a single Room transaction. If the copy fails the legacy file stays in place and the
 * import is retried on the next launch; the unique transaction key plus CONFLICT_IGNORE makes a
 * partial retry safe and duplicate-free.
 */
object LegacyDatabaseMigrator {

    private const val LEGACY_DB_NAME = "soundbox_local.db"

    suspend fun migrateIfNeeded(context: Context, room: SoundboxDatabase) {
        withContext(Dispatchers.IO) {
            val legacyFile = context.getDatabasePath(LEGACY_DB_NAME)
            if (!legacyFile.exists()) return@withContext

            val legacy = runCatching {
                SQLiteDatabase.openDatabase(
                    legacyFile.path,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                )
            }.getOrNull() ?: run {
                AppLog.warn("migrate", "Legacy database could not be opened")
                return@withContext
            }

            try {
                legacy.use { source ->
                    room.withTransaction {
                        copyTransactions(source, room)
                        copyStaff(source, room)
                        copyCustomApps(source, room)
                    }
                }
                // -wal / -shm siblings are removed by deleteDatabase as well.
                SQLiteDatabase.deleteDatabase(legacyFile)
            } catch (error: Exception) {
                // Keep the legacy file for a retry; never log row contents.
                AppLog.warn("migrate", "Legacy import failed; it will be retried", error)
                return@withContext
            }
        }
    }

    private fun SQLiteDatabase.hasTable(name: String): Boolean =
        rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
            arrayOf(name)
        ).use { it.moveToFirst() }

    private suspend fun copyTransactions(source: SQLiteDatabase, room: SoundboxDatabase) {
        if (!source.hasTable("transactions")) return
        val dao = room.transactionDao()
        source.rawQuery(
            "SELECT transaction_id, amount, payer_name, upi_app, timestamp, source " +
                "FROM transactions ORDER BY id ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                dao.insertBlocking(
                    TransactionEntity(
                        transactionId = cursor.string(0),
                        amount = SecretText(cursor.string(1)),
                        payerName = SecretText(cursor.string(2)),
                        upiApp = cursor.string(3),
                        timestamp = cursor.getLong(4),
                        source = cursor.string(5).ifBlank { "NOTIFICATION" }
                    )
                )
            }
        }
    }

    private suspend fun copyStaff(source: SQLiteDatabase, room: SoundboxDatabase) {
        if (!source.hasTable("staff")) return
        val dao = room.staffDao()
        source.rawQuery(
            "SELECT id, name, phone, role, joined_at FROM staff ORDER BY joined_at ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                dao.insertBlocking(
                    StaffEntity(
                        id = cursor.string(0),
                        name = SecretText(cursor.string(1)),
                        phone = SecretText(cursor.string(2)),
                        role = cursor.string(3).ifBlank { "Staff" },
                        joinedAt = cursor.getLong(4)
                    )
                )
            }
        }
    }

    private suspend fun copyCustomApps(source: SQLiteDatabase, room: SoundboxDatabase) {
        if (!source.hasTable("custom_upi_apps")) return
        val dao = room.customAppDao()
        source.rawQuery(
            "SELECT package_name, name FROM custom_upi_apps ORDER BY name ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                dao.insertBlocking(
                    CustomAppEntity(
                        packageName = cursor.string(0),
                        name = cursor.string(1)
                    )
                )
            }
        }
    }

    private fun Cursor.string(index: Int): String = getString(index).orEmpty()

    /** True when the file already belongs to Room (used by diagnostics only). */
    fun isRoomDatabase(file: File): Boolean = runCatching {
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'room_master_table'",
                null
            ).use { it.moveToFirst() }
        }
    }.getOrDefault(false)
}
