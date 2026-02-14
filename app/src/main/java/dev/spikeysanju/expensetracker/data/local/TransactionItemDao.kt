package dev.spikeysanju.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.spikeysanju.expensetracker.model.TransactionItem
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionItemDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TransactionItem>)

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId ORDER BY id ASC")
    fun getItemsForTransaction(transactionId: Int): Flow<List<TransactionItem>>

    @Query("DELETE FROM transaction_items WHERE transactionId = :transactionId")
    suspend fun deleteByTransactionId(transactionId: Int)
}
