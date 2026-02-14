package dev.spikeysanju.expensetracker.view.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.FragmentHistoryBinding
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.utils.viewState.ViewState
import dev.spikeysanju.expensetracker.view.adapter.TransactionAdapter
import dev.spikeysanju.expensetracker.view.main.viewmodel.TransactionViewModel
import kotlinx.coroutines.flow.collect

@AndroidEntryPoint
class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val transactionViewModel: TransactionViewModel by activityViewModels()
    private lateinit var transactionAdapter: TransactionAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        observeFilter()
        observeTransactions()
        setupSwipeToDelete()
    }

    private fun setupRecyclerView() {
        transactionAdapter = TransactionAdapter()
        binding.rvTransactions.apply {
            adapter = transactionAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }

        transactionAdapter.setOnItemClickListener { transaction ->
            val bundle = Bundle().apply {
                putSerializable("transaction", transaction)
            }
            findNavController().navigate(
                R.id.action_historyFragment_to_transactionDetailsFragment,
                bundle
            )
        }
    }

    private fun observeTransactions() {
        lifecycleScope.launchWhenStarted {
            transactionViewModel.uiState.collect { state ->
                when (state) {
                    is ViewState.Loading -> {
                    }
                    is ViewState.Success -> {
                        transactionAdapter.differ.submitList(state.transaction)
                    }
                    is ViewState.Empty -> {
                        transactionAdapter.differ.submitList(emptyList())
                    }
                    is ViewState.Error -> {
                        Snackbar.make(binding.root, "Failed to load transactions", Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun observeFilter() {
        lifecycleScope.launchWhenStarted {
            transactionViewModel.transactionFilter.collect { filter ->
                transactionViewModel.getAllTransaction(filter)
            }
        }
    }

    private fun setupSwipeToDelete() {
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val transaction = transactionAdapter.differ.currentList[position]
                
                transactionViewModel.deleteTransaction(transaction)
                
                Snackbar.make(
                    binding.root,
                    "Transaction deleted",
                    Snackbar.LENGTH_LONG
                ).apply {
                    setAction("Undo") {
                        transactionViewModel.insertTransaction(transaction)
                    }
                    show()
                }
            }
        }

        ItemTouchHelper(itemTouchHelperCallback).apply {
            attachToRecyclerView(binding.rvTransactions)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
