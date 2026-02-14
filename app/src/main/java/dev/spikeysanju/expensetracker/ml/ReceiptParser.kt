package dev.spikeysanju.expensetracker.ml

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

/**
 * Parses receipt image and extracts merchant, date, line items and total amount.
 */
class ReceiptParser @Inject constructor() {

    suspend fun parseReceipt(imageBitmap: Bitmap): ReceiptParseResult {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val visionImage = InputImage.fromBitmap(imageBitmap, 0)
        val result = recognizer.process(visionImage).await()

        val extractedText = result.text
        val lines = result.textBlocks.flatMap { block -> block.lines }

        val merchantName = extractMerchantName(lines)
        val receiptDate = extractDate(extractedText)
        val items = extractLineItems(lines)
        val totalAmount = extractTotalAmount(lines)

        return ReceiptParseResult(
            merchantName = merchantName,
            date = receiptDate,
            items = items,
            totalAmount = totalAmount,
            rawText = extractedText
        )
    }

    private fun extractLineItems(lines: List<Text.Line>): List<RawReceiptItem> {
        val items = mutableListOf<RawReceiptItem>()
        val pricePattern = """(?:Rs\\.?|INR|\\u20B9)?\\s*(\\d{1,6}(?:,\\d{3})*(?:\\.\\d{1,2})?)\\s*$""".toRegex(RegexOption.IGNORE_CASE)
        val quantityPattern = """(\\d+)\\s*[xX]\\s*(.+)""".toRegex()

        for (line in lines) {
            val lineText = line.text.trim()
            if (lineText.isBlank() || isHeaderOrFooter(lineText)) continue

            val priceMatch = pricePattern.find(lineText) ?: continue
            val price = priceMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: continue
            if (price <= 0.0) continue

            val candidateName = lineText.substringBefore(priceMatch.value).trim()
            if (candidateName.length < 2) continue

            val qtyMatch = quantityPattern.find(candidateName)
            val quantity = qtyMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
            val cleanName = qtyMatch?.groupValues?.getOrNull(2)?.trim() ?: candidateName

            if (cleanName.isNotBlank()) {
                items.add(
                    RawReceiptItem(
                        name = cleanName,
                        quantity = quantity,
                        price = price
                    )
                )
            }
        }

        return items
    }

    private fun extractMerchantName(lines: List<Text.Line>): String? {
        return lines
            .asSequence()
            .map { it.text.trim() }
            .firstOrNull { it.isNotBlank() && it.none(Char::isDigit) }
    }

    private fun extractDate(text: String): Long {
        val datePatterns = listOf(
            """(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})""".toRegex(),
            """(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2})""".toRegex()
        )
        val parseFormats = listOf("dd/MM/yyyy", "dd-MM-yyyy", "dd/MM/yy", "dd-MM-yy")

        for (pattern in datePatterns) {
            val match = pattern.find(text) ?: continue
            val value = match.value
            for (format in parseFormats) {
                val parsed = runCatching {
                    SimpleDateFormat(format, Locale.getDefault()).parse(value)
                }.getOrNull()
                if (parsed != null) {
                    return parsed.time
                }
            }
        }

        return System.currentTimeMillis()
    }

    private fun extractTotalAmount(lines: List<Text.Line>): Double {
        val totalKeywords = listOf("total", "grand total", "amount", "net amount", "amount due")
        val pricePattern = """(?:Rs\\.?|INR|\\u20B9)?\\s*(\\d{1,6}(?:,\\d{3})*(?:\\.\\d{1,2})?)""".toRegex(RegexOption.IGNORE_CASE)

        for (line in lines.asReversed()) {
            val lineText = line.text.lowercase(Locale.getDefault())
            if (totalKeywords.none { keyword -> lineText.contains(keyword) }) continue

            val match = pricePattern.find(line.text) ?: continue
            val amount = match.groupValues[1].replace(",", "").toDoubleOrNull()
            if (amount != null && amount > 0.0) return amount
        }

        return 0.0
    }

    private fun isHeaderOrFooter(text: String): Boolean {
        val skipKeywords = listOf(
            "welcome", "thank you", "visit again", "customer copy", "gst", "tax",
            "phone", "address", "bill no", "invoice no", "cashier"
        )
        val lower = text.lowercase(Locale.getDefault())
        return skipKeywords.any { keyword -> lower.contains(keyword) }
    }
}

data class ReceiptParseResult(
    val merchantName: String?,
    val date: Long,
    val items: List<RawReceiptItem>,
    val totalAmount: Double,
    val rawText: String
)

data class RawReceiptItem(
    val name: String,
    val quantity: Int,
    val price: Double
)
