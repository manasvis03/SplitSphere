package com.example.splitsphere.domain.receipt

import com.example.splitsphere.domain.model.ParsedReceipt
import com.example.splitsphere.domain.model.ParsedReceiptItem
import java.util.Locale
import kotlin.math.roundToLong

object ReceiptParser {

    private val priceRegex = Regex("""\$?\s*(\d{1,5}(?:[.,]\d{2}))\b""")
    private val quantityItemRegex = Regex("""^(?:(\d+)\s*[xX@]\s+)?(.+?)\s+\$?(\d{1,5}[.,]\d{2})\b""")
    private val trailingPriceRegex = Regex("""^(.+?)\s+\$?(\d{1,5}[.,]\d{2})\b""")
    private val leadingPriceRegex = Regex("""^\$?(\d{1,5}[.,]\d{2})\s+(.+)""")
    private val dateRegex = Regex(
        """\b(\d{1,2}[/-]\d{1,2}[/-]\d{2,4}|\d{4}[/-]\d{1,2}[/-]\d{1,2}|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]* \d{1,2},? \d{4})\b""",
        RegexOption.IGNORE_CASE
    )

    private val ignoreKeywords = listOf(
        "subtotal", "sub total", "sub-total",
        "total", "grand total", "amount due", "total due", "balance due", "payment total", "net total",
        "tax", "state tax", "sales tax", "city tax", "vat", "gst", "hst",
        "tip", "gratuity", "service charge",
        "change", "cash", "credit", "debit", "visa", "mastercard", "mc", "amex", "discover", "card",
        "auth", "approval", "ref", "trans", "check", "account", "items sold", "item count", "saved",
        "thank you", "thanks", "welcome", "receipt", "order #", "table #", "guest #", "server",
        "tel", "fax", "phone", "www.", "http", "address", "store #"
    )

    fun parse(ocrText: String): ParsedReceipt {
        if (ocrText.isBlank()) return ParsedReceipt(rawText = ocrText)

        val lines = ocrText.lines().map { it.trim() }.filter { it.isNotBlank() }

        val merchantName = extractMerchantName(lines)
        val date = extractDate(lines)
        val (total, subtotal, tax, tip) = extractAmounts(lines)
        val lineItems = extractLineItems(lines)

        val finalSubtotal = subtotal ?: if (lineItems.isNotEmpty()) roundTwoDecimals(lineItems.sumOf { it.price * it.quantity }) else null
        val calculatedTotal = (finalSubtotal ?: 0.0) + (tax ?: 0.0) + (tip ?: 0.0)
        val finalTotal = total ?: if (calculatedTotal > 0.0) roundTwoDecimals(calculatedTotal) else null

        return ParsedReceipt(
            merchantName = merchantName,
            totalAmount = finalTotal,
            taxAmount = tax,
            tipAmount = tip,
            subtotalAmount = finalSubtotal,
            date = date,
            lineItems = lineItems,
            rawText = ocrText
        )
    }

    private fun extractMerchantName(lines: List<String>): String? {
        val topLines = lines.take(5)
        for (line in topLines) {
            val lower = line.lowercase(Locale.ROOT)

            if (dateRegex.containsMatchIn(line)) continue
            if (lower.contains("tel:") || lower.contains("phone") || lower.contains("www.") || lower.contains("http")) continue
            if (lower.contains("welcome to")) {
                val cleaned = line.replace("(?i)welcome to".toRegex(), "").trim()
                if (cleaned.isNotBlank()) return cleaned
            }
            if (lower.contains("receipt") || lower.contains("order #") || lower.contains("store #") || lower.contains("thank you")) continue
            if (line.matches(Regex("""\d+.*""")) && (lower.contains("st") || lower.contains("ave") || lower.contains("rd") || lower.contains("blvd") || lower.contains("drive") || lower.contains("way"))) continue

            if (!line.matches(Regex("""[\d\s.,$#-]+""")) && !ignoreKeywords.any { lower.contains(it) }) {
                return line.trim()
            }
        }
        return null
    }

    private fun extractDate(lines: List<String>): String? {
        for (line in lines) {
            val match = dateRegex.find(line)
            if (match != null) {
                return match.value
            }
        }
        return null
    }

    private data class ParsedAmounts(
        val total: Double?,
        val subtotal: Double?,
        val tax: Double?,
        val tip: Double?
    )

    private fun extractAmounts(lines: List<String>): ParsedAmounts {
        var total: Double? = null
        var subtotal: Double? = null
        var tax: Double? = null
        var tip: Double? = null

        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase(Locale.ROOT)

            if ((lower.contains("total") || lower.contains("amount due") || lower.contains("balance due"))
                && !lower.contains("subtotal") && !lower.contains("sub total") && !lower.contains("sub-total") && !lower.contains("tax") && !lower.contains("item")
            ) {
                val price = extractPriceFromLineOrNext(lines, i)
                if (price != null && (total == null || lower.contains("grand") || lower.contains("amount due"))) {
                    total = price
                }
            }

            if (lower.contains("subtotal") || lower.contains("sub total") || lower.contains("sub-total")) {
                val price = extractPriceFromLineOrNext(lines, i)
                if (price != null) {
                    subtotal = price
                }
            }

            if (lower.contains("tax") || lower.contains("vat") || lower.contains("gst") || lower.contains("hst")) {
                val price = extractPriceFromLineOrNext(lines, i)
                if (price != null) {
                    tax = price
                }
            }

            if (lower.contains("tip") || lower.contains("gratuity") || lower.contains("service charge")) {
                val price = extractPriceFromLineOrNext(lines, i)
                if (price != null) {
                    tip = price
                }
            }
        }

        return ParsedAmounts(total = total, subtotal = subtotal, tax = tax, tip = tip)
    }

    private fun extractPriceFromLineOrNext(lines: List<String>, index: Int): Double? {
        val currentLinePrice = parseLastPrice(lines[index])
        if (currentLinePrice != null) return currentLinePrice

        if (index + 1 < lines.size) {
            val nextLinePrice = parseFirstPrice(lines[index + 1])
            if (nextLinePrice != null) return nextLinePrice
        }
        return null
    }

    private fun parseLastPrice(line: String): Double? {
        val matches = priceRegex.findAll(line).toList()
        if (matches.isNotEmpty()) {
            val lastMatch = matches.last()
            val rawPrice = lastMatch.groupValues[1].replace(',', '.')
            return rawPrice.toDoubleOrNull()
        }
        return null
    }

    private fun parseFirstPrice(line: String): Double? {
        val match = priceRegex.find(line)
        if (match != null) {
            val rawPrice = match.groupValues[1].replace(',', '.')
            return rawPrice.toDoubleOrNull()
        }
        return null
    }

    private fun extractLineItems(lines: List<String>): List<ParsedReceiptItem> {
        val items = mutableListOf<ParsedReceiptItem>()

        for (line in lines) {
            val lower = line.lowercase(Locale.ROOT)

            if (ignoreKeywords.any { lower.contains(it) }) continue
            if (dateRegex.containsMatchIn(line)) continue
            if (lower.contains("tel:") || lower.contains("www.") || lower.contains("http")) continue

            val qtyMatch = quantityItemRegex.find(line)
            if (qtyMatch != null) {
                val qtyStr = qtyMatch.groupValues[1]
                val nameStr = qtyMatch.groupValues[2].trim()
                val priceStr = qtyMatch.groupValues[3].replace(',', '.')
                val price = priceStr.toDoubleOrNull()
                val qty = qtyStr.toIntOrNull() ?: 1

                if (price != null && price > 0.0 && isValidItemName(nameStr)) {
                    items.add(ParsedReceiptItem(name = cleanItemName(nameStr), price = price, quantity = qty))
                    continue
                }
            }

            val trailingMatch = trailingPriceRegex.find(line)
            if (trailingMatch != null) {
                val nameStr = trailingMatch.groupValues[1].trim()
                val priceStr = trailingMatch.groupValues[2].replace(',', '.')
                val price = priceStr.toDoubleOrNull()

                if (price != null && price > 0.0 && isValidItemName(nameStr)) {
                    items.add(ParsedReceiptItem(name = cleanItemName(nameStr), price = price))
                    continue
                }
            }

            val leadingMatch = leadingPriceRegex.find(line)
            if (leadingMatch != null) {
                val priceStr = leadingMatch.groupValues[1].replace(',', '.')
                val nameStr = leadingMatch.groupValues[2].trim()
                val price = priceStr.toDoubleOrNull()

                if (price != null && price > 0.0 && isValidItemName(nameStr)) {
                    items.add(ParsedReceiptItem(name = cleanItemName(nameStr), price = price))
                    continue
                }
            }
        }

        return items
    }

    private fun isValidItemName(name: String): Boolean {
        if (name.isBlank() || name.length < 2) return false
        val lower = name.lowercase(Locale.ROOT)
        if (ignoreKeywords.any { lower.contains(it) }) return false
        if (name.matches(Regex("""[\d\s.,$#-]+"""))) return false
        return true
    }

    private fun cleanItemName(name: String): String {
        return name
            .replace(Regex("""^\d+\s*[xX@]?\s+"""), "")
            .replace(Regex("""\s+[TF*]$"""), "")
            .replace(Regex("""\.{2,}"""), "")
            .trim()
    }

    private fun roundTwoDecimals(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
    }
}
