package dev.spikeysanju.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.spikeysanju.expensetracker.model.Bill
import dev.spikeysanju.expensetracker.model.BillPayment
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: Bill): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBills(bills: List<Bill>): List<Long>


    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateBill(bill: Bill): Int

    @Delete
    suspend fun deleteBill(bill: Bill): Int
    @Query("DELETE FROM bills")
    suspend fun deleteAllBills(): Int


    @Query("SELECT * FROM bills WHERE isActive = 1 ORDER BY dueDate ASC")
    fun getActiveBills(): Flow<List<Bill>>

    @Query("SELECT * FROM bills ORDER BY dueDate ASC")
    fun getAllBills(): Flow<List<Bill>>

    @Query("SELECT * FROM bills ORDER BY dueDate ASC")
    suspend fun getAllBillsOnce(): List<Bill>

    @Query("SELECT * FROM bills WHERE dueDate <= :timestamp AND isActive = 1")
    suspend fun getDueBills(timestamp: Long): List<Bill>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: BillPayment): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<BillPayment>): List<Long>


    @Query("SELECT * FROM bill_payments WHERE billId = :billId ORDER BY paidAt DESC")
    fun getPaymentsForBill(billId: Int): Flow<List<BillPayment>>
}
