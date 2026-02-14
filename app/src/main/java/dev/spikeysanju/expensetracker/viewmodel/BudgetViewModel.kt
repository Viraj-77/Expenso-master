package dev.spikeysanju.expensetracker.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.spikeysanju.expensetracker.model.Budget
import dev.spikeysanju.expensetracker.model.BudgetStatus
import dev.spikeysanju.expensetracker.repo.BudgetRepository
import dev.spikeysanju.expensetracker.repo.TransactionRepo
import dev.spikeysanju.expensetracker.services.notifications.NotificationHelper
import dev.spikeysanju.expensetracker.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val transactionRepo: TransactionRepo
) : ViewModel() {

    private val _budgetStatuses = MutableStateFlow<List<BudgetStatus>>(emptyList())
    val budgetStatuses: StateFlow<List<BudgetStatus>> = _budgetStatuses.asStateFlow()

    init {
        refreshStatuses()
    }

    fun refreshStatuses() = viewModelScope.launch {
        val budgets = budgetRepository.getAllBudgets().first()
        val (start, end) = DateUtils.monthStartEnd()
        val statuses = budgets.map { budget ->
            val spent = if (budget.type == "Overall") {
                transactionRepo.getTotalExpenseForPeriod(start, end)
            } else {
                transactionRepo.getCategoryExpenseForPeriod(budget.category ?: "", start, end)
            }
            val progress = if (budget.amount > 0) spent / budget.amount else 0.0
            val statusColor = when {
                progress >= 0.9 -> "red"
                progress >= 0.7 -> "yellow"
                else -> "green"
            }
            BudgetStatus(budget, spent, progress, statusColor)
        }
        _budgetStatuses.value = statuses
    }

    fun addBudget(budget: Budget) = viewModelScope.launch {
        budgetRepository.insert(budget)
        refreshStatuses()
    }

    fun updateBudget(budget: Budget) = viewModelScope.launch {
        budgetRepository.update(budget)
        refreshStatuses()
    }

    fun deleteBudget(budget: Budget) = viewModelScope.launch {
        budgetRepository.delete(budget)
        refreshStatuses()
    }

    fun checkAndNotify(context: Context) = viewModelScope.launch {
        val budgets = budgetRepository.getAllBudgets().first()
        val (start, end) = DateUtils.monthStartEnd()
        val period = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(start)
        budgets.forEach { budget ->
            val spent = if (budget.type == "Overall") {
                transactionRepo.getTotalExpenseForPeriod(start, end)
            } else {
                transactionRepo.getCategoryExpenseForPeriod(budget.category ?: "", start, end)
            }
            val progress = if (budget.amount > 0) spent / budget.amount else 0.0
            val level = when {
                progress >= 0.9 -> 90
                progress >= 0.7 -> 70
                else -> 0
            }
            val shouldNotify = level > 0 && (budget.lastNotifiedLevel < level || budget.lastNotifiedPeriod != period)
            if (shouldNotify) {
                val title = "Budget Alert"
                val name = if (budget.type == "Overall") "Overall" else budget.category ?: budget.name
                val message = when {
                    spent > budget.amount -> "$name budget exceeded. Spent ${"%.2f".format(spent)}"
                    level == 90 -> "$name budget is over 90% used."
                    else -> "$name budget is over 70% used."
                }
                NotificationHelper.notify(context, NotificationHelper.CHANNEL_BUDGETS, title, message, budget.id)
                budgetRepository.update(budget.copy(lastNotifiedLevel = level, lastNotifiedPeriod = period))
            }
        }
        refreshStatuses()
    }
}
