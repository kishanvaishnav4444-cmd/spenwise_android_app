package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupManager
import com.example.data.export.BackupParseResult
import com.example.data.export.PdfBillData
import com.example.data.export.ValidatedBackupData
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.repository.SpendWiseRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.AnalyticsSnapshot
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.BudgetProgress
import com.example.domain.analytics.TransactionDayGroup
import com.example.domain.model.AppSettings
import com.example.domain.model.BalanceHealth
import com.example.domain.model.BalanceStatus
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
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
import java.time.temporal.ChronoUnit

enum class ToastTone {
    SUCCESS,
    INFO,
    WARNING,
    ERROR
}

sealed interface UiEvent {
    data class ShowSnackbar(
        val message: String,
        val actionLabel: String? = null,
        val undoTransaction: TransactionEntity? = null,
        val tone: ToastTone = ToastTone.SUCCESS
    ) : UiEvent
}

private fun defaultCustomStartDate(today: LocalDate = LocalDate.now()): LocalDate =
    today.minusDays((YearMonth.from(today).lengthOfMonth() - 1).toLong())

private data class PeriodSelection(
    val type: PeriodType = PeriodType.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val customStartDate: LocalDate = defaultCustomStartDate(),
    val customEndDate: LocalDate = LocalDate.now()
)

data class HomeUiState(
    val periodType: PeriodType = PeriodType.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val customStartDate: LocalDate = defaultCustomStartDate(),
    val customEndDate: LocalDate = LocalDate.now(),
    val analytics: AnalyticsSnapshot? = null,
    val balanceHealth: BalanceHealth = BalanceHealth(),
    val todaySpendPaise: Long = 0L,
    val overallMonthlyBudget: BudgetProgress? = null,
    val lowOrExceededBudgets: List<BudgetProgress> = emptyList(),
    val periodTransactions: List<TransactionEntity> = emptyList(),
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
    val monthTotalExpensePaise: Long = 0L,
    val lowBalanceThresholdPaise: Long = AppSettings.DEFAULT_LOW_BALANCE_THRESHOLD_PAISE,
    val warnOnInsufficientBalance: Boolean = true
)

data class AnalyticsUiState(
    val periodType: PeriodType = PeriodType.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val customStartDate: LocalDate = defaultCustomStartDate(),
    val customEndDate: LocalDate = LocalDate.now(),
    val snapshot: AnalyticsSnapshot? = null,
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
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

    private val _homePeriod = MutableStateFlow(PeriodSelection())
    private val _analyticsPeriod = MutableStateFlow(PeriodSelection())
    private val _budgetMonth = MutableStateFlow(YearMonth.now())

    private val _transactionFilter = MutableStateFlow(TransactionFilter())
    val transactionFilter: StateFlow<TransactionFilter> = _transactionFilter.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesSeeded()
        }
    }

    val balanceHealth: StateFlow<BalanceHealth> = repository.balanceHealth
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            BalanceHealth()
        )

    val homeState: StateFlow<HomeUiState> = combine(
        transactions,
        categories,
        budgets,
        settings,
        _homePeriod
    ) { allTxs, allCats, allBudgets, appSettings, period ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val catsById = allCats.associateBy { it.id }
        val analytics = AnalyticsCalculator.computeAnalytics(
            allTransactions = allTxs,
            categoriesById = catsById,
            periodType = period.type,
            anchorDate = period.anchorDate,
            firstDayOfWeek = appSettings.firstDayOfWeek,
            dateFormat = appSettings.dateFormat,
            zoneId = zone,
            today = today,
            customStartDate = period.customStartDate,
            customEndDate = period.customEndDate,
            budgets = allBudgets
        )
        val todayStart = DateUtils.startOfDayMillis(today, zone)
        val todayEnd = DateUtils.endOfDayExclusiveMillis(today, zone)
        val todaySpend = allTxs
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.timestampMillis >= todayStart && it.timestampMillis < todayEnd }
            .sumOf { it.amountPaise }

        // Evaluate current-month budgets and unified monthly balance (Monthly Budget + Income - Expenses)
        val currentYm = YearMonth.from(today)
        val currentMonthRange = DateUtils.getPeriodRange(PeriodType.MONTH, currentYm.atDay(1), appSettings.firstDayOfWeek, zone)
        val currentMonthTxs = allTxs.filter {
            it.timestampMillis >= currentMonthRange.startMillis && it.timestampMillis < currentMonthRange.endExclusiveMillis
        }
        val currentMonthBudgets = allBudgets.filter {
            it.year == currentYm.year && it.month == currentYm.monthValue
        }
        val allBudgetProgress = currentMonthBudgets.map { b ->
            val cat = if (b.categoryId == BudgetEntity.OVERALL_CATEGORY_ID) null else catsById[b.categoryId]
            AnalyticsCalculator.calculateBudgetProgress(
                budget = b,
                category = cat,
                monthTransactions = currentMonthTxs,
                warningThresholdPercent = appSettings.budgetWarningPercent
            )
        }
        val overallBudgetProgress = allBudgetProgress.firstOrNull {
            it.budget.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }
        val health = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = currentMonthTxs,
            lowBalanceThresholdPaise = appSettings.lowBalanceThresholdPaise,
            overallMonthlyBudgetPaise = overallBudgetProgress?.budget?.limitPaise
        )
        val lowOrExceeded = allBudgetProgress
            .filter { it.alertState == BudgetAlertState.WARNING || it.alertState == BudgetAlertState.EXCEEDED }
            .sortedByDescending { it.percentageUsed }

        val periodTxs = allTxs.filter {
            it.timestampMillis >= analytics.periodRange.startMillis &&
                it.timestampMillis < analytics.periodRange.endExclusiveMillis
        }

        HomeUiState(
            periodType = period.type,
            anchorDate = period.anchorDate,
            customStartDate = period.customStartDate,
            customEndDate = period.customEndDate,
            analytics = analytics,
            balanceHealth = health,
            todaySpendPaise = todaySpend,
            overallMonthlyBudget = overallBudgetProgress,
            lowOrExceededBudgets = lowOrExceeded,
            periodTransactions = periodTxs.take(10),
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
        _budgetMonth,
        settings
    ) { allTxs, allCats, allBudgets, ym, appSettings ->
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
            ?.let {
                AnalyticsCalculator.calculateBudgetProgress(
                    budget = it,
                    category = null,
                    monthTransactions = monthTxs,
                    warningThresholdPercent = appSettings.budgetWarningPercent
                )
            }

        val perCategory = monthBudgets
            .filter { it.categoryId != BudgetEntity.OVERALL_CATEGORY_ID }
            .mapNotNull { b ->
                val cat = catsById[b.categoryId] ?: return@mapNotNull null
                AnalyticsCalculator.calculateBudgetProgress(
                    budget = b,
                    category = cat,
                    monthTransactions = monthTxs,
                    warningThresholdPercent = appSettings.budgetWarningPercent
                )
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
            monthTotalExpensePaise = monthExpense,
            lowBalanceThresholdPaise = appSettings.lowBalanceThresholdPaise,
            warnOnInsufficientBalance = appSettings.warnOnInsufficientBalance
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    val analyticsState: StateFlow<AnalyticsUiState> = combine(
        transactions,
        categories,
        budgets,
        settings,
        _analyticsPeriod
    ) { allTxs, allCats, allBudgets, appSettings, period ->
        val catsById = allCats.associateBy { it.id }
        val snapshot = AnalyticsCalculator.computeAnalytics(
            allTransactions = allTxs,
            categoriesById = catsById,
            periodType = period.type,
            anchorDate = period.anchorDate,
            firstDayOfWeek = appSettings.firstDayOfWeek,
            dateFormat = appSettings.dateFormat,
            customStartDate = period.customStartDate,
            customEndDate = period.customEndDate,
            budgets = allBudgets
        )
        AnalyticsUiState(
            periodType = period.type,
            anchorDate = period.anchorDate,
            customStartDate = period.customStartDate,
            customEndDate = period.customEndDate,
            snapshot = snapshot,
            categoriesById = catsById,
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
        _homePeriod.update { it.copy(type = type, anchorDate = LocalDate.now()) }
    }

    fun setHomeCustomDateRange(start: LocalDate, end: LocalDate) {
        val orderedStart = if (start.isAfter(end)) end else start
        val orderedEnd = if (start.isAfter(end)) start else end
        _homePeriod.update {
            it.copy(
                type = PeriodType.CUSTOM,
                customStartDate = orderedStart,
                customEndDate = orderedEnd
            )
        }
    }

    fun shiftHomePeriod(delta: Long) {
        _homePeriod.update { current ->
            if (current.type == PeriodType.CUSTOM) {
                val span = ChronoUnit.DAYS.between(current.customStartDate, current.customEndDate) + 1L
                current.copy(
                    customStartDate = current.customStartDate.plusDays(span * delta),
                    customEndDate = current.customEndDate.plusDays(span * delta)
                )
            } else {
                current.copy(anchorDate = DateUtils.shiftAnchorDate(current.anchorDate, current.type, delta))
            }
        }
    }

    fun resetHomeToToday() {
        _homePeriod.update { current ->
            if (current.type == PeriodType.CUSTOM) {
                val today = LocalDate.now()
                current.copy(customStartDate = defaultCustomStartDate(today), customEndDate = today)
            } else {
                current.copy(anchorDate = LocalDate.now())
            }
        }
    }

    // Period controls — Analytics
    fun setAnalyticsPeriodType(type: PeriodType) {
        _analyticsPeriod.update { it.copy(type = type, anchorDate = LocalDate.now()) }
    }

    fun setAnalyticsCustomDateRange(start: LocalDate, end: LocalDate) {
        val orderedStart = if (start.isAfter(end)) end else start
        val orderedEnd = if (start.isAfter(end)) start else end
        _analyticsPeriod.update {
            it.copy(
                type = PeriodType.CUSTOM,
                customStartDate = orderedStart,
                customEndDate = orderedEnd
            )
        }
    }

    fun shiftAnalyticsPeriod(delta: Long) {
        _analyticsPeriod.update { current ->
            if (current.type == PeriodType.CUSTOM) {
                val span = ChronoUnit.DAYS.between(current.customStartDate, current.customEndDate) + 1L
                current.copy(
                    customStartDate = current.customStartDate.plusDays(span * delta),
                    customEndDate = current.customEndDate.plusDays(span * delta)
                )
            } else {
                current.copy(anchorDate = DateUtils.shiftAnchorDate(current.anchorDate, current.type, delta))
            }
        }
    }

    fun resetAnalyticsToToday() {
        _analyticsPeriod.update { current ->
            if (current.type == PeriodType.CUSTOM) {
                val today = LocalDate.now()
                current.copy(customStartDate = defaultCustomStartDate(today), customEndDate = today)
            } else {
                current.copy(anchorDate = LocalDate.now())
            }
        }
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

    fun applyPaymentMethodDrilldownFilter(
        paymentMethod: PaymentMethod,
        startMillis: Long,
        endExclusiveMillis: Long
    ) {
        _transactionFilter.value = TransactionFilter(
            type = TransactionType.EXPENSE,
            paymentMethod = paymentMethod,
            startDateMillis = startMillis,
            endDateExclusiveMillis = endExclusiveMillis,
            sortOption = TransactionSortOption.DATE_DESC
        )
    }

    fun applyDateRangeFilter(startMillis: Long, endExclusiveMillis: Long) {
        _transactionFilter.value = TransactionFilter(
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
                    message = if (isNew) "Transaction saved" else "Transaction updated",
                    tone = ToastTone.SUCCESS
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
                    undoTransaction = entity,
                    tone = ToastTone.WARNING
                )
            )
        }
    }

    fun undoDeleteTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.insertTransaction(entity)
            _uiEvents.emit(UiEvent.ShowSnackbar("Transaction restored", tone = ToastTone.SUCCESS))
        }
    }

    fun deleteTransactionPermanently(entity: TransactionEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteTransaction(entity)
            _uiEvents.emit(UiEvent.ShowSnackbar("Transaction deleted", tone = ToastTone.INFO))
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
                _uiEvents.emit(UiEvent.ShowSnackbar("Move transactions before deleting this category", tone = ToastTone.WARNING))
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
            _uiEvents.emit(UiEvent.ShowSnackbar("Budget removed", tone = ToastTone.INFO))
        }
    }

    fun copyLastMonthBudgets() {
        viewModelScope.launch {
            val ym = _budgetMonth.value
            val copied = repository.copyPreviousMonthBudgets(ym.year, ym.monthValue)
            if (copied > 0) {
                _uiEvents.emit(UiEvent.ShowSnackbar("Copied $copied budget${if (copied == 1) "" else "s"} from last month"))
            } else {
                _uiEvents.emit(UiEvent.ShowSnackbar("No budgets found in last month", tone = ToastTone.INFO))
            }
        }
    }

    // Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setThemePalette(palette: ThemePalette) {
        viewModelScope.launch {
            repository.setThemePalette(palette)
            _uiEvents.emit(UiEvent.ShowSnackbar("Applied ${palette.label} theme"))
        }
    }

    fun setTextColorTheme(theme: TextColorTheme) {
        viewModelScope.launch {
            repository.setTextColorTheme(theme)
            _uiEvents.emit(UiEvent.ShowSnackbar("Text color updated to ${theme.label}"))
        }
    }

    fun setIconColorTheme(theme: IconColorTheme) {
        viewModelScope.launch {
            repository.setIconColorTheme(theme)
            _uiEvents.emit(UiEvent.ShowSnackbar("Icon color updated to ${theme.label}"))
        }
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

    fun setLowBalanceThresholdPaise(paise: Long) {
        viewModelScope.launch {
            repository.setLowBalanceThresholdPaise(paise)
            _uiEvents.emit(UiEvent.ShowSnackbar("Low balance alert threshold updated"))
        }
    }

    fun setBudgetWarningPercent(percent: Int) {
        viewModelScope.launch {
            repository.setBudgetWarningPercent(percent)
            _uiEvents.emit(UiEvent.ShowSnackbar("Budget warning alert set to $percent%"))
        }
    }

    fun setWarnOnInsufficientBalance(enabled: Boolean) {
        viewModelScope.launch { repository.setWarnOnInsufficientBalance(enabled) }
    }

    fun setBlockInsufficientBalance(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBlockInsufficientBalance(enabled)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    if (enabled) "Strict balance guard enabled" else "Strict balance guard disabled"
                )
            )
        }
    }

    fun setDefaultPaymentMethod(method: PaymentMethod) {
        viewModelScope.launch { repository.setDefaultPaymentMethod(method) }
    }

    fun setDefaultTransactionType(type: TransactionType) {
        viewModelScope.launch { repository.setDefaultTransactionType(type) }
    }

    fun setHideBalances(hidden: Boolean) {
        viewModelScope.launch { repository.setHideBalances(hidden) }
    }

    fun setShowDecimals(show: Boolean) {
        viewModelScope.launch { repository.setShowDecimals(show) }
    }

    fun setConfirmBeforeDelete(enabled: Boolean) {
        viewModelScope.launch { repository.setConfirmBeforeDelete(enabled) }
    }

    fun setDailyReminderConfig(enabled: Boolean, count: Int, times: List<String>) {
        viewModelScope.launch {
            repository.setDailyReminderConfig(enabled, count, times)
            val msg = if (enabled) {
                "Daily reminder active ($count time${if (count == 1) "" else "s"}/day)"
            } else {
                "Daily reminders turned off"
            }
            _uiEvents.emit(UiEvent.ShowSnackbar(msg))
        }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            repository.resetSettingsToDefaults()
            _uiEvents.emit(UiEvent.ShowSnackbar("Settings reset to defaults", tone = ToastTone.INFO))
        }
    }

    // CSV, PDF Bill & Backup / Restore
    suspend fun generateCsvForRange(
        startMillis: Long,
        endExclusiveMillis: Long,
        typeFilter: TransactionType? = null,
        includeSummaryRow: Boolean = true
    ): Pair<String, Int> = repository.exportTransactionsCsv(
        startMillis = startMillis,
        endExclusiveMillis = endExclusiveMillis,
        typeFilter = typeFilter,
        includeSummaryRow = includeSummaryRow
    )

    suspend fun generateCsvForCurrentFiltered(includeSummaryRow: Boolean = true): Pair<String, Int> {
        val currentFilter = _transactionFilter.value
        val filtered = AnalyticsCalculator.filterAndSortTransactions(transactions.value, currentFilter)
        return repository.exportFilteredTransactionsCsv(filtered, includeSummaryRow)
    }

    suspend fun buildPdfBillForRange(
        startMillis: Long,
        endExclusiveMillis: Long,
        periodLabel: String,
        typeFilter: TransactionType? = null,
        includeCategorySummary: Boolean = true
    ): PdfBillData = repository.buildPdfBillForRange(
        startMillis = startMillis,
        endExclusiveMillis = endExclusiveMillis,
        periodLabel = periodLabel,
        typeFilter = typeFilter,
        includeCategorySummary = includeCategorySummary
    )

    suspend fun buildPdfBillForCurrentFiltered(): PdfBillData {
        val currentFilter = _transactionFilter.value
        val filtered = AnalyticsCalculator.filterAndSortTransactions(transactions.value, currentFilter)
        val periodLabel = if (currentFilter.hasActiveFilters) "Filtered Transactions" else "All Transactions"
        return repository.buildPdfBillForTransactions(
            transactions = filtered,
            periodLabel = periodLabel,
            title = "Filtered Statement Bill",
            includeCategorySummary = true
        )
    }

    suspend fun buildSingleTransactionBill(transaction: TransactionEntity): PdfBillData {
        val dateStr = DateUtils.formatDate(transaction.timestampMillis, settings.value.dateFormat)
        return repository.buildPdfBillForTransactions(
            transactions = listOf(transaction),
            periodLabel = dateStr,
            title = if (transaction.type == TransactionType.INCOME) "Income Receipt" else "Expense Receipt",
            includeCategorySummary = false,
            isSingleReceipt = true
        )
    }

    suspend fun countTransactionsInRange(
        startMillis: Long,
        endExclusiveMillis: Long,
        typeFilter: TransactionType? = null
    ): Int = repository.countTransactionsInRange(startMillis, endExclusiveMillis, typeFilter)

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
            _uiEvents.emit(UiEvent.ShowSnackbar("All data cleared", tone = ToastTone.WARNING))
            onDone()
        }
    }

    fun showMessage(message: String, tone: ToastTone = ToastTone.INFO) {
        viewModelScope.launch {
            _uiEvents.emit(UiEvent.ShowSnackbar(message = message, tone = tone))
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
