package dev.spikeysanju.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.spikeysanju.expensetracker.model.Wallet
import dev.spikeysanju.expensetracker.model.WalletTransfer
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallet(wallet: Wallet): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWallets(wallets: List<Wallet>): List<Long>


    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateWallet(wallet: Wallet): Int

    @Delete
    suspend fun deleteWallet(wallet: Wallet): Int
    @Query("DELETE FROM wallets")
    suspend fun deleteAllWallets(): Int


    @Query("SELECT * FROM wallets WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getActiveWallets(): Flow<List<Wallet>>

    @Query("SELECT * FROM wallets ORDER BY createdAt DESC")
    fun getAllWallets(): Flow<List<Wallet>>

    @Query("SELECT * FROM wallets ORDER BY createdAt DESC")
    suspend fun getAllWalletsOnce(): List<Wallet>

    @Query("SELECT * FROM wallets WHERE id = :id")
    fun getWalletById(id: Int): Flow<Wallet>

    @Query("SELECT * FROM wallets WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultWallet(): Wallet?

    @Query("UPDATE wallets SET isDefault = 0")
    suspend fun clearDefault()

    @Query("UPDATE wallets SET isDefault = CASE WHEN id = :walletId THEN 1 ELSE 0 END")
    suspend fun setDefaultWallet(walletId: Int)

    @Query("UPDATE wallets SET balance = :balance WHERE id = :id")
    suspend fun updateBalance(id: Int, balance: Double)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransfer(transfer: WalletTransfer): Long

    @Query("SELECT * FROM wallet_transfers ORDER BY createdAt DESC")
    fun getAllTransfers(): Flow<List<WalletTransfer>>

    @Query("SELECT * FROM wallet_transfers ORDER BY createdAt DESC")
    suspend fun getAllTransfersOnce(): List<WalletTransfer>
}
