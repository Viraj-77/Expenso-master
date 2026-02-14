package dev.spikeysanju.expensetracker.model

data class ReceiptInsights(
    val receiptsScanned: Int,
    val mostCommonMerchant: String,
    val averageItemsPerReceipt: Double,
    val multiCategoryReceipts: Int
)
