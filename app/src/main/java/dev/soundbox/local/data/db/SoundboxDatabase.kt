package dev.soundbox.local.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [TransactionEntity::class, StaffEntity::class, CustomAppEntity::class],
    version = 1,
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

        fun open(context: Context): SoundboxDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SoundboxDatabase::class.java,
                DB_NAME
            )
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                .build()

        /** Safe non-crashing fallback database if on-disk SQLite storage cannot be initialized. */
        fun openInMemory(context: Context): SoundboxDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                SoundboxDatabase::class.java
            ).build()
    }
}
