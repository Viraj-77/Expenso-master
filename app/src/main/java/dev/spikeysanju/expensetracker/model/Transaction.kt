package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable
import java.text.DateFormat

@Entity(tableName = "all_transactions")
data class Transaction(

    @ColumnInfo(name = "title")
    var title: String,
    @ColumnInfo(name = "amount")
    var amount: Double,
    @ColumnInfo(name = "transactionType")
    var transactionType: String,
    @ColumnInfo(name = "tag")
    var tag: String,
    @ColumnInfo(name = "date")
    var date: String,
    @ColumnInfo(name = "note")
    var note: String,
    @ColumnInfo(name = "createdAt")
    var createdAt: Long =
        System.currentTimeMillis(),
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "merchantName")
    var merchantName: String? = null,
    @ColumnInfo(name = "items")
    var items: String? = null,
    @ColumnInfo(name = "isReceipt")
    var isReceipt: Boolean = false,
    @ColumnInfo(name = "receiptImagePath")
    var receiptImagePath: String? = null,
    @ColumnInfo(name = "hasMultipleCategories")
    var hasMultipleCategories: Boolean = false,
    @ColumnInfo(name = "walletId")
    var walletId: Int = 0,
    @ColumnInfo(name = "transactionDate")
    var transactionDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "recurringId")
    var recurringId: Int? = null,
    @ColumnInfo(name = "billId")
    var billId: Int? = null
) : Serializable {
    val createdAtDateFormat: String
        get() = DateFormat.getDateTimeInstance()
            .format(createdAt) // Date Format: Jan 11, 2021, 11:30 AM
}
