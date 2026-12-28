package com.example.domain.analytics

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.BalanceHealth
import com.example.domain.model.BalanceStatus
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PaymentMethod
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
import kotlin.math.roundToLong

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

data class PaymentMethodSpendSummary(
    val paymentMethod: PaymentMethod,
    val totalPaise: Long,
    val percentage: Double,
    val transactionCount: Int,
    val transactions: List<TransactionEntity> = emptyList()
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

data class DayOfWeekSpendPoint(
    val dayOfWeekValue: Int, // 1 = Mon .. 7 = Sun
    val label: String,
    val fullLabel: String,
    val totalPaise: Long,
    val averagePaise: Long,
    val occurrences: Int,
    val percentage: Double,
    val isWeekend: Boolean
)

data class CumulativeBudgetPoint(
    val label: String,
    val fullLabel: String,
    val cumulativeSpentPaise: Long,
    val targetPacePaise: Long?, // null when no budget exists for the period
    val budgetTotalPaise: Long?
)

data class HighestDaySummary(
    val date: LocalDate,
    val totalPaise: Long
)

data class HighestMonthSummary(
    val yearMonth: YearMonth,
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

data class CategoryAllocationSummary(
    val monthlyBudgetPaise: Long,
    val totalAllocatedPaise: Long,
    val unallocatedPaise: Long // monthlyBudgetPaise - totalAllocatedPaise
) {
    val isOverAllocated: Boolean get() = unallocatedPaise < 0L
    val overByPaise: Long get() = if (unallocatedPaise < 0L) -unallocatedPaise else 0L
}

data class TransactionDayGroup(
    val date: LocalDate,
    val headerLabel: String,
    val dayExpensePaise: Long,
    val dayIncomePaise: Long,
    val transactions: List<TransactionEntity>
)

data class DailyUsageEstimate(
    val dailyUsagePaise: Long,
    val daysInMonth: Int,
    val monthlyBudgetNeededPaise: Long,
    val recommendedBudgetPaise: Long, // +15% safety cushion
    val weeklyNeedPaise: Long,
    val yearlyNeedPaise: Long,
    val daysInYear: Int = 365
)

data class NoSpendPlan(
    val remainingDaysInMonth: Int,
    val affordableSpendDays: Int,
    val noSpendDaysNeeded: Int,
    val isBudgetExhausted: Boolean,
    val safeDailyLimitPaise: Long
)

data class BudgetForecast(
    val referenceMonth: YearMonth,
    val daysInMonth: Int,
    val daysInYear: Int = 365,
    val daysElapsedInMonth: Int,
    val daysRemainingInMonth: Int,
    val isCurrentMonth: Boolean,
    val dailyUsagePaise: Long,
    val estimatedMonthlyNeedPaise: Long,
    val recommendedMonthlyBudgetPaise: Long,
    val estimatedWeeklyNeedPaise: Long,
    val estimatedYearlyNeedPaise: Long,
    val currentMonthlyBudgetPaise: Long?,
    val currentMonthIncomePaise: Long,
    val currentMonthEffectiveBudgetPaise: Long,
    val currentMonthSpentPaise: Long,
    val currentMonthRemainingPaise: Long,
    val safeDailyLimitPaise: Long?, // Remaining funds spread across remaining days of month
    val projectedBudgetGapPaise: Long?, // effectiveBudget - estimatedMonthlyNeed (negative = shortfall)
    val estimatedRunwayDays: Int?, // How many days remaining budget will last at current daily usage
    val noSpendPlan: NoSpendPlan? = null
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
    val highestMonth: HighestMonthSummary? = null,
    val averageDailySpendPaise: Long,
    val averageMonthlySpendPaise: Long,
    val elapsedDays: Int = 1,
    val totalPeriodDays: Int = 1,
    val activeSpendingDays: Int = 0,
    val activeDayAverageSpendPaise: Long = 0L,
    val expenseTransactionCount: Int = 0,
    val averageTransactionPaise: Long = 0L,
    val elapsedMonthsInYear: Int = 12,
    val activeMonthsInYear: Int = 0,
    val activeMonthAverageSpendPaise: Long = 0L,
    val projectedWeekSpendPaise: Long = 0L,
    val projectedYearSpendPaise: Long = 0L,
    val daysInReferenceYear: Int = 365,
    val isPeriodCompleted: Boolean = true,
    val periodMonthlyBudgetPaise: Long? = null,
    val periodAnnualBudgetPaise: Long? = null,
    val budgetedMonthsInYear: Int = 0,
    val paymentMethodBreakdown: List<PaymentMethodSpendSummary> = emptyList(),
    val budgetForecast: BudgetForecast? = null,
    val dayOfWeekBreakdown: List<DayOfWeekSpendPoint> = emptyList(),
    val cumulativeSeries: List<CumulativeBudgetPoint> = emptyList()
)

object AnalyticsCalculator {

    private const val RECOMMENDED_BUFFER_MULTIPLIER = 1.15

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

        val grouped = filtered.groupBy { it.categoryId }
            .mapNotNull { (catId, txs) ->
                val cat = categoriesById[catId] ?: return@mapNotNull null
                Triple(cat, txs.sumOf { it.amountPaise }, txs.size)
            }
        if (grouped.isEmpty()) return emptyList()

        return grouped
            .map { (cat, sum, count) ->
                val pct = (sum.toDouble() / total.toDouble()) * 100.0
                CategorySpendSummary(
                    category = cat,
                    totalPaise = sum,
                    percentage = pct,
                    transactionCount = count
                )
            }
            .sortedByDescending { it.totalPaise }
    }

    fun calculatePaymentMethodBreakdown(
        transactions: List<TransactionEntity>,
        type: TransactionType = TransactionType.EXPENSE
    ): List<PaymentMethodSpendSummary> {
        val filtered = transactions.filter { it.type == type }
        val total = filtered.sumOf { it.amountPaise }
        if (total <= 0L) return emptyList()

        return filtered
            .groupBy { it.paymentMethod }
            .map { (method, txs) ->
                val sum = txs.sumOf { it.amountPaise }
                val sortedTxs = txs.sortedWith(
                    compareByDescending<TransactionEntity> { it.timestampMillis }.thenByDescending { it.id }
                )
                PaymentMethodSpendSummary(
                    paymentMethod = method,
                    totalPaise = sum,
                    percentage = (sum.toDouble() / total.toDouble()) * 100.0,
                    transactionCount = txs.size,
                    transactions = sortedTxs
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

    /**
     * Computes how category budgets allocate against the overall monthly budget.
     * Pass [pendingCategoryId] and [pendingLimitPaise] to preview adding or updating
     * a category budget before persisting it.
     */
    fun calculateCategoryAllocation(
        monthlyBudgetPaise: Long,
        categoryBudgets: List<BudgetEntity>,
        pendingCategoryId: Long? = null,
        pendingLimitPaise: Long? = null
    ): CategoryAllocationSummary {
        val catOnly = categoryBudgets.filter { it.categoryId != BudgetEntity.OVERALL_CATEGORY_ID }
        val isPendingCategory = pendingCategoryId != null && pendingCategoryId != BudgetEntity.OVERALL_CATEGORY_ID
        val sumWithoutPending = if (isPendingCategory) {
            catOnly.filter { it.categoryId != pendingCategoryId }.sumOf { it.limitPaise }
        } else {
            catOnly.sumOf { it.limitPaise }
        }
        val totalAllocated = if (isPendingCategory && pendingLimitPaise != null) {
            sumWithoutPending + pendingLimitPaise
        } else {
            sumWithoutPending
        }
        return CategoryAllocationSummary(
            monthlyBudgetPaise = monthlyBudgetPaise,
            totalAllocatedPaise = totalAllocated,
            unallocatedPaise = monthlyBudgetPaise - totalAllocated
        )
    }

    /**
     * Pure planner calculation: given any daily usage rate in paise, calculates exact monthly
     * (using actual 28/29/30/31 days in [referenceMonth]), recommended (+15% buffer), weekly (7d),
     * and yearly (using actual 365/366 days in [referenceMonth]'s year) budget requirements.
     */
    fun estimateBudgetFromDailyUsage(
        dailyUsagePaise: Long,
        referenceMonth: YearMonth = YearMonth.now()
    ): DailyUsageEstimate {
        val safeDaily = dailyUsagePaise.coerceAtLeast(0L)
        val daysInMonth = referenceMonth.lengthOfMonth()
        val daysInYear = referenceMonth.atDay(1).lengthOfYear()
        val monthly = safeDaily * daysInMonth.toLong()
        val recommended = (monthly.toDouble() * RECOMMENDED_BUFFER_MULTIPLIER).roundToLong()
        val weekly = safeDaily * 7L
        val yearly = safeDaily * daysInYear.toLong()
        return DailyUsageEstimate(
            dailyUsagePaise = safeDaily,
            daysInMonth = daysInMonth,
            monthlyBudgetNeededPaise = monthly,
            recommendedBudgetPaise = recommended,
            weeklyNeedPaise = weekly,
            yearlyNeedPaise = yearly,
            daysInYear = daysInYear
        )
    }

    /**
     * Pure planner calculation from an expected weekly spend rate, preserving exact fractional
     * daily rate when projecting to actual [referenceMonth] days and actual year days.
     */
    fun estimateBudgetFromWeeklyUsage(
        weeklyUsagePaise: Long,
        referenceMonth: YearMonth = YearMonth.now()
    ): DailyUsageEstimate {
        val safeWeekly = weeklyUsagePaise.coerceAtLeast(0L)
        val exactDaily = safeWeekly.toDouble() / 7.0
        val daysInMonth = referenceMonth.lengthOfMonth()
        val daysInYear = referenceMonth.atDay(1).lengthOfYear()
        val monthly = (exactDaily * daysInMonth.toDouble()).roundToLong()
        val recommended = (monthly.toDouble() * RECOMMENDED_BUFFER_MULTIPLIER).roundToLong()
        val yearly = (exactDaily * daysInYear.toDouble()).roundToLong()
        return DailyUsageEstimate(
            dailyUsagePaise = exactDaily.roundToLong(),
            daysInMonth = daysInMonth,
            monthlyBudgetNeededPaise = monthly,
            recommendedBudgetPaise = recommended,
            weeklyNeedPaise = safeWeekly,
            yearlyNeedPaise = yearly,
            daysInYear = daysInYear
        )
    }

    /**
     * Pure planner calculation from an expected monthly spend rate, computing exact daily rate
     * over actual [referenceMonth] days (28/29/30/31), weekly equivalent, and 12-month yearly budget.
     */
    fun estimateBudgetFromMonthlyUsage(
        monthlyUsagePaise: Long,
        referenceMonth: YearMonth = YearMonth.now()
    ): DailyUsageEstimate {
        val safeMonthly = monthlyUsagePaise.coerceAtLeast(0L)
        val daysInMonth = referenceMonth.lengthOfMonth()
        val daysInYear = referenceMonth.atDay(1).lengthOfYear()
        val exactDaily = safeMonthly.toDouble() / daysInMonth.toDouble()
        val recommended = (safeMonthly.toDouble() * RECOMMENDED_BUFFER_MULTIPLIER).roundToLong()
        val weekly = (exactDaily * 7.0).roundToLong()
        val yearly = safeMonthly * 12L
        return DailyUsageEstimate(
            dailyUsagePaise = exactDaily.roundToLong(),
            daysInMonth = daysInMonth,
            monthlyBudgetNeededPaise = safeMonthly,
            recommendedBudgetPaise = recommended,
            weeklyNeedPaise = weekly,
            yearlyNeedPaise = yearly,
            daysInYear = daysInYear
        )
    }

    /**
     * Calculates how many remaining days in the month must have ZERO expenses ("no-spend days")
     * so that spending at [dailySpendPaise] on the other days still stays within [remainingBudgetPaise].
     */
    fun calculateNoSpendDaysNeeded(
        remainingBudgetPaise: Long,
        dailySpendPaise: Long,
        remainingDaysInMonth: Int
    ): NoSpendPlan {
        val daysLeft = remainingDaysInMonth.coerceAtLeast(0)
        if (daysLeft == 0) {
            return NoSpendPlan(
                remainingDaysInMonth = 0,
                affordableSpendDays = 0,
                noSpendDaysNeeded = 0,
                isBudgetExhausted = remainingBudgetPaise <= 0L,
                safeDailyLimitPaise = 0L
            )
        }
        if (remainingBudgetPaise <= 0L) {
            return NoSpendPlan(
                remainingDaysInMonth = daysLeft,
                affordableSpendDays = 0,
                noSpendDaysNeeded = daysLeft,
                isBudgetExhausted = true,
                safeDailyLimitPaise = 0L
            )
        }
        val safeDaily = (remainingBudgetPaise.toDouble() / daysLeft.toDouble()).roundToLong()
        if (dailySpendPaise <= 0L) {
            return NoSpendPlan(
                remainingDaysInMonth = daysLeft,
                affordableSpendDays = daysLeft,
                noSpendDaysNeeded = 0,
                isBudgetExhausted = false,
                safeDailyLimitPaise = safeDaily
            )
        }
        val affordableSpendDays = (remainingBudgetPaise / dailySpendPaise)
            .toInt()
            .coerceIn(0, daysLeft)
        val noSpendNeeded = (daysLeft - affordableSpendDays).coerceAtLeast(0)
        return NoSpendPlan(
            remainingDaysInMonth = daysLeft,
            affordableSpendDays = affordableSpendDays,
            noSpendDaysNeeded = noSpendNeeded,
            isBudgetExhausted = false,
            safeDailyLimitPaise = safeDaily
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
        customEndDate: LocalDate? = null,
        budgets: List<BudgetEntity> = emptyList()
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
        val paymentBreakdown = calculatePaymentMethodBreakdown(currentTxs, TransactionType.EXPENSE)

        val expenseByDay = mutableMapOf<LocalDate, Long>()
        val incomeByDay = mutableMapOf<LocalDate, Long>()
        val expenseByMonth = mutableMapOf<YearMonth, Long>()
        var expenseTxCount = 0
        var earliestExpenseDate: LocalDate? = null
        var latestExpenseDate: LocalDate? = null
        for (tx in currentTxs) {
            val d = DateUtils.toLocalDate(tx.timestampMillis, zoneId)
            if (tx.type == TransactionType.EXPENSE) {
                expenseByDay[d] = (expenseByDay[d] ?: 0L) + tx.amountPaise
                val ym = YearMonth.from(d)
                expenseByMonth[ym] = (expenseByMonth[ym] ?: 0L) + tx.amountPaise
                expenseTxCount++
                if (earliestExpenseDate == null || d.isBefore(earliestExpenseDate)) {
                    earliestExpenseDate = d
                }
                if (latestExpenseDate == null || d.isAfter(latestExpenseDate)) {
                    latestExpenseDate = d
                }
            } else {
                incomeByDay[d] = (incomeByDay[d] ?: 0L) + tx.amountPaise
            }
        }

        val highestDay = expenseByDay.entries
            .filter { it.value > 0L }
            .maxByOrNull { it.value }
            ?.let { HighestDaySummary(it.key, it.value) }

        val highestMonth = expenseByMonth.entries
            .filter { it.value > 0L }
            .maxByOrNull { it.value }
            ?.let { HighestMonthSummary(it.key, it.value) }

        val bars = buildSpendingBars(periodType, currentRange, expenseByDay, dateFormat)
        val lineSeries = buildIncomeVsExpenseSeries(periodType, currentRange, incomeByDay, expenseByDay, dateFormat)

        val totalPeriodDays = (ChronoUnit.DAYS.between(currentRange.startDate, currentRange.endDateInclusive) + 1L)
            .coerceAtLeast(1L)
        val isPeriodCompleted = today.isAfter(currentRange.endDateInclusive) || today.isEqual(currentRange.endDateInclusive)
        val elapsedDays = when {
            today.isBefore(currentRange.startDate) -> totalPeriodDays
            today.isAfter(currentRange.endDateInclusive) -> totalPeriodDays
            else -> {
                val effectiveEnd = if (latestExpenseDate != null && latestExpenseDate.isAfter(today)) {
                    latestExpenseDate
                } else {
                    today
                }
                (ChronoUnit.DAYS.between(currentRange.startDate, effectiveEnd) + 1L)
                    .coerceIn(1L, totalPeriodDays)
            }
        }

        // For YEAR view: if tracking started mid-year (e.g., first expense is in Dec), measure
        // tracked days since the 1st of that first tracked month so projections are accurate.
        val effectiveYearDaysSpan = if (periodType == PeriodType.YEAR && !isPeriodCompleted && earliestExpenseDate != null) {
            val trackedStart = earliestExpenseDate.withDayOfMonth(1)
            val effectiveEnd = if (latestExpenseDate != null && latestExpenseDate.isAfter(today)) {
                latestExpenseDate
            } else {
                today
            }
            (ChronoUnit.DAYS.between(trackedStart, effectiveEnd) + 1L).coerceIn(1L, elapsedDays)
        } else {
            elapsedDays
        }

        val exactDailyRate = if (totals.expensePaise > 0L) {
            totals.expensePaise.toDouble() / elapsedDays.toDouble()
        } else {
            0.0
        }
        val avgDaily = exactDailyRate.roundToLong()

        val activeSpendingDays = expenseByDay.count { it.value > 0L }
        val activeDayAvg = if (activeSpendingDays > 0 && totals.expensePaise > 0L) {
            (totals.expensePaise.toDouble() / activeSpendingDays.toDouble()).roundToLong()
        } else {
            0L
        }

        val avgTransaction = if (expenseTxCount > 0 && totals.expensePaise > 0L) {
            (totals.expensePaise.toDouble() / expenseTxCount.toDouble()).roundToLong()
        } else {
            0L
        }

        val referenceMonth = when (periodType) {
            PeriodType.MONTH -> YearMonth.from(currentRange.startDate)
            PeriodType.YEAR -> if (today.year == currentRange.startDate.year) {
                YearMonth.from(today)
            } else {
                YearMonth.of(currentRange.startDate.year, 12)
            }
            PeriodType.WEEK, PeriodType.CUSTOM -> YearMonth.from(today)
        }
        val referenceMonthDays = referenceMonth.lengthOfMonth()
        val daysInReferenceYear = if (periodType == PeriodType.YEAR) {
            currentRange.startDate.lengthOfYear()
        } else {
            referenceMonth.atDay(1).lengthOfYear()
        }

        val elapsedMonthsInYear = when {
            periodType != PeriodType.YEAR -> 12
            today.year != currentRange.startDate.year -> 12
            else -> today.monthValue.coerceIn(1, 12)
        }

        val activeMonthsInYear = expenseByMonth.count { it.value > 0L }
        val activeMonthAverage = if (activeMonthsInYear > 0 && totals.expensePaise > 0L) {
            (totals.expensePaise.toDouble() / activeMonthsInYear.toDouble()).roundToLong()
        } else {
            0L
        }

        val projectedWeekSpend = when (periodType) {
            PeriodType.WEEK -> if (isPeriodCompleted) {
                totals.expensePaise
            } else {
                (exactDailyRate * 7.0).roundToLong()
            }
            else -> (exactDailyRate * 7.0).roundToLong()
        }

        val projectedYearSpend = when (periodType) {
            PeriodType.YEAR -> when {
                totals.expensePaise <= 0L -> 0L
                isPeriodCompleted -> totals.expensePaise
                else -> {
                    val trackedDailyRate = totals.expensePaise.toDouble() / effectiveYearDaysSpan.toDouble()
                    (trackedDailyRate * daysInReferenceYear.toDouble()).roundToLong()
                }
            }
            else -> (exactDailyRate * daysInReferenceYear.toDouble()).roundToLong()
        }

        val avgMonthly = when (periodType) {
            PeriodType.YEAR -> {
                if (totals.expensePaise > 0L) {
                    (totals.expensePaise.toDouble() / elapsedMonthsInYear.toDouble()).roundToLong()
                } else {
                    0L
                }
            }
            PeriodType.MONTH -> {
                if (isPeriodCompleted) {
                    totals.expensePaise
                } else {
                    (exactDailyRate * referenceMonthDays.toDouble()).roundToLong()
                }
            }
            PeriodType.WEEK, PeriodType.CUSTOM -> {
                (exactDailyRate * referenceMonthDays.toDouble()).roundToLong()
            }
        }

        val periodMonthlyBudgetPaise = if (periodType == PeriodType.MONTH) {
            budgets.firstOrNull {
                it.year == referenceMonth.year &&
                    it.month == referenceMonth.monthValue &&
                    it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
            }?.limitPaise
        } else {
            null
        }

        val yearOverallBudgets = if (periodType == PeriodType.YEAR) {
            budgets.filter {
                it.year == currentRange.startDate.year &&
                    it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
            }
        } else {
            emptyList()
        }
        val periodAnnualBudgetPaise = yearOverallBudgets.takeIf { it.isNotEmpty() }?.sumOf { it.limitPaise }

        val forecast = buildBudgetForecast(
            periodType = periodType,
            referenceMonth = referenceMonth,
            today = today,
            periodExactDailyRate = exactDailyRate,
            periodDailyUsagePaise = avgDaily,
            allTransactions = allTransactions,
            budgets = budgets,
            zoneId = zoneId
        )

        val dayOfWeekPoints = buildDayOfWeekBreakdown(currentRange, expenseByDay)
        val effectiveBudgetForPace = when (periodType) {
            PeriodType.MONTH -> periodMonthlyBudgetPaise?.let { it + totals.incomePaise }
            PeriodType.YEAR -> periodAnnualBudgetPaise?.let { it + totals.incomePaise }
            else -> null
        }
        val cumulativePoints = buildCumulativeSeries(
            periodType = periodType,
            range = currentRange,
            expenseByDay = expenseByDay,
            budgetLimitPaise = effectiveBudgetForPace,
            dateFormat = dateFormat
        )

        return AnalyticsSnapshot(
            periodRange = currentRange,
            totals = totals,
            comparison = comparison,
            categoryBreakdown = breakdown,
            spendingBars = bars,
            incomeVsExpenseSeries = lineSeries,
            highestCategory = breakdown.firstOrNull(),
            highestDay = highestDay,
            highestMonth = highestMonth,
            averageDailySpendPaise = avgDaily,
            averageMonthlySpendPaise = avgMonthly,
            elapsedDays = elapsedDays.toInt(),
            totalPeriodDays = totalPeriodDays.toInt(),
            activeSpendingDays = activeSpendingDays,
            activeDayAverageSpendPaise = activeDayAvg,
            expenseTransactionCount = expenseTxCount,
            averageTransactionPaise = avgTransaction,
            elapsedMonthsInYear = elapsedMonthsInYear,
            activeMonthsInYear = activeMonthsInYear,
            activeMonthAverageSpendPaise = activeMonthAverage,
            projectedWeekSpendPaise = projectedWeekSpend,
            projectedYearSpendPaise = projectedYearSpend,
            daysInReferenceYear = daysInReferenceYear,
            isPeriodCompleted = isPeriodCompleted,
            periodMonthlyBudgetPaise = periodMonthlyBudgetPaise,
            periodAnnualBudgetPaise = periodAnnualBudgetPaise,
            budgetedMonthsInYear = yearOverallBudgets.size,
            paymentMethodBreakdown = paymentBreakdown,
            budgetForecast = forecast,
            dayOfWeekBreakdown = dayOfWeekPoints,
            cumulativeSeries = cumulativePoints
        )
    }

    private fun buildBudgetForecast(
        periodType: PeriodType,
        referenceMonth: YearMonth,
        today: LocalDate,
        periodExactDailyRate: Double,
        periodDailyUsagePaise: Long,
        allTransactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        zoneId: ZoneId
    ): BudgetForecast {
        val daysInMonth = referenceMonth.lengthOfMonth()
        val daysInYear = referenceMonth.atDay(1).lengthOfYear()
        val currentYm = YearMonth.from(today)
        val isCurrentMonth = referenceMonth == currentYm

        val daysElapsedInMonth = when {
            referenceMonth.isBefore(currentYm) -> daysInMonth
            referenceMonth.isAfter(currentYm) -> 0
            else -> today.dayOfMonth.coerceIn(1, daysInMonth)
        }
        val daysRemainingInMonth = (daysInMonth - daysElapsedInMonth).coerceAtLeast(0)

        val monthBudgetPaise = budgets.firstOrNull {
            it.year == referenceMonth.year &&
                it.month == referenceMonth.monthValue &&
                it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }?.limitPaise

        val monthStart = DateUtils.startOfDayMillis(referenceMonth.atDay(1), zoneId)
        val monthEndExcl = DateUtils.endOfDayExclusiveMillis(referenceMonth.atEndOfMonth(), zoneId)
        var monthIncome = 0L
        var monthSpent = 0L
        for (tx in allTransactions) {
            if (tx.timestampMillis >= monthStart && tx.timestampMillis < monthEndExcl) {
                if (tx.type == TransactionType.INCOME) monthIncome += tx.amountPaise
                else monthSpent += tx.amountPaise
            }
        }

        // In YEAR view, dividing 1 month's spend by 337 elapsed days understates daily usage for the
        // reference month's budget forecast; use the reference month's own daily pace if it has spend.
        val exactDailyRate = if (periodType == PeriodType.YEAR && monthSpent > 0L && daysElapsedInMonth > 0) {
            monthSpent.toDouble() / daysElapsedInMonth.toDouble()
        } else {
            periodExactDailyRate
        }
        val dailyUsagePaise = if (periodType == PeriodType.YEAR && monthSpent > 0L && daysElapsedInMonth > 0) {
            exactDailyRate.roundToLong()
        } else {
            periodDailyUsagePaise
        }

        val estimatedMonthlyNeed = (exactDailyRate * daysInMonth.toDouble()).roundToLong()
        val recommendedMonthly = (estimatedMonthlyNeed.toDouble() * RECOMMENDED_BUFFER_MULTIPLIER).roundToLong()
        val estimatedWeekly = (exactDailyRate * 7.0).roundToLong()
        val estimatedYearly = (exactDailyRate * daysInYear.toDouble()).roundToLong()

        val effectiveBudget = (monthBudgetPaise ?: 0L) + monthIncome
        val remaining = effectiveBudget - monthSpent

        val safeDailyLimit: Long? = if (monthBudgetPaise != null) {
            when {
                daysRemainingInMonth > 0 -> {
                    if (remaining <= 0L) 0L
                    else (remaining.toDouble() / daysRemainingInMonth.toDouble()).roundToLong()
                }
                isCurrentMonth && today == referenceMonth.atEndOfMonth() -> remaining.coerceAtLeast(0L)
                else -> null
            }
        } else {
            null
        }

        val projectedGap: Long? = if (monthBudgetPaise != null) {
            if (referenceMonth.isBefore(currentYm)) {
                remaining
            } else {
                effectiveBudget - estimatedMonthlyNeed
            }
        } else {
            null
        }

        val runwayDays: Int? = if (monthBudgetPaise != null && !referenceMonth.isBefore(currentYm)) {
            when {
                remaining <= 0L -> 0
                dailyUsagePaise > 0L -> (remaining / dailyUsagePaise).toInt()
                else -> null
            }
        } else {
            null
        }

        val noSpendPlan: NoSpendPlan? = if (monthBudgetPaise != null && !referenceMonth.isBefore(currentYm)) {
            calculateNoSpendDaysNeeded(
                remainingBudgetPaise = remaining,
                dailySpendPaise = dailyUsagePaise,
                remainingDaysInMonth = daysRemainingInMonth
            )
        } else {
            null
        }

        return BudgetForecast(
            referenceMonth = referenceMonth,
            daysInMonth = daysInMonth,
            daysInYear = daysInYear,
            daysElapsedInMonth = daysElapsedInMonth,
            daysRemainingInMonth = daysRemainingInMonth,
            isCurrentMonth = isCurrentMonth,
            dailyUsagePaise = dailyUsagePaise,
            estimatedMonthlyNeedPaise = estimatedMonthlyNeed,
            recommendedMonthlyBudgetPaise = recommendedMonthly,
            estimatedWeeklyNeedPaise = estimatedWeekly,
            estimatedYearlyNeedPaise = estimatedYearly,
            currentMonthlyBudgetPaise = monthBudgetPaise,
            currentMonthIncomePaise = monthIncome,
            currentMonthEffectiveBudgetPaise = effectiveBudget,
            currentMonthSpentPaise = monthSpent,
            currentMonthRemainingPaise = remaining,
            safeDailyLimitPaise = safeDailyLimit,
            projectedBudgetGapPaise = projectedGap,
            estimatedRunwayDays = runwayDays,
            noSpendPlan = noSpendPlan
        )
    }

    private fun formatCustomDayTickLabel(date: LocalDate, range: PeriodRange, spanDays: Long): String {
        val crossesMonths = range.startDate.monthValue != range.endDateInclusive.monthValue ||
            range.startDate.year != range.endDateInclusive.year
        return when {
            spanDays <= 7L -> "${date.dayOfMonth} ${DateUtils.formatShortMonth(date.monthValue)}"
            crossesMonths -> "${date.dayOfMonth}/${date.monthValue}"
            else -> date.dayOfMonth.toString()
        }
    }

    private fun formatCustomMonthTickLabel(ym: YearMonth, range: PeriodRange): String {
        val crossesYears = range.startDate.year != range.endDateInclusive.year
        val shortMonth = DateUtils.formatShortMonth(ym.monthValue)
        return if (crossesYears) "$shortMonth '${(ym.year % 100).toString().padStart(2, '0')}" else shortMonth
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
                            label = formatCustomDayTickLabel(d, range, spanDays),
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
                            label = formatCustomMonthTickLabel(ym, range),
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
                            label = formatCustomDayTickLabel(d, range, spanDays),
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
                            label = formatCustomMonthTickLabel(ym, range),
                            fullLabel = DateUtils.formatMonthYear(ym),
                            incomePaise = inc,
                            expensePaise = exp
                        )
                    }
                }
            }
        }
    }

    private fun buildDayOfWeekBreakdown(
        range: PeriodRange,
        expenseByDay: Map<LocalDate, Long>
    ): List<DayOfWeekSpendPoint> {
        val labels = listOf(
            1 to ("Mon" to "Monday"),
            2 to ("Tue" to "Tuesday"),
            3 to ("Wed" to "Wednesday"),
            4 to ("Thu" to "Thursday"),
            5 to ("Fri" to "Friday"),
            6 to ("Sat" to "Saturday"),
            7 to ("Sun" to "Sunday")
        )
        val totals = LongArray(8)
        val occurrences = IntArray(8)
        var cursor = range.startDate
        while (!cursor.isAfter(range.endDateInclusive)) {
            val dow = cursor.dayOfWeek.value // 1..7
            occurrences[dow] += 1
            totals[dow] += expenseByDay[cursor] ?: 0L
            cursor = cursor.plusDays(1)
        }
        val grandTotal = totals.sum()
        return labels.map { (dow, pair) ->
            val sum = totals[dow]
            val occ = occurrences[dow].coerceAtLeast(0)
            val avg = if (occ > 0) (sum.toDouble() / occ.toDouble()).roundToLong() else 0L
            val pct = if (grandTotal > 0L) (sum.toDouble() / grandTotal.toDouble()) * 100.0 else 0.0
            DayOfWeekSpendPoint(
                dayOfWeekValue = dow,
                label = pair.first,
                fullLabel = pair.second,
                totalPaise = sum,
                averagePaise = avg,
                occurrences = occ,
                percentage = pct,
                isWeekend = dow >= 6
            )
        }
    }

    private fun buildCumulativeSeries(
        periodType: PeriodType,
        range: PeriodRange,
        expenseByDay: Map<LocalDate, Long>,
        budgetLimitPaise: Long?,
        dateFormat: DateFormatOption
    ): List<CumulativeBudgetPoint> {
        var running = 0L
        return when (periodType) {
            PeriodType.YEAR -> {
                val year = range.startDate.year
                (1..12).map { month ->
                    val sum = expenseByDay.entries
                        .filter { it.key.year == year && it.key.monthValue == month }
                        .sumOf { it.value }
                    running += sum
                    val target = budgetLimitPaise?.let {
                        ((it.toDouble() * month.toDouble()) / 12.0).roundToLong()
                    }
                    CumulativeBudgetPoint(
                        label = DateUtils.formatShortMonth(month),
                        fullLabel = DateUtils.formatMonthYear(YearMonth.of(year, month)),
                        cumulativeSpentPaise = running,
                        targetPacePaise = target,
                        budgetTotalPaise = budgetLimitPaise
                    )
                }
            }
            else -> {
                val spanDays = (ChronoUnit.DAYS.between(range.startDate, range.endDateInclusive) + 1L)
                    .coerceAtLeast(1L)
                if (spanDays <= 35L) {
                    (0L until spanDays).map { offset ->
                        val d = range.startDate.plusDays(offset)
                        running += expenseByDay[d] ?: 0L
                        val target = budgetLimitPaise?.let {
                            ((it.toDouble() * (offset + 1L).toDouble()) / spanDays.toDouble()).roundToLong()
                        }
                        CumulativeBudgetPoint(
                            label = if (periodType == PeriodType.WEEK) DateUtils.formatShortWeekday(d) else d.dayOfMonth.toString(),
                            fullLabel = DateUtils.formatLocalDate(d, dateFormat),
                            cumulativeSpentPaise = running,
                            targetPacePaise = target,
                            budgetTotalPaise = budgetLimitPaise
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
                    months.mapIndexed { idx, ym ->
                        val sum = expenseByDay.entries
                            .filter { YearMonth.from(it.key) == ym }
                            .sumOf { it.value }
                        running += sum
                        val target = budgetLimitPaise?.let {
                            ((it.toDouble() * (idx + 1).toDouble()) / months.size.coerceAtLeast(1).toDouble()).roundToLong()
                        }
                        CumulativeBudgetPoint(
                            label = formatCustomMonthTickLabel(ym, range),
                            fullLabel = DateUtils.formatMonthYear(ym),
                            cumulativeSpentPaise = running,
                            targetPacePaise = target,
                            budgetTotalPaise = budgetLimitPaise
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
        val hasExplicitMonthYear = filter.selectedMonth != null || filter.selectedYear != null
        val filtered = transactions.asSequence().filter { tx ->
            if (q.isNotEmpty()) {
                val matchesTitle = tx.title.contains(q, ignoreCase = true)
                val matchesDesc = tx.description.contains(q, ignoreCase = true)
                val matchesNotes = tx.notes.contains(q, ignoreCase = true)
                val matchesTags = tx.tags.contains(q, ignoreCase = true)
                val matchesMethod = tx.displayPaymentMethodLabel.contains(q, ignoreCase = true)
                val matchesBank = tx.bankName.trim().contains(q, ignoreCase = true) ||
                    tx.bankKey.trim().contains(q, ignoreCase = true)
                if (!matchesTitle && !matchesDesc && !matchesNotes && !matchesTags && !matchesMethod && !matchesBank) return@filter false
            }
            if (filter.type != null && tx.type != filter.type) return@filter false
            if (filter.categoryId != null && tx.categoryId != filter.categoryId) return@filter false
            if (filter.paymentMethod != null && tx.paymentMethod != filter.paymentMethod) return@filter false
            if (!filter.paymentMethodName.isNullOrBlank() &&
                !tx.displayPaymentMethodLabel.trim().equals(filter.paymentMethodName.trim(), ignoreCase = true)
            ) return@filter false
            if (!filter.bankKey.isNullOrBlank()) {
                val targetBank = filter.bankKey.trim()
                val bankMatches = tx.bankKey.trim().equals(targetBank, ignoreCase = true) ||
                    tx.bankName.trim().equals(targetBank, ignoreCase = true)
                if (!bankMatches) return@filter false
            }
            // When actively typing a search query (without an explicit month/year chip pinned),
            // search across ALL months so older or custom-bank transactions are always discoverable.
            val applyDateRange = q.isEmpty() || hasExplicitMonthYear
            if (applyDateRange) {
                if (filter.startDateMillis != null && tx.timestampMillis < filter.startDateMillis) return@filter false
                if (filter.endDateExclusiveMillis != null && tx.timestampMillis >= filter.endDateExclusiveMillis) return@filter false
            }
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
        if (!value.isFinite()) return "0%"
        val roundedTenths = (value * 10.0).roundToLong()
        val whole = roundedTenths / 10L
        val frac = kotlin.math.abs(roundedTenths % 10L)
        return if (frac == 0L) "$whole%" else "$whole.$frac%"
    }
}
