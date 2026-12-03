package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.PeriodType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CustomDateRangeDialog
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.IncomeExpenseLineChart
import com.example.ui.components.MonthlyBudgetPlannerCard
import com.example.ui.components.PaymentMethodBreakdownCard
import com.example.ui.components.PeriodSwitcherBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpendingBarChart
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.AnalyticsUiState
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun AnalyticsScreen(
    state: AnalyticsUiState,
    onPeriodTypeChange: (PeriodType) -> Unit,
    onCustomDateRangeSelected: (LocalDate, LocalDate) -> Unit,
    onShiftPeriod: (Long) -> Unit,
    onResetPeriod: () -> Unit,
    onCategoryDrilldown: (Long, Long, Long) -> Unit,
    onAddTransactionClick: () -> Unit,
    onApplyMonthlyBudget: (year: Int, month: Int, limitPaise: Long) -> Unit,
    onOpenBudgets: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    val semantic = SpendWiseThemeExtras.colors
    val trimZeroPaise = !state.settings.showDecimals
    var showCustomRangeDialog by remember { mutableStateOf(false) }

    val layoutDirection = LocalLayoutDirection.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_screen_list"),
        contentPadding = PaddingValues(
            start = 16.dp + horizontalSafe.calculateStartPadding(layoutDirection),
            end = 16.dp + horizontalSafe.calculateEndPadding(layoutDirection),
            top = statusBarTop + 12.dp,
            bottom = bottomContentPadding + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "Analytics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Spending insights, trends, and monthly budget planner",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "period_switcher") {
            PeriodSwitcherBar(
                selectedType = state.periodType,
                periodLabel = snapshot?.periodRange?.label ?: "",
                onTypeSelected = onPeriodTypeChange,
                onPrevious = { onShiftPeriod(-1L) },
                onNext = { onShiftPeriod(1L) },
                onResetToday = onResetPeriod,
                onOpenCustomRange = { showCustomRangeDialog = true }
            )
        }

        val hasDataForPeriod = snapshot != null && (
            snapshot.totals.incomePaise > 0L ||
                snapshot.totals.expensePaise > 0L ||
                snapshot.periodMonthlyBudgetPaise != null
            )

        if (snapshot == null || !hasDataForPeriod) {
            item(key = "empty_analytics") {
                EmptyLedgerCard(
                    title = "No data for this period",
                    subtitle = "Add a monthly budget or record expenses and income in ${snapshot?.periodRange?.label ?: "this period"} to see charts and insights.",
                    actionLabel = "Add transaction",
                    onAction = onAddTransactionClick
                )
            }

            // Still show the interactive Monthly Budget Planner even when a period has no transactions yet
            snapshot?.budgetForecast?.let { forecast ->
                item(key = "budget_planner_empty") {
                    MonthlyBudgetPlannerCard(
                        forecast = forecast,
                        trimZeroPaise = trimZeroPaise,
                        onApplyMonthlyBudget = onApplyMonthlyBudget,
                        onOpenBudgets = onOpenBudgets
                    )
                }
            }
        } else {
            // Exact period totals strip (unified Monthly Budget aware in Month view)
            item(key = "totals_strip") {
                val monthlyBudget = snapshot.periodMonthlyBudgetPaise
                val showBudgetStrip = state.periodType == PeriodType.MONTH && monthlyBudget != null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showBudgetStrip) {
                        val effectiveBudget = monthlyBudget!! + snapshot.totals.incomePaise
                        val budgetLeft = effectiveBudget - snapshot.totals.expensePaise
                        val fundsLabel = if (snapshot.totals.incomePaise > 0L) "Budget + Inc" else "Month Budget"

                        CompactTotalTile(
                            label = fundsLabel,
                            amount = formatTileInr(effectiveBudget, trimZeroPaise),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTotalTile(
                            label = "Total Spent",
                            amount = formatTileInr(snapshot.totals.expensePaise, trimZeroPaise),
                            color = semantic.expense,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTotalTile(
                            label = if (budgetLeft >= 0L) "Budget Left" else "Over Budget",
                            amount = formatTileInr(abs(budgetLeft), trimZeroPaise),
                            color = if (budgetLeft >= 0L) semantic.income else semantic.expense,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        CompactTotalTile(
                            label = "Total Income",
                            amount = formatTileInr(snapshot.totals.incomePaise, trimZeroPaise),
                            color = semantic.income,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTotalTile(
                            label = "Total Spent",
                            amount = formatTileInr(snapshot.totals.expensePaise, trimZeroPaise),
                            color = semantic.expense,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTotalTile(
                            label = if (snapshot.totals.savingsPaise >= 0L) "Net Savings" else "Net Deficit",
                            amount = formatTileInr(abs(snapshot.totals.savingsPaise), trimZeroPaise),
                            color = if (snapshot.totals.savingsPaise >= 0L) semantic.income else semantic.expense,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Monthly Budget Planner & Daily Usage Estimator
            snapshot.budgetForecast?.let { forecast ->
                item(key = "budget_planner") {
                    MonthlyBudgetPlannerCard(
                        forecast = forecast,
                        trimZeroPaise = trimZeroPaise,
                        onApplyMonthlyBudget = onApplyMonthlyBudget,
                        onOpenBudgets = onOpenBudgets
                    )
                }
            }

            // Donut Chart — Spending by Category
            item(key = "donut_card") {
                AnalyticsChartCard(
                    title = "Spending by Category",
                    subtitle = "Tap any slice or row to view matching expenses"
                ) {
                    if (snapshot.categoryBreakdown.isEmpty()) {
                        Text(
                            text = "No expenses recorded in this period.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        CategoryDonutChart(
                            categories = snapshot.categoryBreakdown,
                            totalExpensePaise = snapshot.totals.expensePaise,
                            trimZeroPaise = trimZeroPaise,
                            onCategoryClick = { catId ->
                                onCategoryDrilldown(
                                    catId,
                                    snapshot.periodRange.startMillis,
                                    snapshot.periodRange.endExclusiveMillis
                                )
                            }
                        )
                    }
                }
            }

            // Bar Chart — Daily or Monthly Spending
            item(key = "bar_card") {
                val barTitle = when (state.periodType) {
                    PeriodType.WEEK -> "Daily Spending (Week)"
                    PeriodType.MONTH -> "Daily Spending (Month)"
                    PeriodType.YEAR -> "Monthly Spending (Year)"
                    PeriodType.CUSTOM -> if (snapshot.totalPeriodDays <= 35) {
                        "Daily Spending (Custom Range)"
                    } else {
                        "Monthly Spending (Custom Range)"
                    }
                }
                AnalyticsChartCard(
                    title = barTitle,
                    subtitle = "Tap any bar to see the exact rupee total"
                ) {
                    SpendingBarChart(
                        points = snapshot.spendingBars,
                        trimZeroPaise = trimZeroPaise
                    )
                }
            }

            // Line Chart — Income vs Expenses
            item(key = "line_card") {
                AnalyticsChartCard(
                    title = "Income vs Expenses",
                    subtitle = "Tap along the timeline to compare cashflow"
                ) {
                    IncomeExpenseLineChart(
                        points = snapshot.incomeVsExpenseSeries,
                        trimZeroPaise = trimZeroPaise
                    )
                }
            }

            // Period Insights Grid (4 accurate 2-column rows)
            item(key = "insights_header") {
                SectionHeader(title = "Period Insights")
            }

            // Row 1: Top Category & Highest Spend Day
            item(key = "insights_row_1") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InsightMetricCard(
                        icon = Icons.Rounded.Category,
                        title = "Top Category",
                        value = snapshot.highestCategory?.category?.name ?: "—",
                        detail = snapshot.highestCategory?.let {
                            "${MoneyFormatter.formatInr(it.totalPaise, trimZeroPaise = trimZeroPaise)} (${AnalyticsCalculator.roundPercentOneDecimal(it.percentage)})"
                        } ?: "No expenses",
                        modifier = Modifier.weight(1f)
                    )
                    InsightMetricCard(
                        icon = Icons.AutoMirrored.Rounded.EventNote,
                        title = "Highest Spend Day",
                        value = snapshot.highestDay?.let {
                            MoneyFormatter.formatInr(it.totalPaise, trimZeroPaise = trimZeroPaise)
                        } ?: "—",
                        detail = snapshot.highestDay?.let {
                            DateUtils.formatLocalDate(it.date, state.settings.dateFormat)
                        } ?: "No expenses",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 2: Daily Average (calendar elapsed days) & Avg Per Spend Day (active spend days)
            item(key = "insights_row_2") {
                val dailyAvgDetail = if (snapshot.isPeriodCompleted) {
                    "Across ${snapshot.totalPeriodDays} day${if (snapshot.totalPeriodDays == 1) "" else "s"}"
                } else {
                    "Across ${snapshot.elapsedDays} elapsed day${if (snapshot.elapsedDays == 1) "" else "s"}"
                }
                val activeDayDetail = if (snapshot.activeSpendingDays > 0) {
                    "Across ${snapshot.activeSpendingDays} active spend day${if (snapshot.activeSpendingDays == 1) "" else "s"}"
                } else {
                    "No spending days yet"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InsightMetricCard(
                        icon = Icons.Rounded.Speed,
                        title = "Daily Average",
                        value = MoneyFormatter.formatInr(snapshot.averageDailySpendPaise, trimZeroPaise = trimZeroPaise),
                        detail = dailyAvgDetail,
                        modifier = Modifier.weight(1f)
                    )
                    InsightMetricCard(
                        icon = Icons.Rounded.Today,
                        title = "Avg Per Spend Day",
                        value = if (snapshot.activeSpendingDays > 0) {
                            MoneyFormatter.formatInr(snapshot.activeDayAverageSpendPaise, trimZeroPaise = trimZeroPaise)
                        } else {
                            "—"
                        },
                        detail = activeDayDetail,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 3: Monthly Spend / Projection & Avg Per Expense
            item(key = "insights_row_3") {
                val refDays = snapshot.budgetForecast?.daysInMonth ?: snapshot.totalPeriodDays
                val (monthlyTitle, monthlyDetail) = when (state.periodType) {
                    PeriodType.YEAR -> "Avg Monthly Spend" to
                        "Across ${snapshot.elapsedMonthsInYear} month${if (snapshot.elapsedMonthsInYear == 1) "" else "s"}"
                    PeriodType.MONTH -> if (snapshot.isPeriodCompleted) {
                        "Month Total Spend" to "Full ${snapshot.totalPeriodDays}-day month"
                    } else {
                        "Projected Month" to "At current pace ($refDays days)"
                    }
                    PeriodType.WEEK, PeriodType.CUSTOM -> "Est. Monthly Need" to
                        "At daily pace ($refDays-day month)"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InsightMetricCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = monthlyTitle,
                        value = MoneyFormatter.formatInr(snapshot.averageMonthlySpendPaise, trimZeroPaise = trimZeroPaise),
                        detail = monthlyDetail,
                        modifier = Modifier.weight(1f)
                    )
                    InsightMetricCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Avg Per Expense",
                        value = if (snapshot.expenseTransactionCount > 0) {
                            MoneyFormatter.formatInr(snapshot.averageTransactionPaise, trimZeroPaise = trimZeroPaise)
                        } else {
                            "—"
                        },
                        detail = if (snapshot.expenseTransactionCount > 0) {
                            "Across ${snapshot.expenseTransactionCount} expense${if (snapshot.expenseTransactionCount == 1) "" else "s"}"
                        } else {
                            "No expenses recorded"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 4: Period-over-Period Comparison & Budget Used / Savings Rate
            item(key = "insights_row_4") {
                val comp = snapshot.comparison
                val comparisonTitle = when (state.periodType) {
                    PeriodType.WEEK -> "Vs Last Week"
                    PeriodType.MONTH -> "Vs Last Month"
                    PeriodType.YEAR -> "Vs Last Year"
                    PeriodType.CUSTOM -> "Vs Prior Range"
                }
                val changeVal = when {
                    comp.deltaPaise == 0L -> "0%"
                    comp.previousExpensePaise == 0L -> "+${formatTileInr(comp.currentExpensePaise, trimZeroPaise)}"
                    else -> {
                        val sign = if (comp.deltaPaise > 0L) "+" else "-"
                        comp.percentageChange?.let {
                            "$sign${AnalyticsCalculator.roundPercentOneDecimal(abs(it))}"
                        } ?: "0%"
                    }
                }
                val changeDetail = when {
                    comp.previousExpensePaise == 0L && comp.currentExpensePaise > 0L -> "vs ₹0 previously"
                    comp.deltaPaise == 0L -> "Same as previous"
                    comp.deltaPaise > 0L -> "+${MoneyFormatter.formatInr(comp.deltaPaise, trimZeroPaise = true)} more spent"
                    else -> "${MoneyFormatter.formatInr(abs(comp.deltaPaise), trimZeroPaise = true)} less spent"
                }

                val monthlyBudget = snapshot.periodMonthlyBudgetPaise
                val showBudgetUsage = state.periodType == PeriodType.MONTH && monthlyBudget != null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InsightMetricCard(
                        icon = Icons.AutoMirrored.Rounded.CompareArrows,
                        title = comparisonTitle,
                        value = changeVal,
                        detail = changeDetail,
                        valueColor = when {
                            comp.deltaPaise > 0L -> semantic.expense
                            comp.deltaPaise < 0L -> semantic.income
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )

                    if (showBudgetUsage) {
                        val effectiveBudget = (monthlyBudget!! + snapshot.totals.incomePaise).coerceAtLeast(1L)
                        val usedPct = (snapshot.totals.expensePaise.toDouble() / effectiveBudget.toDouble()) * 100.0
                        val remaining = (monthlyBudget + snapshot.totals.incomePaise) - snapshot.totals.expensePaise
                        InsightMetricCard(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "Budget Used",
                            value = AnalyticsCalculator.roundPercentOneDecimal(usedPct),
                            detail = if (remaining >= 0L) {
                                "${MoneyFormatter.formatInr(remaining, trimZeroPaise = true)} left"
                            } else {
                                "Over by ${MoneyFormatter.formatInr(abs(remaining), trimZeroPaise = true)}"
                            },
                            valueColor = when {
                                usedPct > 100.0 -> semantic.expense
                                usedPct >= 80.0 -> semantic.warning
                                else -> semantic.income
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val savingsPctStr = snapshot.totals.savingsPercentage?.let {
                            AnalyticsCalculator.roundPercentOneDecimal(it)
                        } ?: "—"
                        val savingsDetail = if (snapshot.totals.incomePaise > 0L) {
                            "Net ${MoneyFormatter.formatInr(snapshot.totals.savingsPaise, trimZeroPaise = true)}"
                        } else {
                            "Add income to track rate"
                        }
                        InsightMetricCard(
                            icon = Icons.Rounded.Savings,
                            title = "Savings Rate",
                            value = savingsPctStr,
                            detail = savingsDetail,
                            valueColor = when {
                                (snapshot.totals.savingsPercentage ?: 0.0) > 0.0 -> semantic.income
                                (snapshot.totals.savingsPercentage ?: 0.0) < 0.0 -> semantic.expense
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Payment Method Breakdown Card
            if (snapshot.paymentMethodBreakdown.isNotEmpty()) {
                item(key = "payment_methods") {
                    PaymentMethodBreakdownCard(
                        items = snapshot.paymentMethodBreakdown,
                        trimZeroPaise = trimZeroPaise
                    )
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        CustomDateRangeDialog(
            initialStartDate = state.customStartDate,
            initialEndDate = state.customEndDate,
            dateFormat = state.settings.dateFormat,
            onDismiss = { showCustomRangeDialog = false },
            onApply = { start, end ->
                showCustomRangeDialog = false
                onCustomDateRangeSelected(start, end)
            }
        )
    }
}

private fun formatTileInr(paise: Long, trimZeroPaise: Boolean): String {
    return if (abs(paise) >= 10_000_000L) {
        MoneyFormatter.formatCompactInr(paise)
    } else {
        MoneyFormatter.formatInr(paise, trimZeroPaise = trimZeroPaise)
    }
}

@Composable
private fun CompactTotalTile(
    label: String,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = amount,
                style = SpendWiseTextStyles.AmountRow,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnalyticsChartCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
private fun InsightMetricCard(
    icon: ImageVector,
    title: String,
    value: String,
    detail: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
