package dev.spikeysanju.expensetracker.model

data class CategoryBreakdown(
    val categoryId: Int,
    val categoryName: String,
    val totalAmount: Double,
    val itemsCount: Int
)
