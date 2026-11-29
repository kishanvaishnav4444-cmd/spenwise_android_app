package com.example.widget

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PeriodType
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

data class BudgetWidgetState(
    val monthLabel: String,
    val statusLabel: String,
    val primaryAmountText: String,
    val footerSummary: String,
    val progressPercent: Int, // 0..100
    val hasBudget: Boolean,
    val alertState: BudgetAlertState,
    val lowBudgetAlertText: String? = null,
    val lowBudgetCount: Int = 0
)

object BudgetWidgetCalculator {

    fun compute(
        monthBudgets: List<BudgetEntity>,
        monthTransactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity> = emptyMap(),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        warningThresholdPercent: Int = 80,
        lowBalanceThresholdPaise: Long = 0L
    ): BudgetWidgetState {
        val ym = YearMonth.from(today)
        val monthLabel = DateUtils.formatMonthYear(ym)
        val range = DateUtils.getPeriodRange(PeriodType.MONTH, ym.atDay(1), FirstDayOfWeekOption.MONDAY, zoneId)

        val scopedTransactions = monthTransactions.filter {
            it.timestampMillis >= range.startMillis && it.timestampMillis < range.endExclusiveMillis
        }
        val currentMonthBudgets = monthBudgets.filter { it.year == ym.year && it.month == ym.monthValue }
        val overallBudget = currentMonthBudgets.firstOrNull {
            it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }

        // Compute all budgets reaching warning (low remaining) or exceeded
        val allProgress = currentMonthBudgets.map { budget ->
            val cat = if (budget.categoryId == BudgetEntity.OVERALL_CATEGORY_ID) null else categoriesById[budget.categoryId]
            AnalyticsCalculator.calculateBudgetProgress(
                budget = budget,
                category = cat,
                monthTransactions = scopedTransactions,
                warningThresholdPercent = warningThresholdPercent
            )
        }
        val lowOrExceeded = allProgress
            .filter { it.alertState == BudgetAlertState.WARNING || it.alertState == BudgetAlertState.EXCEEDED }
            .sortedByDescending { it.percentageUsed }

        val lowAlertText = buildLowBudgetAlertText(lowOrExceeded)

        if (overallBudget == null) {
            // If no overall budget is set, surface the most critical category budget if one exists
            val criticalCat = lowOrExceeded.firstOrNull()
            if (criticalCat != null) {
                val catName = criticalCat.category?.name ?: "Category"
                val pctLabel = AnalyticsCalculator.roundPercentOneDecimal(criticalCat.percentageUsed)
                val primaryAmt = if (criticalCat.remainingPaise < 0L) {
                    "-${MoneyFormatter.formatInr(abs(criticalCat.remainingPaise))}"
                } else {
                    MoneyFormatter.formatInr(criticalCat.remainingPaise)
                }
                val limitText = MoneyFormatter.formatInr(criticalCat.budget.limitPaise, trimZeroPaise = true)
                val spentText = MoneyFormatter.formatInr(criticalCat.spentPaise, trimZeroPaise = true)
                return BudgetWidgetState(
                    monthLabel = monthLabel,
                    statusLabel = if (criticalCat.alertState == BudgetAlertState.EXCEEDED) {
                        "$catName Over Budget ($pctLabel)"
                    } else {
                        "$catName Low Budget · $pctLabel used"
                    },
                    primaryAmountText = primaryAmt,
                    footerSummary = "Spent $spentText of $limitText",
                    progressPercent = criticalCat.percentageUsed.roundToInt().coerceIn(0, 100),
                    hasBudget = true,
                    alertState = criticalCat.alertState,
                    lowBudgetAlertText = lowAlertText,
                    lowBudgetCount = lowOrExceeded.size
                )
            }

            val spent = scopedTransactions
                .asSequence()
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountPaise }
            return BudgetWidgetState(
                monthLabel = monthLabel,
                statusLabel = "Spent This Month",
                primaryAmountText = MoneyFormatter.formatInr(spent),
                footerSummary = "No monthly budget set · Tap to set limit",
                progressPercent = 0,
                hasBudget = false,
                alertState = BudgetAlertState.NORMAL,
                lowBudgetAlertText = null,
                lowBudgetCount = 0
            )
        }

        val progress = allProgress.first { it.budget.categoryId == BudgetEntity.OVERALL_CATEGORY_ID }
        val pctLabel = AnalyticsCalculator.roundPercentOneDecimal(progress.percentageUsed)
        val spentText = MoneyFormatter.formatInr(progress.spentPaise, trimZeroPaise = true)
        val totalText = MoneyFormatter.formatInr(progress.effectiveTotalPaise, trimZeroPaise = true)
        val hitLowMoneyThreshold = lowBalanceThresholdPaise > 0L && progress.remainingPaise <= lowBalanceThresholdPaise

        val statusLabel = when {
            progress.alertState == BudgetAlertState.EXCEEDED -> "Over Budget ($pctLabel)"
            progress.alertState == BudgetAlertState.WARNING -> "Remaining Budget · $pctLabel used"
            hitLowMoneyThreshold -> "Low Money · Remaining Budget"
            else -> "Remaining Budget"
        }

        val primaryAmount = if (progress.remainingPaise < 0L) {
            "-${MoneyFormatter.formatInr(abs(progress.remainingPaise))}"
        } else {
            MoneyFormatter.formatInr(progress.remainingPaise)
        }

        val footer = if (progress.alertState == BudgetAlertState.EXCEEDED) {
            "Exceeded by ${MoneyFormatter.formatInr(abs(progress.remainingPaise), trimZeroPaise = true)} · Limit $totalText"
        } else {
            "Spent $spentText of $totalText"
        }

        val effectiveAlertState = when {
            progress.alertState == BudgetAlertState.EXCEEDED -> BudgetAlertState.EXCEEDED
            lowOrExceeded.any { it.alertState == BudgetAlertState.EXCEEDED } -> BudgetAlertState.EXCEEDED
            progress.alertState == BudgetAlertState.WARNING || lowOrExceeded.isNotEmpty() || hitLowMoneyThreshold -> BudgetAlertState.WARNING
            else -> BudgetAlertState.NORMAL
        }

        val effectiveLowAlertText = lowAlertText ?: if (hitLowMoneyThreshold) {
            "⚠ Low money: ${MoneyFormatter.formatInr(progress.remainingPaise, trimZeroPaise = true)} left (threshold ${MoneyFormatter.formatInr(lowBalanceThresholdPaise, trimZeroPaise = true)})"
        } else {
            null
        }

        return BudgetWidgetState(
            monthLabel = monthLabel,
            statusLabel = statusLabel,
            primaryAmountText = primaryAmount,
            footerSummary = footer,
            progressPercent = progress.percentageUsed.roundToInt().coerceIn(0, 100),
            hasBudget = true,
            alertState = effectiveAlertState,
            lowBudgetAlertText = effectiveLowAlertText,
            lowBudgetCount = if (lowOrExceeded.isEmpty() && hitLowMoneyThreshold) 1 else lowOrExceeded.size
        )
    }

    private fun buildLowBudgetAlertText(
        lowOrExceeded: List<com.example.domain.analytics.BudgetProgress>
    ): String? {
        if (lowOrExceeded.isEmpty()) return null
        val top = lowOrExceeded.first()
        val topName = top.category?.name ?: "Monthly Budget"
        val pct = AnalyticsCalculator.roundPercentOneDecimal(top.percentageUsed)
        return if (lowOrExceeded.size == 1) {
            if (top.alertState == BudgetAlertState.EXCEEDED) {
                "⚠ $topName exceeded (${MoneyFormatter.formatInr(abs(top.remainingPaise), trimZeroPaise = true)} over)"
            } else {
                "⚠ Low budget: $topName ($pct used · ${MoneyFormatter.formatInr(top.remainingPaise, trimZeroPaise = true)} left)"
            }
        } else {
            val extra = lowOrExceeded.size - 1
            "⚠ $topName ($pct) + $extra more budget${if (extra == 1) "" else "s"} low"
        }
    }
}
