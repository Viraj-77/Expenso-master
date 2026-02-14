package dev.spikeysanju.expensetracker.model

data class BudgetStatus(
    val budget: Budget,
    val spent: Double,
    val progress: Double,
    val statusColor: String
)
