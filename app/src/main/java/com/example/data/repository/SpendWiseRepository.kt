package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.export.BackupManager
import com.example.data.export.CsvExporter
import com.example.data.export.ValidatedBackupData
import com.example.data.local.DefaultCategories
import com.example.data.local.SpendWiseDatabase
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.preferences.SettingsDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.time.YearMonth
import java.time.ZoneId

class SpendWiseRepository(
    private val database: SpendWiseDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val onLedgerDataChanged: () -> Unit = {}
) {
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val transactions: Flow<List<TransactionEntity>> = transactionDao.observeAll()
    val budgets: Flow<List<BudgetEntity>> = budgetDao.observeAll()
    val settings: Flow<AppSettings> = settingsDataStore.settingsFlow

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

    suspend fun updateCategory(category: CategoryEntity) =
        categoryDao.update(category)

    suspend fun deleteUnusedCategory(categoryId: Long): Boolean {
        val inUse = categoryDao.countTransactionsUsingCategory(categoryId)
        if (inUse > 0) return false
        database.withTransaction {
            budgetDao.deleteForCategory(categoryId)
            categoryDao.deleteById(categoryId)
        }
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

    /**
     * Copies budgets from the immediately preceding month into [targetYear]/[targetMonth].
     * Returns number of budgets copied.
     */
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
    suspend fun setDateFormat(format: DateFormatOption) = settingsDataStore.setDateFormat(format)
    suspend fun setFirstDayOfWeek(option: FirstDayOfWeekOption) = settingsDataStore.setFirstDayOfWeek(option)
    suspend fun setBiometricLockEnabled(enabled: Boolean) = settingsDataStore.setBiometricLockEnabled(enabled)

    // CSV Export
    suspend fun exportTransactionsCsv(
        startMillis: Long,
        endExclusiveMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<String, Int> {
        val settings = settingsDataStore.getSnapshot()
        val categoriesById = categoryDao.getAllSnapshot().associateBy { it.id }
        val txs = transactionDao.getInRangeSnapshot(startMillis, endExclusiveMillis)
        val csv = CsvExporter.generateCsv(
            transactions = txs,
            categoriesById = categoriesById,
            dateFormat = settings.dateFormat,
            zoneId = zoneId
        )
        return csv to txs.size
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
        onLedgerDataChanged()
    }
}
