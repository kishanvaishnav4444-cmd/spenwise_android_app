package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.export.BackupManager
import com.example.data.export.CsvExporter
import com.example.data.export.MonthlyArchiveManager
import com.example.data.export.MonthlyArchiveSummary
import com.example.data.export.PdfBillData
import com.example.data.export.PdfBillExporter
import com.example.data.export.ValidatedBackupData
import com.example.data.local.DefaultCategories
import com.example.data.local.SpendWiseDatabase
import com.example.data.local.entity.AppModeEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.BusinessEntryEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanPaymentEntity
import com.example.data.local.entity.ModeRecordEntity
import com.example.data.local.entity.StockEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserBankEntity
import com.example.data.preferences.SettingsDataStore
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.AppModeIds
import com.example.domain.model.AppModeKind
import com.example.domain.model.AppSettings
import com.example.domain.model.BalanceHealth
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
import com.example.domain.model.IndianBankTemplate
import com.example.domain.model.IndianBanksCatalog
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.StockExchange
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class SpendWiseRepository(
    private val database: SpendWiseDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val archiveManager: MonthlyArchiveManager? = null,
    private val onLedgerDataChanged: () -> Unit = {},
    private val onRemindersChanged: (AppSettings) -> Unit = {}
) {
    private val carryoverMutex = Mutex()
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val budgetDao = database.budgetDao()
    private val appModeDao = database.appModeDao()
    private val stockEntryDao = database.stockEntryDao()
    private val loanDao = database.loanDao()
    private val loanPaymentDao = database.loanPaymentDao()
    private val businessEntryDao = database.businessEntryDao()
    private val modeRecordDao = database.modeRecordDao()
    private val customPaymentMethodDao = database.customPaymentMethodDao()
    private val userBankDao = database.userBankDao()

    val modes: Flow<List<AppModeEntity>> = appModeDao.observeAll()
    val activeModeId: Flow<Long> = settingsDataStore.activeModeIdFlow
    val storageTreeUriFlow: Flow<String?> = settingsDataStore.storageTreeUriFlow
    val handledCarryoverMonthsFlow: Flow<Set<String>> = settingsDataStore.handledCarryoverMonthsFlow

    val activeMode: Flow<AppModeEntity> = combine(modes, activeModeId) { allModes, selectedId ->
        allModes.firstOrNull { it.id == selectedId }
            ?: allModes.firstOrNull { it.id == AppModeIds.PERSONAL }
            ?: AppModeEntity.defaultPersonal()
    }

    val activeModeSettings: Flow<ModeSpecificSettings> = combine(
        activeMode,
        settingsDataStore.settingsFlow
    ) { mode, globalSettings ->
        val fallback = if (mode.id == AppModeIds.PERSONAL) {
            ModeSpecificSettings.fromAppSettings(globalSettings)
        } else {
            ModeSpecificSettings.defaultForType(mode.specializedType)
        }
        mode.parsedSettings(fallback)
    }

    /**
     * Effective AppSettings for the currently active mode — merges global device settings
     * (date format, first day of week, app lock, reminders, backup timestamp) with the active
     * mode's independent per-mode theme, colors, alerts, and display preferences.
     */
    val settings: Flow<AppSettings> = combine(
        settingsDataStore.settingsFlow,
        activeModeSettings
    ) { globalSettings, modePrefs ->
        modePrefs.applyToAppSettings(globalSettings)
    }

    val categories: Flow<List<CategoryEntity>> = activeMode.flatMapLatest { mode ->
        categoryDao.observeForMode(mode.id)
    }

    val transactions: Flow<List<TransactionEntity>> = activeMode.flatMapLatest { mode ->
        transactionDao.observeForMode(mode.id)
    }

    val deletedTransactions: Flow<List<TransactionEntity>> = activeMode.flatMapLatest { mode ->
        transactionDao.observeDeletedForMode(mode.id)
    }

    val deletedTransactionCount: Flow<Int> = activeMode.flatMapLatest { mode ->
        transactionDao.observeDeletedCountForMode(mode.id)
    }

    val paymentMethods: Flow<List<CustomPaymentMethodEntity>> = customPaymentMethodDao.observeAll()

    val banks: Flow<List<UserBankEntity>> = userBankDao.observeAll()

    val enabledBanks: Flow<List<UserBankEntity>> = userBankDao.observeEnabled()

    val budgets: Flow<List<BudgetEntity>> = activeMode.flatMapLatest { mode ->
        budgetDao.observeForMode(mode.id)
    }

    val stockEntries: Flow<List<StockEntryEntity>> = activeMode.flatMapLatest { mode ->
        stockEntryDao.observeForMode(mode.id)
    }

    val loans: Flow<List<LoanEntity>> = activeMode.flatMapLatest { mode ->
        loanDao.observeForMode(mode.id)
    }

    val loanPayments: Flow<List<LoanPaymentEntity>> = activeMode.flatMapLatest { mode ->
        loanPaymentDao.observeForMode(mode.id)
    }

    val businessEntries: Flow<List<BusinessEntryEntity>> = activeMode.flatMapLatest { mode ->
        businessEntryDao.observeForMode(mode.id)
    }

    val modeRecords: Flow<List<ModeRecordEntity>> = activeMode.flatMapLatest { mode ->
        modeRecordDao.observeForMode(mode.id)
    }

    /**
     * Reactive current-month remaining funds computed strictly from Monthly Budget + Month Income - Month Expenses
     * scoped to the currently active mode.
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

    suspend fun getActiveModeSnapshot(): AppModeEntity {
        val activeId = settingsDataStore.getActiveModeIdSnapshot()
        return appModeDao.getById(activeId)
            ?: appModeDao.getById(AppModeIds.PERSONAL)
            ?: AppModeEntity.defaultPersonal()
    }

    suspend fun getEffectiveSettingsSnapshot(): AppSettings {
        val global = settingsDataStore.getSnapshot()
        val mode = getActiveModeSnapshot()
        val fallback = if (mode.id == AppModeIds.PERSONAL) {
            ModeSpecificSettings.fromAppSettings(global)
        } else {
            ModeSpecificSettings.defaultForType(mode.specializedType)
        }
        return mode.parsedSettings(fallback).applyToAppSettings(global)
    }

    suspend fun getAvailableBalancePaise(): Long {
        val zone = ZoneId.systemDefault()
        val currentYm = YearMonth.now(zone)
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val appSettings = getEffectiveSettingsSnapshot()
        val monthRange = DateUtils.getPeriodRange(
            com.example.domain.model.PeriodType.MONTH,
            currentYm.atDay(1),
            appSettings.firstDayOfWeek,
            zone
        )
        val monthTxs = transactionDao.getInRangeForModeSnapshot(modeId, monthRange.startMillis, monthRange.endExclusiveMillis)
        val overallBudgetPaise = budgetDao.getForMonthSnapshot(modeId, currentYm.year, currentYm.monthValue)
            .firstOrNull { it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID }
            ?.limitPaise ?: 0L
        val totals = AnalyticsCalculator.calculateTotals(monthTxs)
        return overallBudgetPaise + totals.incomePaise - totals.expensePaise
    }

    fun observeTransactionById(id: Long): Flow<TransactionEntity?> = transactionDao.observeById(id)

    suspend fun ensureDefaultCategoriesSeeded() {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(DefaultCategories.list())
        }
        ensureDefaultPaymentMethodsAndBanksSeeded()
        ensureDefaultModesSeeded()
    }

    suspend fun ensureDefaultPaymentMethodsAndBanksSeeded() {
        if (customPaymentMethodDao.count() == 0) {
            customPaymentMethodDao.insertIgnore(
                CustomPaymentMethodEntity(
                    name = "UPI",
                    iconKey = "upi",
                    isBankLinked = true,
                    isDefault = true,
                    baseMethod = PaymentMethod.UPI,
                    sortOrder = 0
                )
            )
            customPaymentMethodDao.insertIgnore(
                CustomPaymentMethodEntity(
                    name = "Cash",
                    iconKey = "cash",
                    isBankLinked = false,
                    isDefault = true,
                    baseMethod = PaymentMethod.CASH,
                    sortOrder = 1
                )
            )
        }
        if (userBankDao.count() == 0) {
            IndianBanksCatalog.ALL.filter { it.isDefaultEnabled }.forEachIndexed { idx, template ->
                userBankDao.insertIgnore(
                    UserBankEntity(
                        bankKey = template.bankKey,
                        name = template.name,
                        shortCode = template.shortCode,
                        primaryColorArgb = template.primaryColorArgb,
                        secondaryColorArgb = template.secondaryColorArgb,
                        sector = template.sector.label,
                        iconKey = "monogram",
                        isCustom = false,
                        isEnabled = true,
                        sortOrder = idx
                    )
                )
            }
        }
    }

    suspend fun ensureDefaultModesSeeded() {
        val existingPersonal = appModeDao.getById(AppModeIds.PERSONAL)
        if (existingPersonal == null) {
            val currentGlobal = settingsDataStore.getSnapshot()
            val personalJson = ModeSpecificSettings.fromAppSettings(currentGlobal).toJson()
            appModeDao.insertIgnore(AppModeEntity.defaultPersonal(settingsJson = personalJson))
        } else if (existingPersonal.settingsJson.isBlank()) {
            val currentGlobal = settingsDataStore.getSnapshot()
            appModeDao.updateSettingsJson(
                AppModeIds.PERSONAL,
                ModeSpecificSettings.fromAppSettings(currentGlobal).toJson()
            )
        }
        // Safely reset activeModeId to Personal if pointing to a removed mode
        val activeId = settingsDataStore.getActiveModeIdSnapshot()
        if (activeId != AppModeIds.PERSONAL && appModeDao.getById(activeId) == null) {
            settingsDataStore.setActiveModeId(AppModeIds.PERSONAL)
        }
    }

    // Mode management
    suspend fun setActiveMode(modeId: Long) {
        val target = appModeDao.getById(modeId) ?: return
        settingsDataStore.setActiveModeId(target.id)
        onLedgerDataChanged()
    }

    suspend fun createCustomMode(
        name: String,
        iconKey: String,
        colorArgb: Long,
        modeType: SpecializedModeType,
        enableExpenses: Boolean,
        enableIncome: Boolean,
        enableBudgets: Boolean,
        enableAnalytics: Boolean,
        enableInvestments: Boolean,
        enablePaymentMethods: Boolean,
        enableNoSpendPlanner: Boolean,
        enableLowMoneyAlerts: Boolean,
        initialSettings: ModeSpecificSettings
    ): Long {
        val existingCount = appModeDao.count()
        val entity = AppModeEntity(
            name = name.trim(),
            kind = AppModeKind.CUSTOM,
            iconKey = iconKey,
            colorArgb = colorArgb,
            enableExpenses = enableExpenses,
            enableIncome = enableIncome,
            enableBudgets = enableBudgets,
            enableAnalytics = enableAnalytics,
            enableInvestments = enableInvestments,
            enablePaymentMethods = enablePaymentMethods,
            enableNoSpendPlanner = enableNoSpendPlanner,
            enableLowMoneyAlerts = enableLowMoneyAlerts,
            settingsJson = initialSettings.toJson(),
            isDefault = false,
            sortOrder = existingCount + 1,
            modeType = modeType.name
        )
        val newId = appModeDao.upsert(entity)
        settingsDataStore.setActiveModeId(newId)
        onLedgerDataChanged()
        return newId
    }

    suspend fun updateCustomMode(mode: AppModeEntity) {
        appModeDao.update(mode)
        onLedgerDataChanged()
    }

    suspend fun deleteCustomMode(modeId: Long) {
        val mode = appModeDao.getById(modeId) ?: return
        if (mode.isDefault) return
        database.withTransaction {
            transactionDao.deleteForMode(modeId)
            budgetDao.deleteForMode(modeId)
            stockEntryDao.deleteForMode(modeId)
            loanDao.deleteForMode(modeId)
            loanPaymentDao.deleteForMode(modeId)
            businessEntryDao.deleteForMode(modeId)
            modeRecordDao.deleteForMode(modeId)
            categoryDao.deleteForMode(modeId)
            appModeDao.deleteCustomModeById(modeId)
        }
        if (settingsDataStore.getActiveModeIdSnapshot() == modeId) {
            settingsDataStore.setActiveModeId(AppModeIds.PERSONAL)
        }
        onLedgerDataChanged()
    }

    private suspend fun updateActiveModeSettings(transform: (ModeSpecificSettings) -> ModeSpecificSettings) {
        val mode = getActiveModeSnapshot()
        val global = settingsDataStore.getSnapshot()
        val fallback = if (mode.id == AppModeIds.PERSONAL) {
            ModeSpecificSettings.fromAppSettings(global)
        } else {
            ModeSpecificSettings.defaultForType(mode.specializedType)
        }
        val current = mode.parsedSettings(fallback)
        val updated = transform(current)
        appModeDao.updateSettingsJson(mode.id, updated.toJson())

        if (mode.id == AppModeIds.PERSONAL) {
            settingsDataStore.applyRestoredSettings(updated.applyToAppSettings(global))
        }
        onLedgerDataChanged()
    }

    // Stock Market Entries CRUD
    suspend fun getStockEntryById(id: Long): StockEntryEntity? = stockEntryDao.getById(id)

    suspend fun insertStockEntry(entry: StockEntryEntity): Long {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val normalized = entry.copy(
            modeId = if (entry.modeId > 0L) entry.modeId else modeId,
            symbol = entry.symbol.trim().uppercase()
        )
        val id = stockEntryDao.insert(normalized)
        // Propagate latest entered currentPricePaise across open entries of the same ticker
        if (normalized.currentPricePaise > 0L) {
            stockEntryDao.updateCurrentPriceForSymbol(
                modeId = normalized.modeId,
                symbol = normalized.symbol,
                newPricePaise = normalized.currentPricePaise
            )
        }
        onLedgerDataChanged()
        return id
    }

    suspend fun updateStockEntry(entry: StockEntryEntity) {
        val normalized = entry.copy(symbol = entry.symbol.trim().uppercase())
        stockEntryDao.update(normalized)
        if (normalized.currentPricePaise > 0L) {
            stockEntryDao.updateCurrentPriceForSymbol(
                modeId = normalized.modeId,
                symbol = normalized.symbol,
                newPricePaise = normalized.currentPricePaise
            )
        }
        onLedgerDataChanged()
    }

    suspend fun updateStockCurrentPrice(symbol: String, newPricePaise: Long) {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        stockEntryDao.updateCurrentPriceForSymbol(modeId, symbol.trim().uppercase(), newPricePaise.coerceAtLeast(0L))
        onLedgerDataChanged()
    }

    suspend fun deleteStockEntry(entry: StockEntryEntity) {
        stockEntryDao.delete(entry)
        onLedgerDataChanged()
    }

    // Loans & Payments CRUD
    suspend fun insertLoan(loan: LoanEntity): Long {
        val modeId = getActiveModeSnapshot().id
        return loanDao.insert(loan.copy(modeId = if (loan.modeId > 0L) loan.modeId else modeId))
    }

    suspend fun updateLoan(loan: LoanEntity) = loanDao.update(loan)

    suspend fun deleteLoan(loan: LoanEntity) {
        database.withTransaction {
            loanPaymentDao.deleteForLoan(loan.id)
            loanDao.delete(loan)
        }
    }

    suspend fun insertLoanPayment(payment: LoanPaymentEntity): Long {
        val modeId = getActiveModeSnapshot().id
        return loanPaymentDao.insert(payment.copy(modeId = if (payment.modeId > 0L) payment.modeId else modeId))
    }

    suspend fun deleteLoanPayment(payment: LoanPaymentEntity) = loanPaymentDao.delete(payment)

    // Business & GST Entries CRUD
    suspend fun insertBusinessEntry(entry: BusinessEntryEntity): Long {
        val modeId = getActiveModeSnapshot().id
        return businessEntryDao.insert(entry.copy(modeId = if (entry.modeId > 0L) entry.modeId else modeId))
    }

    suspend fun updateBusinessEntry(entry: BusinessEntryEntity) = businessEntryDao.update(entry)

    suspend fun deleteBusinessEntry(entry: BusinessEntryEntity) = businessEntryDao.delete(entry)

    // Specialized Mode Records CRUD (Goals, Trip, Split Bill, Rental Property)
    suspend fun insertModeRecord(record: ModeRecordEntity): Long {
        val modeId = getActiveModeSnapshot().id
        return modeRecordDao.insert(record.copy(modeId = if (record.modeId > 0L) record.modeId else modeId))
    }

    suspend fun updateModeRecord(record: ModeRecordEntity) = modeRecordDao.update(record)

    suspend fun deleteModeRecord(record: ModeRecordEntity) {
        database.withTransaction {
            modeRecordDao.deleteByParent(record.id)
            modeRecordDao.delete(record)
        }
    }

    // Transactions (scoped to active mode)
    suspend fun getTransactionById(id: Long): TransactionEntity? = transactionDao.getById(id)

    suspend fun insertTransaction(transaction: TransactionEntity): Long {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val scoped = if (transaction.id == 0L) transaction.copy(modeId = modeId) else transaction
        return transactionDao.insert(scoped).also { onLedgerDataChanged() }
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        transactionDao.update(transaction.copy(updatedAtMillis = System.currentTimeMillis()))
        onLedgerDataChanged()
    }

    suspend fun softDeleteTransaction(id: Long) {
        transactionDao.softDeleteById(id, System.currentTimeMillis())
        onLedgerDataChanged()
    }

    suspend fun restoreTransaction(id: Long) {
        transactionDao.restoreById(id)
        onLedgerDataChanged()
    }

    suspend fun emptyTrashForActiveMode() {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        transactionDao.emptyTrashForMode(modeId)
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

    // Custom Payment Methods CRUD
    suspend fun addPaymentMethod(name: String, iconKey: String, isBankLinked: Boolean): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        val count = customPaymentMethodDao.count()
        val inferredBase = when {
            clean.equals("UPI", ignoreCase = true) -> PaymentMethod.UPI
            clean.equals("Cash", ignoreCase = true) -> PaymentMethod.CASH
            clean.contains("credit", ignoreCase = true) -> PaymentMethod.CREDIT_CARD
            clean.contains("debit", ignoreCase = true) || clean.contains("card", ignoreCase = true) -> PaymentMethod.DEBIT_CARD
            isBankLinked -> PaymentMethod.BANK_TRANSFER
            else -> PaymentMethod.OTHER
        }
        val rowId = customPaymentMethodDao.insertIgnore(
            CustomPaymentMethodEntity(
                name = clean,
                iconKey = iconKey,
                isBankLinked = isBankLinked,
                isDefault = false,
                baseMethod = inferredBase,
                sortOrder = count + 1
            )
        )
        return rowId > 0L
    }

    suspend fun updatePaymentMethod(method: CustomPaymentMethodEntity) {
        customPaymentMethodDao.update(method)
    }

    suspend fun deleteCustomPaymentMethod(id: Long) {
        customPaymentMethodDao.deleteCustomById(id)
    }

    // User Banks CRUD (Indian Catalog + Custom)
    suspend fun addCatalogBank(template: IndianBankTemplate) {
        val existing = userBankDao.getByKey(template.bankKey)
        if (existing != null) {
            userBankDao.setEnabled(existing.id, true)
        } else {
            val count = userBankDao.count()
            userBankDao.insertIgnore(
                UserBankEntity(
                    bankKey = template.bankKey,
                    name = template.name,
                    shortCode = template.shortCode,
                    primaryColorArgb = template.primaryColorArgb,
                    secondaryColorArgb = template.secondaryColorArgb,
                    sector = template.sector.label,
                    iconKey = "monogram",
                    isCustom = false,
                    isEnabled = true,
                    sortOrder = count + 1
                )
            )
        }
    }

    suspend fun addCustomBank(
        name: String,
        shortCode: String,
        primaryColorArgb: Long,
        secondaryColorArgb: Long,
        iconKey: String
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false
        val slug = "custom_" + cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "bank" } + "_" + (System.currentTimeMillis() % 100000L)
        val cleanCode = shortCode.trim().uppercase().ifBlank {
            cleanName.split(" ").filter { it.isNotBlank() }.take(3).joinToString("") { it.first().uppercase() }.take(4)
        }
        val count = userBankDao.count()
        val id = userBankDao.insertIgnore(
            UserBankEntity(
                bankKey = slug,
                name = cleanName,
                shortCode = cleanCode,
                primaryColorArgb = primaryColorArgb,
                secondaryColorArgb = secondaryColorArgb,
                sector = "Custom",
                iconKey = iconKey,
                isCustom = true,
                isEnabled = true,
                sortOrder = count + 1
            )
        )
        return id > 0L
    }

    suspend fun updateBank(bank: UserBankEntity) {
        userBankDao.update(bank)
    }

    suspend fun setBankEnabled(bankId: Long, enabled: Boolean) {
        userBankDao.setEnabled(bankId, enabled)
    }

    suspend fun deleteBank(bank: UserBankEntity) {
        userBankDao.delete(bank)
    }

    // Categories
    suspend fun countTransactionsForCategory(categoryId: Long): Int =
        categoryDao.countTransactionsUsingCategory(categoryId)

    suspend fun insertCategory(category: CategoryEntity): Long {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val scoped = if (modeId == AppModeIds.PERSONAL) category.copy(modeId = 0L) else category.copy(modeId = modeId)
        return categoryDao.insert(scoped)
    }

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

    // Budgets (scoped to active mode)
    suspend fun upsertBudget(year: Int, month: Int, categoryId: Long, limitPaise: Long) {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val existing = budgetDao.getForMonthSnapshot(modeId, year, month)
            .firstOrNull { it.categoryId == categoryId }
        val entity = if (existing != null) {
            existing.copy(limitPaise = limitPaise)
        } else {
            BudgetEntity(
                year = year,
                month = month,
                categoryId = categoryId,
                limitPaise = limitPaise,
                modeId = modeId
            )
        }
        budgetDao.upsert(entity)
        onLedgerDataChanged()
    }

    suspend fun deleteBudget(budgetId: Long) {
        budgetDao.deleteById(budgetId)
        onLedgerDataChanged()
    }

    suspend fun markCarryoverHandled(previousMonth: YearMonth) {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        settingsDataStore.markCarryoverMonthHandled("${modeId}_${previousMonth}")
    }

    suspend fun applySurplusCarryover(
        previousMonth: YearMonth,
        targetMonth: YearMonth,
        amountPaise: Long
    ): Boolean = carryoverMutex.withLock {
        require(amountPaise > 0L) { "Carryover amount must be positive" }
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val key = "${modeId}_${previousMonth}"
        if (key in settingsDataStore.getHandledCarryoverMonthsSnapshot()) return@withLock false
        val prevLabel = DateUtils.formatMonthYear(previousMonth)
        val catName = "Previous Month Saving"
        database.withTransaction {
            val existingCats = categoryDao.getForModeSnapshot(modeId)
            val catId = existingCats.firstOrNull {
                it.type == TransactionType.INCOME && it.name.equals(catName, ignoreCase = true)
            }?.id ?: categoryDao.insert(
                CategoryEntity(
                    name = catName,
                    type = TransactionType.INCOME,
                    iconKey = "savings",
                    colorArgb = 0xFF059669L,
                    isDefault = false,
                    sortOrder = existingCats.size + 1,
                    modeId = if (modeId == AppModeIds.PERSONAL) 0L else modeId
                )
            )
            val ts = DateUtils.toEpochMillis(targetMonth.atDay(1), java.time.LocalTime.of(9, 0))
            val now = System.currentTimeMillis()
            transactionDao.insert(
                TransactionEntity(
                    type = TransactionType.INCOME,
                    amountPaise = amountPaise,
                    categoryId = catId,
                    title = catName,
                    description = "Carryover saving from $prevLabel",
                    timestampMillis = ts,
                    paymentMethod = PaymentMethod.OTHER,
                    paymentMethodName = "Carryover",
                    notes = "",
                    tags = "carryover",
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    modeId = modeId
                )
            )
        }
        settingsDataStore.markCarryoverMonthHandled(key)
        onLedgerDataChanged()
        return@withLock true
    }

    suspend fun applyDeficitCarryover(
        previousMonth: YearMonth,
        targetMonth: YearMonth,
        deficitPaise: Long
    ): Boolean = carryoverMutex.withLock {
        require(deficitPaise > 0L) { "Deficit amount must be positive" }
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val key = "${modeId}_${previousMonth}"
        if (key in settingsDataStore.getHandledCarryoverMonthsSnapshot()) return@withLock false
        val prevLabel = DateUtils.formatMonthYear(previousMonth)
        val catName = "Previous Month Deficit"
        database.withTransaction {
            val existingCats = categoryDao.getForModeSnapshot(modeId)
            val catId = existingCats.firstOrNull {
                it.type == TransactionType.EXPENSE && it.name.equals(catName, ignoreCase = true)
            }?.id ?: categoryDao.insert(
                CategoryEntity(
                    name = catName,
                    type = TransactionType.EXPENSE,
                    iconKey = "trending_down",
                    colorArgb = 0xFFDC2626L,
                    isDefault = false,
                    sortOrder = existingCats.size + 1,
                    modeId = if (modeId == AppModeIds.PERSONAL) 0L else modeId
                )
            )
            val ts = DateUtils.toEpochMillis(targetMonth.atDay(1), java.time.LocalTime.of(9, 0))
            val now = System.currentTimeMillis()
            transactionDao.insert(
                TransactionEntity(
                    type = TransactionType.EXPENSE,
                    amountPaise = deficitPaise,
                    categoryId = catId,
                    title = catName,
                    description = "Carryover deficit from $prevLabel",
                    timestampMillis = ts,
                    paymentMethod = PaymentMethod.OTHER,
                    paymentMethodName = "Carryover",
                    notes = "",
                    tags = "carryover",
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    modeId = modeId
                )
            )
        }
        settingsDataStore.markCarryoverMonthHandled(key)
        onLedgerDataChanged()
        return@withLock true
    }

    suspend fun copyPreviousMonthBudgets(targetYear: Int, targetMonth: Int): Int {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val prevYm = YearMonth.of(targetYear, targetMonth).minusMonths(1)
        val prevBudgets = budgetDao.getForMonthSnapshot(modeId, prevYm.year, prevYm.monthValue)
        if (prevBudgets.isEmpty()) return 0

        val currentExisting = budgetDao.getForMonthSnapshot(modeId, targetYear, targetMonth)
            .associateBy { it.categoryId }

        val toUpsert = prevBudgets.map { prev ->
            val existing = currentExisting[prev.categoryId]
            BudgetEntity(
                id = existing?.id ?: 0L,
                year = targetYear,
                month = targetMonth,
                categoryId = prev.categoryId,
                limitPaise = prev.limitPaise,
                modeId = modeId
            )
        }
        database.withTransaction {
            toUpsert.forEach { budgetDao.upsert(it) }
        }
        onLedgerDataChanged()
        return toUpsert.size
    }

    // Per-Mode Settings (independent for each mode!)
    suspend fun setThemeMode(mode: ThemeMode) = updateActiveModeSettings { it.copy(themeMode = mode) }
    suspend fun setThemePalette(palette: ThemePalette) = updateActiveModeSettings { it.copy(themePalette = palette) }
    suspend fun setTextColorTheme(theme: TextColorTheme) = updateActiveModeSettings { it.copy(textColorTheme = theme) }
    suspend fun setIconColorTheme(theme: IconColorTheme) = updateActiveModeSettings { it.copy(iconColorTheme = theme) }
    suspend fun setFontStyle(style: FontStyleOption) = updateActiveModeSettings { it.copy(fontStyle = style) }
    suspend fun setFontSize(size: FontSizeOption) = updateActiveModeSettings { it.copy(fontSize = size) }
    suspend fun setIconPack(pack: IconPackOption) = updateActiveModeSettings { it.copy(iconPack = pack) }
    suspend fun setLowBalanceThresholdPaise(paise: Long) = updateActiveModeSettings {
        it.copy(lowBalanceThresholdPaise = paise.coerceAtLeast(0L))
    }
    suspend fun setBudgetWarningPercent(percent: Int) = updateActiveModeSettings {
        it.copy(budgetWarningPercent = percent.coerceIn(50, 95))
    }
    suspend fun setWarnOnInsufficientBalance(enabled: Boolean) = updateActiveModeSettings {
        it.copy(warnOnInsufficientBalance = enabled)
    }
    suspend fun setBlockInsufficientBalance(enabled: Boolean) = updateActiveModeSettings {
        it.copy(blockInsufficientBalance = enabled)
    }
    suspend fun setDefaultPaymentMethod(method: PaymentMethod) = updateActiveModeSettings {
        it.copy(defaultPaymentMethod = method)
    }
    suspend fun setDefaultTransactionType(type: TransactionType) = updateActiveModeSettings {
        it.copy(defaultTransactionType = type)
    }
    suspend fun setShowDecimals(show: Boolean) = updateActiveModeSettings { it.copy(showDecimals = show) }
    suspend fun setConfirmBeforeDelete(enabled: Boolean) = updateActiveModeSettings {
        it.copy(confirmBeforeDelete = enabled)
    }
    suspend fun setDataRetentionMonths(months: Int) = settingsDataStore.setDataRetentionMonths(months)
    suspend fun setAutoArchiveEnabled(enabled: Boolean) = settingsDataStore.setAutoArchiveEnabled(enabled)

    // Stock Market / Investment per-mode settings
    suspend fun setStockDefaultExchange(exchange: StockExchange) = updateActiveModeSettings {
        it.copy(defaultExchange = exchange)
    }
    suspend fun setStockDefaultBrokeragePercent(percent: Double) = updateActiveModeSettings {
        it.copy(defaultBrokeragePercent = percent.coerceIn(0.0, 5.0))
    }
    suspend fun setStockTargetReturnPercent(percent: Double) = updateActiveModeSettings {
        it.copy(targetAnnualReturnPercent = percent.coerceIn(1.0, 200.0))
    }
    suspend fun setStockStopLossWarningPercent(percent: Double) = updateActiveModeSettings {
        it.copy(stopLossWarningPercent = percent.coerceIn(1.0, 90.0))
    }
    suspend fun setStockShowUnrealizedInTotals(enabled: Boolean) = updateActiveModeSettings {
        it.copy(showUnrealizedInTotals = enabled)
    }

    // Loan per-mode settings
    suspend fun setLoanDefaults(ratePercent: Double, tenureMonths: Int) = updateActiveModeSettings {
        it.copy(
            defaultInterestRatePercent = ratePercent.coerceIn(0.0, 60.0),
            defaultLoanTenureMonths = tenureMonths.coerceIn(1, 600)
        )
    }

    // Business & GST per-mode settings
    suspend fun setBusinessSettings(
        businessName: String? = null,
        gstEnabled: Boolean? = null,
        gstInterState: Boolean? = null,
        defaultGstRatePercent: Double? = null
    ) = updateActiveModeSettings {
        it.copy(
            businessName = businessName ?: it.businessName,
            gstEnabled = gstEnabled ?: it.gstEnabled,
            gstInterState = gstInterState ?: it.gstInterState,
            defaultGstRatePercent = (defaultGstRatePercent ?: it.defaultGstRatePercent).coerceIn(0.0, 28.0)
        )
    }

    // Savings Goals per-mode settings
    suspend fun setSavingsExpectedReturn(percent: Double) = updateActiveModeSettings {
        it.copy(defaultExpectedReturnPercent = percent.coerceIn(0.0, 50.0))
    }

    // Trip & Travel per-mode settings
    suspend fun setTripSettings(
        currencyCode: String? = null,
        exchangeRate: Double? = null,
        budgetPaise: Long? = null
    ) = updateActiveModeSettings {
        it.copy(
            tripCurrencyCode = (currencyCode ?: it.tripCurrencyCode).trim().uppercase().ifBlank { "INR" }.take(6),
            tripExchangeRate = (exchangeRate ?: it.tripExchangeRate).coerceIn(0.001, 10000.0),
            tripBudgetPaise = (budgetPaise ?: it.tripBudgetPaise).coerceAtLeast(0L)
        )
    }

    // Split Bill per-mode settings
    suspend fun setSplitDefaultMembers(membersCsv: String) = updateActiveModeSettings {
        it.copy(splitDefaultMembers = membersCsv.trim().ifBlank { "You,Friend 1,Friend 2" })
    }

    // Rental Property per-mode settings
    suspend fun setRentalTargets(capRatePercent: Double, cashOnCashPercent: Double) = updateActiveModeSettings {
        it.copy(
            targetCapRatePercent = capRatePercent.coerceIn(0.5, 50.0),
            targetCashOnCashPercent = cashOnCashPercent.coerceIn(0.5, 100.0)
        )
    }

    // Global Device Settings
    suspend fun setDateFormat(format: DateFormatOption) {
        settingsDataStore.setDateFormat(format)
        onLedgerDataChanged()
    }
    suspend fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        settingsDataStore.setFirstDayOfWeek(option)
        onLedgerDataChanged()
    }
    suspend fun setBiometricLockEnabled(enabled: Boolean) = settingsDataStore.setBiometricLockEnabled(enabled)

    suspend fun setDailyReminderConfig(enabled: Boolean, count: Int, times: List<String>) {
        settingsDataStore.setDailyReminderConfig(enabled, count, times)
        onRemindersChanged(settingsDataStore.getSnapshot())
    }

    suspend fun setStorageTreeUri(uri: String?) = settingsDataStore.setStorageTreeUri(uri)
    suspend fun setTransactionSoundsEnabled(enabled: Boolean) = settingsDataStore.setTransactionSoundsEnabled(enabled)
    suspend fun setActionSoundsEnabled(enabled: Boolean) = settingsDataStore.setActionSoundsEnabled(enabled)
    suspend fun setNotificationSoundEnabled(enabled: Boolean) = settingsDataStore.setNotificationSoundEnabled(enabled)
    suspend fun setCustomExpenseSoundUri(uri: String?) = settingsDataStore.setCustomExpenseSoundUri(uri)
    suspend fun setCustomIncomeSoundUri(uri: String?) = settingsDataStore.setCustomIncomeSoundUri(uri)
    suspend fun setCustomNotificationSoundUri(uri: String?) {
        settingsDataStore.setCustomNotificationSoundUri(uri)
        onRemindersChanged(settingsDataStore.getSnapshot())
    }

    suspend fun restoreMissingDefaults(): Int {
        var restoredCount = 0
        database.withTransaction {
            // 1. Restore any deleted default categories (match by name + type so no duplicates or transaction loss)
            val existingCats = categoryDao.getAllSnapshot()
            val existingKeys = existingCats.map { it.name.trim().lowercase() to it.type }.toSet()
            val missingCats = DefaultCategories.list().filter { def ->
                (def.name.trim().lowercase() to def.type) !in existingKeys
            }
            if (missingCats.isNotEmpty()) {
                categoryDao.insertAll(missingCats)
                restoredCount += missingCats.size
            }

            // 2. Restore default UPI & Cash payment methods if missing
            val existingMethods = customPaymentMethodDao.getAllSnapshot()
            if (existingMethods.none { it.name.equals("UPI", ignoreCase = true) }) {
                customPaymentMethodDao.insertIgnore(
                    CustomPaymentMethodEntity(
                        name = "UPI",
                        iconKey = "upi",
                        isBankLinked = true,
                        isDefault = true,
                        baseMethod = PaymentMethod.UPI,
                        sortOrder = 0
                    )
                )
                restoredCount++
            }
            if (existingMethods.none { it.name.equals("Cash", ignoreCase = true) }) {
                customPaymentMethodDao.insertIgnore(
                    CustomPaymentMethodEntity(
                        name = "Cash",
                        iconKey = "cash",
                        isBankLinked = false,
                        isDefault = true,
                        baseMethod = PaymentMethod.CASH,
                        sortOrder = 1
                    )
                )
                restoredCount++
            }

            // 3. Restore and re-enable default Indian banks (ICICI, BoB, SBI) if missing or disabled
            IndianBanksCatalog.ALL.filter { it.isDefaultEnabled }.forEachIndexed { idx, template ->
                val existingBank = userBankDao.getByKey(template.bankKey)
                if (existingBank == null) {
                    userBankDao.insertIgnore(
                        UserBankEntity(
                            bankKey = template.bankKey,
                            name = template.name,
                            shortCode = template.shortCode,
                            primaryColorArgb = template.primaryColorArgb,
                            secondaryColorArgb = template.secondaryColorArgb,
                            sector = template.sector.label,
                            iconKey = "monogram",
                            isCustom = false,
                            isEnabled = true,
                            sortOrder = idx
                        )
                    )
                    restoredCount++
                } else if (!existingBank.isEnabled) {
                    userBankDao.setEnabled(existingBank.id, true)
                    restoredCount++
                }
            }
        }
        return restoredCount
    }

    suspend fun resetSettingsToDefaults(): Int {
        val mode = getActiveModeSnapshot()
        val defaultModePrefs = ModeSpecificSettings.defaultForType(mode.specializedType)
        appModeDao.updateSettingsJson(mode.id, defaultModePrefs.toJson())
        if (mode.id == AppModeIds.PERSONAL) {
            settingsDataStore.resetPreferencesPreserveBackupTimestamp()
            onRemindersChanged(settingsDataStore.getSnapshot())
        }
        val restored = restoreMissingDefaults()
        onLedgerDataChanged()
        return restored
    }

    // Monthly Archives & Data Retention (month-wise JSON files under filesDir/monthly_archives/)
    suspend fun getMonthlyArchiveSummaries(zoneId: ZoneId = ZoneId.systemDefault()): List<MonthlyArchiveSummary> {
        val manager = archiveManager ?: return emptyList()
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val activeTxs = transactionDao.getForModeSnapshot(modeId)
        return manager.buildSummaries(modeId, activeTxs, zoneId)
    }

    suspend fun archiveMonthToFile(
        ym: YearMonth,
        removeFromActiveDb: Boolean = false,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val manager = archiveManager ?: return 0
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val range = DateUtils.getPeriodRange(
            com.example.domain.model.PeriodType.MONTH,
            ym.atDay(1),
            FirstDayOfWeekOption.MONDAY,
            zoneId
        )
        val txs = transactionDao.getInRangeForModeSnapshot(modeId, range.startMillis, range.endExclusiveMillis)
        val budgets = budgetDao.getForMonthSnapshot(modeId, ym.year, ym.monthValue)
        if (txs.isEmpty() && budgets.isEmpty()) return 0
        val catsById = categoryDao.getForModeSnapshot(modeId).associateBy { it.id }
        manager.writeArchive(modeId, ym, txs, budgets, catsById)
        if (removeFromActiveDb) {
            database.withTransaction {
                txs.forEach { transactionDao.deleteById(it.id) }
            }
            onLedgerDataChanged()
        }
        return txs.size
    }

    suspend fun readArchiveJson(ym: YearMonth): String? {
        val manager = archiveManager ?: return null
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        return manager.readArchiveJson(modeId, ym)
    }

    suspend fun restoreArchivedMonth(ym: YearMonth): Int {
        val manager = archiveManager ?: return 0
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val payload = manager.readArchive(modeId, ym) ?: return 0
        val cats = categoryDao.getForModeSnapshot(modeId)
        val (restoredTxs, restoredBudgets) = manager.restoreToEntities(payload, modeId, cats)
        val range = DateUtils.getPeriodRange(
            com.example.domain.model.PeriodType.MONTH,
            ym.atDay(1),
            FirstDayOfWeekOption.MONDAY
        )
        database.withTransaction {
            // Avoid duplicating transactions that are already present in the month
            val existingMonthTxs = transactionDao.getInRangeForModeSnapshot(modeId, range.startMillis, range.endExclusiveMillis)
            val existingFingerprints = existingMonthTxs.map {
                Triple(it.timestampMillis, it.amountPaise, it.displayTitle.lowercase())
            }.toSet()
            val toInsert = restoredTxs.filter {
                Triple(it.timestampMillis, it.amountPaise, it.displayTitle.lowercase()) !in existingFingerprints
            }
            if (toInsert.isNotEmpty()) {
                transactionDao.insertAll(toInsert)
            }
            val existingBudgets = budgetDao.getForMonthSnapshot(modeId, ym.year, ym.monthValue)
                .map { it.categoryId }.toSet()
            restoredBudgets.filter { it.categoryId !in existingBudgets }.forEach { budgetDao.upsert(it) }
        }
        onLedgerDataChanged()
        return restoredTxs.size
    }

    suspend fun deleteArchiveFile(ym: YearMonth): Boolean {
        val manager = archiveManager ?: return false
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        return manager.deleteArchive(modeId, ym)
    }

    /**
     * Archives and optionally prunes active DB transactions older than retentionMonths.
     * Never deletes current month data. Returns count of archived months.
     */
    suspend fun applyDataRetentionPolicy(
        retentionMonths: Int,
        autoArchiveBeforePrune: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val cutoff = MonthlyArchiveManager.cutoffYearMonth(YearMonth.now(zoneId), retentionMonths) ?: return 0
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val allTxs = transactionDao.getForModeSnapshot(modeId)
        val oldMonths = allTxs
            .map { YearMonth.from(DateUtils.toLocalDate(it.timestampMillis, zoneId)) }
            .distinct()
            .filter { it.isBefore(cutoff) }
            .sorted()
        var processed = 0
        oldMonths.forEach { ym ->
            if (autoArchiveBeforePrune && archiveManager != null) {
                val archived = archiveMonthToFile(ym, removeFromActiveDb = true, zoneId = zoneId)
                if (archived > 0) processed++
            }
        }
        return processed
    }

    // CSV Export (scoped to active mode)
    suspend fun exportTransactionsCsv(
        startMillis: Long,
        endExclusiveMillis: Long,
        typeFilter: TransactionType? = null,
        includeSummaryRow: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<String, Int> {
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val settings = getEffectiveSettingsSnapshot()
        val categoriesById = categoryDao.getForModeSnapshot(modeId).associateBy { it.id }
        val txs = transactionDao.getInRangeForModeSnapshot(modeId, startMillis, endExclusiveMillis)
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
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val settings = getEffectiveSettingsSnapshot()
        val categoriesById = categoryDao.getForModeSnapshot(modeId).associateBy { it.id }
        val csv = CsvExporter.generateCsv(
            transactions = filteredTransactions,
            categoriesById = categoriesById,
            dateFormat = settings.dateFormat,
            zoneId = zoneId,
            includeSummaryRow = includeSummaryRow
        )
        return csv to filteredTransactions.size
    }

    // PDF Bill Export (scoped to active mode)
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
        val mode = getActiveModeSnapshot()
        val modeId = mode.id
        val settings = getEffectiveSettingsSnapshot()
        val categoriesById = categoryDao.getForModeSnapshot(modeId).associateBy { it.id }
        val allTransactions = transactionDao.getForModeSnapshot(modeId)
        val allBudgets = budgetDao.getForModeSnapshot(modeId)

        val allInRange = transactionDao.getInRangeForModeSnapshot(modeId, startMillis, endExclusiveMillis)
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
            TransactionType.EXPENSE -> "${mode.name} Expense Bill & Summary"
            TransactionType.INCOME -> "${mode.name} Income Statement"
            null -> "${mode.name} Finance Bill & Statement"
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
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val settings = getEffectiveSettingsSnapshot()
        val categoriesById = categoryDao.getForModeSnapshot(modeId).associateBy { it.id }
        val allTransactions = transactionDao.getForModeSnapshot(modeId)
        val allBudgets = budgetDao.getForModeSnapshot(modeId)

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
        val modeId = settingsDataStore.getActiveModeIdSnapshot()
        val txs = transactionDao.getInRangeForModeSnapshot(modeId, startMillis, endExclusiveMillis)
        return if (typeFilter != null) txs.count { it.type == typeFilter } else txs.size
    }

    // Full or Month-Scoped JSON Backup & Restore
    suspend fun createFullBackupJson(targetMonth: YearMonth? = null): String {
        val now = System.currentTimeMillis()
        val settings = settingsDataStore.getSnapshot()
        val activeModeId = settingsDataStore.getActiveModeIdSnapshot()
        val handledCarryoverMonths = settingsDataStore.getHandledCarryoverMonthsSnapshot()
        val cats = categoryDao.getAllSnapshot()
        val allTxs = transactionDao.getAllIncludingDeletedSnapshot()
        val allBdgs = budgetDao.getAllSnapshot()
        val modes = appModeDao.getAllSnapshot()
        val paymentMethods = customPaymentMethodDao.getAllSnapshot()
        val banks = userBankDao.getAllSnapshot()
        val allStockEntries = stockEntryDao.getAllSnapshot()
        val allLoans = loanDao.getAllSnapshot()
        val allLoanPayments = loanPaymentDao.getAllSnapshot()
        val allBusinessEntries = businessEntryDao.getAllSnapshot()
        val allModeRecords = modeRecordDao.getAllSnapshot()

        val monthRange = targetMonth?.let { ym ->
            DateUtils.getPeriodRange(PeriodType.MONTH, ym.atDay(1), settings.firstDayOfWeek, ZoneId.systemDefault())
        }
        val txs = if (monthRange != null) {
            allTxs.filter { it.timestampMillis >= monthRange.startMillis && it.timestampMillis < monthRange.endExclusiveMillis }
        } else {
            allTxs
        }
        val bdgs = if (targetMonth != null) {
            allBdgs.filter { it.year == targetMonth.year && it.month == targetMonth.monthValue }
        } else {
            allBdgs
        }
        val stockEntries = if (monthRange != null) {
            allStockEntries.filter { it.tradeDateMillis >= monthRange.startMillis && it.tradeDateMillis < monthRange.endExclusiveMillis }
        } else {
            allStockEntries
        }
        val loanPayments = if (monthRange != null) {
            allLoanPayments.filter { it.paymentDateMillis >= monthRange.startMillis && it.paymentDateMillis < monthRange.endExclusiveMillis }
        } else {
            allLoanPayments
        }
        val loans = if (monthRange != null) {
            val referencedLoanIds = loanPayments.map { it.loanId }.toSet()
            allLoans.filter {
                it.id in referencedLoanIds ||
                    (it.startDateMillis >= monthRange.startMillis && it.startDateMillis < monthRange.endExclusiveMillis)
            }
        } else {
            allLoans
        }
        val businessEntries = if (monthRange != null) {
            allBusinessEntries.filter { it.dateMillis >= monthRange.startMillis && it.dateMillis < monthRange.endExclusiveMillis }
        } else {
            allBusinessEntries
        }
        val modeRecords = if (monthRange != null) {
            allModeRecords.filter { it.dateMillis >= monthRange.startMillis && it.dateMillis < monthRange.endExclusiveMillis }
        } else {
            allModeRecords
        }

        val json = BackupManager.exportToJson(
            settings = settings,
            categories = cats,
            transactions = txs,
            budgets = bdgs,
            exportedAtMillis = now,
            activeModeId = activeModeId,
            handledCarryoverMonths = handledCarryoverMonths,
            appModes = modes,
            paymentMethods = paymentMethods,
            banks = banks,
            stockEntries = stockEntries,
            loans = loans,
            loanPayments = loanPayments,
            businessEntries = businessEntries,
            modeRecords = modeRecords,
            backupMonth = targetMonth?.toString()
        )
        if (targetMonth == null) {
            settingsDataStore.setLastBackupTimestamp(now)
        }
        return json
    }

    suspend fun restoreFromBackup(validated: ValidatedBackupData) {
        database.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            categoryDao.deleteAll()
            if (validated.isFullSchemaBackup) {
                stockEntryDao.deleteAll()
                loanPaymentDao.deleteAll()
                loanDao.deleteAll()
                businessEntryDao.deleteAll()
                modeRecordDao.deleteAll()
                if (validated.appModes.isNotEmpty()) {
                    appModeDao.deleteAll()
                    validated.appModes.forEach { appModeDao.upsert(it) }
                    appModeDao.insertIgnore(AppModeEntity.defaultPersonal())
                }
                if (validated.paymentMethods.isNotEmpty()) {
                    customPaymentMethodDao.deleteAll()
                    customPaymentMethodDao.insertAll(validated.paymentMethods)
                }
                if (validated.banks.isNotEmpty()) {
                    userBankDao.deleteAll()
                    userBankDao.insertAll(validated.banks)
                }
                categoryDao.insertAll(validated.categories)
                transactionDao.insertAll(validated.transactions)
                budgetDao.insertAll(validated.budgets)
                if (validated.stockEntries.isNotEmpty()) stockEntryDao.insertAll(validated.stockEntries)
                if (validated.loans.isNotEmpty()) loanDao.insertAll(validated.loans)
                if (validated.loanPayments.isNotEmpty()) loanPaymentDao.insertAll(validated.loanPayments)
                if (validated.businessEntries.isNotEmpty()) businessEntryDao.insertAll(validated.businessEntries)
                if (validated.modeRecords.isNotEmpty()) modeRecordDao.insertAll(validated.modeRecords)
            } else {
                categoryDao.insertAll(validated.categories)
                transactionDao.insertAll(validated.transactions)
                budgetDao.insertAll(validated.budgets)
            }
        }
        settingsDataStore.applyRestoredSettings(validated.settings)
        if (validated.isFullSchemaBackup) {
            settingsDataStore.setHandledCarryoverMonths(validated.handledCarryoverMonths)
            val resolvedModeId = if (appModeDao.getById(validated.activeModeId) != null) {
                validated.activeModeId
            } else {
                AppModeIds.PERSONAL
            }
            settingsDataStore.setActiveModeId(resolvedModeId)
        } else {
            appModeDao.updateSettingsJson(
                AppModeIds.PERSONAL,
                ModeSpecificSettings.fromAppSettings(validated.settings).toJson()
            )
        }
        onRemindersChanged(validated.settings)
        onLedgerDataChanged()
    }

    suspend fun deleteAllData() {
        database.withTransaction {
            transactionDao.deleteAll()
            budgetDao.deleteAll()
            stockEntryDao.deleteAll()
            loanDao.deleteAll()
            loanPaymentDao.deleteAll()
            businessEntryDao.deleteAll()
            modeRecordDao.deleteAll()
            categoryDao.deleteAll()
            appModeDao.deleteAllCustomModes()
            categoryDao.insertAll(DefaultCategories.list())
        }
        settingsDataStore.resetAll()
        appModeDao.updateSettingsJson(AppModeIds.PERSONAL, ModeSpecificSettings().toJson())
        onRemindersChanged(AppSettings())
        onLedgerDataChanged()
    }
}
