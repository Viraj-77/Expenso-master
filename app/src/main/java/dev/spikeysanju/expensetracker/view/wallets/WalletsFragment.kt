package dev.spikeysanju.expensetracker.view.wallets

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
import dev.spikeysanju.expensetracker.databinding.DialogAddWalletBinding
import dev.spikeysanju.expensetracker.databinding.DialogTransferBinding
import dev.spikeysanju.expensetracker.databinding.FragmentWalletsBinding
import dev.spikeysanju.expensetracker.model.Wallet
import dev.spikeysanju.expensetracker.view.adapter.WalletAdapter
import dev.spikeysanju.expensetracker.viewmodel.WalletViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@AndroidEntryPoint
class WalletsFragment : Fragment() {

    private var _binding: FragmentWalletsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WalletViewModel by viewModels()
    private lateinit var adapter: WalletAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWalletsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        adapter = WalletAdapter { wallet -> showTransferDialog(wallet) }
        binding.rvWallets.adapter = adapter
        binding.btnAddWallet.setOnClickListener { showAddWalletDialog() }

        lifecycleScope.launchWhenStarted {
            viewModel.wallets.collect { adapter.submitList(it) }
        }
    }

    private fun showAddWalletDialog() {
        val dialogBinding = DialogAddWalletBinding.inflate(layoutInflater)
        val typeAdapter = ArrayAdapter(requireContext(), R.layout.item_autocomplete_layout, listOf("Cash", "Bank", "Credit Card", "Digital"))
        dialogBinding.etWalletType.setAdapter(typeAdapter)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add Wallet")
            .setView(dialogBinding.root)
            .setPositiveButton("Save") { _, _ ->
                val name = dialogBinding.etWalletName.text?.toString().orEmpty()
                val type = dialogBinding.etWalletType.text?.toString().orEmpty()
                val balance = dialogBinding.etWalletBalance.text?.toString()?.toDoubleOrNull() ?: 0.0
                if (name.isNotBlank() && type.isNotBlank()) {
                    viewModel.addWallet(Wallet(name = name, type = type, balance = balance))
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showTransferDialog(fromWallet: Wallet) {
        val dialogBinding = DialogTransferBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Transfer from ${fromWallet.name}")
            .setView(dialogBinding.root)
            .setPositiveButton("Transfer") { _, _ ->
                val toId = dialogBinding.etToWallet.text?.toString()?.toIntOrNull()
                val amount = dialogBinding.etTransferAmount.text?.toString()?.toDoubleOrNull() ?: 0.0
                val note = dialogBinding.etTransferNote.text?.toString()
                if (toId != null) {
                    lifecycleScope.launch {
                        val toWallet = viewModel.wallets.value.firstOrNull { it.id == toId }
                        if (toWallet != null) {
                            viewModel.transfer(fromWallet, toWallet, amount, note)
                        }
                    }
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
