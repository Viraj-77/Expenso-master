package dev.spikeysanju.expensetracker.ml

import dev.spikeysanju.expensetracker.utils.Constants
import java.util.Locale
import javax.inject.Inject

/**
 * Rule-based item classifier for receipt line items.
 */
class ItemCategorizer @Inject constructor() {

    private val categoryKeywords = mapOf(
        "Healthcare" to listOf(
            "medicine", "tablet", "capsule", "syrup", "injection", "bandage",
            "paracetamol", "aspirin", "antibiotic", "ointment", "drops", "vitamin",
            "supplement", "pharmacy", "medical", "pain"
        ),
        "Food" to listOf(
            "milk", "bread", "egg", "rice", "flour", "atta", "dal", "oil", "vegetable",
            "fruit", "butter", "cheese", "sugar", "salt", "spice", "biscuit", "cookie",
            "pasta", "noodle", "cereal", "chocolate"
        ),
        "Personal Spending" to listOf(
            "shampoo", "soap", "toothpaste", "toothbrush", "deodorant", "perfume", "cream",
            "lotion", "face wash", "shaving", "razor", "sanitizer", "cosmetic", "kajal"
        ),
        "Beverages" to listOf(
            "coffee", "tea", "juice", "cola", "pepsi", "coke", "sprite", "water", "soda"
        ),
        "Miscellaneous" to listOf(
            "snack", "chips", "namkeen", "wafer", "popcorn"
        ),
        "Utilities" to listOf(
            "detergent", "cleaner", "dishwash", "broom", "mop", "foil", "napkin"
        )
    )

    private val categoryIdIndex = Constants.transactionTags.withIndex().associate { (index, name) ->
        name to (index + 1)
    }

    suspend fun categorizeItem(itemName: String): CategorizedItem {
        val normalizedName = itemName.lowercase(Locale.getDefault()).trim()

        var bestCategory: String? = null
        var bestConfidence = 0.0f

        for ((category, keywords) in categoryKeywords) {
            val hits = keywords.count { keyword -> normalizedName.contains(keyword) }
            if (hits <= 0) continue

            val confidence = hits.toFloat() / keywords.size.toFloat()
            if (confidence > bestConfidence) {
                bestCategory = category
                bestConfidence = confidence
            }
        }

        val finalCategory = bestCategory ?: "Shopping"
        val finalConfidence = if (bestCategory == null) 0.3f else bestConfidence

        return CategorizedItem(
            categoryId = categoryIdIndex[finalCategory] ?: 10,
            categoryName = finalCategory,
            confidence = finalConfidence
        )
    }

    suspend fun categorizeItems(items: List<RawReceiptItem>): List<CategorizedReceiptItem> {
        return items.map { item ->
            val category = categorizeItem(item.name)
            val unitPrice = if (item.quantity <= 0) item.price else item.price / item.quantity
            CategorizedReceiptItem(
                name = item.name,
                quantity = item.quantity,
                unitPrice = unitPrice,
                totalPrice = item.price,
                categoryId = category.categoryId,
                categoryName = category.categoryName,
                confidence = category.confidence
            )
        }
    }
}

data class CategorizedItem(
    val categoryId: Int,
    val categoryName: String,
    val confidence: Float
)

data class CategorizedReceiptItem(
    val name: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
    val categoryId: Int,
    val categoryName: String,
    val confidence: Float
)
