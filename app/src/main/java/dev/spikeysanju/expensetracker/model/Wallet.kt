package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "wallets")
data class Wallet(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "name")
    var name: String,
    @ColumnInfo(name = "type")
    var type: String,
    @ColumnInfo(name = "balance")
    var balance: Double,
    @ColumnInfo(name = "color")
    var color: String? = null,
    @ColumnInfo(name = "icon")
    var icon: String? = null,
    @ColumnInfo(name = "isArchived")
    var isArchived: Boolean = false,
    @ColumnInfo(name = "isDefault")
    var isDefault: Boolean = false,
    @ColumnInfo(name = "createdAt")
    var createdAt: Long = System.currentTimeMillis()
) : Serializable
