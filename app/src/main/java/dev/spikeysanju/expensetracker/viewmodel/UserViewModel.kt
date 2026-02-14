package dev.spikeysanju.expensetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.spikeysanju.expensetracker.data.local.datastore.UserPreferences
import dev.spikeysanju.expensetracker.model.User
import dev.spikeysanju.expensetracker.repo.UserRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    init {
        loadCurrentUser()
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            userPreferences.userId.collect { userId ->
                if (userId != null) {
                    val user = userRepository.getUserById(userId)
                    _currentUser.value = user
                }
            }
        }
    }

    private suspend fun loadUserIfNeeded(): User? {
        val existing = _currentUser.value
        if (existing != null) {
            return existing
        }

        val userId = userPreferences.userId.first() ?: return null
        val user = userRepository.getUserById(userId)
        _currentUser.value = user
        return user
    }

    suspend fun addMoneyToWallet(amount: Double) {
        val user = loadUserIfNeeded() ?: return
        val newBalance = user.walletBalance + amount
        userRepository.updateWalletBalance(user.id, newBalance)
        _currentUser.value = user.copy(walletBalance = newBalance)
    }

    suspend fun deductFromWallet(amount: Double): Boolean {
        val user = loadUserIfNeeded() ?: return false
        val newBalance = user.walletBalance - amount
        userRepository.updateWalletBalance(user.id, newBalance)
        _currentUser.value = user.copy(walletBalance = newBalance)
        return true
    }

    fun refreshUser() {
        viewModelScope.launch {
            val userId = userPreferences.userId.first()
            if (userId != null) {
                val user = userRepository.getUserById(userId)
                _currentUser.value = user
            }
        }
    }
}
