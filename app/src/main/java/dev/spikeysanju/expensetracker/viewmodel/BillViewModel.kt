package dev.spikeysanju.expensetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.spikeysanju.expensetracker.model.Bill
import dev.spikeysanju.expensetracker.model.BillPayment
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.repo.BillRepository
import dev.spikeysanju.expensetracker.repo.TransactionRepo
import dev.spikeysanju.expensetracker.repo.WalletRepository
import dev.spikeysanju.expensetracker.utils.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@HiltViewModel
class BillViewModel @Inject constructor(
    private val billRepository: BillRepository,
    private val transactionRepo: TransactionRepo,
    private val walletRepository: WalletRepository
) : ViewModel() {

    val bills: StateFlow<List<Bill>> = billRepository.getActiveBills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addBill(bill: Bill) = viewModelScope.launch {
        billRepository.insert(bill)
    }

    fun updateBill(bill: Bill) = viewModelScope.launch {
        billRepository.update(bill)
    }

    fun deleteBill(bill: Bill) = viewModelScope.launch {
        billRepository.delete(bill)
    }

    fun markPaid(bill: Bill, note: String?) = viewModelScope.launch {
        val payment = BillPayment(billId = bill.id, amount = bill.amount, paidAt = System.currentTimeMillis(), note = note)
        billRepository.insertPayment(payment)

        val transaction = Transaction(
            title = bill.name,
            amount = bill.amount,
            transactionType = "Expense",
            tag = bill.category,
            date = DateUtils.formatDate(System.currentTimeMillis()),
            note = note ?: "Bill payment",
            walletId = bill.walletId,
            transactionDate = System.currentTimeMillis(),
            billId = bill.id
        )
        transactionRepo.insert(transaction)

        val wallet = walletRepository.getAllOnce().firstOrNull { it.id == bill.walletId }
        if (wallet != null) {
            walletRepository.updateBalance(wallet.id, wallet.balance - bill.amount)
        }

        if (bill.isRecurring && bill.recurrenceInterval != null) {
            val nextDue = when (bill.recurrenceInterval) {
                "Monthly" -> bill.dueDate + (1000L * 60 * 60 * 24 * 30)
                "Quarterly" -> bill.dueDate + (1000L * 60 * 60 * 24 * 90)
                "Yearly" -> bill.dueDate + (1000L * 60 * 60 * 24 * 365)
                else -> bill.dueDate
            }
            billRepository.update(bill.copy(dueDate = nextDue))
        } else {
            billRepository.update(bill.copy(isActive = false))
        }
    }
}
