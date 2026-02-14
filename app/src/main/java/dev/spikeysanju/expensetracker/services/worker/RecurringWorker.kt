package dev.spikeysanju.expensetracker.services.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.services.notifications.NotificationHelper
import dev.spikeysanju.expensetracker.utils.DateUtils
import dev.spikeysanju.expensetracker.utils.RecurringUtils
import kotlinx.coroutines.flow.first
import dagger.hilt.android.EntryPointAccessors

class RecurringWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)
        val recurringRepo = entryPoint.recurringRepository()
        val transactionRepo = entryPoint.transactionRepo()
        val walletRepo = entryPoint.walletRepository()

        val due = recurringRepo.getDueRecurring(System.currentTimeMillis())
        due.forEach { item ->
            val transaction = Transaction(
                title = item.title,
                amount = item.amount,
                transactionType = item.transactionType,
                tag = item.tag,
                date = DateUtils.formatDate(item.nextOccurrence),
                note = item.note,
                merchantName = item.merchantName,
                walletId = item.walletId,
                transactionDate = item.nextOccurrence,
                recurringId = item.id
            )
            transactionRepo.insert(transaction)

            val adjustment = if (item.transactionType == "Expense") -item.amount else item.amount
            walletRepo.updateBalance(item.walletId, walletRepo.getById(item.walletId).first().balance + adjustment)

            val next = RecurringUtils.nextOccurrence(item.nextOccurrence, item.intervalCount, item.intervalUnit)
            val isActive = item.endDate?.let { next <= it } ?: true
            recurringRepo.update(item.copy(nextOccurrence = next, lastGeneratedAt = System.currentTimeMillis(), isActive = isActive))
        }

        if (due.isNotEmpty()) {
            NotificationHelper.notify(
                applicationContext,
                NotificationHelper.CHANNEL_RECURRING,
                "Recurring Transactions",
                "${due.size} recurring transaction(s) added.",
                1001
            )
        }

        return Result.success()
    }
}
