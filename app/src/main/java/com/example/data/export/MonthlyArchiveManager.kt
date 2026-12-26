package com.example.data.export

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@JsonClass(generateAdapter = true)
data class ArchivedTransactionDto(
    val type: String,
    val amountPaise: Long,
    val categoryId: Long,
    val categoryName: String = "",
    val title: String = "",
    val description: String = "",
    val timestampMillis: Long,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentMethodName: String = "",
    val bankKey: String = "",
    val bankName: String = "",
    val createdAtMillis: Long = timestampMillis,
    val updatedAtMillis: Long = timestampMillis
)

@JsonClass(generateAdapter = true)
data class ArchivedBudgetDto(
    val year: Int,
    val month: Int,
    val categoryId: Long,
    val limitPaise: Long
)

@JsonClass(generateAdapter = true)
data class MonthlyArchivePayload(
    val modeId: Long,
    val year: Int,
    val month: Int,
    val archivedAtMillis: Long,
    val totalIncomePaise: Long,
    val totalExpensePaise: Long,
    val transactionCount: Int,
    val transactions: List<ArchivedTransactionDto>,
    val budgets: List<ArchivedBudgetDto>
)

data class MonthlyArchiveSummary(
    val yearMonth: YearMonth,
    val label: String,
    val activeTxCount: Int,
    val activeIncomePaise: Long,
    val activeExpensePaise: Long,
    val hasArchiveFile: Boolean,
    val archiveFileSizeBytes: Long,
    val archivedTxCount: Int,
    val archivedIncomePaise: Long,
    val archivedExpensePaise: Long,
    val archivedAtMillis: Long?
)

/**
 * Stores and manages month-wise JSON archive files on internal app storage:
 *   <baseDir>/monthly_archives/mode_<modeId>/<YYYY-MM>.json
 * Requires zero storage permissions and allows keeping the live Room database fast
 * while retaining full historical month records and instant restore/export.
 */
class MonthlyArchiveManager(private val baseDir: File) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(MonthlyArchivePayload::class.java).indent("  ")

    private fun modeDir(modeId: Long): File =
        File(baseDir, "monthly_archives/mode_$modeId").apply { mkdirs() }

    fun archiveFileFor(modeId: Long, ym: YearMonth): File =
        File(modeDir(modeId), "${ym.year}-${ym.monthValue.toString().padStart(2, '0')}.json")

    fun writeArchive(
        modeId: Long,
        ym: YearMonth,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        archivedAtMillis: Long = System.currentTimeMillis()
    ): File {
        var inc = 0L
        var exp = 0L
        val txDtos = transactions.map { tx ->
            if (tx.type == TransactionType.INCOME) inc += tx.amountPaise else exp += tx.amountPaise
            ArchivedTransactionDto(
                type = tx.type.name,
                amountPaise = tx.amountPaise,
                categoryId = tx.categoryId,
                categoryName = categoriesById[tx.categoryId]?.name.orEmpty(),
                title = tx.title,
                description = tx.description,
                timestampMillis = tx.timestampMillis,
                paymentMethod = tx.paymentMethod.name,
                paymentMethodName = tx.paymentMethodName,
                bankKey = tx.bankKey,
                bankName = tx.bankName,
                createdAtMillis = tx.createdAtMillis,
                updatedAtMillis = tx.updatedAtMillis
            )
        }
        val bdgDtos = budgets.map {
            ArchivedBudgetDto(
                year = it.year,
                month = it.month,
                categoryId = it.categoryId,
                limitPaise = it.limitPaise
            )
        }
        val payload = MonthlyArchivePayload(
            modeId = modeId,
            year = ym.year,
            month = ym.monthValue,
            archivedAtMillis = archivedAtMillis,
            totalIncomePaise = inc,
            totalExpensePaise = exp,
            transactionCount = txDtos.size,
            transactions = txDtos,
            budgets = bdgDtos
        )
        val file = archiveFileFor(modeId, ym)
        file.writeText(adapter.toJson(payload))
        return file
    }

    fun readArchive(modeId: Long, ym: YearMonth): MonthlyArchivePayload? {
        val file = archiveFileFor(modeId, ym)
        if (!file.exists()) return null
        return runCatching { adapter.fromJson(file.readText()) }.getOrNull()
    }

    fun readArchiveJson(modeId: Long, ym: YearMonth): String? {
        val file = archiveFileFor(modeId, ym)
        return if (file.exists()) runCatching { file.readText() }.getOrNull() else null
    }

    fun listArchiveFiles(modeId: Long): List<YearMonth> {
        val dir = modeDir(modeId)
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty()
        return files.mapNotNull { file ->
            val base = file.nameWithoutExtension
            val parts = base.split("-")
            if (parts.size != 2) return@mapNotNull null
            val year = parts[0].toIntOrNull() ?: return@mapNotNull null
            val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return@mapNotNull null
            YearMonth.of(year, month)
        }.sortedDescending()
    }

    fun deleteArchive(modeId: Long, ym: YearMonth): Boolean {
        val file = archiveFileFor(modeId, ym)
        return if (file.exists()) file.delete() else false
    }

    fun restoreToEntities(
        payload: MonthlyArchivePayload,
        targetModeId: Long,
        existingCategories: List<CategoryEntity>
    ): Pair<List<TransactionEntity>, List<BudgetEntity>> {
        val catById = existingCategories.associateBy { it.id }
        val fallbackExpenseId = existingCategories.firstOrNull { it.type == TransactionType.EXPENSE }?.id ?: 0L
        val fallbackIncomeId = existingCategories.firstOrNull { it.type == TransactionType.INCOME }?.id ?: fallbackExpenseId

        val txs = payload.transactions.map { dto ->
            val txType = runCatching { TransactionType.valueOf(dto.type) }.getOrDefault(TransactionType.EXPENSE)
            val resolvedCatId = when {
                dto.categoryId in catById -> dto.categoryId
                dto.categoryName.isNotBlank() -> existingCategories.firstOrNull {
                    it.name.equals(dto.categoryName, ignoreCase = true) && it.type == txType
                }?.id ?: if (txType == TransactionType.INCOME) fallbackIncomeId else fallbackExpenseId
                else -> if (txType == TransactionType.INCOME) fallbackIncomeId else fallbackExpenseId
            }
            val method = runCatching { PaymentMethod.valueOf(dto.paymentMethod) }.getOrDefault(PaymentMethod.UPI)
            TransactionEntity(
                id = 0L,
                modeId = targetModeId,
                type = txType,
                amountPaise = dto.amountPaise,
                categoryId = resolvedCatId,
                title = dto.title,
                description = dto.description,
                timestampMillis = dto.timestampMillis,
                paymentMethod = method,
                paymentMethodName = dto.paymentMethodName,
                bankKey = dto.bankKey,
                bankName = dto.bankName,
                createdAtMillis = dto.createdAtMillis,
                updatedAtMillis = dto.updatedAtMillis
            )
        }
        val budgets = payload.budgets.map { dto ->
            BudgetEntity(
                id = 0L,
                modeId = targetModeId,
                year = dto.year,
                month = dto.month,
                categoryId = dto.categoryId,
                limitPaise = dto.limitPaise
            )
        }
        return txs to budgets
    }

    fun buildSummaries(
        modeId: Long,
        activeTransactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MonthlyArchiveSummary> {
        val grouped = activeTransactions.groupBy { YearMonth.from(DateUtils.toLocalDate(it.timestampMillis, zoneId)) }
        val archivedMonths = listArchiveFiles(modeId)
        val allMonths = (grouped.keys + archivedMonths).distinct().sortedDescending()
        val labelFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

        return allMonths.map { ym ->
            val list = grouped[ym].orEmpty()
            var activeInc = 0L
            var activeExp = 0L
            list.forEach { tx ->
                if (tx.type == TransactionType.INCOME) activeInc += tx.amountPaise else activeExp += tx.amountPaise
            }
            val file = archiveFileFor(modeId, ym)
            val payload = if (file.exists()) readArchive(modeId, ym) else null
            MonthlyArchiveSummary(
                yearMonth = ym,
                label = ym.format(labelFmt),
                activeTxCount = list.size,
                activeIncomePaise = activeInc,
                activeExpensePaise = activeExp,
                hasArchiveFile = file.exists() && payload != null,
                archiveFileSizeBytes = if (file.exists()) file.length() else 0L,
                archivedTxCount = payload?.transactionCount ?: 0,
                archivedIncomePaise = payload?.totalIncomePaise ?: 0L,
                archivedExpensePaise = payload?.totalExpensePaise ?: 0L,
                archivedAtMillis = payload?.archivedAtMillis
            )
        }
    }

    companion object {
        /**
         * Returns the earliest YearMonth that should remain in the active ledger
         * when retentionMonths > 0 (e.g., retentionMonths = 12 keeps current month + 11 prior months).
         */
        fun cutoffYearMonth(currentMonth: YearMonth, retentionMonths: Int): YearMonth? {
            if (retentionMonths <= 0) return null
            return currentMonth.minusMonths((retentionMonths - 1).coerceAtLeast(0).toLong())
        }
    }
}
