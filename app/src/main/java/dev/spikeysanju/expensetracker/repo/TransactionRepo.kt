package dev.spikeysanju.expensetracker.repo

import dev.spikeysanju.expensetracker.data.local.TransactionDao
import dev.spikeysanju.expensetracker.model.CategoryTotal
import dev.spikeysanju.expensetracker.model.ReceiptInsights
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.model.TransactionWithItems
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class TransactionRepo @Inject constructor(
    private val transactionDao: TransactionDao,
    private val receiptRepository: ReceiptRepository
) {

    // insert transaction
    suspend fun insert(transaction: Transaction) = transactionDao.insertTransaction(
        transaction
    )

    suspend fun insertAll(transactions: List<Transaction>) = transactionDao.insertTransactions(transactions)

    suspend fun deleteAll() = transactionDao.deleteAllTransactions()

    // update transaction
    suspend fun update(transaction: Transaction) = transactionDao.updateTransaction(
        transaction
    )

    // delete transaction
    suspend fun delete(transaction: Transaction) = transactionDao.deleteTransaction(
        transaction
    )

    // get all transaction
    fun getAllTransactions() = transactionDao.getAllTransactions()

    // get single transaction type - Expense or Income or else overall
    fun getAllSingleTransaction(transactionType: String) = if (transactionType == "Overall") {
        getAllTransactions()
    } else {
        transactionDao.getAllSingleTransaction(transactionType)
    }

    // get transaction by ID
    fun getByID(id: Int) = transactionDao.getTransactionByID(id)
    fun getWithItems(id: Int): Flow<TransactionWithItems> = transactionDao.getTransactionWithItems(id)

    // delete transaction by ID
    suspend fun deleteByID(id: Int) = transactionDao.deleteTransactionByID(id)

    suspend fun search(
        query: String?,
        startDate: Long?,
        endDate: Long?,
        minAmount: Double?,
        maxAmount: Double?,
        transactionType: String?,
        categories: List<String>,
        walletIds: List<Int>,
        sortOrder: String
    ): List<Transaction> {
        val useCategories = if (categories.isEmpty()) 0 else 1
        val useWallets = if (walletIds.isEmpty()) 0 else 1
        val categoriesSafe = if (categories.isEmpty()) listOf("") else categories
        val walletsSafe = if (walletIds.isEmpty()) listOf(-1) else walletIds
        return when (sortOrder) {
            "date_asc" -> transactionDao.searchTransactionsDateAsc(
                query, startDate, endDate, minAmount, maxAmount,
                transactionType, useCategories, categoriesSafe, useWallets, walletsSafe
            )
            "amount_asc" -> transactionDao.searchTransactionsAmountAsc(
                query, startDate, endDate, minAmount, maxAmount,
                transactionType, useCategories, categoriesSafe, useWallets, walletsSafe
            )
            "amount_desc" -> transactionDao.searchTransactionsAmountDesc(
                query, startDate, endDate, minAmount, maxAmount,
                transactionType, useCategories, categoriesSafe, useWallets, walletsSafe
            )
            else -> transactionDao.searchTransactionsDateDesc(
                query, startDate, endDate, minAmount, maxAmount,
                transactionType, useCategories, categoriesSafe, useWallets, walletsSafe
            )
        }
    }

    suspend fun getTotalExpenseForPeriod(startDate: Long, endDate: Long): Double {
        return transactionDao.getTotalExpenseForPeriod(startDate, endDate) ?: 0.0
    }

    suspend fun getCategoryExpenseForPeriod(category: String, startDate: Long, endDate: Long): Double {
        return transactionDao.getCategoryExpenseForPeriod(category, startDate, endDate) ?: 0.0
    }

    suspend fun getCategoryTotalsForPeriod(startDate: Long, endDate: Long): List<CategoryTotal> {
        return receiptRepository.getCategorySummaryForPeriod(startDate, endDate)
    }

    suspend fun getReceiptInsights(startDate: Long, endDate: Long): ReceiptInsights {
        return receiptRepository.getReceiptInsights(startDate, endDate)
    }

    suspend fun getAllOnce() = transactionDao.getAllTransactionsOnce()
}
