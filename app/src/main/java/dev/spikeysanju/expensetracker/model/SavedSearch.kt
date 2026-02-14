package dev.spikeysanju.expensetracker.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "saved_searches")
data class SavedSearch(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    var id: Int = 0,
    @ColumnInfo(name = "name")
    var name: String,
    @ColumnInfo(name = "query")
    var query: String? = null,
    @ColumnInfo(name = "startDate")
    var startDate: Long? = null,
    @ColumnInfo(name = "endDate")
    var endDate: Long? = null,
    @ColumnInfo(name = "minAmount")
    var minAmount: Double? = null,
    @ColumnInfo(name = "maxAmount")
    var maxAmount: Double? = null,
    @ColumnInfo(name = "categories")
    var categories: String? = null,
    @ColumnInfo(name = "walletIds")
    var walletIds: String? = null,
    @ColumnInfo(name = "transactionType")
    var transactionType: String? = null,
    @ColumnInfo(name = "sortOrder")
    var sortOrder: String = "date_desc",
    @ColumnInfo(name = "createdAt")
    var createdAt: Long = System.currentTimeMillis()
) : Serializable
