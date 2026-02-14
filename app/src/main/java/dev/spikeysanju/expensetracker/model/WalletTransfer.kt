package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "wallet_transfers")
data class WalletTransfer(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "fromWalletId")
    var fromWalletId: Int,
    @ColumnInfo(name = "toWalletId")
    var toWalletId: Int,
    @ColumnInfo(name = "amount")
    var amount: Double,
    @ColumnInfo(name = "note")
    var note: String? = null,
    @ColumnInfo(name = "createdAt")
    var createdAt: Long = System.currentTimeMillis()
) : Serializable
