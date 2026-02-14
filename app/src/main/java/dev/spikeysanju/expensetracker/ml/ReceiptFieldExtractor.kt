package dev.spikeysanju.expensetracker.ml

import java.util.Locale
import java.util.regex.Pattern

data class ReceiptFields(
    val merchant: String,
    val total: Double,
    val date: String,
    val items: String
)

class ReceiptFieldExtractor {
    private val datePattern = Pattern.compile("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}")
    private val amountRegex = Regex("([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)")
    private val totalKeywordRegex = Regex(
        "(total|grand total|amount due|balance due|net payable|total due|amount)",
        RegexOption.IGNORE_CASE
    )
    private val taxKeywordRegex = Regex(
        "(cgst|sgst|igst|gst|vat|tax)",
        RegexOption.IGNORE_CASE
    )

    fun extract(text: String): ReceiptFields {
        val lines = text.split("\n").map { it.trim() }.filter { it.isNotBlank() }
        val merchant = extractMerchant(lines)
        val date = extractDate(text, lines)
        val total = extractTotalAmount(lines)

        return ReceiptFields(
            merchant = merchant,
            total = total,
            date = date,
            items = text
        )
    }

    private fun extractMerchant(lines: List<String>): String {
        if (lines.isEmpty()) return ""

        var bestLine = lines.first()
        var bestScore = Double.NEGATIVE_INFINITY

        for ((index, line) in lines.withIndex()) {
            val score = scoreMerchantLine(line, index)
            if (score > bestScore) {
                bestScore = score
                bestLine = line
            }
        }

        return bestLine
    }

    private fun scoreMerchantLine(line: String, index: Int): Double {
        if (line.length < 3) return Double.NEGATIVE_INFINITY
        if (line.length > 50) return Double.NEGATIVE_INFINITY

        val hasDigits = line.any { it.isDigit() }
        val alphaCount = line.count { it.isLetter() }

        var score = 0.0
        score += (40 - index * 3).coerceAtLeast(0).toDouble()
        score += alphaCount.toDouble()
        if (!hasDigits) score += 12.0
        if (line == line.uppercase(Locale.getDefault())) score += 4.0

        return score
    }

    private fun extractDate(text: String, lines: List<String>): String {
        val matcher = datePattern.matcher(text)
        if (!matcher.find()) return ""

        val matches = mutableListOf<String>()
        matcher.reset()
        while (matcher.find()) {
            matches.add(matcher.group())
        }

        if (matches.isEmpty()) return ""
        if (matches.size == 1) return matches.first()

        // Prefer dates near the top
        var bestDate = matches.first()
        var bestScore = Double.NEGATIVE_INFINITY
        for (date in matches) {
            val lineIndex = lines.indexOfFirst { it.contains(date) }.coerceAtLeast(0)
            val score = (20 - lineIndex).toDouble()
            if (score > bestScore) {
                bestScore = score
                bestDate = date
            }
        }
        return bestDate
    }

    private fun extractTotalAmount(lines: List<String>): Double {
        val keywordMatches = mutableListOf<Double>()
        val allNumbers = mutableListOf<Double>()

        for (line in lines) {
            val amounts = amountRegex.findAll(line)
                .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
                .filter { it > 0.0 }
                .toList()

            if (amounts.isEmpty()) continue

            allNumbers.addAll(amounts)

            val hasTotal = totalKeywordRegex.containsMatchIn(line)
            val hasTax = taxKeywordRegex.containsMatchIn(line)

            if (hasTotal && !hasTax) {
                keywordMatches.addAll(amounts)
            }
        }

        if (keywordMatches.isNotEmpty()) {
            return keywordMatches.maxOrNull() ?: 0.0
        }

        if (allNumbers.isEmpty()) return 0.0

        // Fallback to scoring when no keywords are present.
        var bestAmount = 0.0
        var bestScore = Double.NEGATIVE_INFINITY
        for ((index, line) in lines.withIndex()) {
            val amounts = amountRegex.findAll(line)
                .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
                .filter { it > 0.0 }
                .toList()

            if (amounts.isEmpty()) continue

            for (amount in amounts) {
                val score = scoreAmountLine(line, index, amount)
                if (score > bestScore || (score == bestScore && amount > bestAmount)) {
                    bestScore = score
                    bestAmount = amount
                }
            }
        }

        return bestAmount
    }

    private fun scoreAmountLine(line: String, index: Int, amount: Double): Double {
        var score = 0.0
        if (totalKeywordRegex.containsMatchIn(line)) score += 10.0
        if (taxKeywordRegex.containsMatchIn(line)) score -= 6.0
        if (line.contains("₹") || line.contains("$") || line.contains("€")) score += 4.0
        if (line.contains(".")) score += 2.0
        score += (index.toDouble() / 2.0) // lower lines get higher score
        score += amount / 1000.0
        return score
    }
}
