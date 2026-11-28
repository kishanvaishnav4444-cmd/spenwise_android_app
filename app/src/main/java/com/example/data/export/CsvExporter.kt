package com.example.data.export

import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.DateFormatOption
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import java.time.ZoneId

/**
 * Exports transactions to RFC 4180 CSV encoded in UTF-8 with BOM so Excel & Google Sheets
 * detect UTF-8 automatically and treat INR amounts as plain numbers.
 */
object CsvExporter {

    private const val UTF8_BOM = "\uFEFF"
    private const val HEADER = "Date,Time,Type,Category,Description,Amount (INR),Payment Method,Tags,Notes"

    fun generateCsv(
        transactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        dateFormat: DateFormatOption = DateFormatOption.DD_MM_YYYY,
        zoneId: ZoneId = ZoneId.systemDefault(),
        includeBom: Boolean = true
    ): String {
        val sb = StringBuilder()
        if (includeBom) sb.append(UTF8_BOM)
        sb.append(HEADER).append("\r\n")

        val sorted = transactions.sortedWith(
            compareByDescending<TransactionEntity> { it.timestampMillis }.thenByDescending { it.id }
        )

        for (tx in sorted) {
            val dateStr = DateUtils.formatDate(tx.timestampMillis, dateFormat, zoneId)
            val timeStr = DateUtils.formatTime24(tx.timestampMillis, zoneId)
            val typeStr = tx.type.label
            val categoryName = categoriesById[tx.categoryId]?.name ?: "Unknown"
            val plainAmount = MoneyFormatter.paiseToPlainDecimal(tx.amountPaise)
            val methodStr = tx.paymentMethod.label

            sb.append(escapeCsv(dateStr)).append(',')
            sb.append(escapeCsv(timeStr)).append(',')
            sb.append(escapeCsv(typeStr)).append(',')
            sb.append(escapeCsv(categoryName)).append(',')
            sb.append(escapeCsv(tx.description)).append(',')
            sb.append(plainAmount).append(',')
            sb.append(escapeCsv(methodStr)).append(',')
            sb.append(escapeCsv(tx.tags)).append(',')
            sb.append(escapeCsv(tx.notes)).append("\r\n")
        }

        return sb.toString()
    }

    internal fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
