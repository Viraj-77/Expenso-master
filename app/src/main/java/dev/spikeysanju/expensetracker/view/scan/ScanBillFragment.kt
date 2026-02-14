package dev.spikeysanju.expensetracker.view.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.databinding.FragmentScanBillBinding
import dev.spikeysanju.expensetracker.utils.Constants
import dev.spikeysanju.expensetracker.utils.DateUtils
import dev.spikeysanju.expensetracker.view.adapter.ReceiptItemAdapter
import dev.spikeysanju.expensetracker.view.base.BaseFragment
import dev.spikeysanju.expensetracker.view.main.viewmodel.TransactionViewModel
import dev.spikeysanju.expensetracker.viewmodel.ReceiptScanViewModel
import dev.spikeysanju.expensetracker.viewmodel.ScanState
import dev.spikeysanju.expensetracker.viewmodel.WalletViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ScanBillFragment : BaseFragment<FragmentScanBillBinding, TransactionViewModel>() {

    override val viewModel: TransactionViewModel by activityViewModels()
    private val walletViewModel: WalletViewModel by viewModels()
    private val receiptScanViewModel: ReceiptScanViewModel by viewModels()

    private val receiptItemAdapter = ReceiptItemAdapter()
    private var latestTotalAmount: Double = 0.0

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) {
            toast("No image selected")
            return@registerForActivityResult
        }

        binding.previewImageView.load(uri)
        binding.instructionText.visibility = View.GONE

        val bitmap = uriToBitmap(requireContext(), uri)
        if (bitmap == null) {
            toast("Unable to read receipt image")
            return@registerForActivityResult
        }

        receiptScanViewModel.scanReceipt(bitmap, uri.toString())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupList()
        setupActions()
        observeScanState()
    }

    private fun setupList() {
        binding.rvItems.layoutManager = LinearLayoutManager(requireContext())
        binding.rvItems.adapter = receiptItemAdapter
        receiptItemAdapter.setOnEditClickListener { index, _ ->
            showCategoryPicker(index)
        }
    }

    private fun setupActions() {
        binding.btnCapture.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.btnRescan.setOnClickListener {
            receiptScanViewModel.clear()
            pickImageLauncher.launch("image/*")
        }

        binding.btnSave.setOnClickListener {
            lifecycleScope.launch {
                val walletId = walletViewModel.getDefaultWalletId()
                if (walletId == null) {
                    toast("No wallet found")
                    return@launch
                }
                receiptScanViewModel.saveReceipt(walletId)
            }
        }
    }

    private fun observeScanState() {
        lifecycleScope.launch {
            receiptScanViewModel.scanState.collectLatest { state ->
                when (state) {
                    ScanState.Idle -> renderIdle()
                    ScanState.Processing -> setProcessing(true)
                    ScanState.Saving -> setProcessing(true)
                    is ScanState.Ready -> renderDraft(state.draft)
                    is ScanState.Success -> {
                        setProcessing(false)
                        lifecycleScope.launch {
                            walletViewModel.getDefaultWalletId()?.let { walletId ->
                                walletViewModel.adjustBalance(walletId, -latestTotalAmount)
                            }
                        }
                        toast("Receipt saved")
                        findNavController().popBackStack()
                    }
                    is ScanState.Error -> {
                        setProcessing(false)
                        toast(state.message)
                    }
                }
            }
        }
    }

    private fun renderIdle() {
        setProcessing(false)
        binding.tvMerchant.text = "Merchant: --"
        binding.tvDate.text = "Date: --"
        binding.tvTotal.text = "Total: --"
        binding.tvBreakdown.text = "--"
        receiptItemAdapter.submitList(emptyList())
    }

    private fun renderDraft(draft: dev.spikeysanju.expensetracker.repo.ReceiptDraft) {
        setProcessing(false)
        latestTotalAmount = draft.totalAmount
        binding.tvMerchant.text = "Merchant: ${draft.merchantName}"
        binding.tvDate.text = "Date: ${DateUtils.formatDate(draft.receiptDate)}"
        binding.tvTotal.text = "Total: Rs %.2f".format(draft.totalAmount)
        receiptItemAdapter.submitList(draft.items)

        val breakdown = draft.items
            .groupBy { it.categoryName }
            .mapValues { (_, list) -> list.sumOf { it.totalPrice } }
            .entries
            .sortedByDescending { it.value }
            .joinToString(separator = "\n") { (name, total) -> "$name: Rs %.2f".format(total) }

        binding.tvBreakdown.text = if (breakdown.isBlank()) "--" else breakdown
    }

    private fun setProcessing(loading: Boolean) {
        binding.progressIndicator.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSave.isEnabled = !loading
        binding.btnRescan.isEnabled = !loading
        binding.btnCapture.isEnabled = !loading
    }

    private fun showCategoryPicker(itemIndex: Int) {
        val popup = PopupMenu(requireContext(), binding.rvItems)
        Constants.transactionTags.forEachIndexed { index, category ->
            popup.menu.add(0, index, index, category)
        }
        popup.setOnMenuItemClickListener { menuItem ->
            receiptScanViewModel.updateItemCategory(itemIndex, menuItem.title.toString())
            true
        }
        popup.show()
    }

    private fun uriToBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source)
            } else {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    override fun getViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentScanBillBinding {
        return FragmentScanBillBinding.inflate(inflater, container, false)
    }
}
