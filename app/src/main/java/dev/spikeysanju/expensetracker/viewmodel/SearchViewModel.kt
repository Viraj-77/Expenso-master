package dev.spikeysanju.expensetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.repo.SavedSearchRepository
import dev.spikeysanju.expensetracker.repo.TransactionRepo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val transactionRepo: TransactionRepo,
    private val savedSearchRepository: SavedSearchRepository
) : ViewModel() {

    private val _results = MutableStateFlow<List<Transaction>>(emptyList())
    val results: StateFlow<List<Transaction>> = _results.asStateFlow()

    fun search(
        query: String?,
        startDate: Long?,
        endDate: Long?,
        minAmount: Double?,
        maxAmount: Double?,
        transactionType: String?,
        categories: List<String>,
        walletIds: List<Int>,
        sortOrder: String
    ) = viewModelScope.launch {
        _results.value = transactionRepo.search(
            query, startDate, endDate, minAmount, maxAmount,
            transactionType, categories, walletIds, sortOrder
        )
    }

    fun saveSearch(search: dev.spikeysanju.expensetracker.model.SavedSearch) = viewModelScope.launch {
        savedSearchRepository.insert(search)
    }
}
