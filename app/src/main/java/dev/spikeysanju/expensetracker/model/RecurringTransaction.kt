package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "recurring_transactions")
data class RecurringTransaction(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "title")
    var title: String,
    @ColumnInfo(name = "amount")
    var amount: Double,
    @ColumnInfo(name = "transactionType")
    var transactionType: String,
    @ColumnInfo(name = "tag")
    var tag: String,
    @ColumnInfo(name = "note")
    var note: String,
    @ColumnInfo(name = "merchantName")
    var merchantName: String? = null,
    @ColumnInfo(name = "walletId")
    var walletId: Int,
    @ColumnInfo(name = "frequency")
    var frequency: String, // Daily, Weekly, Monthly, Yearly, Custom
    @ColumnInfo(name = "intervalCount")
    var intervalCount: Int = 1,
    @ColumnInfo(name = "intervalUnit")
    var intervalUnit: String = "Days", // Days, Weeks, Months, Years
    @ColumnInfo(name = "startDate")
    var startDate: Long,
    @ColumnInfo(name = "endDate")
    var endDate: Long? = null,
    @ColumnInfo(name = "nextOccurrence")
    var nextOccurrence: Long,
    @ColumnInfo(name = "lastGeneratedAt")
    var lastGeneratedAt: Long? = null,
    @ColumnInfo(name = "isActive")
    var isActive: Boolean = true,
    @ColumnInfo(name = "createdAt")
    var createdAt: Long = System.currentTimeMillis()
) : Serializable
