package dev.spikeysanju.expensetracker.view.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.FragmentSearchBinding
import dev.spikeysanju.expensetracker.model.SavedSearch
import dev.spikeysanju.expensetracker.utils.Constants
import dev.spikeysanju.expensetracker.utils.DateUtils
import dev.spikeysanju.expensetracker.view.adapter.TransactionAdapter
import dev.spikeysanju.expensetracker.viewmodel.SearchViewModel
import kotlinx.coroutines.flow.collect
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@AndroidEntryPoint
class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SearchViewModel by viewModels()
    private val adapter = TransactionAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvSearchResults.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSearchResults.adapter = adapter

        val categoryAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, Constants.transactionTags)
        binding.etSearchCategory.setAdapter(categoryAdapter)
        val typeAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, listOf("Income", "Expense"))
        binding.etSearchType.setAdapter(typeAdapter)
        val sortAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, listOf("date_desc", "date_asc", "amount_desc", "amount_asc"))
        binding.etSortOrder.setAdapter(sortAdapter)

        binding.btnSearch.setOnClickListener { performSearch() }
        binding.btnSaveSearch.setOnClickListener { saveCurrentSearch() }

        lifecycleScope.launchWhenStarted {
            viewModel.results.collect { adapter.differ.submitList(it) }
        }
    }

    private fun performSearch() {
        val query = binding.etSearchQuery.text?.toString().orEmpty().ifBlank { null }
        val start = binding.etStartDate.text?.toString().orEmpty().ifBlank { null }?.let { DateUtils.parseDateToMillis(it) }
        val end = binding.etEndDate.text?.toString().orEmpty().ifBlank { null }?.let { DateUtils.parseDateToMillis(it) }
        val min = binding.etMinAmount.text?.toString()?.toDoubleOrNull()
        val max = binding.etMaxAmount.text?.toString()?.toDoubleOrNull()
        val category = binding.etSearchCategory.text?.toString().orEmpty().ifBlank { null }
        val walletId = binding.etSearchWalletId.text?.toString()?.toIntOrNull()
        val type = binding.etSearchType.text?.toString().orEmpty().ifBlank { null }
        val sortOrder = binding.etSortOrder.text?.toString().orEmpty().ifBlank { "date_desc" }

        val categories = if (category != null) listOf(category) else emptyList()
        val wallets = if (walletId != null) listOf(walletId) else emptyList()

        viewModel.search(query, start, end, min, max, type, categories, wallets, sortOrder)
    }

    private fun saveCurrentSearch() {
        val query = binding.etSearchQuery.text?.toString().orEmpty().ifBlank { null }
        val start = binding.etStartDate.text?.toString().orEmpty().ifBlank { null }?.let { DateUtils.parseDateToMillis(it) }
        val end = binding.etEndDate.text?.toString().orEmpty().ifBlank { null }?.let { DateUtils.parseDateToMillis(it) }
        val min = binding.etMinAmount.text?.toString()?.toDoubleOrNull()
        val max = binding.etMaxAmount.text?.toString()?.toDoubleOrNull()
        val category = binding.etSearchCategory.text?.toString().orEmpty().ifBlank { null }
        val walletId = binding.etSearchWalletId.text?.toString()?.toIntOrNull()
        val type = binding.etSearchType.text?.toString().orEmpty().ifBlank { null }
        val sortOrder = binding.etSortOrder.text?.toString().orEmpty().ifBlank { "date_desc" }
        val stamp = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())

        viewModel.saveSearch(
            SavedSearch(
                name = "Search $stamp",
                query = query,
                startDate = start,
                endDate = end,
                minAmount = min,
                maxAmount = max,
                categories = category,
                walletIds = walletId?.toString(),
                transactionType = type,
                sortOrder = sortOrder
            )
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
