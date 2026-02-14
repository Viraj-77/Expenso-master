package dev.spikeysanju.expensetracker.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.spikeysanju.expensetracker.data.local.datastore.UserPreferences
import dev.spikeysanju.expensetracker.model.Wallet
import dev.spikeysanju.expensetracker.model.WalletTransfer
import dev.spikeysanju.expensetracker.repo.UserRepository
import dev.spikeysanju.expensetracker.repo.WalletRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    private val userRepository: UserRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    val wallets: StateFlow<List<Wallet>> = walletRepository.getActiveWallets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            ensureDefaultWallet()
        }
    }

    private suspend fun ensureDefaultWallet() {
        val existing = walletRepository.getAllOnce()
        if (existing.isNotEmpty()) return

        val userId = userPreferences.userId.first()
        val balance = if (userId != null) {
            userRepository.getUserById(userId)?.walletBalance ?: 0.0
        } else {
            0.0
        }

        walletRepository.insert(
            Wallet(
                name = "Cash",
                type = "Cash",
                balance = balance,
                isDefault = true
            )
        )
    }

    fun addWallet(wallet: Wallet) = viewModelScope.launch {
        val id = walletRepository.insert(wallet).toInt()
        if (wallet.isDefault) {
            walletRepository.setDefaultWallet(id)
        }
    }

    fun updateWallet(wallet: Wallet) = viewModelScope.launch {
        walletRepository.update(wallet)
    }

    fun archiveWallet(wallet: Wallet) = viewModelScope.launch {
        walletRepository.update(wallet.copy(isArchived = true, isDefault = false))
    }

    fun setDefault(walletId: Int) = viewModelScope.launch {
        walletRepository.setDefaultWallet(walletId)
    }

    fun transfer(fromWallet: Wallet, toWallet: Wallet, amount: Double, note: String?) = viewModelScope.launch {
        if (amount <= 0) return@launch
        if (fromWallet.id == toWallet.id) return@launch

        val fromNew = fromWallet.balance - amount
        val toNew = toWallet.balance + amount
        walletRepository.updateBalance(fromWallet.id, fromNew)
        walletRepository.updateBalance(toWallet.id, toNew)
        walletRepository.insertTransfer(
            WalletTransfer(
                fromWalletId = fromWallet.id,
                toWalletId = toWallet.id,
                amount = amount,
                note = note
            )
        )
    }

    suspend fun adjustBalance(walletId: Int, amount: Double) {
        val wallet = walletRepository.getById(walletId).first()
        walletRepository.updateBalance(wallet.id, wallet.balance + amount)
    }

    suspend fun getDefaultWalletId(): Int? {
        return walletRepository.getDefaultWallet()?.id
    }
}
