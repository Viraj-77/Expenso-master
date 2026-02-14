package dev.spikeysanju.expensetracker.ml

import dev.spikeysanju.expensetracker.model.Transaction
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.sqrt

data class ForecastResult(
    val forecast: Double,
    val range: Double,
    val current: Double,
    val dayOfMonth: Int,
    val daysInMonth: Int
)

object SpendForecaster {
    private val dateFormats = listOf(
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
        SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()),
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    )

    fun forecastMonthly(transactions: List<Transaction>): ForecastResult? {
        val expenses = transactions.filter { it.transactionType == "Expense" }
        if (expenses.isEmpty()) return null

        val now = Calendar.getInstance()
        val currentYear = now.get(Calendar.YEAR)
        val currentMonth = now.get(Calendar.MONTH)
        val dayOfMonth = now.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)

        val monthTotals = mutableMapOf<MonthKey, Double>()
        for (transaction in expenses) {
            val key = monthKeyFor(transaction) ?: continue
            monthTotals[key] = (monthTotals[key] ?: 0.0) + transaction.amount
        }

        val currentKey = MonthKey(currentYear, currentMonth)
        val currentSpend = monthTotals[currentKey] ?: 0.0
        if (currentSpend <= 0.0) return null

        val dailyRate = currentSpend / dayOfMonth.toDouble()
        val forecast = dailyRate * daysInMonth.toDouble()

        val history = monthTotals
            .filterKeys { it != currentKey }
            .toList()
            .sortedByDescending { (key, _) -> key.year * 12 + key.month }
            .take(3)
            .map { it.second }

        val range = if (history.size >= 2) {
            val mean = history.average()
            val variance = history.sumOf { (it - mean) * (it - mean) } / history.size
            sqrt(variance) * 0.5
        } else {
            0.0
        }

        return ForecastResult(
            forecast = forecast,
            range = range,
            current = currentSpend,
            dayOfMonth = dayOfMonth,
            daysInMonth = daysInMonth
        )
    }

    private fun monthKeyFor(transaction: Transaction): MonthKey? {
        val parsed = parseDate(transaction.date)
        val calendar = Calendar.getInstance()
        if (parsed != null) {
            calendar.time = parsed
        } else {
            calendar.timeInMillis = transaction.createdAt
        }
        return MonthKey(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH)
        )
    }

    private fun parseDate(raw: String): java.util.Date? {
        if (raw.isBlank()) return null
        for (format in dateFormats) {
            try {
                return format.parse(raw)
            } catch (_: ParseException) {
                // Try next
            }
        }
        return null
    }

    private data class MonthKey(val year: Int, val month: Int)
}
