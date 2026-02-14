package dev.spikeysanju.expensetracker.services.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors
import dev.spikeysanju.expensetracker.services.notifications.NotificationHelper
import java.util.concurrent.TimeUnit

class BillReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)
        val billRepo = entryPoint.billRepository()

        val now = System.currentTimeMillis()
        val bills = billRepo.getAllOnce()
        bills.filter { it.isActive }.forEach { bill ->
            val diffDays = TimeUnit.MILLISECONDS.toDays(bill.dueDate - now).toInt()
            val reminderDays = bill.reminderDays.split(",").mapNotNull { it.trim().toIntOrNull() }

            if (diffDays in reminderDays) {
                NotificationHelper.notify(
                    applicationContext,
                    NotificationHelper.CHANNEL_BILLS,
                    "Bill Reminder",
                    "${bill.name} is due in ${diffDays} day(s).",
                    bill.id
                )
            }

            if (diffDays < 0) {
                NotificationHelper.notify(
                    applicationContext,
                    NotificationHelper.CHANNEL_BILLS,
                    "Overdue Bill",
                    "${bill.name} is overdue.",
                    bill.id + 10000
                )
            }
        }

        return Result.success()
    }
}
