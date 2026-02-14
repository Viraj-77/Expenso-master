package dev.spikeysanju.expensetracker.repo

import dev.spikeysanju.expensetracker.data.local.WalletDao
import dev.spikeysanju.expensetracker.model.Wallet
import dev.spikeysanju.expensetracker.model.WalletTransfer
import javax.inject.Inject

class WalletRepository @Inject constructor(private val walletDao: WalletDao) {

    suspend fun insert(wallet: Wallet) = walletDao.insertWallet(wallet)
    suspend fun insertAll(wallets: List<Wallet>) = walletDao.insertWallets(wallets)
    suspend fun deleteAll() = walletDao.deleteAllWallets()

    suspend fun update(wallet: Wallet) = walletDao.updateWallet(wallet)
    suspend fun delete(wallet: Wallet) = walletDao.deleteWallet(wallet)

    fun getActiveWallets() = walletDao.getActiveWallets()
    fun getAllWallets() = walletDao.getAllWallets()
    suspend fun getAllOnce() = walletDao.getAllWalletsOnce()
    fun getById(id: Int) = walletDao.getWalletById(id)

    suspend fun setDefaultWallet(walletId: Int) {
        walletDao.clearDefault()
        walletDao.setDefaultWallet(walletId)
    }

    suspend fun getDefaultWallet() = walletDao.getDefaultWallet()

    suspend fun updateBalance(id: Int, balance: Double) = walletDao.updateBalance(id, balance)

    suspend fun insertTransfer(transfer: WalletTransfer) = walletDao.insertTransfer(transfer)
    fun getTransfers() = walletDao.getAllTransfers()
    suspend fun getAllTransfersOnce() = walletDao.getAllTransfersOnce()
}
