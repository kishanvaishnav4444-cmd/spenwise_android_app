package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AppSoundEffect
import com.example.data.export.BackupManager
import com.example.data.export.BackupParseResult
import com.example.data.export.MonthlyArchiveSummary
import com.example.data.export.PdfBillData
import com.example.data.export.ValidatedBackupData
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
import com.example.data.repository.SpendWiseRepository
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.AnalyticsSnapshot
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.BudgetProgress
import com.example.domain.analytics.BusinessFinanceCalculator
import com.example.domain.analytics.BusinessFinanceSnapshot
import com.example.domain.analytics.LoanCalculator
import com.example.domain.analytics.LoanPortfolioSnapshot
import com.example.domain.analytics.RentalPortfolioSnapshot
import com.example.domain.analytics.RentalPropertyCalculator
import com.example.domain.analytics.SavingsGoalCalculator
import com.example.domain.analytics.SavingsGoalsSnapshot
import com.example.domain.analytics.SplitBillCalculator
import com.example.domain.analytics.SplitBillSnapshot
import com.example.domain.analytics.StockDayGroup
import com.example.domain.analytics.StockPeriodFilter
import com.example.domain.analytics.StockPortfolioCalculator
import com.example.domain.analytics.StockPortfolioSnapshot
import com.example.domain.analytics.TransactionDayGroup
import com.example.domain.analytics.TravelBudgetCalculator
import com.example.domain.analytics.TravelBudgetSnapshot
import com.example.domain.model.AppSettings
import com.example.domain.model.BalanceHealth
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
import com.example.domain.model.IndianBankTemplate
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.StockAction
import com.example.domain.model.StockExchange
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionFilter
import com.example.domain.model.TransactionSortOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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

    data class PlaySound(val effect: AppSoundEffect) : UiEvent
}

private fun defaultCustomStartDate(today: LocalDate = LocalDate.now()): LocalDate =
    today.minusDays((YearMonth.from(today).lengthOfMonth() - 1).toLong())

private data class PeriodSelection(
    val type: PeriodType = PeriodType.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val customStartDate: LocalDate = defaultCustomStartDate(),
    val customEndDate: LocalDate = LocalDate.now()
)

private data class StockUiFilter(
    val periodFilter: StockPeriodFilter = StockPeriodFilter.ALL_TIME,
    val searchQuery: String = "",
    val actionFilter: StockAction? = null
)

data class MonthCarryoverPrompt(
    val previousMonth: YearMonth,
    val targetMonth: YearMonth,
    val balancePaise: Long,
    val targetMonthOverallBudgetPaise: Long?
) {
    val isSurplus: Boolean get() = balancePaise > 0L
    val isDeficit: Boolean get() = balancePaise < 0L
}

data class HomeUiState(
    val activeMode: AppModeEntity = AppModeEntity.defaultPersonal(),
    val referenceDate: LocalDate = LocalDate.now(),
    val isCurrentMonth: Boolean = true,
    val analytics: AnalyticsSnapshot? = null,
    val balanceHealth: BalanceHealth = BalanceHealth(),
    val todaySpendPaise: Long = 0L,
    val overallMonthlyBudget: BudgetProgress? = null,
    val lowOrExceededBudgets: List<BudgetProgress> = emptyList(),
    val recentTransactions: List<TransactionEntity> = emptyList(),
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val totalTransactionCount: Int = 0,
    val stockSummary: StockPortfolioSnapshot? = null,
    val carryoverPrompt: MonthCarryoverPrompt? = null,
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
    val paymentMethods: List<CustomPaymentMethodEntity> = emptyList(),
    val banks: List<UserBankEntity> = emptyList(),
    val deletedCount: Int = 0,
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
    val activeMode: AppModeEntity = AppModeEntity.defaultPersonal(),
    val periodType: PeriodType = PeriodType.MONTH,
    val anchorDate: LocalDate = LocalDate.now(),
    val customStartDate: LocalDate = defaultCustomStartDate(),
    val customEndDate: LocalDate = LocalDate.now(),
    val snapshot: AnalyticsSnapshot? = null,
    val categoriesById: Map<Long, CategoryEntity> = emptyMap(),
    val settings: AppSettings = AppSettings()
)

data class StockPortfolioUiState(
    val activeMode: AppModeEntity = AppModeEntity.defaultPersonal(),
    val periodFilter: StockPeriodFilter = StockPeriodFilter.ALL_TIME,
    val searchQuery: String = "",
    val actionFilter: StockAction? = null,
    val allTimeSnapshot: StockPortfolioSnapshot = StockPortfolioSnapshot(),
    val periodSnapshot: StockPortfolioSnapshot = StockPortfolioSnapshot(),
    val filteredDayGroups: List<StockDayGroup> = emptyList(),
    val filteredTradeCount: Int = 0,
    val totalTradeCount: Int = 0,
    val modeSettings: ModeSpecificSettings = ModeSpecificSettings.defaultForStockMarket(),
    val settings: AppSettings = AppSettings()
)

data class LoanModeUiState(
    val activeMode: AppModeEntity = AppModeEntity.defaultPersonal(),
    val snapshot: LoanPortfolioSnapshot = LoanPortfolioSnapshot(),
    val modeSettings: ModeSpecificSettings = ModeSpecificSettings(),
    val settings: AppSettings = AppSettings()
)

data class BusinessModeUiState(
    val activeMode: AppModeEntity = AppModeEntity.defaultPersonal(),
    val snapshot: BusinessFinanceSnapshot = BusinessFinanceSnapshot(),
    val modeSettings: ModeSpecificSettings = ModeSpecificSettings(),
    val settings: AppSettings = AppSettings()
)

data class SpecializedRecordsUiState(
    val activeMode: AppModeEntity = AppModeEntity.defaultPersonal(),
    val goalsSnapshot: SavingsGoalsSnapshot = SavingsGoalsSnapshot(),
    val travelSnapshot: TravelBudgetSnapshot = TravelBudgetSnapshot(),
    val splitSnapshot: SplitBillSnapshot = SplitBillSnapshot(),
    val rentalSnapshot: RentalPortfolioSnapshot = RentalPortfolioSnapshot(),
    val modeSettings: ModeSpecificSettings = ModeSpecificSettings(),
    val settings: AppSettings = AppSettings()
)

data class DatabaseStats(
    val transactionCount: Int = 0,
    val categoryCount: Int = 0,
    val budgetCount: Int = 0,
    val stockEntryCount: Int = 0
)

class SpendWiseViewModel(
    private val repository: SpendWiseRepository
) : ViewModel() {

    private val _uiEvents = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    private val storageTreeUriState: StateFlow<String?> = repository.storageTreeUriFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, STORAGE_URI_UNLOADED)

    val storageTreeUriLoaded: StateFlow<Boolean> = storageTreeUriState
        .map { it != STORAGE_URI_UNLOADED }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val storageTreeUri: StateFlow<String?> = storageTreeUriState
        .map { it?.takeIf { value -> value != STORAGE_URI_UNLOADED } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val loadedSettings: StateFlow<AppSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val modes: StateFlow<List<AppModeEntity>> = repository.modes
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            listOf(AppModeEntity.defaultPersonal())
        )

    val activeMode: StateFlow<AppModeEntity> = repository.activeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppModeEntity.defaultPersonal())

    val activeModeSettings: StateFlow<ModeSpecificSettings> = repository.activeModeSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ModeSpecificSettings())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deletedTransactions: StateFlow<List<TransactionEntity>> = repository.deletedTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val deletedTransactionCount: StateFlow<Int> = repository.deletedTransactionCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val paymentMethods: StateFlow<List<CustomPaymentMethodEntity>> = repository.paymentMethods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val banks: StateFlow<List<UserBankEntity>> = repository.banks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val enabledBanks: StateFlow<List<UserBankEntity>> = repository.enabledBanks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stockEntries: StateFlow<List<StockEntryEntity>> = repository.stockEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val loans: StateFlow<List<LoanEntity>> = repository.loans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val loanPayments: StateFlow<List<LoanPaymentEntity>> = repository.loanPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val businessEntries: StateFlow<List<BusinessEntryEntity>> = repository.businessEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val modeRecords: StateFlow<List<ModeRecordEntity>> = repository.modeRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeReferenceDate = MutableStateFlow(LocalDate.now())
    val activeReferenceDate: StateFlow<LocalDate> = _activeReferenceDate.asStateFlow()

    private val _analyticsPeriod = MutableStateFlow(PeriodSelection())
    private val _budgetMonth = MutableStateFlow(YearMonth.now())
    private val _stockFilter = MutableStateFlow(StockUiFilter())

    private var preserveNextTransactionFilter: Boolean = false
    private val inFlightCarryoverKeys: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())

    private fun scheduleAutoSurplusCarryover(
        modeId: Long,
        previousMonth: YearMonth,
        targetMonth: YearMonth,
        amountPaise: Long
    ) {
        if (amountPaise <= 0L) return
        val key = "${modeId}_${previousMonth}"
        if (!inFlightCarryoverKeys.add(key)) return
        viewModelScope.launch {
            try {
                val applied = repository.applySurplusCarryover(
                    previousMonth = previousMonth,
                    targetMonth = targetMonth,
                    amountPaise = amountPaise
                )
                if (applied) {
                    _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.INCOME_CREDIT))
                    _uiEvents.emit(
                        UiEvent.ShowSnackbar(
                            "Auto-carried forward ${MoneyFormatter.formatInr(amountPaise, trimZeroPaise = true)} from ${DateUtils.formatMonthYear(previousMonth)}",
                            tone = ToastTone.SUCCESS
                        )
                    )
                }
            } finally {
                inFlightCarryoverKeys.remove(key)
            }
        }
    }

    private fun currentMonthDefaultFilter(referenceDate: LocalDate = _activeReferenceDate.value): TransactionFilter {
        val zone = ZoneId.systemDefault()
        val monthRange = DateUtils.getPeriodRange(
            PeriodType.MONTH,
            referenceDate,
            settings.value.firstDayOfWeek,
            zone
        )
        return TransactionFilter(
            startDateMillis = monthRange.startMillis,
            endDateExclusiveMillis = monthRange.endExclusiveMillis
        )
    }

    private val _transactionFilter = MutableStateFlow(currentMonthDefaultFilter(LocalDate.now()))
    val transactionFilter: StateFlow<TransactionFilter> = _transactionFilter.asStateFlow()

    private val _monthlyArchives = MutableStateFlow<List<MonthlyArchiveSummary>>(emptyList())
    val monthlyArchives: StateFlow<List<MonthlyArchiveSummary>> = _monthlyArchives.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesSeeded()
            // On startup, auto-archive months older than user's retention policy if configured
            val snap = repository.getEffectiveSettingsSnapshot()
            if (snap.dataRetentionMonths > 0 && snap.autoArchiveEnabled) {
                repository.applyDataRetentionPolicy(snap.dataRetentionMonths, autoArchiveBeforePrune = true)
            }
            refreshMonthlyArchives()
        }
    }

    val balanceHealth: StateFlow<BalanceHealth> = repository.balanceHealth
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            BalanceHealth()
        )

    private val homeLedgerInputs = combine(
        transactions,
        categories,
        budgets,
        settings
    ) { allTxs, allCats, allBudgets, appSettings ->
        HomeLedgerBundle(allTxs, allCats, allBudgets, appSettings)
    }

    private val homeDateAndCarryover = combine(
        _activeReferenceDate,
        repository.handledCarryoverMonthsFlow
    ) { refDate, handledKeys -> refDate to handledKeys }

    val homeState: StateFlow<HomeUiState> = combine(
        homeLedgerInputs,
        activeMode,
        activeModeSettings,
        stockEntries,
        homeDateAndCarryover
    ) { bundle, mode, modePrefs, stocks, dateAndHandled ->
        val refDate = dateAndHandled.first
        val handledCarryoverKeys = dateAndHandled.second
        val allTxs = bundle.transactions
        val allCats = bundle.categories
        val allBudgets = bundle.budgets
        val appSettings = bundle.settings

        val zone = ZoneId.systemDefault()
        val realToday = LocalDate.now(zone)
        val isCurrentMonth = YearMonth.from(refDate) == YearMonth.from(realToday)
        val catsById = allCats.associateBy { it.id }

        val analytics = AnalyticsCalculator.computeAnalytics(
            allTransactions = allTxs,
            categoriesById = catsById,
            periodType = PeriodType.MONTH,
            anchorDate = refDate,
            firstDayOfWeek = appSettings.firstDayOfWeek,
            dateFormat = appSettings.dateFormat,
            zoneId = zone,
            today = refDate,
            budgets = allBudgets
        )
        val refDayStart = DateUtils.startOfDayMillis(refDate, zone)
        val refDayEnd = DateUtils.endOfDayExclusiveMillis(refDate, zone)
        val selectedDaySpend = allTxs
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE && it.timestampMillis >= refDayStart && it.timestampMillis < refDayEnd }
            .sumOf { it.amountPaise }

        val selectedYm = YearMonth.from(refDate)
        val selectedMonthRange = DateUtils.getPeriodRange(PeriodType.MONTH, selectedYm.atDay(1), appSettings.firstDayOfWeek, zone)
        val selectedMonthTxs = allTxs.filter {
            it.timestampMillis >= selectedMonthRange.startMillis && it.timestampMillis < selectedMonthRange.endExclusiveMillis
        }
        val selectedMonthBudgets = allBudgets.filter {
            it.year == selectedYm.year && it.month == selectedYm.monthValue
        }
        val allBudgetProgress = selectedMonthBudgets.map { b ->
            val cat = if (b.categoryId == BudgetEntity.OVERALL_CATEGORY_ID) null else catsById[b.categoryId]
            AnalyticsCalculator.calculateBudgetProgress(
                budget = b,
                category = cat,
                monthTransactions = selectedMonthTxs,
                warningThresholdPercent = appSettings.budgetWarningPercent
            )
        }
        val overallBudgetProgress = allBudgetProgress.firstOrNull {
            it.budget.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }
        val health = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = selectedMonthTxs,
            lowBalanceThresholdPaise = appSettings.lowBalanceThresholdPaise,
            overallMonthlyBudgetPaise = overallBudgetProgress?.budget?.limitPaise
        )
        val lowOrExceeded = allBudgetProgress
            .filter { it.alertState == BudgetAlertState.WARNING || it.alertState == BudgetAlertState.EXCEEDED }
            .sortedByDescending { it.percentageUsed }

        val stockSummary = if (mode.enableInvestments) {
            StockPortfolioCalculator.compute(
                entries = stocks,
                stopLossWarningPercent = modePrefs.stopLossWarningPercent,
                includeUnrealizedInTotals = modePrefs.showUnrealizedInTotals,
                periodFilter = StockPeriodFilter.ALL_TIME,
                zoneId = zone,
                today = refDate
            )
        } else {
            null
        }

        // Always show only transactions belonging to the active month on Home
        val recentForView = selectedMonthTxs.take(30)

        val currentRealYm = YearMonth.from(realToday)
        val prevYm = currentRealYm.minusMonths(1)
        val carryoverKey = "${mode.id}_${prevYm}"
        val carryoverPrompt = if (
            isCurrentMonth &&
            mode.enableBudgets &&
            carryoverKey !in handledCarryoverKeys
        ) {
            val prevRange = DateUtils.getPeriodRange(PeriodType.MONTH, prevYm.atDay(1), appSettings.firstDayOfWeek, zone)
            val prevTxs = allTxs.filter {
                it.timestampMillis >= prevRange.startMillis && it.timestampMillis < prevRange.endExclusiveMillis
            }
            val prevOverallBudget = allBudgets.firstOrNull {
                it.year == prevYm.year &&
                    it.month == prevYm.monthValue &&
                    it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
            }?.limitPaise
            if (prevTxs.isNotEmpty() || prevOverallBudget != null) {
                val prevHealth = AnalyticsCalculator.calculateBalanceHealth(
                    monthTransactions = prevTxs,
                    lowBalanceThresholdPaise = appSettings.lowBalanceThresholdPaise,
                    overallMonthlyBudgetPaise = prevOverallBudget
                )
                val closing = prevHealth.availableBalancePaise
                when {
                    closing > 0L -> {
                        // Positive balance automatically carries forward as Income — no prompt needed
                        scheduleAutoSurplusCarryover(mode.id, prevYm, currentRealYm, closing)
                        null
                    }
                    closing < 0L -> {
                        val targetBudget = allBudgets.firstOrNull {
                            it.year == currentRealYm.year &&
                                it.month == currentRealYm.monthValue &&
                                it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
                        }?.limitPaise
                        MonthCarryoverPrompt(
                            previousMonth = prevYm,
                            targetMonth = currentRealYm,
                            balancePaise = closing,
                            targetMonthOverallBudgetPaise = targetBudget
                        )
                    }
                    else -> null
                }
            } else {
                null
            }
        } else {
            null
        }

        HomeUiState(
            activeMode = mode,
            referenceDate = refDate,
            isCurrentMonth = isCurrentMonth,
            analytics = analytics,
            balanceHealth = health,
            todaySpendPaise = selectedDaySpend,
            overallMonthlyBudget = overallBudgetProgress,
            lowOrExceededBudgets = lowOrExceeded,
            recentTransactions = recentForView,
            categoriesById = catsById,
            totalTransactionCount = allTxs.size,
            stockSummary = stockSummary,
            carryoverPrompt = carryoverPrompt,
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val stockState: StateFlow<StockPortfolioUiState> = combine(
        stockEntries,
        activeMode,
        activeModeSettings,
        settings,
        _stockFilter
    ) { entries, mode, modePrefs, appSettings, filter ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val allTimeSnapshot = StockPortfolioCalculator.compute(
            entries = entries,
            stopLossWarningPercent = modePrefs.stopLossWarningPercent,
            includeUnrealizedInTotals = modePrefs.showUnrealizedInTotals,
            periodFilter = StockPeriodFilter.ALL_TIME,
            zoneId = zone,
            today = today
        )
        val periodSnapshot = if (filter.periodFilter == StockPeriodFilter.ALL_TIME) {
            allTimeSnapshot
        } else {
            StockPortfolioCalculator.compute(
                entries = entries,
                stopLossWarningPercent = modePrefs.stopLossWarningPercent,
                includeUnrealizedInTotals = modePrefs.showUnrealizedInTotals,
                periodFilter = filter.periodFilter,
                zoneId = zone,
                today = today
            )
        }

        val query = filter.searchQuery.trim().lowercase()
        val filteredEntries = entries.filter { entry ->
            val matchesAction = filter.actionFilter == null || entry.action == filter.actionFilter
            val matchesQuery = query.isEmpty() ||
                entry.symbol.lowercase().contains(query) ||
                entry.companyName.lowercase().contains(query) ||
                entry.sector.lowercase().contains(query) ||
                entry.notes.lowercase().contains(query)
            matchesAction && matchesQuery
        }
        val filteredSnapshot = StockPortfolioCalculator.compute(
            entries = filteredEntries,
            stopLossWarningPercent = modePrefs.stopLossWarningPercent,
            includeUnrealizedInTotals = modePrefs.showUnrealizedInTotals,
            periodFilter = StockPeriodFilter.ALL_TIME,
            zoneId = zone,
            today = today
        )

        StockPortfolioUiState(
            activeMode = mode,
            periodFilter = filter.periodFilter,
            searchQuery = filter.searchQuery,
            actionFilter = filter.actionFilter,
            allTimeSnapshot = allTimeSnapshot,
            periodSnapshot = periodSnapshot,
            filteredDayGroups = filteredSnapshot.dayGroups,
            filteredTradeCount = filteredEntries.size,
            totalTradeCount = entries.size,
            modeSettings = modePrefs,
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StockPortfolioUiState())

    private val transactionsMetaInputs = combine(
        paymentMethods,
        banks,
        deletedTransactionCount
    ) { methods, userBanks, trashCount ->
        TransactionsMetaBundle(
            paymentMethods = methods,
            banks = userBanks,
            deletedCount = trashCount
        )
    }

    val transactionsState: StateFlow<TransactionsUiState> = combine(
        transactions,
        categories,
        _transactionFilter,
        settings,
        transactionsMetaInputs
    ) { allTxs, allCats, filter, appSettings, meta ->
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
            paymentMethods = meta.paymentMethods,
            banks = meta.banks,
            deletedCount = meta.deletedCount,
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
        homeLedgerInputs,
        activeMode,
        _analyticsPeriod
    ) { bundle, mode, period ->
        val catsById = bundle.categories.associateBy { it.id }
        val snapshot = AnalyticsCalculator.computeAnalytics(
            allTransactions = bundle.transactions,
            categoriesById = catsById,
            periodType = period.type,
            anchorDate = period.anchorDate,
            firstDayOfWeek = bundle.settings.firstDayOfWeek,
            dateFormat = bundle.settings.dateFormat,
            customStartDate = period.customStartDate,
            customEndDate = period.customEndDate,
            budgets = bundle.budgets
        )
        AnalyticsUiState(
            activeMode = mode,
            periodType = period.type,
            anchorDate = period.anchorDate,
            customStartDate = period.customStartDate,
            customEndDate = period.customEndDate,
            snapshot = snapshot,
            categoriesById = catsById,
            settings = bundle.settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

    val dbStats: StateFlow<DatabaseStats> = combine(
        transactions,
        categories,
        budgets,
        stockEntries
    ) { txs, cats, bdgs, stocks ->
        DatabaseStats(txs.size, cats.size, bdgs.size, stocks.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DatabaseStats())

    val loanModeState: StateFlow<LoanModeUiState> = combine(
        loans,
        loanPayments,
        activeMode,
        activeModeSettings,
        settings
    ) { allLoans, allPays, mode, modePrefs, appSettings ->
        LoanModeUiState(
            activeMode = mode,
            snapshot = LoanCalculator.computePortfolio(allLoans, allPays),
            modeSettings = modePrefs,
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoanModeUiState())

    val businessModeState: StateFlow<BusinessModeUiState> = combine(
        businessEntries,
        activeMode,
        activeModeSettings,
        settings
    ) { entries, mode, modePrefs, appSettings ->
        BusinessModeUiState(
            activeMode = mode,
            snapshot = BusinessFinanceCalculator.compute(entries),
            modeSettings = modePrefs,
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BusinessModeUiState())

    val specializedState: StateFlow<SpecializedRecordsUiState> = combine(
        modeRecords,
        activeMode,
        activeModeSettings,
        settings
    ) { records, mode, modePrefs, appSettings ->
        val defaultMembers = modePrefs.splitDefaultMembers
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        SpecializedRecordsUiState(
            activeMode = mode,
            goalsSnapshot = SavingsGoalCalculator.compute(records, modePrefs.defaultExpectedReturnPercent),
            travelSnapshot = TravelBudgetCalculator.compute(
                records = records,
                budgetPaise = modePrefs.tripBudgetPaise,
                currencyCode = modePrefs.tripCurrencyCode,
                exchangeRate = modePrefs.tripExchangeRate
            ),
            splitSnapshot = SplitBillCalculator.compute(records, defaultMembers),
            rentalSnapshot = RentalPropertyCalculator.compute(records),
            modeSettings = modePrefs,
            settings = appSettings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpecializedRecordsUiState())

    // Mode management
    fun selectMode(modeId: Long) {
        viewModelScope.launch {
            val target = modes.value.firstOrNull { it.id == modeId }
            repository.setActiveMode(modeId)
            preserveNextTransactionFilter = false
            _transactionFilter.value = currentMonthDefaultFilter()
            _stockFilter.value = StockUiFilter()
            if (target != null) {
                _uiEvents.emit(UiEvent.ShowSnackbar("Switched to ${target.name} Mode", tone = ToastTone.INFO))
            }
        }
    }

    fun createCustomMode(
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
        initialSettings: ModeSpecificSettings,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createCustomMode(
                name = name,
                iconKey = iconKey,
                colorArgb = colorArgb,
                modeType = modeType,
                enableExpenses = enableExpenses,
                enableIncome = enableIncome,
                enableBudgets = enableBudgets,
                enableAnalytics = enableAnalytics,
                enableInvestments = enableInvestments,
                enablePaymentMethods = enablePaymentMethods,
                enableNoSpendPlanner = enableNoSpendPlanner,
                enableLowMoneyAlerts = enableLowMoneyAlerts,
                initialSettings = initialSettings
            )
            preserveNextTransactionFilter = false
            _transactionFilter.value = currentMonthDefaultFilter()
            _stockFilter.value = StockUiFilter()
            _uiEvents.emit(UiEvent.ShowSnackbar("Created $name Mode", tone = ToastTone.SUCCESS))
            onCreated()
        }
    }

    fun updateCustomMode(mode: AppModeEntity, onUpdated: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateCustomMode(mode)
            _uiEvents.emit(UiEvent.ShowSnackbar("Updated ${mode.name} Mode", tone = ToastTone.SUCCESS))
            onUpdated()
        }
    }

    fun deleteCustomMode(mode: AppModeEntity) {
        viewModelScope.launch {
            repository.deleteCustomMode(mode.id)
            _uiEvents.emit(UiEvent.ShowSnackbar("Deleted ${mode.name} Mode", tone = ToastTone.WARNING))
        }
    }

    // Stock Market filters & CRUD
    fun setStockPeriodFilter(filter: StockPeriodFilter) {
        _stockFilter.update { it.copy(periodFilter = filter) }
    }

    fun setStockSearchQuery(query: String) {
        _stockFilter.update { it.copy(searchQuery = query) }
    }

    fun setStockActionFilter(action: StockAction?) {
        _stockFilter.update { it.copy(actionFilter = action) }
    }

    suspend fun getStockEntry(id: Long): StockEntryEntity? = repository.getStockEntryById(id)

    fun saveStockEntry(entry: StockEntryEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val isNew = entry.id == 0L
            if (isNew) {
                repository.insertStockEntry(entry)
            } else {
                repository.updateStockEntry(entry)
            }
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    if (isNew) "${entry.symbol.uppercase()} ${entry.action.shortLabel} saved" else "${entry.symbol.uppercase()} updated"
                )
            )
            onSaved()
        }
    }

    fun updateStockCurrentPrice(symbol: String, newPricePaise: Long) {
        viewModelScope.launch {
            repository.updateStockCurrentPrice(symbol, newPricePaise)
            _uiEvents.emit(UiEvent.ShowSnackbar("Updated ${symbol.uppercase()} market price"))
        }
    }

    fun deleteStockEntry(entry: StockEntryEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteStockEntry(entry)
            _uiEvents.emit(UiEvent.ShowSnackbar("Removed ${entry.symbol} entry", tone = ToastTone.INFO))
            onDeleted()
        }
    }

    // Loans & Payments CRUD
    fun saveLoan(loan: LoanEntity) {
        viewModelScope.launch {
            if (loan.id == 0L) repository.insertLoan(loan) else repository.updateLoan(loan)
            _uiEvents.emit(UiEvent.ShowSnackbar(if (loan.id == 0L) "Loan added" else "Loan updated"))
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        viewModelScope.launch {
            repository.deleteLoan(loan)
            _uiEvents.emit(UiEvent.ShowSnackbar("Loan deleted", tone = ToastTone.INFO))
        }
    }

    fun saveLoanPayment(payment: LoanPaymentEntity) {
        viewModelScope.launch {
            repository.insertLoanPayment(payment)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(if (payment.isPrepayment) "Prepayment recorded" else "EMI payment recorded")
            )
        }
    }

    fun deleteLoanPayment(payment: LoanPaymentEntity) {
        viewModelScope.launch {
            repository.deleteLoanPayment(payment)
            _uiEvents.emit(UiEvent.ShowSnackbar("Payment removed", tone = ToastTone.INFO))
        }
    }

    // Business & GST Entries CRUD
    fun saveBusinessEntry(entry: BusinessEntryEntity) {
        viewModelScope.launch {
            if (entry.id == 0L) repository.insertBusinessEntry(entry) else repository.updateBusinessEntry(entry)
            _uiEvents.emit(UiEvent.ShowSnackbar(if (entry.id == 0L) "Entry saved" else "Entry updated"))
        }
    }

    fun deleteBusinessEntry(entry: BusinessEntryEntity) {
        viewModelScope.launch {
            repository.deleteBusinessEntry(entry)
            _uiEvents.emit(UiEvent.ShowSnackbar("Entry deleted", tone = ToastTone.INFO))
        }
    }

    // Specialized Mode Records CRUD
    fun saveModeRecord(record: ModeRecordEntity, label: String = "Record") {
        viewModelScope.launch {
            if (record.id == 0L) repository.insertModeRecord(record) else repository.updateModeRecord(record)
            _uiEvents.emit(UiEvent.ShowSnackbar(if (record.id == 0L) "$label added" else "$label updated"))
        }
    }

    fun deleteModeRecord(record: ModeRecordEntity, label: String = "Record") {
        viewModelScope.launch {
            repository.deleteModeRecord(record)
            _uiEvents.emit(UiEvent.ShowSnackbar("$label deleted", tone = ToastTone.INFO))
        }
    }

    // Global Active Reference Date controls — updates the entire app
    fun setActiveReferenceDate(date: LocalDate) {
        _activeReferenceDate.value = date
        _budgetMonth.value = YearMonth.from(date)
        _analyticsPeriod.update { current ->
            if (current.type == PeriodType.CUSTOM) {
                current.copy(
                    type = PeriodType.MONTH,
                    anchorDate = date,
                    customStartDate = defaultCustomStartDate(date),
                    customEndDate = date
                )
            } else {
                current.copy(anchorDate = date)
            }
        }
        preserveNextTransactionFilter = false
        _transactionFilter.value = currentMonthDefaultFilter(date)
    }

    fun resetActiveReferenceDate() {
        setActiveReferenceDate(LocalDate.now())
    }

    // Period controls — Analytics
    fun setAnalyticsPeriodType(type: PeriodType) {
        _analyticsPeriod.update { it.copy(type = type, anchorDate = _activeReferenceDate.value) }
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
            val refDate = _activeReferenceDate.value
            if (current.type == PeriodType.CUSTOM) {
                current.copy(customStartDate = defaultCustomStartDate(refDate), customEndDate = refDate)
            } else {
                current.copy(anchorDate = refDate)
            }
        }
    }

    // Budget month controls
    fun shiftBudgetMonth(deltaMonths: Long) {
        _budgetMonth.value = _budgetMonth.value.plusMonths(deltaMonths)
    }

    fun resetBudgetToCurrentMonth() {
        _budgetMonth.value = YearMonth.from(_activeReferenceDate.value)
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
        preserveNextTransactionFilter = false
        _transactionFilter.value = currentMonthDefaultFilter()
    }

    fun onEnterTransactionsTab() {
        if (preserveNextTransactionFilter) {
            preserveNextTransactionFilter = false
        } else {
            _transactionFilter.value = currentMonthDefaultFilter()
        }
    }

    fun onLeaveTransactionsTab() {
        if (!preserveNextTransactionFilter) {
            _transactionFilter.value = currentMonthDefaultFilter()
        }
    }

    fun applyCategoryDrilldownFilter(
        categoryId: Long,
        startMillis: Long,
        endExclusiveMillis: Long
    ) {
        preserveNextTransactionFilter = true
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
        preserveNextTransactionFilter = true
        _transactionFilter.value = TransactionFilter(
            type = TransactionType.EXPENSE,
            paymentMethod = paymentMethod,
            startDateMillis = startMillis,
            endDateExclusiveMillis = endExclusiveMillis,
            sortOption = TransactionSortOption.DATE_DESC
        )
    }

    fun applyTypeDrilldownFilter(
        type: TransactionType,
        startMillis: Long,
        endExclusiveMillis: Long
    ) {
        preserveNextTransactionFilter = true
        _transactionFilter.value = TransactionFilter(
            type = type,
            startDateMillis = startMillis,
            endDateExclusiveMillis = endExclusiveMillis,
            sortOption = TransactionSortOption.DATE_DESC
        )
    }

    fun setTransactionDateScopeAllTime(allTime: Boolean) {
        if (allTime) {
            _transactionFilter.update {
                it.copy(
                    startDateMillis = null,
                    endDateExclusiveMillis = null,
                    selectedMonth = null,
                    selectedYear = null
                )
            }
        } else {
            val range = currentMonthDefaultFilter()
            _transactionFilter.update {
                it.copy(
                    startDateMillis = range.startDateMillis,
                    endDateExclusiveMillis = range.endDateExclusiveMillis,
                    selectedMonth = null,
                    selectedYear = null
                )
            }
        }
    }

    // Transaction CRUD
    fun observeTransaction(id: Long): Flow<TransactionEntity?> = repository.observeTransactionById(id)

    suspend fun getTransaction(id: Long): TransactionEntity? = repository.getTransactionById(id)

    fun saveTransaction(entity: TransactionEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val isNew = entity.id == 0L
            if (isNew) {
                repository.insertTransaction(entity)
                val effect = if (entity.type == TransactionType.INCOME) {
                    AppSoundEffect.INCOME_CREDIT
                } else {
                    AppSoundEffect.EXPENSE_DEBIT
                }
                _uiEvents.emit(UiEvent.PlaySound(effect))
            } else {
                repository.updateTransaction(entity)
                _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.ACTION_SAVE))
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
            repository.softDeleteTransaction(entity.id)
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.DELETE))
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    message = "Moved to Trash",
                    actionLabel = "Undo",
                    undoTransaction = entity,
                    tone = ToastTone.WARNING
                )
            )
        }
    }

    fun undoDeleteTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.restoreTransaction(entity.id)
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.ACTION_SAVE))
            _uiEvents.emit(UiEvent.ShowSnackbar("Transaction restored", tone = ToastTone.SUCCESS))
        }
    }

    fun restoreTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.restoreTransaction(entity.id)
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.ACTION_SAVE))
            _uiEvents.emit(UiEvent.ShowSnackbar("Transaction restored", tone = ToastTone.SUCCESS))
        }
    }

    fun deleteTransactionPermanently(entity: TransactionEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteTransaction(entity)
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.DELETE))
            _uiEvents.emit(UiEvent.ShowSnackbar("Transaction permanently deleted", tone = ToastTone.INFO))
            onDeleted()
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrashForActiveMode()
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.DELETE))
            _uiEvents.emit(UiEvent.ShowSnackbar("Trash emptied", tone = ToastTone.INFO))
        }
    }

    // Payment Methods & Banks CRUD
    fun addPaymentMethod(name: String, iconKey: String, isBankLinked: Boolean) {
        viewModelScope.launch {
            val added = repository.addPaymentMethod(name, iconKey, isBankLinked)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    message = if (added) "Added $name" else "$name already exists",
                    tone = if (added) ToastTone.SUCCESS else ToastTone.WARNING
                )
            )
        }
    }

    fun updatePaymentMethod(
        entity: CustomPaymentMethodEntity,
        name: String,
        iconKey: String,
        isBankLinked: Boolean
    ) {
        viewModelScope.launch {
            repository.updatePaymentMethod(
                entity.copy(
                    name = name.trim(),
                    iconKey = iconKey,
                    isBankLinked = isBankLinked
                )
            )
            _uiEvents.emit(UiEvent.ShowSnackbar("Updated $name", tone = ToastTone.SUCCESS))
        }
    }

    fun deleteCustomPaymentMethod(entity: CustomPaymentMethodEntity) {
        viewModelScope.launch {
            repository.deleteCustomPaymentMethod(entity.id)
            _uiEvents.emit(UiEvent.ShowSnackbar("Removed ${entity.name}", tone = ToastTone.INFO))
        }
    }

    fun addCatalogBank(template: IndianBankTemplate) {
        viewModelScope.launch {
            repository.addCatalogBank(template)
            _uiEvents.emit(UiEvent.ShowSnackbar("Added ${template.name}", tone = ToastTone.SUCCESS))
        }
    }

    fun addCustomBank(
        name: String,
        shortCode: String,
        primaryColorArgb: Long,
        secondaryColorArgb: Long,
        iconKey: String
    ) {
        viewModelScope.launch {
            val added = repository.addCustomBank(name, shortCode, primaryColorArgb, secondaryColorArgb, iconKey)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    message = if (added) "Added $name" else "Could not add bank",
                    tone = if (added) ToastTone.SUCCESS else ToastTone.WARNING
                )
            )
        }
    }

    fun updateBank(
        bank: UserBankEntity,
        name: String,
        shortCode: String,
        primaryColorArgb: Long,
        secondaryColorArgb: Long,
        iconKey: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val cleanCode = shortCode.trim().uppercase().take(4).ifBlank { bank.shortCode }
        viewModelScope.launch {
            repository.updateBank(
                bank.copy(
                    name = cleanName,
                    shortCode = cleanCode,
                    primaryColorArgb = primaryColorArgb,
                    secondaryColorArgb = secondaryColorArgb,
                    iconKey = iconKey
                )
            )
            _uiEvents.emit(UiEvent.ShowSnackbar("Updated $cleanName", tone = ToastTone.SUCCESS))
        }
    }

    fun setBankEnabled(bank: UserBankEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setBankEnabled(bank.id, enabled)
            val label = if (enabled) "Enabled" else "Hidden"
            _uiEvents.emit(UiEvent.ShowSnackbar("$label ${bank.shortCode}", tone = ToastTone.INFO))
        }
    }

    fun deleteBank(bank: UserBankEntity) {
        viewModelScope.launch {
            repository.deleteBank(bank)
            _uiEvents.emit(UiEvent.ShowSnackbar("Removed ${bank.name}", tone = ToastTone.INFO))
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
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.ACTION_SAVE))
            _uiEvents.emit(UiEvent.ShowSnackbar("Budget saved"))
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            repository.deleteBudget(budgetId)
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.DELETE))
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

    fun confirmSurplusCarryover(prompt: MonthCarryoverPrompt) {
        viewModelScope.launch {
            if (prompt.balancePaise <= 0L) return@launch
            repository.applySurplusCarryover(
                previousMonth = prompt.previousMonth,
                targetMonth = prompt.targetMonth,
                amountPaise = prompt.balancePaise
            )
            _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.INCOME_CREDIT))
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    "Added ${MoneyFormatter.formatInr(prompt.balancePaise, trimZeroPaise = true)} as Previous Month Saving",
                    tone = ToastTone.SUCCESS
                )
            )
        }
    }

    fun confirmDeficitCarryover(prompt: MonthCarryoverPrompt) {
        viewModelScope.launch {
            val deficit = kotlin.math.abs(prompt.balancePaise)
            if (deficit <= 0L) return@launch
            val applied = repository.applyDeficitCarryover(
                previousMonth = prompt.previousMonth,
                targetMonth = prompt.targetMonth,
                deficitPaise = deficit
            )
            if (applied) {
                _uiEvents.emit(UiEvent.PlaySound(AppSoundEffect.BUDGET_WARNING))
                _uiEvents.emit(
                    UiEvent.ShowSnackbar(
                        "Recorded ${MoneyFormatter.formatInr(deficit, trimZeroPaise = true)} as Previous Month Deficit",
                        tone = ToastTone.WARNING
                    )
                )
            }
        }
    }

    fun skipCarryover(prompt: MonthCarryoverPrompt) {
        viewModelScope.launch {
            repository.markCarryoverHandled(prompt.previousMonth)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    "Skipped carryover from ${DateUtils.formatMonthYear(prompt.previousMonth)}",
                    tone = ToastTone.INFO
                )
            )
        }
    }

    // Per-Mode & Global Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setThemePalette(palette: ThemePalette) {
        viewModelScope.launch {
            repository.setThemePalette(palette)
            _uiEvents.emit(UiEvent.ShowSnackbar("Applied ${palette.label} theme to ${activeMode.value.name}"))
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

    fun setFontStyle(style: FontStyleOption) {
        viewModelScope.launch {
            repository.setFontStyle(style)
            _uiEvents.emit(UiEvent.ShowSnackbar("Font style changed to ${style.label}"))
        }
    }

    fun setFontSize(size: FontSizeOption) {
        viewModelScope.launch {
            repository.setFontSize(size)
            _uiEvents.emit(UiEvent.ShowSnackbar("Font size set to ${size.label}"))
        }
    }

    fun setIconPack(pack: IconPackOption) {
        viewModelScope.launch {
            repository.setIconPack(pack)
            _uiEvents.emit(UiEvent.ShowSnackbar("Icon pack switched to ${pack.label}"))
        }
    }

    fun setDataRetentionMonths(months: Int) {
        viewModelScope.launch {
            repository.setDataRetentionMonths(months)
            val label = if (months <= 0) "Keep Forever" else "Last $months month${if (months == 1) "" else "s"}"
            _uiEvents.emit(UiEvent.ShowSnackbar("Data retention set to $label"))
        }
    }

    fun setAutoArchiveEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoArchiveEnabled(enabled)
        }
    }

    fun refreshMonthlyArchives() {
        viewModelScope.launch {
            _monthlyArchives.value = repository.getMonthlyArchiveSummaries()
        }
    }

    fun archiveMonth(ym: YearMonth, removeFromDb: Boolean) {
        viewModelScope.launch {
            val count = repository.archiveMonthToFile(ym, removeFromActiveDb = removeFromDb)
            refreshMonthlyArchives()
            val msg = if (count > 0) {
                if (removeFromDb) "Archived $count entries to ${ym.year}-${ym.monthValue.toString().padStart(2, '0')}.json & freed DB"
                else "Saved snapshot file for $ym ($count entries)"
            } else {
                "No transactions found in $ym to archive"
            }
            _uiEvents.emit(UiEvent.ShowSnackbar(msg, tone = if (count > 0) ToastTone.SUCCESS else ToastTone.INFO))
        }
    }

    fun restoreArchivedMonth(ym: YearMonth) {
        viewModelScope.launch {
            val count = repository.restoreArchivedMonth(ym)
            refreshMonthlyArchives()
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    if (count > 0) "Restored $count entries from $ym archive" else "No new entries to restore from $ym",
                    tone = if (count > 0) ToastTone.SUCCESS else ToastTone.INFO
                )
            )
        }
    }

    fun deleteArchiveFile(ym: YearMonth) {
        viewModelScope.launch {
            val deleted = repository.deleteArchiveFile(ym)
            refreshMonthlyArchives()
            if (deleted) {
                _uiEvents.emit(UiEvent.ShowSnackbar("Deleted archive file for $ym", tone = ToastTone.INFO))
            }
        }
    }

    fun applyDataRetentionNow() {
        viewModelScope.launch {
            val snap = repository.getEffectiveSettingsSnapshot()
            if (snap.dataRetentionMonths <= 0) {
                _uiEvents.emit(UiEvent.ShowSnackbar("Retention is set to Keep Forever", tone = ToastTone.INFO))
                return@launch
            }
            val archivedMonths = repository.applyDataRetentionPolicy(
                retentionMonths = snap.dataRetentionMonths,
                autoArchiveBeforePrune = true
            )
            refreshMonthlyArchives()
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    if (archivedMonths > 0) "Archived $archivedMonths older month(s) to files"
                    else "All active data is already within retention window",
                    tone = if (archivedMonths > 0) ToastTone.SUCCESS else ToastTone.INFO
                )
            )
        }
    }

    suspend fun readArchiveJson(ym: YearMonth): String? = repository.readArchiveJson(ym)

    fun setDateFormat(format: DateFormatOption) {
        viewModelScope.launch { repository.setDateFormat(format) }
    }

    fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        viewModelScope.launch { repository.setFirstDayOfWeek(option) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricLockEnabled(enabled)
            _uiEvents.emit(UiEvent.ShowSnackbar(if (enabled) "App lock enabled" else "App lock disabled"))
        }
    }

    fun setStorageTreeUri(uri: String?) {
        viewModelScope.launch { repository.setStorageTreeUri(uri) }
    }

    fun setTransactionSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setTransactionSoundsEnabled(enabled) }
    }

    fun setActionSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setActionSoundsEnabled(enabled) }
    }

    fun setNotificationSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationSoundEnabled(enabled) }
    }

    fun setCustomExpenseSoundUri(uri: String?) {
        viewModelScope.launch {
            repository.setCustomExpenseSoundUri(uri)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(if (uri.isNullOrBlank()) "Expense sound reset to default" else "Custom expense sound saved")
            )
        }
    }

    fun setCustomIncomeSoundUri(uri: String?) {
        viewModelScope.launch {
            repository.setCustomIncomeSoundUri(uri)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(if (uri.isNullOrBlank()) "Income sound reset to default" else "Custom income sound saved")
            )
        }
    }

    fun setCustomNotificationSoundUri(uri: String?) {
        viewModelScope.launch {
            repository.setCustomNotificationSoundUri(uri)
            _uiEvents.emit(
                UiEvent.ShowSnackbar(if (uri.isNullOrBlank()) "Notification sound reset to default" else "Custom notification sound saved")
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
                UiEvent.ShowSnackbar(if (enabled) "Strict balance guard enabled" else "Strict balance guard disabled")
            )
        }
    }

    fun setDefaultPaymentMethod(method: PaymentMethod) {
        viewModelScope.launch { repository.setDefaultPaymentMethod(method) }
    }

    fun setDefaultTransactionType(type: TransactionType) {
        viewModelScope.launch { repository.setDefaultTransactionType(type) }
    }

    fun setShowDecimals(show: Boolean) {
        viewModelScope.launch { repository.setShowDecimals(show) }
    }

    fun setConfirmBeforeDelete(enabled: Boolean) {
        viewModelScope.launch { repository.setConfirmBeforeDelete(enabled) }
    }

    // Stock Market per-mode settings
    fun setStockDefaultExchange(exchange: StockExchange) {
        viewModelScope.launch { repository.setStockDefaultExchange(exchange) }
    }

    fun setStockDefaultBrokeragePercent(percent: Double) {
        viewModelScope.launch {
            repository.setStockDefaultBrokeragePercent(percent)
            _uiEvents.emit(UiEvent.ShowSnackbar("Default brokerage set to ${String.format("%.2f", percent)}%"))
        }
    }

    fun setStockTargetReturnPercent(percent: Double) {
        viewModelScope.launch {
            repository.setStockTargetReturnPercent(percent)
            _uiEvents.emit(UiEvent.ShowSnackbar("Target annual return set to ${percent.toInt()}%"))
        }
    }

    fun setStockStopLossWarningPercent(percent: Double) {
        viewModelScope.launch {
            repository.setStockStopLossWarningPercent(percent)
            _uiEvents.emit(UiEvent.ShowSnackbar("Stop-loss warning set to -${percent.toInt()}%"))
        }
    }

    fun setStockShowUnrealizedInTotals(enabled: Boolean) {
        viewModelScope.launch { repository.setStockShowUnrealizedInTotals(enabled) }
    }

    // Specialized per-mode settings
    fun setLoanDefaults(ratePercent: Double, tenureMonths: Int) {
        viewModelScope.launch {
            repository.setLoanDefaults(ratePercent, tenureMonths)
            _uiEvents.emit(UiEvent.ShowSnackbar("Loan defaults updated"))
        }
    }

    fun setBusinessSettings(
        businessName: String? = null,
        gstEnabled: Boolean? = null,
        gstInterState: Boolean? = null,
        defaultGstRatePercent: Double? = null
    ) {
        viewModelScope.launch {
            repository.setBusinessSettings(businessName, gstEnabled, gstInterState, defaultGstRatePercent)
            _uiEvents.emit(UiEvent.ShowSnackbar("Business settings updated"))
        }
    }

    fun setSavingsExpectedReturn(percent: Double) {
        viewModelScope.launch {
            repository.setSavingsExpectedReturn(percent)
            _uiEvents.emit(UiEvent.ShowSnackbar("Default return set to ${String.format("%.1f", percent)}%"))
        }
    }

    fun setTripSettings(currencyCode: String? = null, exchangeRate: Double? = null, budgetPaise: Long? = null) {
        viewModelScope.launch {
            repository.setTripSettings(currencyCode, exchangeRate, budgetPaise)
            _uiEvents.emit(UiEvent.ShowSnackbar("Trip settings updated"))
        }
    }

    fun setSplitDefaultMembers(membersCsv: String) {
        viewModelScope.launch {
            repository.setSplitDefaultMembers(membersCsv)
            _uiEvents.emit(UiEvent.ShowSnackbar("Default group members saved"))
        }
    }

    fun setRentalTargets(capRatePercent: Double, cashOnCashPercent: Double) {
        viewModelScope.launch {
            repository.setRentalTargets(capRatePercent, cashOnCashPercent)
            _uiEvents.emit(UiEvent.ShowSnackbar("Rental targets updated"))
        }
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
            val restoredCount = repository.resetSettingsToDefaults()
            val suffix = if (restoredCount > 0) " & restored $restoredCount default item(s)" else ""
            _uiEvents.emit(
                UiEvent.ShowSnackbar(
                    "Reset ${activeMode.value.name} settings to defaults$suffix",
                    tone = ToastTone.SUCCESS
                )
            )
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
            title = "${activeMode.value.name} Filtered Statement",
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

    suspend fun generateFullBackupJson(targetMonth: YearMonth? = null): String =
        repository.createFullBackupJson(targetMonth)

    fun parseBackupJson(rawJson: String): BackupParseResult = BackupManager.parseAndValidate(rawJson)

    fun restoreBackup(data: ValidatedBackupData, onRestored: () -> Unit = {}) {
        viewModelScope.launch {
            repository.restoreFromBackup(data)
            val message = if (data.isFullSchemaBackup) {
                "Restored ${data.transactions.size} transactions, ${data.budgets.size} budgets, ${data.banks.size} banks & ${data.paymentMethods.size} payment methods"
            } else {
                "Restored ${data.transactions.size} transactions and ${data.budgets.size} budgets"
            }
            _uiEvents.emit(UiEvent.ShowSnackbar(message))
            onRestored()
        }
    }

    fun deleteAllData(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteAllData()
            preserveNextTransactionFilter = false
            _transactionFilter.value = currentMonthDefaultFilter()
            _stockFilter.value = StockUiFilter()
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

    companion object {
        private const val STORAGE_URI_UNLOADED = "__SPENDWISE_STORAGE_URI_UNLOADED__"
    }
}

private data class HomeLedgerBundle(
    val transactions: List<TransactionEntity>,
    val categories: List<CategoryEntity>,
    val budgets: List<BudgetEntity>,
    val settings: AppSettings
)

private data class TransactionsMetaBundle(
    val paymentMethods: List<CustomPaymentMethodEntity>,
    val banks: List<UserBankEntity>,
    val deletedCount: Int
)
