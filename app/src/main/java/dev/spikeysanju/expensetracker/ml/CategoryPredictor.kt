package dev.spikeysanju.expensetracker.ml

import dev.spikeysanju.expensetracker.model.Transaction
import kotlin.math.exp
import kotlin.math.ln

data class CategorySuggestion(
    val category: String,
    val confidence: Double
)

data class CategoryModel(
    val wordCounts: Map<String, Map<String, Int>>,
    val totalWords: Map<String, Int>,
    val docCounts: Map<String, Int>,
    val vocabulary: Set<String>,
    val totalDocs: Int
)

object CategoryPredictor {
    private const val ALPHA = 1.0
    private const val MIN_DOCS = 3

    fun train(transactions: List<Transaction>): CategoryModel? {
        if (transactions.isEmpty()) return null

        val wordCounts = mutableMapOf<String, MutableMap<String, Int>>()
        val totalWords = mutableMapOf<String, Int>()
        val docCounts = mutableMapOf<String, Int>()
        val vocabulary = mutableSetOf<String>()

        var totalDocs = 0

        for (transaction in transactions) {
            val category = transaction.tag.trim()
            if (category.isBlank()) continue

            val text = buildText(transaction)
            val tokens = tokenize(text)
            if (tokens.isEmpty()) continue

            totalDocs += 1
            docCounts[category] = (docCounts[category] ?: 0) + 1

            val categoryCounts = wordCounts.getOrPut(category) { mutableMapOf() }
            var catTotal = totalWords[category] ?: 0

            for (token in tokens) {
                vocabulary.add(token)
                categoryCounts[token] = (categoryCounts[token] ?: 0) + 1
                catTotal += 1
            }

            totalWords[category] = catTotal
        }

        if (totalDocs < MIN_DOCS) return null

        return CategoryModel(
            wordCounts = wordCounts,
            totalWords = totalWords,
            docCounts = docCounts,
            vocabulary = vocabulary,
            totalDocs = totalDocs
        )
    }

    fun suggest(model: CategoryModel?, text: String): CategorySuggestion? {
        if (model == null) return null
        val tokens = tokenize(text)
        if (tokens.isEmpty()) return null

        val vocabSize = model.vocabulary.size.coerceAtLeast(1)
        val scores = mutableMapOf<String, Double>()

        for ((category, docCount) in model.docCounts) {
            val prior = ln(docCount.toDouble() / model.totalDocs.toDouble())
            val totalWords = model.totalWords[category] ?: 0
            val wordCounts = model.wordCounts[category].orEmpty()

            var score = prior
            for (token in tokens) {
                val count = wordCounts[token] ?: 0
                val likelihood = (count + ALPHA) / (totalWords + ALPHA * vocabSize)
                score += ln(likelihood)
            }
            scores[category] = score
        }

        val best = scores.maxByOrNull { it.value } ?: return null

        val maxScore = best.value
        val sumExp = scores.values.sumOf { exp(it - maxScore) }
        val confidence = exp(best.value - maxScore) / sumExp

        return CategorySuggestion(best.key, confidence)
    }

    private fun buildText(transaction: Transaction): String {
        val parts = listOfNotNull(
            transaction.title,
            transaction.note,
            transaction.merchantName,
            transaction.items
        )
        return parts.joinToString(" ")
    }

    private fun tokenize(text: String): List<String> {
        return Regex("[a-z0-9]+")
            .findAll(text.lowercase())
            .map { it.value }
            .filter { it.length > 1 }
            .toList()
    }
}
