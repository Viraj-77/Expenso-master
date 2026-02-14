package dev.spikeysanju.expensetracker.model

data class BackupData(
    val version: Int = 1,
    val createdAt: Long,
    val transactions: List<Transaction>,
    val budgets: List<Budget>,
    val wallets: List<Wallet>,
    val walletTransfers: List<WalletTransfer>,
    val recurring: List<RecurringTransaction>,
    val bills: List<Bill>,
    val billPayments: List<BillPayment>,
    val savedSearches: List<SavedSearch>,
    val users: List<User>
)
