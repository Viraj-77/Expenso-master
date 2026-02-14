package dev.spikeysanju.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction as RoomTransaction
import dev.spikeysanju.expensetracker.model.CategoryBreakdown
import dev.spikeysanju.expensetracker.model.CategoryTotal
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.model.TransactionItem
import dev.spikeysanju.expensetracker.model.TransactionWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    // used to insert new transaction
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<Transaction>): List<Long>


    // used to update existing transaction
    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateTransaction(transaction: Transaction): Int

    // used to delete transaction
    @Delete
    suspend fun deleteTransaction(transaction: Transaction): Int

    // get all saved transaction list
    @Query("SELECT * FROM all_transactions ORDER by createdAt DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM all_transactions ORDER by createdAt DESC")
    suspend fun getAllTransactionsOnce(): List<Transaction>

    // get all income or expense list by transaction type param
    @Query("SELECT * FROM all_transactions WHERE transactionType == :transactionType ORDER by createdAt DESC")
    fun getAllSingleTransaction(transactionType: String): Flow<List<Transaction>>

    // get single transaction by id
    @Query("SELECT * FROM all_transactions WHERE id = :id")
    fun getTransactionByID(id: Int): Flow<Transaction>

    @RoomTransaction
    @Query("SELECT * FROM all_transactions WHERE id = :transactionId")
    fun getTransactionWithItems(transactionId: Int): Flow<TransactionWithItems>

    @Query(
        """
        SELECT categoryId, categoryName, SUM(totalPrice) as totalAmount, COUNT(*) as itemsCount
        FROM transaction_items
        WHERE transactionId = :transactionId
        GROUP BY categoryId, categoryName
        ORDER BY totalAmount DESC
        """
    )
    suspend fun getCategoryBreakdown(transactionId: Int): List<CategoryBreakdown>

    @Query(
        """
        SELECT categoryName, SUM(totalPrice) as total
        FROM transaction_items
        WHERE transactionId IN (
            SELECT id FROM all_transactions
            WHERE transactionDate BETWEEN :startDate AND :endDate AND transactionType = 'Expense'
        )
        GROUP BY categoryName
        """
    )
    suspend fun getReceiptCategorySummaryForPeriod(startDate: Long, endDate: Long): List<CategoryTotal>

    @Query(
        """
        SELECT tag as categoryName, SUM(amount) as total
        FROM all_transactions
        WHERE transactionType = 'Expense' AND isReceipt = 0 AND transactionDate BETWEEN :startDate AND :endDate
        GROUP BY tag
        """
    )
    suspend fun getRegularCategorySummaryForPeriod(startDate: Long, endDate: Long): List<CategoryTotal>

    @Query(
        """
        SELECT COUNT(*)
        FROM all_transactions
        WHERE isReceipt = 1 AND transactionDate BETWEEN :startDate AND :endDate
        """
    )
    suspend fun getReceiptCountForPeriod(startDate: Long, endDate: Long): Int

    @Query(
        """
        SELECT merchantName
        FROM all_transactions
        WHERE isReceipt = 1 AND merchantName IS NOT NULL AND merchantName != ''
        AND transactionDate BETWEEN :startDate AND :endDate
        GROUP BY merchantName
        ORDER BY COUNT(*) DESC
        LIMIT 1
        """
    )
    suspend fun getMostCommonReceiptMerchant(startDate: Long, endDate: Long): String?

    @Query(
        """
        SELECT AVG(item_count)
        FROM (
            SELECT COUNT(*) as item_count
            FROM transaction_items ti
            INNER JOIN all_transactions t ON t.id = ti.transactionId
            WHERE t.transactionDate BETWEEN :startDate AND :endDate
            GROUP BY ti.transactionId
        )
        """
    )
    suspend fun getAverageItemsPerReceipt(startDate: Long, endDate: Long): Double?

    @Query(
        """
        SELECT COUNT(*)
        FROM all_transactions
        WHERE isReceipt = 1 AND hasMultipleCategories = 1
        AND transactionDate BETWEEN :startDate AND :endDate
        """
    )
    suspend fun getMultiCategoryReceiptCount(startDate: Long, endDate: Long): Int

    // delete transaction by id
    @Query("DELETE FROM all_transactions WHERE id = :id")
    suspend fun deleteTransactionByID(id: Int): Int
    @Query("DELETE FROM all_transactions")
    suspend fun deleteAllTransactions(): Int


    @Query(
        """
        SELECT * FROM all_transactions
        WHERE (:query IS NULL OR title LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' OR merchantName LIKE '%' || :query || '%')
        AND (:startDate IS NULL OR transactionDate >= :startDate)
        AND (:endDate IS NULL OR transactionDate <= :endDate)
        AND (:minAmount IS NULL OR amount >= :minAmount)
        AND (:maxAmount IS NULL OR amount <= :maxAmount)
        AND (:transactionType IS NULL OR transactionType = :transactionType)
        AND (:useCategories = 0 OR tag IN (:categories))
        AND (:useWallets = 0 OR walletId IN (:walletIds))
        ORDER BY transactionDate DESC
        """
    )
    suspend fun searchTransactionsDateDesc(
        query: String?,
        startDate: Long?,
        endDate: Long?,
        minAmount: Double?,
        maxAmount: Double?,
        transactionType: String?,
        useCategories: Int,
        categories: List<String>,
        useWallets: Int,
        walletIds: List<Int>
    ): List<Transaction>

    @Query(
        """
        SELECT * FROM all_transactions
        WHERE (:query IS NULL OR title LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' OR merchantName LIKE '%' || :query || '%')
        AND (:startDate IS NULL OR transactionDate >= :startDate)
        AND (:endDate IS NULL OR transactionDate <= :endDate)
        AND (:minAmount IS NULL OR amount >= :minAmount)
        AND (:maxAmount IS NULL OR amount <= :maxAmount)
        AND (:transactionType IS NULL OR transactionType = :transactionType)
        AND (:useCategories = 0 OR tag IN (:categories))
        AND (:useWallets = 0 OR walletId IN (:walletIds))
        ORDER BY transactionDate ASC
        """
    )
    suspend fun searchTransactionsDateAsc(
        query: String?,
        startDate: Long?,
        endDate: Long?,
        minAmount: Double?,
        maxAmount: Double?,
        transactionType: String?,
        useCategories: Int,
        categories: List<String>,
        useWallets: Int,
        walletIds: List<Int>
    ): List<Transaction>

    @Query(
        """
        SELECT * FROM all_transactions
        WHERE (:query IS NULL OR title LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' OR merchantName LIKE '%' || :query || '%')
        AND (:startDate IS NULL OR transactionDate >= :startDate)
        AND (:endDate IS NULL OR transactionDate <= :endDate)
        AND (:minAmount IS NULL OR amount >= :minAmount)
        AND (:maxAmount IS NULL OR amount <= :maxAmount)
        AND (:transactionType IS NULL OR transactionType = :transactionType)
        AND (:useCategories = 0 OR tag IN (:categories))
        AND (:useWallets = 0 OR walletId IN (:walletIds))
        ORDER BY amount ASC
        """
    )
    suspend fun searchTransactionsAmountAsc(
        query: String?,
        startDate: Long?,
        endDate: Long?,
        minAmount: Double?,
        maxAmount: Double?,
        transactionType: String?,
        useCategories: Int,
        categories: List<String>,
        useWallets: Int,
        walletIds: List<Int>
    ): List<Transaction>

    @Query(
        """
        SELECT * FROM all_transactions
        WHERE (:query IS NULL OR title LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%' OR merchantName LIKE '%' || :query || '%')
        AND (:startDate IS NULL OR transactionDate >= :startDate)
        AND (:endDate IS NULL OR transactionDate <= :endDate)
        AND (:minAmount IS NULL OR amount >= :minAmount)
        AND (:maxAmount IS NULL OR amount <= :maxAmount)
        AND (:transactionType IS NULL OR transactionType = :transactionType)
        AND (:useCategories = 0 OR tag IN (:categories))
        AND (:useWallets = 0 OR walletId IN (:walletIds))
        ORDER BY amount DESC
        """
    )
    suspend fun searchTransactionsAmountDesc(
        query: String?,
        startDate: Long?,
        endDate: Long?,
        minAmount: Double?,
        maxAmount: Double?,
        transactionType: String?,
        useCategories: Int,
        categories: List<String>,
        useWallets: Int,
        walletIds: List<Int>
    ): List<Transaction>

    @Query(
        """
        SELECT SUM(amount) FROM all_transactions
        WHERE transactionType = 'Expense' AND transactionDate BETWEEN :startDate AND :endDate
        """
    )
    suspend fun getTotalExpenseForPeriod(startDate: Long, endDate: Long): Double?

    @Query(
        """
        SELECT SUM(amount) FROM all_transactions
        WHERE transactionType = 'Expense' AND tag = :category AND transactionDate BETWEEN :startDate AND :endDate
        """
    )
    suspend fun getCategoryExpenseForPeriod(category: String, startDate: Long, endDate: Long): Double?

    @Query("SELECT * FROM transaction_items WHERE transactionId = :transactionId ORDER BY id ASC")
    suspend fun getItemsForTransaction(transactionId: Int): List<TransactionItem>
}
