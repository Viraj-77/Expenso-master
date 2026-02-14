package dev.spikeysanju.expensetracker.services.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors
import dev.spikeysanju.expensetracker.services.notifications.NotificationHelper

class BackupWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)
        val backupService = entryPoint.backupService()
        val uri = backupService.createBackup(applicationContext, null)
        if (uri != null) {
            NotificationHelper.notify(
                applicationContext,
                NotificationHelper.CHANNEL_BACKUP,
                "Backup Completed",
                "Backup saved to Downloads.",
                3001
            )
        }
        return Result.success()
    }
}
