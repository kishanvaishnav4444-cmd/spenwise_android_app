package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.export.BackupManager
import com.example.data.export.CsvExporter
import com.example.data.export.PdfBillData
import com.example.data.export.PdfBillExporter
import com.example.data.export.ValidatedBackupData
import com.example.data.local.DefaultCategories
import com.example.data.local.SpendWiseDatabase
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.preferences.SettingsDataStore
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.AppSettings
import com.example.domain.model.BalanceHealth
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.YearMonth
import java.time.ZoneId

class SpendWiseRepository(
    private val database: SpendWiseDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val onLedgerDataChanged: () -> Unit = {},
    private val onRemindersChanged: (AppSettings) -> Unit = {}
) {
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val settings: Flow<AppSettings> = settingsDataStore.settingsFlow

    /**
     * Reactive current-month remaining funds computed strictly from Monthly Budget + Month Income - Month Expenses.
     */
    val balanceHealth: Flow<BalanceHealth> = combine(transactions, budgets, settings) { allTxs, allBudgets, appSettings ->
        val zone = ZoneId.systemDefault()
        val currentYm = YearMonth.now(zone)
        val monthRange = DateUtils.getPeriodRange(
            com.example.domain.model.PeriodType.MONTH,
            currentYm.atDay(1),
            appSettings.firstDayOfWeek,
            zone
        )
        val monthTxs = allTxs.filter {
            it.timestampMillis >= monthRange.startMillis && it.timestampMillis < monthRange.endExclusiveMillis
        }
        val overallBudgetPaise = allBudgets.firstOrNull {
            it.year == currentYm.year &&
                it.month == currentYm.monthValue &&
                it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }?.limitPaise

        AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = monthTxs,
            lowBalanceThresholdPaise = appSettings.lowBalanceThresholdPaise,
            overallMonthlyBudgetPaise = overallBudgetPaise
        )
    }

    suspend fun getAvailableBalancePaise(): Long {
        val zone = ZoneId.systemDefault()
        val currentYm = YearMonth.now(zone)
        val appSettings = settingsDataStore.getSnapshot()
        val monthRange = DateUtils.getPeriodRange(
            com.example.domain.model.PeriodType.MONTH,
            currentYm.atDay(1),
            appSettings.firstDayOfWeek,
            zone
        )
        val monthTxs = transactionDao.getInRangeSnapshot(monthRange.startMillis, monthRange.endExclusiveMillis)
        val overallBudgetPaise = budgetDao.getForMonthSnapshot(currentYm.year, currentYm.monthValue)
            .firstOrNull { it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID }
            ?.limitPaise ?: 0L
        val totals = AnalyticsCalculator.calculateTotals(monthTxs)
        return overallBudgetPaise + totals.incomePaise - totals.expensePaise
    }

    fun observeTransactionById(id: Long): Flow<TransactionEntity?> = transactionDao.observeById(id)

    fun observeBudgetsForMonth(year: Int, month: Int): Flow<List<BudgetEntity>> =
        budgetDao.observeForMonth(year, month)

    suspend fun ensureDefaultCategoriesSeeded() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(DefaultCategories.list())
        }
    }

    // Transactions
    suspend fun getTransactionById(id: Long): TransactionEntity? = transactionDao.getById(id)

    suspend fun insertTransaction(transaction: TransactionEntity): Long =
        transactionDao.insert(transaction).also { onLedgerDataChanged() }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        transactionDao.update(transaction.copy(updatedAtMillis = System.currentTimeMillis()))
        onLedgerDataChanged()
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
        onLedgerDataChanged()
    }

    suspend fun deleteTransactionById(id: Long) {
        transactionDao.deleteById(id)
        onLedgerDataChanged()
    }

    // Categories
    suspend fun countTransactionsForCategory(categoryId: Long): Int =
        categoryDao.countTransactionsUsingCategory(categoryId)

    suspend fun insertCategory(category: CategoryEntity): Long =
        categoryDao.insert(category)

    suspend fun updateCategory(category: CategoryEntity) {
        categoryDao.update(category)
        onLedgerDataChanged()
    }

    suspend fun deleteUnusedCategory(categoryId: Long): Boolean {
        val inUse = categoryDao.countTransactionsUsingCategory(categoryId)
        if (inUse > 0) return false
        database.withTransaction {
            budgetDao.deleteForCategory(categoryId)
            categoryDao.deleteById(categoryId)
        }
        onLedgerDataChanged()
        return true
    }

    suspend fun reassignAndDeleteCategory(sourceCategoryId: Long, targetCategoryId: Long) {
        require(sourceCategoryId != targetCategoryId) { "Target category must differ from source category" }
        database.withTransaction {
            transactionDao.reassignCategory(
                sourceCategoryId = sourceCategoryId,
                targetCategoryId = targetCategoryId,
                updatedAt = System.currentTimeMillis()
            )
            budgetDao.deleteForCategory(sourceCategoryId)
            categoryDao.deleteById(sourceCategoryId)
        }
        onLedgerDataChanged()
    }

    // Budgets
    suspend fun upsertBudget(year: Int, month: Int, categoryId: Long, limitPaise: Long) {
        val existing = budgetDao.getForMonthSnapshot(year, month)
            .firstOrNull { it.categoryId == categoryId }
        val entity = if (existing != null) {
            existing.copy(limitPaise = limitPaise)
        } else {
            BudgetEntity(
                year = year,
                month = month,
                categoryId = categoryId,
                limitPaise = limitPaise
            )
        }
        budgetDao.upsert(entity)
        onLedgerDataChanged()
    }

    suspend fun deleteBudget(budgetId: Long) {
        budgetDao.deleteById(budgetId)
        onLedgerDataChanged()
    }

    suspend fun copyPreviousMonthBudgets(targetYear: Int, targetMonth: Int): Int {
        val prevYm = YearMonth.of(targetYear, targetMonth).minusMonths(1)
        val prevBudgets = budgetDao.getForMonthSnapshot(prevYm.year, prevYm.monthValue)
        if (prevBudgets.isEmpty()) return 0

        val currentExisting = budgetDao.getForMonthSnapshot(targetYear, targetMonth)
            .associateBy { it.categoryId }

        val toUpsert = prevBudgets.map { prev ->
            val existing = currentExisting[prev.categoryId]
            BudgetEntity(
                id = existing?.id ?: 0L,
                year = targetYear,
                month = targetMonth,
                categoryId = prev.categoryId,
                limitPaise = prev.limitPaise
            )
        }
        database.withTransaction {
            toUpsert.forEach { budgetDao.upsert(it) }
        }
        onLedgerDataChanged()
        return toUpsert.size
    }

    // Settings
    suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)
    suspend fun setThemePalette(palette: ThemePalette) = settingsDataStore.setThemePalette(palette)
    suspend fun setTextColorTheme(theme: TextColorTheme) = settingsDataStore.setTextColorTheme(theme)
    suspend fun setIconColorTheme(theme: IconColorTheme) = settingsDataStore.setIconColorTheme(theme)
    suspend fun setDateFormat(format: DateFormatOption) = settingsDataStore.setDateFormat(format)
    suspend fun setFirstDayOfWeek(option: FirstDayOfWeekOption) = settingsDataStore.setFirstDayOfWeek(option)
    suspend fun setBiometricLockEnabled(enabled: Boolean) = settingsDataStore.setBiometricLockEnabled(enabled)
    suspend fun setLowBalanceThresholdPaise(paise: Long) {
        settingsDataStore.setLowBalanceThresholdPaise(paise)
        onLedgerDataChanged()
    }
    suspend fun setBudgetWarningPercent(percent: Int) {
        settingsDataStore.setBudgetWarningPercent(percent)
        onLedgerDataChanged()
    }
    suspend fun setWarnOnInsufficientBalance(enabled: Boolean) = settingsDataStore.setWarnOnInsufficientBalance(enabled)
    suspend fun setBlockInsufficientBalance(enabled: Boolean) = settingsDataStore.setBlockInsufficientBalance(enabled)
    suspend fun setDefaultPaymentMethod(method: PaymentMethod) = settingsDataStore.setDefaultPaymentMethod(method)
    suspend fun setDefaultTransactionType(type: TransactionType) = settingsDataStore.setDefaultTransactionType(type)
    suspend fun setHideBalances(hidden: Boolean) = settingsDataStore.setHideBalances(hidden)
    suspend fun setShowDecimals(show: Boolean) = settingsDataStore.setShowDecimals(show)
    suspend fun setConfirmBeforeDelete(enabled: Boolean) = settingsDataStore.setConfirmBeforeDelete(enabled)

    suspend fun setDailyReminderConfig(enabled: Boolean, count: Int, times: List<String>) {
        settingsDataStore.setDailyReminderConfig(enabled, count, times)
        onRemindersChanged(settingsDataStore.getSnapshot())
    }

    suspend fun resetSettingsToDefaults() {
        settingsDataStore.resetPreferencesPreserveBackupTimestamp()
        onRemindersChanged(settingsDataStore.getSnapshot())
        onLedgerDataChanged()
    }

    // CSV Export
    suspend fun exportTransactionsCsv(
        startMillis: Long,
        endExclusiveMillis: Long,
        typeFilter: TransactionType? = null,
        includeSummaryRow: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<String, Int> {
        val settings = settingsDataStore.getSnapshot()
        val categoriesById = categoryDao.getAllSnapshot().associateBy { it.id }
        val txs = transactionDao.getInRangeSnapshot(startMillis, endExclusiveMillis)
            .let { list -> if (typeFilter != null) list.filter { it.type == typeFilter } else list }
        val csv = CsvExporter.generateCsv(
            transactions = txs,
            categoriesById = categoriesById,
            dateFormat = settings.dateFormat,
            zoneId = zoneId,
            includeSummaryRow = includeSummaryRow
        )
        return csv to txs.size
    }

    suspend fun exportFilteredTransactionsCsv(
        filteredTransactions: List<TransactionEntity>,
        includeSummaryRow: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<String, Int> {
        val settings = settingsDataStore.getSnapshot()
        val categoriesById = categoryDao.getAllSnapshot().associateBy { it.id }
        val csv = CsvExporter.generateCsv(
            transactions = filteredTransactions,
            categoriesById = categoriesById,
            dateFormat = settings.dateFormat,
            zoneId = zoneId,
            includeSummaryRow = includeSummaryRow
        )
        return csv to filteredTransactions.size
    }

    // PDF Bill Export
    private data class PdfBudgetContext(
        val overallBudgetPaise: Long?,
        val budgetPeriodLabel: String?,
        val budgetIncomePaise: Long?,
        val budgetSpentPaise: Long?
    )

    private fun resolvePdfBudgetContext(
        allBudgets: List<BudgetEntity>,
        allTransactions: List<TransactionEntity>,
        targetMonths: List<YearMonth>,
        zoneId: ZoneId
    ): PdfBudgetContext {
        val overallBudgets = allBudgets.filter { it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID }
        if (overallBudgets.isEmpty()) return PdfBudgetContext(null, null, null, null)

        val matched = if (targetMonths.isNotEmpty()) {
            val targetSet = targetMonths.toSet()
            overallBudgets.filter { YearMonth.of(it.year, it.month) in targetSet }
        } else {
            emptyList()
        }

        val chosen = when {
            matched.isNotEmpty() -> matched
            else -> {
                val nowYm = YearMonth.now(zoneId)
                val current = overallBudgets.firstOrNull { it.year == nowYm.year && it.month == nowYm.monthValue }
                listOfNotNull(current ?: overallBudgets.maxByOrNull { it.year * 12 + it.month })
            }
        }
        if (chosen.isEmpty()) return PdfBudgetContext(null, null, null, null)

        val chosenYmSet = chosen.map { YearMonth.of(it.year, it.month) }.toSet()
        val limitSum = chosen.sumOf { it.limitPaise }
        var incomeSum = 0L
        var spentSum = 0L
        for (tx in allTransactions) {
            if (YearMonth.from(DateUtils.toLocalDate(tx.timestampMillis, zoneId)) in chosenYmSet) {
                if (tx.type == TransactionType.INCOME) incomeSum += tx.amountPaise
                else spentSum += tx.amountPaise
            }
        }

        val label = if (chosen.size == 1) {
            val b = chosen.first()
            "${DateUtils.formatShortMonth(b.month)} ${b.year}"
        } else {
            "${chosen.size} budgeted months"
        }
        return PdfBudgetContext(
            overallBudgetPaise = limitSum,
            budgetPeriodLabel = label,
            budgetIncomePaise = incomeSum,
            budgetSpentPaise = spentSum
        )
    }

    suspend fun buildPdfBillForRange(
        startMillis: Long,
        endExclusiveMillis: Long,
        periodLabel: String,
        typeFilter: TransactionType? = null,
        includeCategorySummary: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PdfBillData {
        val settings = settingsDataStore.getSnapshot()
        val categoriesById = categoryDao.getAllSnapshot().associateBy { it.id }
        val allTransactions = transactionDao.getAllSnapshot()
        val allBudgets = budgetDao.getAllSnapshot()

        val allInRange = transactionDao.getInRangeSnapshot(startMillis, endExclusiveMillis)
        val txs = if (typeFilter != null) allInRange.filter { it.type == typeFilter } else allInRange
        val periodUnfilteredIncome = allInRange
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountPaise }

        val targetMonths = if (startMillis > 0L && endExclusiveMillis < Long.MAX_VALUE) {
            val startYm = YearMonth.from(DateUtils.toLocalDate(startMillis, zoneId))
            val endYm = YearMonth.from(DateUtils.toLocalDate((endExclusiveMillis - 1L).coerceAtLeast(startMillis), zoneId))
            buildList {
                var cur = startYm
                while (!cur.isAfter(endYm) && size < 120) {
                    add(cur)
                    cur = cur.plusMonths(1)
                }
            }
        } else {
            emptyList()
        }

        val budgetCtx = resolvePdfBudgetContext(allBudgets, allTransactions, targetMonths, zoneId)
        val isMultiMonthExport = targetMonths.size > 1
        val effectiveBudgetIncome = if (isMultiMonthExport && budgetCtx.overallBudgetPaise != null) {
            periodUnfilteredIncome
        } else {
            budgetCtx.budgetIncomePaise
        }
        val effectiveBudgetSpent = if (isMultiMonthExport && budgetCtx.overallBudgetPaise != null) {
            allInRange.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }
        } else {
            budgetCtx.budgetSpentPaise
        }
        val billTitle = when (typeFilter) {
            TransactionType.EXPENSE -> "Expense Bill & Summary"
            TransactionType.INCOME -> "Income Statement"
            null -> "Personal Finance Bill & Statement"
        }
        return PdfBillExporter.buildBillData(
            transactions = txs,
            categoriesById = categoriesById,
            periodLabel = periodLabel,
            title = billTitle,
            dateFormat = settings.dateFormat,
            includeCategorySummary = includeCategorySummary,
            zoneId = zoneId,
            overallBudgetPaise = budgetCtx.overallBudgetPaise,
            budgetPeriodLabel = budgetCtx.budgetPeriodLabel,
            budgetIncomePaise = effectiveBudgetIncome,
            budgetSpentPaise = effectiveBudgetSpent,
            periodUnfilteredIncomePaise = periodUnfilteredIncome,
            isSingleReceipt = false
        )
    }

    suspend fun buildPdfBillForTransactions(
        transactions: List<TransactionEntity>,
        periodLabel: String,
        title: String = "Personal Finance Bill & Statement",
        includeCategorySummary: Boolean = true,
        isSingleReceipt: Boolean = false,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PdfBillData {
        val settings = settingsDataStore.getSnapshot()
        val categoriesById = categoryDao.getAllSnapshot().associateBy { it.id }
        val allTransactions = transactionDao.getAllSnapshot()
        val allBudgets = budgetDao.getAllSnapshot()

        val uniqueMonths = transactions
            .map { YearMonth.from(DateUtils.toLocalDate(it.timestampMillis, zoneId)) }
            .distinct()
        val budgetCtx = resolvePdfBudgetContext(allBudgets, allTransactions, uniqueMonths, zoneId)

        return PdfBillExporter.buildBillData(
            transactions = transactions,
            categoriesById = categoriesById,
            periodLabel = periodLabel,
            title = title,
            dateFormat = settings.dateFormat,
            includeCategorySummary = includeCategorySummary,
            zoneId = zoneId,
            overallBudgetPaise = budgetCtx.overallBudgetPaise,
            budgetPeriodLabel = budgetCtx.budgetPeriodLabel,
            budgetIncomePaise = budgetCtx.budgetIncomePaise,
            budgetSpentPaise = budgetCtx.budgetSpentPaise,
            periodUnfilteredIncomePaise = null,
            isSingleReceipt = isSingleReceipt
        )
    }

    suspend fun countTransactionsInRange(
        startMillis: Long,
        endExclusiveMillis: Long,
        typeFilter: TransactionType? = null
    ): Int {
        val txs = transactionDao.getInRangeSnapshot(startMillis, endExclusiveMillis)
        return if (typeFilter != null) txs.count { it.type == typeFilter } else txs.size
    }

    // Full JSON Backup & Restore
    suspend fun createFullBackupJson(): String {
        val now = System.currentTimeMillis()
        val settings = settingsDataStore.getSnapshot()
        val cats = categoryDao.getAllSnapshot()
        val txs = transactionDao.getAllSnapshot()
        val bdgs = budgetDao.getAllSnapshot()
        val json = BackupManager.exportToJson(
            settings = settings,
            categories = cats,
            transactions = txs,
            budgets = bdgs,
            exportedAtMillis = now
        )
        settingsDataStore.setLastBackupTimestamp(now)
        return json
    }

    suspend fun restoreFromBackup(validated: ValidatedBackupData) {
        database.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            categoryDao.deleteAll()
            categoryDao.insertAll(validated.categories)
            transactionDao.insertAll(validated.transactions)
            budgetDao.insertAll(validated.budgets)
        }
        settingsDataStore.applyRestoredSettings(validated.settings)
        onRemindersChanged(validated.settings)
        onLedgerDataChanged()
    }

    suspend fun deleteAllData() {
        database.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            categoryDao.deleteAll()
            categoryDao.insertAll(DefaultCategories.list())
        }
        settingsDataStore.resetAll()
        onRemindersChanged(AppSettings())
        onLedgerDataChanged()
    }
}
