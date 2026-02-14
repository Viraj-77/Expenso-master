package dev.spikeysanju.expensetracker.view.home

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.utils.ColorTemplate
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.R
import dev.spikeysanju.expensetracker.databinding.FragmentHomeBinding
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.view.main.viewmodel.TransactionViewModel
import dev.spikeysanju.expensetracker.viewmodel.UserViewModel
import dev.spikeysanju.expensetracker.viewmodel.WalletViewModel
import indianRupee
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.*

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val transactionViewModel: TransactionViewModel by activityViewModels()
    private val userViewModel: UserViewModel by viewModels()
    private val walletViewModel: WalletViewModel by viewModels()

    private var currentFilter = "Daily"
    private var currentTypeFilter = "Overall"
    private var allTransactionsList = listOf<Transaction>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupIncomeExpenseCards()
        setupClickListeners()
        observeWallet()
        observeTransactions()
    }

    override fun onResume() {
        super.onResume()
        // Refresh user data to get updated wallet balance
        userViewModel.refreshUser()
    }


    private fun setupIncomeExpenseCards() {
        // Setup Income Card
        binding.incomeCardView.totalTitle.text = "Total Income"
        binding.incomeCardView.totalIcon.setImageResource(R.drawable.ic_income)
        
        // Setup Expense Card
        binding.expenseCardView.totalTitle.text = "Total Expense"
        binding.expenseCardView.totalIcon.setImageResource(R.drawable.ic_expense)
    }


    private fun setupClickListeners() {
        binding.btnAddMoney.setOnClickListener {
            showAddMoneyDialog()
        }

        binding.chipGroupFilter.setOnCheckedChangeListener { _, checkedId ->
            currentFilter = when (checkedId) {
                R.id.chipDaily -> "Daily"
                R.id.chipWeekly -> "Weekly"
                R.id.chipMonthly -> "Monthly"
                else -> "Daily"
            }
            filterAndDisplayTransactions()
        }

        binding.chipGroupTypeFilter.setOnCheckedChangeListener { _, checkedId ->
            currentTypeFilter = when (checkedId) {
                R.id.chipTypeOverall -> "Overall"
                R.id.chipTypeIncome -> "Income"
                R.id.chipTypeExpense -> "Expense"
                else -> "Overall"
            }
            filterAndDisplayTransactions()
        }
    }

    private fun showAddMoneyDialog() {
        val editText = EditText(requireContext()).apply {
            hint = "Enter amount"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Add Money to Wallet")
            .setView(editText)
            .setPositiveButton("Add") { _, _ ->
                val amount = editText.text.toString().toDoubleOrNull()
                if (amount != null && amount > 0) {
                    lifecycleScope.launch {
                        userViewModel.addMoneyToWallet(amount)
                        Toast.makeText(requireContext(), "₹$amount added to wallet", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(requireContext(), "Invalid amount", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun observeWallet() {
        lifecycleScope.launchWhenStarted {
            walletViewModel.wallets.collect { wallets ->
                val total = wallets.sumOf { it.balance }
                binding.tvWalletBalance.text = indianRupee(total)
                val colorRes = if (total >= 0) R.color.income else R.color.expense
                binding.tvWalletBalance.setTextColor(requireContext().getColor(colorRes))
            }
        }
    }

    private fun observeTransactions() {
        lifecycleScope.launchWhenStarted {
            transactionViewModel.allTransactions.collect { transactions ->
                allTransactionsList = transactions
                filterAndDisplayTransactions()
            }
        }
    }

    private fun filterAndDisplayTransactions() {
        val filteredTransactions = when (currentFilter) {
            "Daily" -> filterByToday(allTransactionsList)
            "Weekly" -> filterByWeek(allTransactionsList)
            "Monthly" -> filterByMonth(allTransactionsList)
            else -> allTransactionsList
        }

        val typeFiltered = when (currentTypeFilter) {
            "Income" -> filteredTransactions.filter { it.transactionType == "Income" }
            "Expense" -> filteredTransactions.filter { it.transactionType == "Expense" }
            else -> filteredTransactions
        }

        updateSummary(filteredTransactions)
        setupCharts(typeFiltered)
    }

    private fun filterByToday(transactions: List<Transaction>): List<Transaction> {
        val today = Calendar.getInstance()
        return transactions.filter {
            val transactionDate = Calendar.getInstance()
            transactionDate.timeInMillis = it.transactionDate
            isSameDay(today, transactionDate)
        }
    }

    private fun filterByWeek(transactions: List<Transaction>): List<Transaction> {
        val calendar = Calendar.getInstance()
        val weekStart = calendar.clone() as Calendar
        weekStart.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        weekStart.set(Calendar.HOUR_OF_DAY, 0)
        weekStart.set(Calendar.MINUTE, 0)
        weekStart.set(Calendar.SECOND, 0)

        return transactions.filter { it.transactionDate >= weekStart.timeInMillis }
    }

    private fun filterByMonth(transactions: List<Transaction>): List<Transaction> {
        val calendar = Calendar.getInstance()
        val month = calendar.get(Calendar.MONTH)
        val year = calendar.get(Calendar.YEAR)

        return transactions.filter {
            val transactionDate = Calendar.getInstance()
            transactionDate.timeInMillis = it.transactionDate
            transactionDate.get(Calendar.MONTH) == month && transactionDate.get(Calendar.YEAR) == year
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private fun updateSummary(transactions: List<Transaction>) {
        val (income, expense) = transactions.partition { it.transactionType == "Income" }
        val totalIncome = income.sumOf { it.amount }
        val totalExpense = expense.sumOf { it.amount }

        binding.incomeCardView.total.text = indianRupee(totalIncome)
        binding.expenseCardView.total.text = indianRupee(totalExpense)
    }

    private fun setupCharts(transactions: List<Transaction>) {
        setupPieChart(transactions)
        setupBarChart(transactions)
    }

    private fun setupPieChart(transactions: List<Transaction>) {
        if (transactions.isEmpty()) {
            binding.pieChart.clear()
            binding.pieChart.setNoDataText("No expense data available")
            binding.pieChart.setNoDataTextColor(requireContext().getColor(R.color.black))
            return
        }

        val categoryMap = transactions.groupBy { it.tag }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        val pieEntries = ArrayList<PieEntry>()
        for ((category, amount) in categoryMap) {
            pieEntries.add(PieEntry(amount.toFloat(), category))
        }

        val dataSet = PieDataSet(
            pieEntries,
            if (currentTypeFilter == "Income") "Income by Category" else "Expenses by Category"
        )
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = requireContext().getColor(R.color.black)

        val data = PieData(dataSet)
        binding.pieChart.data = data
        binding.pieChart.description.isEnabled = false
        binding.pieChart.centerText = "Expenses"
        binding.pieChart.setCenterTextColor(requireContext().getColor(R.color.black))
        binding.pieChart.setEntryLabelColor(requireContext().getColor(R.color.black))
        binding.pieChart.legend.textColor = requireContext().getColor(R.color.black)
        binding.pieChart.animateY(1000)
        binding.pieChart.invalidate()
    }

    private fun setupBarChart(transactions: List<Transaction>) {
        if (transactions.isEmpty()) {
            binding.barChart.clear()
            binding.barChart.setNoDataText("No expense data available")
            binding.barChart.setNoDataTextColor(requireContext().getColor(R.color.black))
            return
        }

        val entries = ArrayList<BarEntry>()
        transactions.take(10).forEachIndexed { index, transaction ->
            entries.add(BarEntry(index.toFloat(), transaction.amount.toFloat()))
        }

        val dataSet = BarDataSet(
            entries,
            if (currentTypeFilter == "Income") "Recent Income" else "Recent Expenses"
        )
        dataSet.colors = ColorTemplate.COLORFUL_COLORS.toList()
        dataSet.valueTextColor = requireContext().getColor(R.color.black)
        dataSet.valueTextSize = 10f

        val data = BarData(dataSet)
        binding.barChart.data = data
        binding.barChart.setFitBars(true)
        binding.barChart.description.isEnabled = false
        binding.barChart.xAxis.textColor = requireContext().getColor(R.color.black)
        binding.barChart.axisLeft.textColor = requireContext().getColor(R.color.black)
        binding.barChart.axisRight.isEnabled = false
        binding.barChart.legend.textColor = requireContext().getColor(R.color.black)
        binding.barChart.animateY(1000)
        binding.barChart.invalidate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
