package dev.spikeysanju.expensetracker.services.worker

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.spikeysanju.expensetracker.repo.BillRepository
import dev.spikeysanju.expensetracker.repo.BudgetRepository
import dev.spikeysanju.expensetracker.repo.RecurringRepository
import dev.spikeysanju.expensetracker.repo.TransactionRepo
import dev.spikeysanju.expensetracker.repo.WalletRepository
import dev.spikeysanju.expensetracker.services.backup.BackupService

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerEntryPoint {
    fun recurringRepository(): RecurringRepository
    fun transactionRepo(): TransactionRepo
    fun walletRepository(): WalletRepository
    fun budgetRepository(): BudgetRepository
    fun billRepository(): BillRepository
    fun backupService(): BackupService
}
