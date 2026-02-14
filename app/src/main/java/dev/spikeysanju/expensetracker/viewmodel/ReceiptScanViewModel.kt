package dev.spikeysanju.expensetracker.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.spikeysanju.expensetracker.ml.CategorizedReceiptItem
import dev.spikeysanju.expensetracker.repo.ReceiptDraft
import dev.spikeysanju.expensetracker.repo.ReceiptRepository
import dev.spikeysanju.expensetracker.utils.Constants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReceiptScanViewModel @Inject constructor(
    private val receiptRepository: ReceiptRepository
) : ViewModel() {

    private val _scanState = MutableStateFlow<ScanState>(ScanState.Idle)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private var currentDraft: ReceiptDraft? = null
    private var currentImagePath: String? = null

    fun scanReceipt(imageBitmap: Bitmap, imagePath: String?) {
        viewModelScope.launch {
            _scanState.value = ScanState.Processing
            currentImagePath = imagePath

            val result = receiptRepository.parseReceipt(imageBitmap)
            _scanState.value = result.fold(
                onSuccess = { draft ->
                    currentDraft = draft
                    ScanState.Ready(draft)
                },
                onFailure = { error ->
                    ScanState.Error(error.message ?: "Unable to parse receipt")
                }
            )
        }
    }

    fun updateItemCategory(itemIndex: Int, categoryName: String) {
        val draft = currentDraft ?: return
        if (itemIndex !in draft.items.indices) return

        val categoryId = Constants.transactionTags.indexOf(categoryName).let { index ->
            if (index >= 0) index + 1 else 10
        }

        val updatedItems = draft.items.toMutableList()
        val item = updatedItems[itemIndex]
        updatedItems[itemIndex] = item.copy(
            categoryName = categoryName,
            categoryId = categoryId,
            confidence = 1.0f
        )

        val categoryTotals = updatedItems.groupBy { it.categoryName }
            .mapValues { (_, values) -> values.sumOf { it.totalPrice } }
        val updatedDraft = draft.copy(
            items = updatedItems,
            primaryCategory = categoryTotals.maxByOrNull { it.value }?.key ?: "Shopping",
            hasMultipleCategories = categoryTotals.keys.size > 1
        )

        currentDraft = updatedDraft
        _scanState.value = ScanState.Ready(updatedDraft)
    }

    fun saveReceipt(walletId: Int) {
        val draft = currentDraft ?: return

        viewModelScope.launch {
            _scanState.value = ScanState.Saving
            val result = receiptRepository.saveReceiptDraft(
                draft = draft,
                imagePath = currentImagePath,
                walletId = walletId
            )

            _scanState.value = result.fold(
                onSuccess = { saved -> ScanState.Success(saved.transaction.id) },
                onFailure = { error -> ScanState.Error(error.message ?: "Unable to save receipt") }
            )
        }
    }

    fun clear() {
        currentDraft = null
        currentImagePath = null
        _scanState.value = ScanState.Idle
    }
}

sealed class ScanState {
    data object Idle : ScanState()
    data object Processing : ScanState()
    data class Ready(val draft: ReceiptDraft) : ScanState()
    data object Saving : ScanState()
    data class Success(val transactionId: Int) : ScanState()
    data class Error(val message: String) : ScanState()
}
