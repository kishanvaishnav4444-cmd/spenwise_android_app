package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupManager
import com.example.data.export.BackupParseResult
import com.example.data.export.ValidatedBackupData
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.repository.SpendWiseRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.AnalyticsSnapshot
import com.example.domain.analytics.BudgetProgress
import com.example.domain.analytics.TransactionDayGroup
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PeriodType
import com.example.domain.model.ThemeMode
import com.example.domain.model.TransactionFilter
import com.example.domain.model.TransactionSortOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

sealed interface UiEvent {
    data class ShowSnackbar(
        val message: String,
        val actionLabel: String? = null,
        val undoTransaction: TransactionEntity? = null
    ) : UiEvent
}

data class HomeUiState(
    val periodType: PeriodType = PeriodType.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val analytics: AnalyticsSnapshot? = null,
    val todaySpendPaise: Long = 0L,
    val overallMonthlyBudget: BudgetProgress? = null,
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val totalTransactionCount: Int = 0,
    val settings: AppSettings = AppSettings()
)

data class TransactionsUiState(
    val filter: TransactionFilter = TransactionFilter(),
    val groups: List<TransactionDayGroup> = emptyList(),
    val filteredCount: Int = 0,
    val totalCount: Int = 0,
    val filteredExpensePaise: Long = 0L,
    val filteredIncomePaise: Long = 0L,
    val categories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val settings: AppSettings = AppSettings()
)

data class BudgetsUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val overallBudget: BudgetProgress? = null,
    val categoryBudgets: List<BudgetProgress> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val hasPreviousMonthBudgets: Boolean = false,
    val monthTotalExpensePaise: Long = 0L
)

data class AnalyticsUiState(
    val periodType: PeriodType = PeriodType.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val snapshot: AnalyticsSnapshot? = null,
    val settings: AppSettings = AppSettings()
)

data class DatabaseStats(
    val transactionCount: Int = 0,
    val categoryCount: Int = 0,
    val budgetCount: Int = 0
)

class SpendWiseViewModel(
    private val repository: SpendWiseRepository
) : ViewModel() {

    private val _uiEvents = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    val loadedSettings: StateFlow<AppSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _homePeriodType = MutableStateFlow(PeriodType.MONTH)
    private val _homeAnchorDate = MutableStateFlow(LocalDate.now())

    private val _analyticsPeriodType = MutableStateFlow(PeriodType.MONTH)
    private val _analyticsAnchorDate = MutableStateFlow(LocalDate.now())

    private val _budgetMonth = MutableStateFlow(YearMonth.now())

    private val _transactionFilter = MutableStateFlow(TransactionFilter())
    val transactionFilter: StateFlow<TransactionFilter> = _transactionFilter.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesSeeded()
        }
    }

    val homeState: StateFlow<HomeUiState> = combine(
        transactions,
        categories,
        budgets,
        settings,
        combine(_homePeriodType, _homeAnchorDate) { t, d -> t to d }
    ) { allTxs, allCats, allBudgets, appSettings, (periodType, anchorDate) ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val catsById = allCats.associateBy { it.id }
        val analytics = AnalyticsCalculator.computeAnalytics(
            allTransactions = allTxs,
            categoriesById = catsById,
            periodType = periodType,
            anchorDate = anchorDate,
            firstDayOfWeek = appSettings.firstDayOfWeek,
            dateFormat = appSettings.dateFormat,
            zoneId = zone,
            today = today
        )

        val todayStart = DateUtils.startOfDayMillis(today, zone)
        val todayEnd = DateUtils.endOfDayExclusiveMillis(today, zone)
        val todaySpend = allTxs
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.timestampMillis >= todayStart && it.timestampMillis < todayEnd }
            .sumOf { it.amountPaise }

        val budgetYm = YearMonth.from(anchorDate)
        val monthRange = DateUtils.getPeriodRange(PeriodType.MONTH, budgetYm.atDay(1), appSettings.firstDayOfWeek, zone)
        val monthTxs = allTxs.filter {
            it.timestampMillis >= monthRange.startMillis && it.timestampMillis < monthRange.endExclusiveMillis
        }
        val overallBudgetEntity = allBudgets.firstOrNull {
            it.year == budgetYm.year && it.month == budgetYm.monthValue && it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }
        val overallBudgetProgress = overallBudgetEntity?.let {
            AnalyticsCalculator.calculateBudgetProgress(it, null, monthTxs)
        }

        HomeUiState(
            periodType = periodType,
            anchorDate = anchorDate,
            analytics = analytics,
            todaySpendPaise = todaySpend,
            overallMonthlyBudget = overallBudgetProgress,
            recentTransactions = allTxs.take(5),
            categoriesById = catsById,
            totalTransactionCount = allTxs.size,
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val transactionsState: StateFlow<TransactionsUiState> = combine(
        transactions,
        categories,
        _transactionFilter,
        settings
    ) { allTxs, allCats, filter, appSettings ->
        val zone = ZoneId.systemDefault()
        val filtered = AnalyticsCalculator.filterAndSortTransactions(allTxs, filter, zone)
        val groups = AnalyticsCalculator.groupTransactionsByDate(filtered, filter.sortOption, zone)
        val totals = AnalyticsCalculator.calculateTotals(filtered)
        TransactionsUiState(
            filter = filter,
            groups = groups,
            filteredCount = filtered.size,
            totalCount = allTxs.size,
            filteredExpensePaise = totals.expensePaise,
            filteredIncomePaise = totals.incomePaise,
            categories = allCats,
            categoriesById = allCats.associateBy { it.id },
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    val budgetsState: StateFlow<BudgetsUiState> = combine(
        transactions,
        categories,
        budgets,
        _budgetMonth
    ) { allTxs, allCats, allBudgets, ym ->
        val zone = ZoneId.systemDefault()
        val monthRange = DateUtils.getPeriodRange(PeriodType.MONTH, ym.atDay(1), FirstDayOfWeekOption.MONDAY, zone)
        val monthTxs = allTxs.filter {
            it.timestampMillis >= monthRange.startMillis && it.timestampMillis < monthRange.endExclusiveMillis
        }
        val catsById = allCats.associateBy { it.id }
        val expenseCats = allCats.filter { it.type == TransactionType.EXPENSE }
        val monthBudgets = allBudgets.filter { it.year == ym.year && it.month == ym.monthValue }

        val overall = monthBudgets
            .firstOrNull { it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID }
            ?.let { AnalyticsCalculator.calculateBudgetProgress(it, null, monthTxs) }

        val perCategory = monthBudgets
            .filter { it.categoryId != BudgetEntity.OVERALL_CATEGORY_ID }
            .mapNotNull { b ->
                val cat = catsById[b.categoryId] ?: return@mapNotNull null
                AnalyticsCalculator.calculateBudgetProgress(b, cat, monthTxs)
            }
            .sortedByDescending { it.percentageUsed }

        val prevYm = ym.minusMonths(1)
        val hasPrev = allBudgets.any { it.year == prevYm.year && it.month == prevYm.monthValue }
        val monthExpense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountPaise }

        BudgetsUiState(
            selectedMonth = ym,
            overallBudget = overall,
            categoryBudgets = perCategory,
            expenseCategories = expenseCats,
            hasPreviousMonthBudgets = hasPrev,
            monthTotalExpensePaise = monthExpense
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    val analyticsState: StateFlow<AnalyticsUiState> = combine(
        transactions,
        categories,
        settings,
        combine(_analyticsPeriodType, _analyticsAnchorDate) { t, d -> t to d }
    ) { allTxs, allCats, appSettings, (periodType, anchorDate) ->
        val snapshot = AnalyticsCalculator.computeAnalytics(
            allTransactions = allTxs,
            categoriesById = allCats.associateBy { it.id },
            periodType = periodType,
            anchorDate = anchorDate,
            firstDayOfWeek = appSettings.firstDayOfWeek,
            dateFormat = appSettings.dateFormat
        )
        AnalyticsUiState(
            periodType = periodType,
            anchorDate = anchorDate,
            snapshot = snapshot,
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

    val dbStats: StateFlow<DatabaseStats> = combine(
        transactions,
        categories,
        budgets
    ) { txs, cats, bdgs ->
        DatabaseStats(txs.size, cats.size, bdgs.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DatabaseStats())

    // Period controls — Home
    fun setHomePeriodType(type: PeriodType) {
        _homePeriodType.value = type
        _homeAnchorDate.value = LocalDate.now()
    }

    fun shiftHomePeriod(delta: Long) {
        _homeAnchorDate.value = DateUtils.shiftAnchorDate(_homeAnchorDate.value, _homePeriodType.value, delta)
    }

    fun resetHomeToToday() {
        _homeAnchorDate.value = LocalDate.now()
    }

    // Period controls — Analytics
    fun setAnalyticsPeriodType(type: PeriodType) {
        _analyticsPeriodType.value = type
        _analyticsAnchorDate.value = LocalDate.now()
    }

    fun shiftAnalyticsPeriod(delta: Long) {
        _analyticsAnchorDate.value = DateUtils.shiftAnchorDate(_analyticsAnchorDate.value, _analyticsPeriodType.value, delta)
    }

    fun resetAnalyticsToToday() {
        _analyticsAnchorDate.value = LocalDate.now()
    }

    // Budget month controls
    fun shiftBudgetMonth(deltaMonths: Long) {
        _budgetMonth.value = _budgetMonth.value.plusMonths(deltaMonths)
    }

    fun resetBudgetToCurrentMonth() {
        _budgetMonth.value = YearMonth.now()
    }

    // Transaction filter controls
    fun updateSearchQuery(query: String) {
        _transactionFilter.update { it.copy(searchQuery = query) }
    }

    fun updateFilter(transform: (TransactionFilter) -> TransactionFilter) {
        _transactionFilter.update(transform)
    }

    fun updateSortOption(option: TransactionSortOption) {
        _transactionFilter.update { it.copy(sortOption = option) }
    }

    fun clearAllFilters() {
        _transactionFilter.update {
            TransactionFilter(searchQuery = it.searchQuery, sortOption = it.sortOption)
        }
    }

    fun applyCategoryDrilldownFilter(
        categoryId: Long,
        startMillis: Long,
        endExclusiveMillis: Long
    ) {
        _transactionFilter.value = TransactionFilter(
            type = TransactionType.EXPENSE,
            categoryId = categoryId,
            startDateMillis = startMillis,
            endDateExclusiveMillis = endExclusiveMillis,
            sortOption = TransactionSortOption.DATE_DESC
        )
    }

    // Transaction CRUD
    fun observeTransaction(id: Long): Flow<TransactionEntity?> = repository.observeTransactionById(id)

    suspend fun getTransaction(id: Long): TransactionEntity? = repository.getTransactionById(id)

    fun saveTransaction(entity: TransactionEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val isNew = entity.id == 0L
            if (isNew) {
                repository.insertTransaction(entity)
            } else {
                repository.updateTransaction(entity)
            }
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    if (isNew) "Transaction saved" else "Transaction updated"
                )
            )
            onSaved()
        }
    }

    fun deleteTransactionWithUndo(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(entity)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    message = "Transaction deleted",
                    actionLabel = "Undo",
                    undoTransaction = entity
                )
            )
        }
    }

    fun undoDeleteTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.insertTransaction(entity)
            _uiEvents.emit(UiEvent.ShowSnackbar("Transaction restored"))
        }
    }

    fun deleteTransactionPermanently(entity: TransactionEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteTransaction(entity)
            _uiEvents.emit(UiEvent.ShowSnackbar("Transaction deleted"))
            onDeleted()
        }
    }

    // Category CRUD
    suspend fun countTransactionsUsingCategory(categoryId: Long): Int =
        repository.countTransactionsForCategory(categoryId)

    fun saveCategory(category: CategoryEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val isNew = category.id == 0L
            if (isNew) {
                repository.insertCategory(category)
            } else {
                repository.updateCategory(category)
            }
            _uiEvents.emit(UiEvent.ShowSnackbar(if (isNew) "Category added" else "Category updated"))
            onDone()
        }
    }

    fun deleteCategoryDirect(categoryId: Long) {
        viewModelScope.launch {
            val deleted = repository.deleteUnusedCategory(categoryId)
            if (deleted) {
                _uiEvents.emit(UiEvent.ShowSnackbar("Category deleted"))
            } else {
                _uiEvents.emit(UiEvent.ShowSnackbar("Move transactions before deleting this category"))
            }
        }
    }

    fun reassignAndDeleteCategory(sourceId: Long, targetId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.reassignAndDeleteCategory(sourceId, targetId)
            _uiEvents.emit(UiEvent.ShowSnackbar("Transactions moved and category deleted"))
            onDone()
        }
    }

    // Budget CRUD
    fun saveBudget(year: Int, month: Int, categoryId: Long, limitPaise: Long) {
        viewModelScope.launch {
            repository.upsertBudget(year, month, categoryId, limitPaise)
            _uiEvents.emit(UiEvent.ShowSnackbar("Budget saved"))
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            repository.deleteBudget(budgetId)
            _uiEvents.emit(UiEvent.ShowSnackbar("Budget removed"))
        }
    }

    fun copyLastMonthBudgets() {
        viewModelScope.launch {
            val ym = _budgetMonth.value
            val copied = repository.copyPreviousMonthBudgets(ym.year, ym.monthValue)
            if (copied > 0) {
                _uiEvents.emit(UiEvent.ShowSnackbar("Copied $copied budget${if (copied == 1) "" else "s"} from last month"))
            } else {
                _uiEvents.emit(UiEvent.ShowSnackbar("No budgets found in last month"))
            }
        }
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setDateFormat(format: DateFormatOption) {
        viewModelScope.launch { repository.setDateFormat(format) }
    }

    fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        viewModelScope.launch { repository.setFirstDayOfWeek(option) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricLockEnabled(enabled)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    if (enabled) "App lock enabled" else "App lock disabled"
                )
            )
        }
    }

    // CSV & Backup / Restore
    suspend fun generateCsvForRange(startMillis: Long, endExclusiveMillis: Long): Pair<String, Int> =
        repository.exportTransactionsCsv(startMillis, endExclusiveMillis)

    suspend fun generateFullBackupJson(): String = repository.createFullBackupJson()

    fun parseBackupJson(rawJson: String): BackupParseResult = BackupManager.parseAndValidate(rawJson)

    fun restoreBackup(data: ValidatedBackupData, onRestored: () -> Unit = {}) {
        viewModelScope.launch {
            repository.restoreFromBackup(data)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    "Restored ${data.transactions.size} transactions and ${data.budgets.size} budgets"
                )
            )
            onRestored()
        }
    }

    fun deleteAllData(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAllData()
            _transactionFilter.value = TransactionFilter()
            _uiEvents.emit(UiEvent.ShowSnackbar("All data cleared"))
            onDone()
        }
    }

    fun showMessage(message: String) {
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowSnackbar(message))
        }
    }

    class Factory(private val repository: SpendWiseRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SpendWiseViewModel::class.java)) {
                return SpendWiseViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
