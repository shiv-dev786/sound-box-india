package com.soundbox.india.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TransactionEntity::class, StaffEntity::class, CustomAppEntity::class],
    version = 2,
    exportSchema = true
)
@TypeConverters(SecretTextConverter::class)
abstract class SoundboxDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun staffDao(): StaffDao
    abstract fun customAppDao(): CustomAppDao

    companion object {
        /**
         * Deliberately different from the legacy SQLiteOpenHelper name (`soundbox_local.db`).
         * The legacy file can therefore be copied in the background without ever being opened
         * as a Room database, and is deleted only after a complete, idempotent migration.
         */
        const val DB_NAME = "soundbox_room.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN reference_id TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN payment_type TEXT NOT NULL DEFAULT 'RECEIVED'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN validation_status TEXT NOT NULL DEFAULT 'PARSED'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN announcement_status TEXT NOT NULL DEFAULT 'SPOKEN'")
            }
        }

        fun open(context: Context): SoundboxDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SoundboxDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build()

        /** Safe non-crashing fallback database if on-disk SQLite storage cannot be initialized. */
        fun openInMemory(context: Context): SoundboxDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                SoundboxDatabase::class.java
            ).build()

        /**
         * Verifies on-disk SQLite B-tree/index integrity via `PRAGMA quick_check`.
         * Returns `true` when SQLite reports `"ok"`, `false` on corruption or I/O failure.
         */
        fun verifyIntegrity(database: SoundboxDatabase): Boolean = runCatching {
            val db = database.openHelper.writableDatabase
            db.query("PRAGMA quick_check").use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)?.equals("ok", ignoreCase = true) == true
                } else {
                    false
                }
            }
        }.getOrDefault(false)
    }
}
