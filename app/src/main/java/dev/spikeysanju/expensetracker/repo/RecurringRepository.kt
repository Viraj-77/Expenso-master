package dev.spikeysanju.expensetracker.repo

import dev.spikeysanju.expensetracker.data.local.RecurringTransactionDao
import dev.spikeysanju.expensetracker.model.RecurringTransaction
import javax.inject.Inject

class RecurringRepository @Inject constructor(
    private val recurringDao: RecurringTransactionDao
) {
    suspend fun insert(recurring: RecurringTransaction) = recurringDao.insertRecurring(recurring)
    suspend fun insertAll(items: List<RecurringTransaction>) = recurringDao.insertRecurringList(items)
    suspend fun deleteAll() = recurringDao.deleteAllRecurring()

    suspend fun update(recurring: RecurringTransaction) = recurringDao.updateRecurring(recurring)
    suspend fun delete(recurring: RecurringTransaction) = recurringDao.deleteRecurring(recurring)
    fun getActiveRecurring() = recurringDao.getActiveRecurring()
    fun getAllRecurring() = recurringDao.getAllRecurring()
    suspend fun getAllOnce() = recurringDao.getAllRecurringOnce()
    suspend fun getDueRecurring(timestamp: Long) = recurringDao.getDueRecurring(timestamp)
}
