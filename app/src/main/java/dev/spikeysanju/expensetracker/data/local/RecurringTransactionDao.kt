package dev.spikeysanju.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.spikeysanju.expensetracker.model.RecurringTransaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringTransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurring(recurring: RecurringTransaction): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringList(items: List<RecurringTransaction>): List<Long>


    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateRecurring(recurring: RecurringTransaction): Int

    @Delete
    suspend fun deleteRecurring(recurring: RecurringTransaction): Int
    @Query("DELETE FROM recurring_transactions")
    suspend fun deleteAllRecurring(): Int


    @Query("SELECT * FROM recurring_transactions WHERE isActive = 1 ORDER BY nextOccurrence ASC")
    fun getActiveRecurring(): Flow<List<RecurringTransaction>>

    @Query("SELECT * FROM recurring_transactions ORDER BY nextOccurrence ASC")
    fun getAllRecurring(): Flow<List<RecurringTransaction>>

    @Query("SELECT * FROM recurring_transactions ORDER BY nextOccurrence ASC")
    suspend fun getAllRecurringOnce(): List<RecurringTransaction>

    @Query("SELECT * FROM recurring_transactions WHERE nextOccurrence <= :timestamp AND isActive = 1")
    suspend fun getDueRecurring(timestamp: Long): List<RecurringTransaction>
}
