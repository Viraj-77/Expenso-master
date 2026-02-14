package dev.spikeysanju.expensetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.spikeysanju.expensetracker.model.RecurringTransaction
import dev.spikeysanju.expensetracker.repo.RecurringRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val recurringRepository: RecurringRepository
) : ViewModel() {

    val recurringItems: StateFlow<List<RecurringTransaction>> =
        recurringRepository.getAllRecurring().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addRecurring(item: RecurringTransaction) = viewModelScope.launch {
        recurringRepository.insert(item)
    }

    fun updateRecurring(item: RecurringTransaction) = viewModelScope.launch {
        recurringRepository.update(item)
    }

    fun deleteRecurring(item: RecurringTransaction) = viewModelScope.launch {
        recurringRepository.delete(item)
    }
}
