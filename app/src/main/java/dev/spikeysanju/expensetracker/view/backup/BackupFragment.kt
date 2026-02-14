package dev.spikeysanju.expensetracker.view.backup

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.databinding.FragmentBackupBinding
import dev.spikeysanju.expensetracker.repo.BillRepository
import dev.spikeysanju.expensetracker.repo.BudgetRepository
import dev.spikeysanju.expensetracker.repo.RecurringRepository
import dev.spikeysanju.expensetracker.repo.SavedSearchRepository
import dev.spikeysanju.expensetracker.repo.TransactionRepo
import dev.spikeysanju.expensetracker.repo.UserRepository
import dev.spikeysanju.expensetracker.repo.WalletRepository
import dev.spikeysanju.expensetracker.services.backup.BackupService
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BackupFragment : Fragment() {

    private var _binding: FragmentBackupBinding? = null
    private val binding get() = _binding!!

    @Inject lateinit var backupService: BackupService
    @Inject lateinit var transactionRepo: TransactionRepo
    @Inject lateinit var budgetRepository: BudgetRepository
    @Inject lateinit var walletRepository: WalletRepository
    @Inject lateinit var recurringRepository: RecurringRepository
    @Inject lateinit var billRepository: BillRepository
    @Inject lateinit var savedSearchRepository: SavedSearchRepository
    @Inject lateinit var userRepository: UserRepository

    private val restoreLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            restoreFromUri(uri)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBackupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnCreateBackup.setOnClickListener {
            lifecycleScope.launch {
                val password = binding.etBackupPassword.text?.toString().orEmpty().ifBlank { null }
                val uri = backupService.createBackup(requireContext(), password)
                binding.tvBackupStatus.text = if (uri != null) {
                    "Backup created: ${uri}"
                } else {
                    "Backup failed"
                }
            }
        }

        binding.btnRestoreBackup.setOnClickListener {
            restoreLauncher.launch(arrayOf("application/json", "text/*"))
        }
    }

    private fun restoreFromUri(uri: Uri) {
        lifecycleScope.launch {
            val password = binding.etBackupPassword.text?.toString().orEmpty().ifBlank { null }
            val content = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content.isNullOrBlank()) {
                binding.tvBackupStatus.text = "Unable to read backup file"
                return@launch
            }
            val data = backupService.restoreBackup(content, password)
            if (data == null) {
                binding.tvBackupStatus.text = "Invalid backup"
                return@launch
            }

            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Restore Backup")
                .setMessage("Do you want to merge with existing data or replace it?")
                .setPositiveButton("Replace") { _, _ ->
                    applyRestore(data, replace = true)
                }
                .setNegativeButton("Merge") { _, _ ->
                    applyRestore(data, replace = false)
                }
                .show()
        }
    }

    private fun applyRestore(data: dev.spikeysanju.expensetracker.model.BackupData, replace: Boolean) {
        lifecycleScope.launch {
            if (replace) {
                transactionRepo.deleteAll()
                budgetRepository.deleteAll()
                walletRepository.deleteAll()
                recurringRepository.deleteAll()
                billRepository.deleteAll()
                savedSearchRepository.deleteAll()
                userRepository.deleteAll()
            }

            if (data.users.isNotEmpty()) userRepository.insertAll(data.users)
            if (data.wallets.isNotEmpty()) walletRepository.insertAll(data.wallets)
            data.walletTransfers.forEach { walletRepository.insertTransfer(it) }
            if (data.transactions.isNotEmpty()) transactionRepo.insertAll(data.transactions)
            if (data.budgets.isNotEmpty()) budgetRepository.insertAll(data.budgets)
            if (data.recurring.isNotEmpty()) recurringRepository.insertAll(data.recurring)
            if (data.bills.isNotEmpty()) billRepository.insertAll(data.bills)
            if (data.billPayments.isNotEmpty()) billRepository.insertPayments(data.billPayments)
            if (data.savedSearches.isNotEmpty()) savedSearchRepository.insertAll(data.savedSearches)

            binding.tvBackupStatus.text = if (replace) {
                "Backup restored (replace)."
            } else {
                "Backup restored (merge)."
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
