package dev.spikeysanju.expensetracker.view.analytics

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import dagger.hilt.android.AndroidEntryPoint
import dev.spikeysanju.expensetracker.databinding.FragmentAnalyticsBinding
import dev.spikeysanju.expensetracker.ml.SpendForecaster
import dev.spikeysanju.expensetracker.model.CategoryTotal
import dev.spikeysanju.expensetracker.model.Transaction
import dev.spikeysanju.expensetracker.utils.DateUtils
import dev.spikeysanju.expensetracker.view.base.BaseFragment
import dev.spikeysanju.expensetracker.view.main.viewmodel.TransactionViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@AndroidEntryPoint
class AnalyticsFragment : BaseFragment<FragmentAnalyticsBinding, TransactionViewModel>() {

    override val viewModel: TransactionViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeTransactions()
    }

    private fun observeTransactions() {
        lifecycleScope.launchWhenStarted {
            viewModel.allTransactions.collect { transactions ->
                if (transactions.isNotEmpty()) {
                    setupPieChart(transactions)
                    setupBarChart(transactions)
                    updateForecast(transactions)
                    loadReceiptInsights()
                }
            }
        }
    }

    private fun setupPieChart(transactions: List<Transaction>) {
        lifecycleScope.launch {
            val expenseTransactions = transactions.filter { it.transactionType == "Expense" }
            if (expenseTransactions.isEmpty()) return@launch

            val minDate = expenseTransactions.minOf { it.transactionDate }
            val maxDate = expenseTransactions.maxOf { it.transactionDate }
            val categories = viewModel.getCategoryTotalsForPeriod(minDate, maxDate)
            renderPieChart(categories)
        }
    }

    private fun renderPieChart(categoryTotals: List<CategoryTotal>) {
        val pieEntries = categoryTotals
            .filter { it.total > 0.0 }
            .map { PieEntry(it.total.toFloat(), it.categoryName) }

        if (pieEntries.isEmpty()) return

        val dataSet = PieDataSet(ArrayList(pieEntries), "Expenses by Category")
        dataSet.colors = ColorTemplate.MATERIAL_COLORS.toList()
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.BLACK

        val data = PieData(dataSet)
        binding.pieChart.data = data
        binding.pieChart.description.isEnabled = false
        binding.pieChart.centerText = "Expenses"
        binding.pieChart.animateY(1000)
        binding.pieChart.invalidate()
    }

    private fun setupBarChart(transactions: List<Transaction>) {
        val entries = ArrayList<BarEntry>()
        transactions.filter { it.transactionType == "Expense" }.take(10).forEachIndexed { index, transaction ->
             entries.add(BarEntry(index.toFloat(), transaction.amount.toFloat()))
        }

        val set = BarDataSet(entries, "Recent Expenses")
        set.colors = ColorTemplate.VORDIPLOM_COLORS.toList()
        set.valueTextColor = Color.BLACK
        set.valueTextSize = 10f

        val data = BarData(set)
        binding.barChart.data = data
        binding.barChart.setFitBars(true)
        binding.barChart.description.isEnabled = false
        binding.barChart.animateY(1000)
        binding.barChart.invalidate()
    }

    private fun updateForecast(transactions: List<Transaction>) {
        val result = SpendForecaster.forecastMonthly(transactions)
        if (result == null) {
            binding.tvForecastValue.text = "Not enough data for a forecast yet."
            return
        }

        val forecastText = if (result.range > 0.0) {
            "Projected this month: ₹%.0f (±₹%.0f) based on %d/%d days".format(
                result.forecast,
                result.range,
                result.dayOfMonth,
                result.daysInMonth
            )
        } else {
            "Projected this month: ₹%.0f based on %d/%d days".format(
                result.forecast,
                result.dayOfMonth,
                result.daysInMonth
            )
        }
        binding.tvForecastValue.text = forecastText
    }

    private fun loadReceiptInsights() {
        val (startDate, endDate) = DateUtils.monthStartEnd()
        lifecycleScope.launch {
            val insights = viewModel.getReceiptInsights(startDate, endDate)
            binding.tvReceiptInsights.text = buildString {
                append("Receipts scanned this month: ${insights.receiptsScanned}\n")
                append("Most common merchant: ${insights.mostCommonMerchant}\n")
                append("Average items per receipt: %.1f\n".format(insights.averageItemsPerReceipt))
                append("Multi-category receipts: ${insights.multiCategoryReceipts}")
            }
        }
    }

    override fun getViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentAnalyticsBinding {
        return FragmentAnalyticsBinding.inflate(inflater, container, false)
    }
}
