package com.example.widget

import com.example.data.local.entity.BudgetEntity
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
    val alertState: BudgetAlertState
)

object BudgetWidgetCalculator {

    fun compute(
        monthBudgets: List<BudgetEntity>,
        monthTransactions: List<TransactionEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BudgetWidgetState {
        val ym = YearMonth.from(today)
        val monthLabel = DateUtils.formatMonthYear(ym)
        val range = DateUtils.getPeriodRange(PeriodType.MONTH, ym.atDay(1), FirstDayOfWeekOption.MONDAY, zoneId)

        val scopedTransactions = monthTransactions.filter {
            it.timestampMillis >= range.startMillis && it.timestampMillis < range.endExclusiveMillis
        }
        val overallBudget = monthBudgets.firstOrNull {
            it.year == ym.year &&
                it.month == ym.monthValue &&
                it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }

        if (overallBudget == null) {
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
                alertState = BudgetAlertState.NORMAL
            )
        }

        val progress = AnalyticsCalculator.calculateBudgetProgress(
            budget = overallBudget,
            category = null,
            monthTransactions = scopedTransactions
        )
        val pctLabel = AnalyticsCalculator.roundPercentOneDecimal(progress.percentageUsed)
        val spentText = MoneyFormatter.formatInr(progress.spentPaise, trimZeroPaise = true)
        val limitText = MoneyFormatter.formatInr(overallBudget.limitPaise, trimZeroPaise = true)

        val statusLabel = when (progress.alertState) {
            BudgetAlertState.EXCEEDED -> "Over Budget ($pctLabel)"
            BudgetAlertState.WARNING -> "Remaining Budget · $pctLabel used"
            BudgetAlertState.NORMAL -> "Remaining Budget"
        }

        val primaryAmount = if (progress.remainingPaise < 0L) {
            "-${MoneyFormatter.formatInr(abs(progress.remainingPaise))}"
        } else {
            MoneyFormatter.formatInr(progress.remainingPaise)
        }

        val footer = if (progress.alertState == BudgetAlertState.EXCEEDED) {
            "Exceeded by ${MoneyFormatter.formatInr(abs(progress.remainingPaise), trimZeroPaise = true)} · Limit $limitText"
        } else {
            "Spent $spentText of $limitText"
        }

        return BudgetWidgetState(
            monthLabel = monthLabel,
            statusLabel = statusLabel,
            primaryAmountText = primaryAmount,
            footerSummary = footer,
            progressPercent = progress.percentageUsed.roundToInt().coerceIn(0, 100),
            hasBudget = true,
            alertState = progress.alertState
        )
    }
}
