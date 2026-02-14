package dev.spikeysanju.expensetracker.services.backup

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dev.spikeysanju.expensetracker.model.BackupData
import dev.spikeysanju.expensetracker.repo.BillRepository
import dev.spikeysanju.expensetracker.repo.BudgetRepository
import dev.spikeysanju.expensetracker.repo.RecurringRepository
import dev.spikeysanju.expensetracker.repo.SavedSearchRepository
import dev.spikeysanju.expensetracker.repo.TransactionRepo
import dev.spikeysanju.expensetracker.repo.UserRepository
import dev.spikeysanju.expensetracker.repo.WalletRepository
import java.io.OutputStream
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

class BackupService @Inject constructor(
    private val transactionRepo: TransactionRepo,
    private val budgetRepository: BudgetRepository,
    private val walletRepository: WalletRepository,
    private val recurringRepository: RecurringRepository,
    private val billRepository: BillRepository,
    private val savedSearchRepository: SavedSearchRepository,
    private val userRepository: UserRepository
) {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun createBackup(context: Context, password: String? = null): Uri? {
        val data = BackupData(
            createdAt = System.currentTimeMillis(),
            transactions = transactionRepo.getAllOnce(),
            budgets = budgetRepository.getAllOnce(),
            wallets = walletRepository.getAllOnce(),
            walletTransfers = walletRepository.getAllTransfersOnce(),
            recurring = recurringRepository.getAllOnce(),
            bills = billRepository.getAllOnce(),
            billPayments = emptyList(),
            savedSearches = savedSearchRepository.getAllOnce(),
            users = userRepository.getAllUsers()
        )

        val json = gson.toJson(data)
        val encrypted = if (!password.isNullOrBlank()) {
            CryptoUtils.encrypt(json, password)
        } else {
            json
        }

        return writeToDownloads(context, encrypted)
    }

    fun restoreBackup(json: String, password: String? = null): BackupData? {
        val data = if (!password.isNullOrBlank()) {
            CryptoUtils.decrypt(json, password)
        } else {
            json
        }
        return gson.fromJson(data, BackupData::class.java)
    }

    private fun writeToDownloads(context: Context, content: String): Uri? {
        val filename = "expenso_backup_${System.currentTimeMillis()}.json"
        val resolver: ContentResolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, filename)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/")
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { output: OutputStream ->
                output.write(content.toByteArray())
                output.flush()
            }
            return uri
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, filename)
            FileOutputStream(file).use { it.write(content.toByteArray()) }
            return Uri.fromFile(file)
        }
    }
}
