package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "bill_payments")
data class BillPayment(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "billId")
    var billId: Int,
    @ColumnInfo(name = "amount")
    var amount: Double,
    @ColumnInfo(name = "paidAt")
    var paidAt: Long,
    @ColumnInfo(name = "note")
    var note: String? = null
) : Serializable
