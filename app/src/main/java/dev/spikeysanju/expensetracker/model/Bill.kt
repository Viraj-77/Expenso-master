package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "name")
    var name: String,
    @ColumnInfo(name = "amount")
    var amount: Double,
    @ColumnInfo(name = "dueDate")
    var dueDate: Long,
    @ColumnInfo(name = "category")
    var category: String,
    @ColumnInfo(name = "walletId")
    var walletId: Int,
    @ColumnInfo(name = "reminderDays")
    var reminderDays: String = "1,3,7",
    @ColumnInfo(name = "isRecurring")
    var isRecurring: Boolean = false,
    @ColumnInfo(name = "recurrenceInterval")
    var recurrenceInterval: String? = null, // Monthly, Quarterly, Yearly
    @ColumnInfo(name = "nextDueDate")
    var nextDueDate: Long? = null,
    @ColumnInfo(name = "isActive")
    var isActive: Boolean = true,
    @ColumnInfo(name = "createdAt")
    var createdAt: Long = System.currentTimeMillis()
) : Serializable
