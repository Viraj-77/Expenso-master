package dev.spikeysanju.expensetracker.view.add

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.FragmentAddTransactionBinding
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.utils.Constants
import dev.spikeysanju.expensetracker.view.base.BaseFragment
import dev.spikeysanju.expensetracker.view.main.viewmodel.TransactionViewModel
import dev.spikeysanju.expensetracker.utils.DateUtils
import dev.spikeysanju.expensetracker.viewmodel.UserViewModel
import dev.spikeysanju.expensetracker.viewmodel.WalletViewModel
import dev.spikeysanju.expensetracker.viewmodel.RecurringViewModel
import dev.spikeysanju.expensetracker.viewmodel.BudgetViewModel
import kotlinx.coroutines.launch
import parseDouble
import snack
import transformIntoDatePicker
import java.util.*

@AndroidEntryPoint
class AddTransactionFragment :
    BaseFragment<FragmentAddTransactionBinding, TransactionViewModel>() {
    override val viewModel: TransactionViewModel by activityViewModels()
    private val userViewModel: UserViewModel by viewModels()
    private val walletViewModel: WalletViewModel by viewModels()
    private val recurringViewModel: RecurringViewModel by viewModels()
    private val budgetViewModel: BudgetViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViews()
    }

    private fun initViews() {

        val transactionTypeAdapter =
            ArrayAdapter(
                requireContext(),
                R.layout.item_autocomplete_layout,
                Constants.transactionType
            )
        val tagsAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_autocomplete_layout,
            Constants.transactionTags
        )

        val walletAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_autocomplete_layout,
            mutableListOf<String>()
        )

        with(binding) {
            // Set list to TextInputEditText adapter
            addTransactionLayout.etTransactionType.setAdapter(transactionTypeAdapter)
            addTransactionLayout.etTag.setAdapter(tagsAdapter)
            addTransactionLayout.etWallet.setAdapter(walletAdapter)

            // Transform TextInputEditText to DatePicker using Ext function
            addTransactionLayout.etWhen.transformIntoDatePicker(
                requireContext(),
                "dd/MM/yyyy",
                Date()
            )

            addTransactionLayout.etRecurringEnd.transformIntoDatePicker(
                requireContext(),
                "dd/MM/yyyy",
                Date()
            )

            val frequencyAdapter = ArrayAdapter(
                requireContext(),
                R.layout.item_autocomplete_layout,
                listOf("Daily", "Weekly", "Monthly", "Yearly", "Custom")
            )
            addTransactionLayout.etRecurringFrequency.setAdapter(frequencyAdapter)

            val unitAdapter = ArrayAdapter(
                requireContext(),
                R.layout.item_autocomplete_layout,
                listOf("Days", "Weeks", "Months", "Years")
            )
            addTransactionLayout.etRecurringUnit.setAdapter(unitAdapter)

            addTransactionLayout.switchRecurring.setOnCheckedChangeListener { _, isChecked ->
                addTransactionLayout.recurringContainer.visibility = if (isChecked) View.VISIBLE else View.GONE
            }

            lifecycleScope.launch {
                walletViewModel.wallets.collect { wallets ->
                    val names = wallets.map { "${it.name} (${it.id})" }
                    walletAdapter.clear()
                    walletAdapter.addAll(names)
                    if (addTransactionLayout.etWallet.text.isNullOrBlank() && names.isNotEmpty()) {
                        addTransactionLayout.etWallet.setText(names.first(), false)
                    }
                }
            }

            val applyCategorySuggestion = {
                val title = addTransactionLayout.etTitle.text?.toString().orEmpty()
                val note = addTransactionLayout.etNote.text?.toString().orEmpty()
                val currentTag = addTransactionLayout.etTag.text?.toString().orEmpty()
                val suggestion = viewModel.suggestCategory("$title $note")
                val fallback = guessCategoryFromText("$title $note")

                val (category, confidence) = if (suggestion != null) {
                    suggestion.category to suggestion.confidence
                } else {
                    fallback to 0.35
                }

                if (category.isNotBlank()) {
                    addTransactionLayout.tvCategorySuggestion.text =
                        "Suggested category: $category (${(confidence * 100).toInt()}%)"
                    addTransactionLayout.tvCategorySuggestion.visibility = View.VISIBLE

                    if (currentTag.isBlank() || currentTag == "Miscellaneous") {
                        if (confidence >= 0.4) {
                            addTransactionLayout.etTag.setText(category, false)
                        }
                    }
                } else {
                    addTransactionLayout.tvCategorySuggestion.visibility = View.GONE
                }
            }

            addTransactionLayout.etTitle.addTextChangedListener {
                applyCategorySuggestion()
            }

            addTransactionLayout.etNote.addTextChangedListener {
                applyCategorySuggestion()
            }

            addTransactionLayout.etTitle.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) applyCategorySuggestion()
            }

            addTransactionLayout.etNote.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) applyCategorySuggestion()
            }

            btnSaveTransaction.setOnClickListener {
                binding.addTransactionLayout.apply {
                    val (title, amount, transactionType, tag, date, note) = getTransactionContent()
                    val walletId = parseWalletId(addTransactionLayout.etWallet.text?.toString())
                    // validate if transaction content is empty or not
                    when {
                        title.isEmpty() -> {
                            this.etTitle.error = "Title must not be empty"
                        }
                        amount.isNaN() -> {
                            this.etAmount.error = "Amount must not be empty"
                        }
                        transactionType.isEmpty() -> {
                            this.etTransactionType.error = "Transaction type must not be empty"
                        }
                        tag.isEmpty() -> {
                            this.etTag.error = "Tag must not be empty"
                        }
                        date.isEmpty() -> {
                            this.etWhen.error = "Date must not be empty"
                        }
                        note.isEmpty() -> {
                            this.etNote.error = "Note must not be empty"
                        }
                        else -> {
                            val transaction = getTransactionContent().copy(walletId = walletId)
                            
                            // Use lifecycleScope to handle suspend functions
                            lifecycleScope.launch {
                                // Deduct from wallet if it's an expense
                                if (walletId != 0) {
                                    val delta = if (transaction.transactionType == "Expense") -transaction.amount else transaction.amount
                                    walletViewModel.adjustBalance(walletId, delta)
                                }
                                
                                viewModel.insertTransaction(transaction).run {
                                    createRecurringIfNeeded(transaction, walletId)
                                    budgetViewModel.checkAndNotify(requireContext())
                                    binding.root.snack(
                                        string = R.string.success_expense_saved
                                    )
                                    findNavController().popBackStack()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun getTransactionContent(): Transaction = binding.addTransactionLayout.let {
        val title = it.etTitle.text.toString()
        val amount = parseDouble(it.etAmount.text.toString())
        val transactionType = it.etTransactionType.text.toString()
        val tag = it.etTag.text.toString()
        val date = it.etWhen.text.toString()
        val note = it.etNote.text.toString()

        return Transaction(title, amount, transactionType, tag, date, note, walletId = 0, transactionDate = DateUtils.parseDateToMillis(date))
    }

    private fun guessCategoryFromText(text: String): String {
        val corpus = text.lowercase()
        return when {
            listOf("uber", "ola", "lyft", "bus", "train", "metro", "fuel", "petrol", "diesel")
                .any { corpus.contains(it) } -> "Transportation"
            listOf("restaurant", "cafe", "coffee", "food", "pizza", "burger", "kfc", "dominos")
                .any { corpus.contains(it) } -> "Food"
            listOf("pharmacy", "hospital", "clinic", "doctor", "medical")
                .any { corpus.contains(it) } -> "Healthcare"
            listOf("electricity", "water", "gas", "internet", "utility")
                .any { corpus.contains(it) } -> "Utilities"
            listOf("movie", "cinema", "netflix", "spotify", "game")
                .any { corpus.contains(it) } -> "Entertainment"
            listOf("insurance", "premium")
                .any { corpus.contains(it) } -> "Insurance"
            listOf("hotel", "flight", "airlines", "travel")
                .any { corpus.contains(it) } -> "Travel"
            else -> ""
        }
    }

    

    private fun parseWalletId(value: String?): Int {
        if (value.isNullOrBlank()) return 0
        val parts = value.split("(")
        return parts.lastOrNull()?.replace(")", "")?.trim()?.toIntOrNull() ?: 0
    }

    private fun createRecurringIfNeeded(transaction: Transaction, walletId: Int) {
        if (!binding.addTransactionLayout.switchRecurring.isChecked) return
        val frequency = binding.addTransactionLayout.etRecurringFrequency.text?.toString().orEmpty().ifBlank { "Monthly" }
        val intervalCount = binding.addTransactionLayout.etRecurringInterval.text?.toString()?.toIntOrNull() ?: 1
        val intervalUnit = binding.addTransactionLayout.etRecurringUnit.text?.toString().orEmpty().ifBlank { "Months" }
        val startDate = DateUtils.parseDateToMillis(binding.addTransactionLayout.etWhen.text?.toString().orEmpty())
        val endDateText = binding.addTransactionLayout.etRecurringEnd.text?.toString().orEmpty()
        val endDate = if (endDateText.isNotBlank()) DateUtils.parseDateToMillis(endDateText) else null

        recurringViewModel.addRecurring(
            dev.spikeysanju.expensetracker.model.RecurringTransaction(
                title = transaction.title,
                amount = transaction.amount,
                transactionType = transaction.transactionType,
                tag = transaction.tag,
                note = transaction.note,
                merchantName = transaction.merchantName,
                walletId = walletId,
                frequency = frequency,
                intervalCount = intervalCount,
                intervalUnit = intervalUnit,
                startDate = startDate,
                endDate = endDate,
                nextOccurrence = startDate
            )
        )
    }

    override fun getViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ) = FragmentAddTransactionBinding.inflate(inflater, container, false)
}

