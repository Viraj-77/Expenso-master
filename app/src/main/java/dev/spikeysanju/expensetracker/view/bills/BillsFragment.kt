package dev.spikeysanju.expensetracker.view.bills

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.DialogAddBillBinding
import dev.spikeysanju.expensetracker.databinding.FragmentBillsBinding
import dev.spikeysanju.expensetracker.model.Bill
import dev.spikeysanju.expensetracker.utils.Constants
import dev.spikeysanju.expensetracker.utils.DateUtils
import dev.spikeysanju.expensetracker.view.adapter.BillAdapter
import dev.spikeysanju.expensetracker.viewmodel.BillViewModel
import kotlinx.coroutines.flow.collect

@AndroidEntryPoint
class BillsFragment : Fragment() {

    private var _binding: FragmentBillsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: BillViewModel by viewModels()
    private lateinit var adapter: BillAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBillsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = BillAdapter { bill -> viewModel.markPaid(bill, "Paid") }
        binding.rvBills.adapter = adapter
        binding.btnAddBill.setOnClickListener { showAddBillDialog() }

        lifecycleScope.launchWhenStarted {
            viewModel.bills.collect { adapter.submitList(it) }
        }
    }

    private fun showAddBillDialog() {
        val dialogBinding = DialogAddBillBinding.inflate(layoutInflater)
        val categoryAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, Constants.transactionTags)
        dialogBinding.etBillCategory.setAdapter(categoryAdapter)
        val recurrenceAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, listOf("Monthly", "Quarterly", "Yearly"))
        dialogBinding.etBillRecurrence.setAdapter(recurrenceAdapter)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add Bill")
            .setView(dialogBinding.root)
            .setPositiveButton("Save") { _, _ ->
                val name = dialogBinding.etBillName.text?.toString().orEmpty()
                val amount = dialogBinding.etBillAmount.text?.toString()?.toDoubleOrNull() ?: 0.0
                val category = dialogBinding.etBillCategory.text?.toString().orEmpty()
                val dueDate = DateUtils.parseDateToMillis(dialogBinding.etBillDueDate.text?.toString().orEmpty())
                val reminderDays = dialogBinding.etBillReminders.text?.toString().orEmpty().ifBlank { "1,3,7" }
                val walletId = dialogBinding.etBillWallet.text?.toString()?.toIntOrNull() ?: 0
                val recurrence = dialogBinding.etBillRecurrence.text?.toString().orEmpty().ifBlank { null }

                if (name.isNotBlank() && amount > 0) {
                    viewModel.addBill(
                        Bill(
                            name = name,
                            amount = amount,
                            category = category.ifBlank { "Utilities" },
                            dueDate = dueDate,
                            walletId = walletId,
                            reminderDays = reminderDays,
                            isRecurring = recurrence != null,
                            recurrenceInterval = recurrence
                        )
                    )
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
