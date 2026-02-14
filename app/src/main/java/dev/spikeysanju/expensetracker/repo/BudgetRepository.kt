package dev.spikeysanju.expensetracker.repo

import dev.spikeysanju.expensetracker.data.local.BudgetDao
import dev.spikeysanju.expensetracker.model.Budget
import javax.inject.Inject

class BudgetRepository @Inject constructor(private val budgetDao: BudgetDao) {
    suspend fun insert(budget: Budget) = budgetDao.insertBudget(budget)
    suspend fun insertAll(budgets: List<Budget>) = budgetDao.insertBudgets(budgets)
    suspend fun deleteAll() = budgetDao.deleteAllBudgets()

    suspend fun update(budget: Budget) = budgetDao.updateBudget(budget)
    suspend fun delete(budget: Budget) = budgetDao.deleteBudget(budget)
    fun getAllBudgets() = budgetDao.getAllBudgets()
    suspend fun getAllOnce() = budgetDao.getAllBudgetsOnce()
    fun getActiveBudgets() = budgetDao.getActiveBudgets()
    fun getById(id: Int) = budgetDao.getBudgetById(id)
}
