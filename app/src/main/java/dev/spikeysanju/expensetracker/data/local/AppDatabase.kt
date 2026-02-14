package dev.spikeysanju.expensetracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.spikeysanju.expensetracker.model.Bill
import dev.spikeysanju.expensetracker.model.BillPayment
import dev.spikeysanju.expensetracker.model.Budget
import dev.spikeysanju.expensetracker.model.RecurringTransaction
import dev.spikeysanju.expensetracker.model.SavedSearch
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.model.TransactionItem
import dev.spikeysanju.expensetracker.model.User
import dev.spikeysanju.expensetracker.model.Wallet
import dev.spikeysanju.expensetracker.model.WalletTransfer

@Database(
    entities = [
        Transaction::class,
        User::class,
        Wallet::class,
        WalletTransfer::class,
        Budget::class,
        RecurringTransaction::class,
        Bill::class,
        BillPayment::class,
        SavedSearch::class,
        TransactionItem::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun getTransactionDao(): TransactionDao
    abstract fun getUserDao(): UserDao
    abstract fun getWalletDao(): WalletDao
    abstract fun getBudgetDao(): BudgetDao
    abstract fun getRecurringTransactionDao(): RecurringTransactionDao
    abstract fun getBillDao(): BillDao
    abstract fun getSavedSearchDao(): SavedSearchDao
    abstract fun getTransactionItemDao(): TransactionItemDao

    companion object {
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE all_transactions ADD COLUMN isReceipt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE all_transactions ADD COLUMN receiptImagePath TEXT")
                db.execSQL("ALTER TABLE all_transactions ADD COLUMN hasMultipleCategories INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transaction_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        transactionId INTEGER NOT NULL,
                        itemName TEXT NOT NULL,
                        quantity INTEGER NOT NULL,
                        unitPrice REAL NOT NULL,
                        totalPrice REAL NOT NULL,
                        categoryId INTEGER NOT NULL,
                        categoryName TEXT NOT NULL,
                        confidence REAL NOT NULL,
                        FOREIGN KEY(transactionId) REFERENCES all_transactions(id) ON DELETE CASCADE
                    )
                    """
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_transaction_items_transactionId ON transaction_items(transactionId)"
                )
            }
        }
    }
}
