package dev.spikeysanju.expensetracker.view.budgets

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
import dev.spikeysanju.expensetracker.databinding.DialogAddBudgetBinding
import dev.spikeysanju.expensetracker.databinding.FragmentBudgetsBinding
import dev.spikeysanju.expensetracker.model.Budget
import dev.spikeysanju.expensetracker.utils.Constants
import dev.spikeysanju.expensetracker.view.adapter.BudgetAdapter
import dev.spikeysanju.expensetracker.viewmodel.BudgetViewModel
import kotlinx.coroutines.flow.collect

@AndroidEntryPoint
class BudgetsFragment : Fragment() {

    private var _binding: FragmentBudgetsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: BudgetViewModel by viewModels()
    private val adapter = BudgetAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBudgetsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvBudgets.adapter = adapter
        binding.btnAddBudget.setOnClickListener { showAddBudgetDialog() }

        lifecycleScope.launchWhenStarted {
            viewModel.budgetStatuses.collect { adapter.submitList(it) }
        }
    }

    private fun showAddBudgetDialog() {
        val dialogBinding = DialogAddBudgetBinding.inflate(layoutInflater)
        val typeAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, listOf("Overall", "Category"))
        dialogBinding.etBudgetType.setAdapter(typeAdapter)
        val categoryAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, Constants.transactionTags)
        dialogBinding.etBudgetCategory.setAdapter(categoryAdapter)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add Budget")
            .setView(dialogBinding.root)
            .setPositiveButton("Save") { _, _ ->
                val name = dialogBinding.etBudgetName.text?.toString().orEmpty()
                val type = dialogBinding.etBudgetType.text?.toString().orEmpty()
                val category = dialogBinding.etBudgetCategory.text?.toString().orEmpty().ifBlank { null }
                val amount = dialogBinding.etBudgetAmount.text?.toString()?.toDoubleOrNull() ?: 0.0
                if (name.isNotBlank() && type.isNotBlank() && amount > 0) {
                    viewModel.addBudget(
                        Budget(
                            name = name,
                            type = type,
                            category = if (type == "Category") category else null,
                            amount = amount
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
