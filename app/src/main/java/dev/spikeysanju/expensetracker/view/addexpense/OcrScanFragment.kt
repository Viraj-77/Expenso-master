package dev.spikeysanju.expensetracker.view.addexpense

import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.FragmentOcrScanBinding
import dev.spikeysanju.expensetracker.ml.ReceiptFieldExtractor
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.utils.Constants
import dev.spikeysanju.expensetracker.view.main.viewmodel.TransactionViewModel
import dev.spikeysanju.expensetracker.viewmodel.UserViewModel
import dev.spikeysanju.expensetracker.viewmodel.WalletViewModel
import dev.spikeysanju.expensetracker.utils.DateUtils
import kotlinx.coroutines.launch
import transformIntoDatePicker
import java.io.IOException
import java.util.*

@AndroidEntryPoint
class OcrScanFragment : Fragment() {

    private var _binding: FragmentOcrScanBinding? = null
    private val binding get() = _binding!!
    private val transactionViewModel: TransactionViewModel by activityViewModels()
    private val userViewModel: UserViewModel by viewModels()
    private val walletViewModel: WalletViewModel by viewModels()
    private val receiptFieldExtractor = ReceiptFieldExtractor()

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { processImageFromUri(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOcrScanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupCategoryDropdown()
        setupClickListeners()
    }

    private fun setupCategoryDropdown() {
        val categoryAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_autocomplete_layout,
            Constants.transactionTags
        )
        binding.etCategoryOcr.setAdapter(categoryAdapter)

        binding.etDateOcr.transformIntoDatePicker(
            requireContext(),
            "dd/MM/yyyy",
            Date()
        )
    }

    private fun setupClickListeners() {
        binding.btnUploadGallery.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        binding.btnSaveOcr.setOnClickListener {
            saveExpense()
        }
    }

    private fun processImageFromUri(uri: Uri) {
        try {
            val image = InputImage.fromFilePath(requireContext(), uri)
            binding.ivBillPreview.setImageURI(uri)
            binding.tvInstruction.visibility = View.GONE
            
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    processOcrResult(visionText.text)
                }
                .addOnFailureListener { e ->
                    Toast.makeText(requireContext(), "OCR failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } catch (e: IOException) {
            Toast.makeText(requireContext(), "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    private fun processOcrResult(text: String) {
        val fields = receiptFieldExtractor.extract(text)
        val suggestion = transactionViewModel.suggestCategory("${fields.merchant} $text")
        val fallbackCategory = guessCategory(text, fields.merchant)
        val category = if (suggestion != null && suggestion.confidence >= 0.6) {
            suggestion.category
        } else {
            fallbackCategory
        }

        // Update UI
        binding.etMerchantOcr.setText(fields.merchant)
        binding.etAmountOcr.setText(fields.total.toString())
        binding.etDateOcr.setText(fields.date)
        binding.etItemsOcr.setText(fields.items)
        if (suggestion != null && suggestion.confidence >= 0.6) {
            binding.tvCategorySuggestionOcr.text =
                "Suggested category: ${suggestion.category} (${(suggestion.confidence * 100).toInt()}%)"
            binding.tvCategorySuggestionOcr.visibility = View.VISIBLE
        } else {
            binding.tvCategorySuggestionOcr.visibility = View.GONE
        }

        if (binding.etCategoryOcr.text.isNullOrBlank()) {
            binding.etCategoryOcr.setText(category, false)
        }
    }

    private fun guessCategory(text: String, merchantName: String): String {
        val corpus = "${merchantName.lowercase()} ${text.lowercase()}"

        return when {
            listOf("uber", "ola", "lyft", "bus", "train", "metro", "fuel", "petrol", "diesel").any { corpus.contains(it) } ->
                "Transportation"
            listOf("restaurant", "cafe", "coffee", "food", "swiggy", "zomato", "pizza", "burger", "kfc", "dominos").any { corpus.contains(it) } ->
                "Food"
            listOf("pharmacy", "hospital", "clinic", "doctor", "medical").any { corpus.contains(it) } ->
                "Healthcare"
            listOf("electricity", "water", "gas", "internet", "utility").any { corpus.contains(it) } ->
                "Utilities"
            listOf("movie", "cinema", "netflix", "spotify", "game").any { corpus.contains(it) } ->
                "Entertainment"
            listOf("insurance", "premium").any { corpus.contains(it) } ->
                "Insurance"
            listOf("hotel", "flight", "airlines", "travel").any { corpus.contains(it) } ->
                "Travel"
            else -> "Miscellaneous"
        }
    }

    private fun saveExpense() {
        val merchant = binding.etMerchantOcr.text.toString().ifBlank { "Unknown Merchant" }
        val amountStr = binding.etAmountOcr.text.toString()
        val amount = amountStr.toDoubleOrNull()
        val date = binding.etDateOcr.text.toString()
        val category = binding.etCategoryOcr.text.toString().ifBlank { "Miscellaneous" }
        val items = binding.etItemsOcr.text.toString()

        if (amount == null || amount <= 0) {
            Toast.makeText(requireContext(), "Please enter a valid amount", Toast.LENGTH_SHORT).show()
            return
        }

        if (date.isEmpty()) {
            Toast.makeText(requireContext(), "Please select a date", Toast.LENGTH_SHORT).show()
            return
        }

        // Use lifecycleScope for suspend function
        lifecycleScope.launch {
            // Deduct from wallet even if it goes negative
            val walletId = walletViewModel.getDefaultWalletId()
            if (walletId != null) {
                walletViewModel.adjustBalance(walletId, -amount)
            }

            val transaction = Transaction(
                title = merchant,
                amount = amount,
                transactionType = "Expense",
                tag = category,
                date = date,
                note = items,
                merchantName = merchant,
                items = items,
                walletId = walletViewModel.getDefaultWalletId() ?: 0,
                transactionDate = DateUtils.parseDateToMillis(date)
            )

            transactionViewModel.insertTransaction(transaction)
            Toast.makeText(requireContext(), "Expense saved and ₹$amount deducted from wallet", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
