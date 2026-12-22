package com.example.data.export

import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.DateFormatOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import java.time.ZoneId

/**
 * Exports transactions to RFC 4180 CSV encoded in UTF-8 with BOM so Excel & Google Sheets
 * detect UTF-8 automatically, treat INR amounts as plain numbers, and safely neutralize CSV formulas.
 */
object CsvExporter {

    private const val UTF8_BOM = "\uFEFF"
    private const val HEADER =
        "Date,Time,Type,Category,Description,Amount (INR),Signed Amount (INR),Payment Method,Tags,Notes"

    fun generateCsv(
        transactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        dateFormat: DateFormatOption = DateFormatOption.DD_MM_YYYY,
        zoneId: ZoneId = ZoneId.systemDefault(),
        includeBom: Boolean = true,
        includeSummaryRow: Boolean = false
    ): String {
        val sb = StringBuilder()
        if (includeBom) sb.append(UTF8_BOM)
        sb.append(HEADER).append("\r\n")

        val sorted = transactions.sortedWith(
            compareByDescending<TransactionEntity> { it.timestampMillis }.thenByDescending { it.id }
        )

        var totalIncomePaise = 0L
        var totalExpensePaise = 0L

        for (tx in sorted) {
            val dateStr = DateUtils.formatDate(tx.timestampMillis, dateFormat, zoneId)
            val timeStr = DateUtils.formatTime24(tx.timestampMillis, zoneId)
            val typeStr = tx.type.label
            val categoryName = categoriesById[tx.categoryId]?.name ?: "Unknown"
            val plainAmount = MoneyFormatter.paiseToPlainDecimal(tx.amountPaise)
            val signedPaise = if (tx.type == TransactionType.EXPENSE) -tx.amountPaise else tx.amountPaise
            val signedAmount = MoneyFormatter.paiseToPlainDecimal(signedPaise)
            val methodStr = tx.paymentMethod.label

            if (tx.type == TransactionType.INCOME) {
                totalIncomePaise += tx.amountPaise
            } else {
                totalExpensePaise += tx.amountPaise
            }

            sb.append(escapeTextCell(dateStr)).append(',')
            sb.append(escapeTextCell(timeStr)).append(',')
            sb.append(escapeTextCell(typeStr)).append(',')
            sb.append(escapeTextCell(categoryName)).append(',')
            val exportedNotes = when {
                tx.title.isNotBlank() && tx.description.isNotBlank() && tx.notes.isNotBlank() -> "${tx.description} | ${tx.notes}"
                tx.title.isNotBlank() && tx.description.isNotBlank() -> tx.description
                else -> tx.notes
            }
            sb.append(escapeTextCell(tx.displayTitle)).append(',')
            sb.append(plainAmount).append(',')
            sb.append(signedAmount).append(',')
            sb.append(escapeTextCell(methodStr)).append(',')
            sb.append(escapeTextCell(tx.tags)).append(',')
            sb.append(escapeTextCell(exportedNotes)).append("\r\n")
        }

        if (includeSummaryRow && sorted.isNotEmpty()) {
            val netPaise = totalIncomePaise - totalExpensePaise
            sb.append("\r\n")
            sb.append(",,,Summary,Total Income,")
                .append(MoneyFormatter.paiseToPlainDecimal(totalIncomePaise))
                .append(',')
                .append(MoneyFormatter.paiseToPlainDecimal(totalIncomePaise))
                .append(",,,\r\n")
            sb.append(",,,Summary,Total Expenses,")
                .append(MoneyFormatter.paiseToPlainDecimal(totalExpensePaise))
                .append(',')
                .append(MoneyFormatter.paiseToPlainDecimal(-totalExpensePaise))
                .append(",,,\r\n")
            sb.append(",,,Summary,Net Savings,")
                .append(MoneyFormatter.paiseToPlainDecimal(netPaise))
                .append(',')
                .append(MoneyFormatter.paiseToPlainDecimal(netPaise))
                .append(",,,\r\n")
        }

        return sb.toString()
    }

    /**
     * RFC 4180 CSV escaping plus spreadsheet formula-injection neutralization for text cells.
     */
    internal fun escapeTextCell(rawValue: String): String {
        val safeValue = if (rawValue.isNotEmpty() && rawValue[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$rawValue"
        } else {
            rawValue
        }
        val needsQuotes = safeValue.contains(',') ||
            safeValue.contains('"') ||
            safeValue.contains('\n') ||
            safeValue.contains('\r')
        return if (needsQuotes) {
            "\"${safeValue.replace("\"", "\"\"")}\""
        } else {
            safeValue
        }
    }
}
