package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "name")
    var name: String,
    @ColumnInfo(name = "type")
    var type: String, // Overall or Category
    @ColumnInfo(name = "category")
    var category: String? = null,
    @ColumnInfo(name = "amount")
    var amount: Double,
    @ColumnInfo(name = "isActive")
    var isActive: Boolean = true,
    @ColumnInfo(name = "lastNotifiedLevel")
    var lastNotifiedLevel: Int = 0, // 0, 70, 90
    @ColumnInfo(name = "lastNotifiedPeriod")
    var lastNotifiedPeriod: String? = null,
    @ColumnInfo(name = "createdAt")
    var createdAt: Long = System.currentTimeMillis()
) : Serializable
