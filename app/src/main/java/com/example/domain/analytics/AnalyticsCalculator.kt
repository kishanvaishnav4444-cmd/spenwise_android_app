package com.example.domain.analytics

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.BalanceHealth
import com.example.domain.model.BalanceStatus
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PeriodType
import com.example.domain.model.TransactionFilter
import com.example.domain.model.TransactionSortOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.PeriodRange
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class PeriodTotals(
    val incomePaise: Long,
    val expensePaise: Long,
    val savingsPaise: Long,
    val savingsPercentage: Double? // null when income == 0
)

data class PeriodComparison(
    val currentExpensePaise: Long,
    val previousExpensePaise: Long,
    val deltaPaise: Long, // positive means spent MORE than previous
    val percentageChange: Double? // null when previous == 0 and current > 0
)

data class CategorySpendSummary(
    val category: CategoryEntity,
    val totalPaise: Long,
    val percentage: Double,
    val transactionCount: Int
)

data class BarChartPoint(
    val label: String,
    val fullLabel: String,
    val amountPaise: Long,
    val date: LocalDate
)

data class IncomeExpensePoint(
    val label: String,
    val fullLabel: String,
    val incomePaise: Long,
    val expensePaise: Long
)

data class HighestDaySummary(
    val date: LocalDate,
    val totalPaise: Long
)

enum class BudgetAlertState {
    NORMAL,   // < warningThresholdPercent
    WARNING,  // >= warningThresholdPercent && <= 100%
    EXCEEDED  // > 100%
}

data class BudgetProgress(
    val budget: BudgetEntity,
    val category: CategoryEntity?, // null for overall budget
    val spentPaise: Long,
    val remainingPaise: Long, // negative if exceeded
    val percentageUsed: Double, // e.g. 84.5 or 120.0
    val alertState: BudgetAlertState,
    val incomeAddedPaise: Long = 0L,
    val effectiveTotalPaise: Long = budget.limitPaise + incomeAddedPaise
)

data class TransactionDayGroup(
    val date: LocalDate,
    val headerLabel: String,
    val dayExpensePaise: Long,
    val dayIncomePaise: Long,
    val transactions: List<TransactionEntity>
)

data class AnalyticsSnapshot(
    val periodRange: PeriodRange,
    val totals: PeriodTotals,
    val comparison: PeriodComparison,
    val categoryBreakdown: List<CategorySpendSummary>,
    val spendingBars: List<BarChartPoint>,
    val incomeVsExpenseSeries: List<IncomeExpensePoint>,
    val highestCategory: CategorySpendSummary?,
    val highestDay: HighestDaySummary?,
    val averageDailySpendPaise: Long,
    val averageMonthlySpendPaise: Long
)

object AnalyticsCalculator {

    fun calculateTotals(transactions: List<TransactionEntity>): PeriodTotals {
        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            if (tx.type == TransactionType.INCOME) {
                income += tx.amountPaise
            } else {
                expense += tx.amountPaise
            }
        }
        val savings = income - expense
        val savingsPct = if (income > 0L) {
            (savings.toDouble() / income.toDouble()) * 100.0
        } else {
            null
        }
        return PeriodTotals(
            incomePaise = income,
            expensePaise = expense,
            savingsPaise = savings,
            savingsPercentage = savingsPct
        )
    }

    fun calculatePeriodComparison(
        currentExpensePaise: Long,
        previousExpensePaise: Long
    ): PeriodComparison {
        val delta = currentExpensePaise - previousExpensePaise
        val pct = when {
            previousExpensePaise == 0L && currentExpensePaise == 0L -> 0.0
            previousExpensePaise == 0L -> null
            else -> (delta.toDouble() / previousExpensePaise.toDouble()) * 100.0
        }
        return PeriodComparison(
            currentExpensePaise = currentExpensePaise,
            previousExpensePaise = previousExpensePaise,
            deltaPaise = delta,
            percentageChange = pct
        )
    }

    fun calculateCategoryBreakdown(
        transactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        type: TransactionType = TransactionType.EXPENSE
    ): List<CategorySpendSummary> {
        val filtered = transactions.filter { it.type == type }
        val total = filtered.sumOf { it.amountPaise }
        if (total <= 0L) return emptyList()

        return filtered
            .groupBy { it.categoryId }
            .mapNotNull { (catId, txs) ->
                val cat = categoriesById[catId] ?: return@mapNotNull null
                val sum = txs.sumOf { it.amountPaise }
                val pct = (sum.toDouble() / total.toDouble()) * 100.0
                CategorySpendSummary(
                    category = cat,
                    totalPaise = sum,
                    percentage = pct,
                    transactionCount = txs.size
                )
            }
            .sortedByDescending { it.totalPaise }
    }

    fun calculateBalanceHealth(
        monthTransactions: List<TransactionEntity>,
        lowBalanceThresholdPaise: Long,
        overallMonthlyBudgetPaise: Long? = null
    ): BalanceHealth {
        val hasBudget = overallMonthlyBudgetPaise != null && overallMonthlyBudgetPaise > 0L
        val budgetBase = overallMonthlyBudgetPaise?.coerceAtLeast(0L) ?: 0L
        if (!hasBudget && monthTransactions.isEmpty()) {
            return BalanceHealth(
                monthlyBudgetPaise = 0L,
                hasMonthlyBudget = false,
                totalIncomePaise = 0L,
                totalExpensePaise = 0L,
                availableBalancePaise = 0L,
                lowBalanceThresholdPaise = lowBalanceThresholdPaise,
                status = BalanceStatus.NO_DATA
            )
        }
        val totals = calculateTotals(monthTransactions)
        val available = budgetBase + totals.incomePaise - totals.expensePaise
        val status = when {
            available <= 0L -> BalanceStatus.INSUFFICIENT
            lowBalanceThresholdPaise > 0L && available <= lowBalanceThresholdPaise -> BalanceStatus.LOW
            else -> BalanceStatus.HEALTHY
        }
        return BalanceHealth(
            monthlyBudgetPaise = budgetBase,
            hasMonthlyBudget = hasBudget,
            totalIncomePaise = totals.incomePaise,
            totalExpensePaise = totals.expensePaise,
            availableBalancePaise = available,
            lowBalanceThresholdPaise = lowBalanceThresholdPaise,
            status = status
        )
    }

    fun calculateBudgetProgress(
        budget: BudgetEntity,
        category: CategoryEntity?,
        monthTransactions: List<TransactionEntity>,
        warningThresholdPercent: Int = 80
    ): BudgetProgress {
        val isOverall = budget.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        val spent = monthTransactions
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE }
            .filter { isOverall || it.categoryId == budget.categoryId }
            .sumOf { it.amountPaise }

        val incomeAdded = if (isOverall) {
            monthTransactions
                .asSequence()
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amountPaise }
        } else {
            0L
        }

        val effectiveTotal = budget.limitPaise + incomeAdded
        val remaining = effectiveTotal - spent
        val pct = if (effectiveTotal > 0L) {
            (spent.toDouble() / effectiveTotal.toDouble()) * 100.0
        } else {
            0.0
        }
        val state = when {
            spent > effectiveTotal -> BudgetAlertState.EXCEEDED
            pct >= warningThresholdPercent.toDouble() -> BudgetAlertState.WARNING
            else -> BudgetAlertState.NORMAL
        }
        return BudgetProgress(
            budget = budget,
            category = category,
            spentPaise = spent,
            remainingPaise = remaining,
            percentageUsed = pct,
            alertState = state,
            incomeAddedPaise = incomeAdded,
            effectiveTotalPaise = effectiveTotal
        )
    }

    fun computeAnalytics(
        allTransactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        periodType: PeriodType,
        anchorDate: LocalDate,
        firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.MONDAY,
        dateFormat: DateFormatOption = DateFormatOption.DD_MM_YYYY,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId),
        customStartDate: LocalDate? = null,
        customEndDate: LocalDate? = null
    ): AnalyticsSnapshot {
        val currentRange = DateUtils.getPeriodRange(
            type = periodType,
            anchorDate = anchorDate,
            firstDayOfWeek = firstDayOfWeek,
            zoneId = zoneId,
            customStartDate = customStartDate,
            customEndDate = customEndDate
        )
        val prevRange = DateUtils.getPreviousPeriodRange(currentRange, firstDayOfWeek, zoneId)

        val currentTxs = allTransactions.filter {
            it.timestampMillis >= currentRange.startMillis && it.timestampMillis < currentRange.endExclusiveMillis
        }
        val prevTxs = allTransactions.filter {
            it.timestampMillis >= prevRange.startMillis && it.timestampMillis < prevRange.endExclusiveMillis
        }

        val totals = calculateTotals(currentTxs)
        val prevTotals = calculateTotals(prevTxs)
        val comparison = calculatePeriodComparison(totals.expensePaise, prevTotals.expensePaise)
        val breakdown = calculateCategoryBreakdown(currentTxs, categoriesById, TransactionType.EXPENSE)

        val expenseByDay = mutableMapOf<LocalDate, Long>()
        val incomeByDay = mutableMapOf<LocalDate, Long>()
        for (tx in currentTxs) {
            val d = DateUtils.toLocalDate(tx.timestampMillis, zoneId)
            if (tx.type == TransactionType.EXPENSE) {
                expenseByDay[d] = (expenseByDay[d] ?: 0L) + tx.amountPaise
            } else {
                incomeByDay[d] = (incomeByDay[d] ?: 0L) + tx.amountPaise
            }
        }

        val highestDay = expenseByDay.entries
            .filter { it.value > 0L }
            .maxByOrNull { it.value }
            ?.let { HighestDaySummary(it.key, it.value) }

        val bars = buildSpendingBars(periodType, currentRange, expenseByDay, dateFormat)
        val lineSeries = buildIncomeVsExpenseSeries(periodType, currentRange, incomeByDay, expenseByDay, dateFormat)

        val totalPeriodDays = ChronoUnit.DAYS.between(currentRange.startDate, currentRange.endDateInclusive) + 1L
        val elapsedDays = when {
            today.isBefore(currentRange.startDate) -> totalPeriodDays
            today.isAfter(currentRange.endDateInclusive) -> totalPeriodDays
            else -> ChronoUnit.DAYS.between(currentRange.startDate, today) + 1L
        }.coerceAtLeast(1L)

        val avgDaily = if (totals.expensePaise > 0L) totals.expensePaise / elapsedDays else 0L

        val avgMonthly = when (periodType) {
            PeriodType.YEAR -> {
                val elapsedMonths = when {
                    today.year < currentRange.startDate.year -> 12L
                    today.year > currentRange.startDate.year -> 12L
                    else -> today.monthValue.toLong().coerceAtLeast(1L)
                }
                if (totals.expensePaise > 0L) totals.expensePaise / elapsedMonths else 0L
            }
            PeriodType.MONTH -> totals.expensePaise
            PeriodType.WEEK, PeriodType.CUSTOM -> (avgDaily * 30L)
        }

        return AnalyticsSnapshot(
            periodRange = currentRange,
            totals = totals,
            comparison = comparison,
            categoryBreakdown = breakdown,
            spendingBars = bars,
            incomeVsExpenseSeries = lineSeries,
            highestCategory = breakdown.firstOrNull(),
            highestDay = highestDay,
            averageDailySpendPaise = avgDaily,
            averageMonthlySpendPaise = avgMonthly
        )
    }

    private fun buildSpendingBars(
        periodType: PeriodType,
        range: PeriodRange,
        expenseByDay: Map<LocalDate, Long>,
        dateFormat: DateFormatOption
    ): List<BarChartPoint> {
        return when (periodType) {
            PeriodType.WEEK -> {
                (0L..6L).map { offset ->
                    val d = range.startDate.plusDays(offset)
                    BarChartPoint(
                        label = DateUtils.formatShortWeekday(d),
                        fullLabel = DateUtils.formatLocalDate(d, dateFormat),
                        amountPaise = expenseByDay[d] ?: 0L,
                        date = d
                    )
                }
            }
            PeriodType.MONTH -> {
                val daysInMonth = YearMonth.from(range.startDate).lengthOfMonth()
                (1..daysInMonth).map { day ->
                    val d = range.startDate.withDayOfMonth(day)
                    BarChartPoint(
                        label = day.toString(),
                        fullLabel = DateUtils.formatLocalDate(d, dateFormat),
                        amountPaise = expenseByDay[d] ?: 0L,
                        date = d
                    )
                }
            }
            PeriodType.YEAR -> {
                val year = range.startDate.year
                (1..12).map { month ->
                    val monthStart = LocalDate.of(year, month, 1)
                    val sum = expenseByDay.entries
                        .filter { it.key.year == year && it.key.monthValue == month }
                        .sumOf { it.value }
                    BarChartPoint(
                        label = DateUtils.formatShortMonth(month),
                        fullLabel = DateUtils.formatMonthYear(YearMonth.of(year, month)),
                        amountPaise = sum,
                        date = monthStart
                    )
                }
            }
            PeriodType.CUSTOM -> {
                val spanDays = ChronoUnit.DAYS.between(range.startDate, range.endDateInclusive) + 1L
                if (spanDays <= 35L) {
                    (0L until spanDays).map { offset ->
                        val d = range.startDate.plusDays(offset)
                        BarChartPoint(
                            label = if (spanDays <= 10L) "${d.dayOfMonth} ${DateUtils.formatShortMonth(d.monthValue)}" else d.dayOfMonth.toString(),
                            fullLabel = DateUtils.formatLocalDate(d, dateFormat),
                            amountPaise = expenseByDay[d] ?: 0L,
                            date = d
                        )
                    }
                } else {
                    val months = buildList {
                        var cursor = YearMonth.from(range.startDate)
                        val endYm = YearMonth.from(range.endDateInclusive)
                        while (!cursor.isAfter(endYm)) {
                            add(cursor)
                            cursor = cursor.plusMonths(1)
                        }
                    }
                    months.map { ym ->
                        val sum = expenseByDay.entries
                            .filter { YearMonth.from(it.key) == ym }
                            .sumOf { it.value }
                        BarChartPoint(
                            label = DateUtils.formatShortMonth(ym.monthValue),
                            fullLabel = DateUtils.formatMonthYear(ym),
                            amountPaise = sum,
                            date = ym.atDay(1)
                        )
                    }
                }
            }
        }
    }

    private fun buildIncomeVsExpenseSeries(
        periodType: PeriodType,
        range: PeriodRange,
        incomeByDay: Map<LocalDate, Long>,
        expenseByDay: Map<LocalDate, Long>,
        dateFormat: DateFormatOption
    ): List<IncomeExpensePoint> {
        return when (periodType) {
            PeriodType.WEEK -> {
                (0L..6L).map { offset ->
                    val d = range.startDate.plusDays(offset)
                    IncomeExpensePoint(
                        label = DateUtils.formatShortWeekday(d),
                        fullLabel = DateUtils.formatLocalDate(d, dateFormat),
                        incomePaise = incomeByDay[d] ?: 0L,
                        expensePaise = expenseByDay[d] ?: 0L
                    )
                }
            }
            PeriodType.MONTH -> {
                val daysInMonth = YearMonth.from(range.startDate).lengthOfMonth()
                (1..daysInMonth).map { day ->
                    val d = range.startDate.withDayOfMonth(day)
                    IncomeExpensePoint(
                        label = day.toString(),
                        fullLabel = DateUtils.formatLocalDate(d, dateFormat),
                        incomePaise = incomeByDay[d] ?: 0L,
                        expensePaise = expenseByDay[d] ?: 0L
                    )
                }
            }
            PeriodType.YEAR -> {
                val year = range.startDate.year
                (1..12).map { month ->
                    val inc = incomeByDay.entries
                        .filter { it.key.year == year && it.key.monthValue == month }
                        .sumOf { it.value }
                    val exp = expenseByDay.entries
                        .filter { it.key.year == year && it.key.monthValue == month }
                        .sumOf { it.value }
                    IncomeExpensePoint(
                        label = DateUtils.formatShortMonth(month),
                        fullLabel = DateUtils.formatMonthYear(YearMonth.of(year, month)),
                        incomePaise = inc,
                        expensePaise = exp
                    )
                }
            }
            PeriodType.CUSTOM -> {
                val spanDays = ChronoUnit.DAYS.between(range.startDate, range.endDateInclusive) + 1L
                if (spanDays <= 35L) {
                    (0L until spanDays).map { offset ->
                        val d = range.startDate.plusDays(offset)
                        IncomeExpensePoint(
                            label = d.dayOfMonth.toString(),
                            fullLabel = DateUtils.formatLocalDate(d, dateFormat),
                            incomePaise = incomeByDay[d] ?: 0L,
                            expensePaise = expenseByDay[d] ?: 0L
                        )
                    }
                } else {
                    val months = buildList {
                        var cursor = YearMonth.from(range.startDate)
                        val endYm = YearMonth.from(range.endDateInclusive)
                        while (!cursor.isAfter(endYm)) {
                            add(cursor)
                            cursor = cursor.plusMonths(1)
                        }
                    }
                    months.map { ym ->
                        val inc = incomeByDay.entries
                            .filter { YearMonth.from(it.key) == ym }
                            .sumOf { it.value }
                        val exp = expenseByDay.entries
                            .filter { YearMonth.from(it.key) == ym }
                            .sumOf { it.value }
                        IncomeExpensePoint(
                            label = DateUtils.formatShortMonth(ym.monthValue),
                            fullLabel = DateUtils.formatMonthYear(ym),
                            incomePaise = inc,
                            expensePaise = exp
                        )
                    }
                }
            }
        }
    }

    fun filterAndSortTransactions(
        transactions: List<TransactionEntity>,
        filter: TransactionFilter,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<TransactionEntity> {
        val q = filter.searchQuery.trim()
        val filtered = transactions.asSequence().filter { tx ->
            if (q.isNotEmpty()) {
                val matchesDesc = tx.description.contains(q, ignoreCase = true)
                val matchesNotes = tx.notes.contains(q, ignoreCase = true)
                val matchesTags = tx.tags.contains(q, ignoreCase = true)
                if (!matchesDesc && !matchesNotes && !matchesTags) return@filter false
            }
            if (filter.type != null && tx.type != filter.type) return@filter false
            if (filter.categoryId != null && tx.categoryId != filter.categoryId) return@filter false
            if (filter.paymentMethod != null && tx.paymentMethod != filter.paymentMethod) return@filter false
            if (filter.startDateMillis != null && tx.timestampMillis < filter.startDateMillis) return@filter false
            if (filter.endDateExclusiveMillis != null && tx.timestampMillis >= filter.endDateExclusiveMillis) return@filter false
            if (filter.selectedMonth != null || filter.selectedYear != null) {
                val localDate = DateUtils.toLocalDate(tx.timestampMillis, zoneId)
                if (filter.selectedYear != null && localDate.year != filter.selectedYear) return@filter false
                if (filter.selectedMonth != null && localDate.monthValue != filter.selectedMonth) return@filter false
            }
            if (filter.minAmountPaise != null && tx.amountPaise < filter.minAmountPaise) return@filter false
            if (filter.maxAmountPaise != null && tx.amountPaise > filter.maxAmountPaise) return@filter false
            true
        }

        return when (filter.sortOption) {
            TransactionSortOption.DATE_DESC -> filtered.sortedWith(
                compareByDescending<TransactionEntity> { it.timestampMillis }.thenByDescending { it.id }
            )
            TransactionSortOption.DATE_ASC -> filtered.sortedWith(
                compareBy<TransactionEntity> { it.timestampMillis }.thenBy { it.id }
            )
            TransactionSortOption.AMOUNT_DESC -> filtered.sortedWith(
                compareByDescending<TransactionEntity> { it.amountPaise }.thenByDescending { it.timestampMillis }
            )
            TransactionSortOption.AMOUNT_ASC -> filtered.sortedWith(
                compareBy<TransactionEntity> { it.amountPaise }.thenByDescending { it.timestampMillis }
            )
        }.toList()
    }

    fun groupTransactionsByDate(
        transactions: List<TransactionEntity>,
        sortOption: TransactionSortOption,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId)
    ): List<TransactionDayGroup> {
        if (transactions.isEmpty()) return emptyList()
        val grouped = transactions.groupBy { DateUtils.toLocalDate(it.timestampMillis, zoneId) }
        val sortedDates = when (sortOption) {
            TransactionSortOption.DATE_ASC -> grouped.keys.sorted()
            else -> grouped.keys.sortedDescending()
        }
        return sortedDates.map { date ->
            val list = grouped[date].orEmpty()
            var exp = 0L
            var inc = 0L
            for (tx in list) {
                if (tx.type == TransactionType.EXPENSE) exp += tx.amountPaise else inc += tx.amountPaise
            }
            TransactionDayGroup(
                date = date,
                headerLabel = DateUtils.formatDayGroupHeader(date, today),
                dayExpensePaise = exp,
                dayIncomePaise = inc,
                transactions = list
            )
        }
    }

    fun roundPercentOneDecimal(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else "$rounded%"
    }
}
