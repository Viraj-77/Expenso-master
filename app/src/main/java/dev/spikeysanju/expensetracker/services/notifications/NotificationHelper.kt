package dev.spikeysanju.expensetracker.services.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import dev.spikeysanju.expensetracker.R

object NotificationHelper {

    const val CHANNEL_BUDGETS = "budgets"
    const val CHANNEL_BILLS = "bills"
    const val CHANNEL_RECURRING = "recurring"
    const val CHANNEL_BACKUP = "backup"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(CHANNEL_BUDGETS, "Budget Alerts", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_BILLS, "Bill Reminders", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_RECURRING, "Recurring Transactions", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_BACKUP, "Backups", NotificationManager.IMPORTANCE_LOW)
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun notify(
        context: Context,
        channelId: String,
        title: String,
        message: String,
        notificationId: Int
    ) {
        ensureChannels(context)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, builder.build())
    }
}
