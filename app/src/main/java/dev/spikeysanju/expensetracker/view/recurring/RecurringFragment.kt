package dev.spikeysanju.expensetracker.view.recurring

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.databinding.FragmentRecurringBinding
import dev.spikeysanju.expensetracker.view.adapter.RecurringAdapter
import dev.spikeysanju.expensetracker.viewmodel.RecurringViewModel
import kotlinx.coroutines.flow.collect

@AndroidEntryPoint
class RecurringFragment : Fragment() {

    private var _binding: FragmentRecurringBinding? = null
    private val binding get() = _binding!!
    private val viewModel: RecurringViewModel by viewModels()
    private val adapter = RecurringAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRecurringBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvRecurring.adapter = adapter
        lifecycleScope.launchWhenStarted {
            viewModel.recurringItems.collect { adapter.submitList(it) }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
