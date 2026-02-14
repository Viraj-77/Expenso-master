package dev.spikeysanju.expensetracker.repo

import android.graphics.Bitmap
import androidx.room.withTransaction
import dev.spikeysanju.expensetracker.data.local.AppDatabase
import dev.spikeysanju.expensetracker.data.local.TransactionDao
import dev.spikeysanju.expensetracker.data.local.TransactionItemDao
import dev.spikeysanju.expensetracker.ml.CategorizedReceiptItem
import dev.spikeysanju.expensetracker.ml.ItemCategorizer
import dev.spikeysanju.expensetracker.ml.ReceiptParseResult
import dev.spikeysanju.expensetracker.ml.ReceiptParser
import dev.spikeysanju.expensetracker.model.CategoryBreakdown
import dev.spikeysanju.expensetracker.model.CategoryTotal
import dev.spikeysanju.expensetracker.model.ReceiptInsights
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.model.TransactionItem
import dev.spikeysanju.expensetracker.model.TransactionWithItems
import dev.spikeysanju.expensetracker.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ReceiptRepository @Inject constructor(
    private val database: AppDatabase,
    private val receiptParser: ReceiptParser,
    private val itemCategorizer: ItemCategorizer,
    private val transactionDao: TransactionDao,
    private val transactionItemDao: TransactionItemDao
) {

    suspend fun parseReceipt(imageBitmap: Bitmap): Result<ReceiptDraft> = withContext(Dispatchers.IO) {
        runCatching {
            val parseResult = receiptParser.parseReceipt(imageBitmap)
            val categorizedItems = itemCategorizer.categorizeItems(parseResult.items)
            val total = if (parseResult.totalAmount > 0.0) {
                parseResult.totalAmount
            } else {
                categorizedItems.sumOf { it.totalPrice }
            }
            val categoryTotals = categorizedItems
                .groupBy { it.categoryName }
                .mapValues { (_, values) -> values.sumOf { it.totalPrice } }
            val primaryCategory = categoryTotals.maxByOrNull { it.value }?.key ?: "Shopping"

            ReceiptDraft(
                merchantName = parseResult.merchantName ?: "Receipt",
                receiptDate = parseResult.date,
                rawText = parseResult.rawText,
                totalAmount = total,
                items = categorizedItems,
                primaryCategory = primaryCategory,
                hasMultipleCategories = categoryTotals.keys.size > 1
            )
        }
    }

    suspend fun saveReceiptDraft(
        draft: ReceiptDraft,
        imagePath: String?,
        walletId: Int
    ): Result<TransactionWithItems> = withContext(Dispatchers.IO) {
        runCatching {
            database.withTransaction {
                val transaction = Transaction(
                    title = draft.merchantName,
                    amount = draft.totalAmount,
                    transactionType = "Expense",
                    tag = draft.primaryCategory,
                    date = DateUtils.formatDate(draft.receiptDate),
                    note = "Scanned receipt with ${draft.items.size} items",
                    merchantName = draft.merchantName,
                    items = draft.rawText,
                    isReceipt = true,
                    receiptImagePath = imagePath,
                    hasMultipleCategories = draft.hasMultipleCategories,
                    walletId = walletId,
                    transactionDate = draft.receiptDate
                )

                val transactionId = transactionDao.insertTransaction(transaction).toInt()
                val items = draft.items.map { item ->
                    TransactionItem(
                        transactionId = transactionId,
                        itemName = item.name,
                        quantity = item.quantity,
                        unitPrice = item.unitPrice,
                        totalPrice = item.totalPrice,
                        categoryId = item.categoryId,
                        categoryName = item.categoryName,
                        confidence = item.confidence
                    )
                }
                transactionItemDao.insertAll(items)

                TransactionWithItems(
                    transaction = transaction.copy(id = transactionId),
                    items = items
                )
            }
        }
    }

    fun getTransactionWithItems(transactionId: Int): Flow<TransactionWithItems> {
        return transactionDao.getTransactionWithItems(transactionId)
    }

    suspend fun getCategoryBreakdown(transactionId: Int): List<CategoryBreakdown> {
        return transactionDao.getCategoryBreakdown(transactionId)
    }

    suspend fun getCategorySummaryForPeriod(startDate: Long, endDate: Long): List<CategoryTotal> {
        val receiptTotals = transactionDao.getReceiptCategorySummaryForPeriod(startDate, endDate)
        val regularTotals = transactionDao.getRegularCategorySummaryForPeriod(startDate, endDate)

        val combined = mutableMapOf<String, Double>()
        receiptTotals.forEach { item -> combined[item.categoryName] = (combined[item.categoryName] ?: 0.0) + item.total }
        regularTotals.forEach { item -> combined[item.categoryName] = (combined[item.categoryName] ?: 0.0) + item.total }

        return combined.entries
            .sortedByDescending { it.value }
            .map { (category, total) -> CategoryTotal(categoryName = category, total = total) }
    }

    suspend fun getReceiptInsights(startDate: Long, endDate: Long): ReceiptInsights {
        return ReceiptInsights(
            receiptsScanned = transactionDao.getReceiptCountForPeriod(startDate, endDate),
            mostCommonMerchant = transactionDao.getMostCommonReceiptMerchant(startDate, endDate) ?: "N/A",
            averageItemsPerReceipt = transactionDao.getAverageItemsPerReceipt(startDate, endDate) ?: 0.0,
            multiCategoryReceipts = transactionDao.getMultiCategoryReceiptCount(startDate, endDate)
        )
    }
}

data class ReceiptDraft(
    val merchantName: String,
    val receiptDate: Long,
    val rawText: String,
    val totalAmount: Double,
    val items: List<CategorizedReceiptItem>,
    val primaryCategory: String,
    val hasMultipleCategories: Boolean
)
