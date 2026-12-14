package com.soundbox.india.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllBlocking(): List<TransactionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertBlocking(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun clear()

    /** Rows whose sensitive columns were stored before the Keystore was available. */
    @Query(
        "SELECT * FROM transactions WHERE amount NOT LIKE 'enc:v1:%' " +
            "OR payer_name NOT LIKE 'enc:v1:%'"
    )
    suspend fun rowsWithPlaintextSecrets(): List<TransactionEntity>

    @Update
    suspend fun update(entities: List<TransactionEntity>)
}

@Dao
interface StaffDao {

    @Query("SELECT * FROM staff ORDER BY joined_at ASC")
    fun observeAll(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff ORDER BY joined_at ASC")
    fun getAllBlocking(): List<StaffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertBlocking(entity: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: StaffEntity)

    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM staff")
    suspend fun clear()

    @Query("SELECT * FROM staff WHERE name NOT LIKE 'enc:v1:%' OR phone NOT LIKE 'enc:v1:%'")
    suspend fun rowsWithPlaintextSecrets(): List<StaffEntity>

    @Update
    suspend fun update(entities: List<StaffEntity>)
}

@Dao
interface CustomAppDao {

    @Query("SELECT * FROM custom_upi_apps ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomAppEntity>>

    @Query("SELECT * FROM custom_upi_apps ORDER BY name ASC")
    fun getAllBlocking(): List<CustomAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertBlocking(entity: CustomAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomAppEntity)

    @Query("DELETE FROM custom_upi_apps WHERE package_name = :packageName")
    suspend fun delete(packageName: String)

    @Query("DELETE FROM custom_upi_apps")
    suspend fun clear()
}
