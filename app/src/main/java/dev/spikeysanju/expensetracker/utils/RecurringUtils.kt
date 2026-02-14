package dev.spikeysanju.expensetracker.utils

import java.util.Calendar

object RecurringUtils {
    fun nextOccurrence(current: Long, intervalCount: Int, intervalUnit: String): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = current
        when (intervalUnit) {
            "Weeks" -> cal.add(Calendar.WEEK_OF_YEAR, intervalCount)
            "Months" -> cal.add(Calendar.MONTH, intervalCount)
            "Years" -> cal.add(Calendar.YEAR, intervalCount)
            else -> cal.add(Calendar.DAY_OF_YEAR, intervalCount)
        }
        return cal.timeInMillis
    }
}
