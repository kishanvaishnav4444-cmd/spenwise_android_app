package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.PaymentMethodSpendSummary
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategorySpendingBarChart
import com.example.ui.components.CumulativeSpendVsBudgetChart
import com.example.ui.components.CustomDateRangeDialog
import com.example.ui.components.DayOfWeekBarChart
import com.example.ui.components.DetailBreakdownRow
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.IncomeExpenseLineChart
import com.example.ui.components.MetricDetailBottomSheet
import com.example.ui.components.MetricDetailPayload
import com.example.ui.components.MonthlyBudgetPlannerCard
import com.example.ui.components.PaymentMethodBreakdownCard
import com.example.ui.components.PeriodSwitcherBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpendingBarChart
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.AnalyticsUiState
import java.time.LocalDate
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    state: AnalyticsUiState,
    onPeriodTypeChange: (PeriodType) -> Unit,
    onCustomDateRangeSelected: (LocalDate, LocalDate) -> Unit,
    onShiftPeriod: (Long) -> Unit,
    onResetPeriod: () -> Unit,
    onPaymentMethodDrilldown: (PaymentMethod, Long, Long) -> Unit,
    onCategoryDrilldown: (Long, Long, Long) -> Unit = { _, _, _ -> },
    onTransactionClick: (Long) -> Unit,
    onAddTransactionClick: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    val semantic = SpendWiseThemeExtras.colors
    val trimZeroPaise = !state.settings.showDecimals
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var selectedPaymentSummary by remember { mutableStateOf<PaymentMethodSpendSummary?>(null) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }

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
            val subtitle = when (state.periodType) {
                PeriodType.WEEK -> "Weekly spending insights, pace, and budget planner"
                PeriodType.MONTH -> "Monthly spending insights, no-spend plan, and trends"
                PeriodType.YEAR -> "Yearly spending insights, annual totals, and budget forecast"
                PeriodType.CUSTOM -> "Custom date range insights, trends, and budget planner"
            }
            Column {
                Text(
                    text = "Analytics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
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
                snapshot.periodMonthlyBudgetPaise != null ||
                snapshot.periodAnnualBudgetPaise != null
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

            // Still show the interactive Budget Planner when enabled in this mode
            if (state.activeMode.enableNoSpendPlanner) {
                snapshot?.budgetForecast?.let { forecast ->
                    item(key = "budget_planner_empty") {
                        MonthlyBudgetPlannerCard(
                            periodType = state.periodType,
                            snapshot = snapshot,
                            forecast = forecast,
                            trimZeroPaise = trimZeroPaise
                        )
                    }
                }
            }
        } else {
            // Exact period totals strip (Month & Year budget-aware)
            item(key = "totals_strip") {
                val monthlyBudget = snapshot.periodMonthlyBudgetPaise
                val annualBudget = snapshot.periodAnnualBudgetPaise
                val showMonthBudgetStrip = state.periodType == PeriodType.MONTH && monthlyBudget != null
                val showYearBudgetStrip = state.periodType == PeriodType.YEAR && annualBudget != null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showMonthBudgetStrip) {
                        val effectiveBudget = monthlyBudget!! + snapshot.totals.incomePaise
                        val budgetLeft = effectiveBudget - snapshot.totals.expensePaise
                        val fundsLabel = if (snapshot.totals.incomePaise > 0L) "Budget + Inc" else "Month Budget"

                        CompactTotalTile(
                            label = fundsLabel,
                            amount = formatTileInr(effectiveBudget, trimZeroPaise),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = fundsLabel,
                                    highlightValue = MoneyFormatter.formatInr(effectiveBudget, trimZeroPaise = trimZeroPaise),
                                    subtitle = snapshot.periodRange.label,
                                    formula = "Available = Monthly Budget + Income",
                                    rows = listOf(
                                        DetailBreakdownRow("Monthly Budget", MoneyFormatter.formatInr(monthlyBudget, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Month Income", MoneyFormatter.formatInr(snapshot.totals.incomePaise, showPlusSign = true, trimZeroPaise = trimZeroPaise), valueColor = semantic.income)
                                    )
                                )
                            }
                        )
                        CompactTotalTile(
                            label = "Total Spent",
                            amount = formatTileInr(snapshot.totals.expensePaise, trimZeroPaise),
                            color = semantic.expense,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = "Total Spent (${snapshot.periodRange.label})",
                                    highlightValue = MoneyFormatter.formatInr(snapshot.totals.expensePaise, trimZeroPaise = trimZeroPaise),
                                    subtitle = "${snapshot.expenseTransactionCount} expenses · ${snapshot.activeSpendingDays} active days",
                                    highlightColor = semantic.expense,
                                    rows = listOf(
                                        DetailBreakdownRow("Daily Average", MoneyFormatter.formatInr(snapshot.averageDailySpendPaise, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Avg Per Active Day", MoneyFormatter.formatInr(snapshot.activeDayAverageSpendPaise, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Avg Per Expense", MoneyFormatter.formatInr(snapshot.averageTransactionPaise, trimZeroPaise = trimZeroPaise))
                                    )
                                )
                            }
                        )
                        CompactTotalTile(
                            label = if (budgetLeft >= 0L) "Budget Left" else "Over Budget",
                            amount = formatTileInr(abs(budgetLeft), trimZeroPaise),
                            color = if (budgetLeft >= 0L) semantic.income else semantic.expense,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = if (budgetLeft >= 0L) "Budget Left" else "Over Budget",
                                    highlightValue = MoneyFormatter.formatInr(abs(budgetLeft), trimZeroPaise = trimZeroPaise),
                                    formula = "Budget Left = (Budget + Income) − Spent",
                                    highlightColor = if (budgetLeft >= 0L) semantic.income else semantic.expense,
                                    rows = listOf(
                                        DetailBreakdownRow("Available Funds", MoneyFormatter.formatInr(effectiveBudget, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Total Spent", MoneyFormatter.formatInr(snapshot.totals.expensePaise, trimZeroPaise = trimZeroPaise), valueColor = semantic.expense)
                                    )
                                )
                            }
                        )
                    } else if (showYearBudgetStrip) {
                        val effectiveBudget = annualBudget!! + snapshot.totals.incomePaise
                        val budgetLeft = effectiveBudget - snapshot.totals.expensePaise
                        val fundsLabel = if (snapshot.totals.incomePaise > 0L) "Yr Budget+Inc" else "Year Budget"

                        CompactTotalTile(
                            label = fundsLabel,
                            amount = formatTileInr(effectiveBudget, trimZeroPaise),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = fundsLabel,
                                    highlightValue = MoneyFormatter.formatInr(effectiveBudget, trimZeroPaise = trimZeroPaise),
                                    subtitle = "${snapshot.budgetedMonthsInYear} budgeted month(s)",
                                    formula = "Available = Sum of Monthly Budgets + Year Income",
                                    rows = listOf(
                                        DetailBreakdownRow("Annual Budget", MoneyFormatter.formatInr(annualBudget, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Year Income", MoneyFormatter.formatInr(snapshot.totals.incomePaise, showPlusSign = true, trimZeroPaise = trimZeroPaise), valueColor = semantic.income)
                                    )
                                )
                            }
                        )
                        CompactTotalTile(
                            label = "Total Spent",
                            amount = formatTileInr(snapshot.totals.expensePaise, trimZeroPaise),
                            color = semantic.expense,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = "Yearly Spend (${snapshot.periodRange.label})",
                                    highlightValue = MoneyFormatter.formatInr(snapshot.totals.expensePaise, trimZeroPaise = trimZeroPaise),
                                    subtitle = "${snapshot.daysInReferenceYear}-day year · ${snapshot.activeMonthsInYear} active months",
                                    highlightColor = semantic.expense,
                                    rows = listOf(
                                        DetailBreakdownRow("Calendar Month Avg", MoneyFormatter.formatInr(snapshot.averageMonthlySpendPaise, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Active Month Avg", MoneyFormatter.formatInr(snapshot.activeMonthAverageSpendPaise, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Projected Full Year", MoneyFormatter.formatInr(snapshot.projectedYearSpendPaise, trimZeroPaise = trimZeroPaise))
                                    )
                                )
                            }
                        )
                        CompactTotalTile(
                            label = if (budgetLeft >= 0L) "Budget Left" else "Over Budget",
                            amount = formatTileInr(abs(budgetLeft), trimZeroPaise),
                            color = if (budgetLeft >= 0L) semantic.income else semantic.expense,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = if (budgetLeft >= 0L) "Yearly Budget Left" else "Over Yearly Budget",
                                    highlightValue = MoneyFormatter.formatInr(abs(budgetLeft), trimZeroPaise = trimZeroPaise),
                                    formula = "Left = (Annual Budget + Income) − Yearly Spend",
                                    highlightColor = if (budgetLeft >= 0L) semantic.income else semantic.expense,
                                    rows = listOf(
                                        DetailBreakdownRow("Available", MoneyFormatter.formatInr(effectiveBudget, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Spent", MoneyFormatter.formatInr(snapshot.totals.expensePaise, trimZeroPaise = trimZeroPaise), valueColor = semantic.expense)
                                    )
                                )
                            }
                        )
                    } else {
                        CompactTotalTile(
                            label = "Total Income",
                            amount = formatTileInr(snapshot.totals.incomePaise, trimZeroPaise),
                            color = semantic.income,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = "Total Income (${snapshot.periodRange.label})",
                                    highlightValue = MoneyFormatter.formatInr(snapshot.totals.incomePaise, showPlusSign = true, trimZeroPaise = trimZeroPaise),
                                    highlightColor = semantic.income,
                                    rows = listOf(
                                        DetailBreakdownRow("Total Expenses", MoneyFormatter.formatInr(snapshot.totals.expensePaise, trimZeroPaise = trimZeroPaise), valueColor = semantic.expense),
                                        DetailBreakdownRow("Net Savings", MoneyFormatter.formatInr(snapshot.totals.savingsPaise, showPlusSign = snapshot.totals.savingsPaise >= 0L, trimZeroPaise = trimZeroPaise))
                                    )
                                )
                            }
                        )
                        CompactTotalTile(
                            label = "Total Spent",
                            amount = formatTileInr(snapshot.totals.expensePaise, trimZeroPaise),
                            color = semantic.expense,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = "Total Spent (${snapshot.periodRange.label})",
                                    highlightValue = MoneyFormatter.formatInr(snapshot.totals.expensePaise, trimZeroPaise = trimZeroPaise),
                                    highlightColor = semantic.expense,
                                    rows = listOf(
                                        DetailBreakdownRow("Daily Average", MoneyFormatter.formatInr(snapshot.averageDailySpendPaise, trimZeroPaise = trimZeroPaise)),
                                        DetailBreakdownRow("Active Days", "${snapshot.activeSpendingDays}/${snapshot.totalPeriodDays} days"),
                                        DetailBreakdownRow("Avg Per Expense", MoneyFormatter.formatInr(snapshot.averageTransactionPaise, trimZeroPaise = trimZeroPaise))
                                    )
                                )
                            }
                        )
                        CompactTotalTile(
                            label = if (snapshot.totals.savingsPaise >= 0L) "Net Savings" else "Net Deficit",
                            amount = formatTileInr(abs(snapshot.totals.savingsPaise), trimZeroPaise),
                            color = if (snapshot.totals.savingsPaise >= 0L) semantic.income else semantic.expense,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                detailPayload = MetricDetailPayload(
                                    title = if (snapshot.totals.savingsPaise >= 0L) "Net Savings" else "Net Deficit",
                                    highlightValue = MoneyFormatter.formatInr(abs(snapshot.totals.savingsPaise), trimZeroPaise = trimZeroPaise),
                                    formula = "Net = Total Income − Total Expenses",
                                    highlightColor = if (snapshot.totals.savingsPaise >= 0L) semantic.income else semantic.expense,
                                    rows = listOf(
                                        DetailBreakdownRow("Income", MoneyFormatter.formatInr(snapshot.totals.incomePaise, trimZeroPaise = trimZeroPaise), valueColor = semantic.income),
                                        DetailBreakdownRow("Expenses", MoneyFormatter.formatInr(snapshot.totals.expensePaise, trimZeroPaise = trimZeroPaise), valueColor = semantic.expense)
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // Period-Adaptive Budget Planner & No-Spend Days Calculator (when enabled for mode)
            if (state.activeMode.enableNoSpendPlanner) {
                snapshot.budgetForecast?.let { forecast ->
                    item(key = "budget_planner") {
                        MonthlyBudgetPlannerCard(
                            periodType = state.periodType,
                            snapshot = snapshot,
                            forecast = forecast,
                            trimZeroPaise = trimZeroPaise
                        )
                    }
                }
            }

            // Category Spending Breakdown Donut Chart (first chart in Analytics)
            if (snapshot.categoryBreakdown.isNotEmpty()) {
                item(key = "category_donut_card") {
                    AnalyticsChartCard(
                        title = "Category Breakdown (Donut)",
                        subtitle = "Tap any slice or legend item to filter those transactions"
                    ) {
                        CategoryDonutChart(
                            categories = snapshot.categoryBreakdown,
                            totalExpensePaise = snapshot.totals.expensePaise,
                            maxLegendItems = 6,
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
                    PeriodType.MONTH -> "Daily Spending (Month · ${snapshot.totalPeriodDays}d)"
                    PeriodType.YEAR -> "Monthly Spending (${snapshot.periodRange.label})"
                    PeriodType.CUSTOM -> if (snapshot.totalPeriodDays <= 35) {
                        "Daily Spending (${snapshot.totalPeriodDays}d Range)"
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
                    subtitle = "Tap legend pills to toggle series or tap the chart to inspect values"
                ) {
                    IncomeExpenseLineChart(
                        points = snapshot.incomeVsExpenseSeries,
                        trimZeroPaise = trimZeroPaise
                    )
                }
            }

            // Cumulative Spending vs Budget Pace Chart
            if (snapshot.cumulativeSeries.isNotEmpty() && snapshot.totals.expensePaise > 0L) {
                item(key = "cumulative_pace_card") {
                    val hasBudget = snapshot.cumulativeSeries.any { it.targetPacePaise != null }
                    AnalyticsChartCard(
                        title = if (hasBudget) "Cumulative Spend vs Budget Pace" else "Cumulative Spending Trend",
                        subtitle = if (hasBudget) {
                            "Tap legend pills or timeline to compare actual spend against your budget target"
                        } else {
                            "Tap along the timeline to inspect running expense totals"
                        }
                    ) {
                        CumulativeSpendVsBudgetChart(
                            points = snapshot.cumulativeSeries,
                            trimZeroPaise = trimZeroPaise
                        )
                    }
                }
            }

            // Ranked Category Spending Bar Chart (with clickable legend pills)
            if (snapshot.categoryBreakdown.isNotEmpty()) {
                item(key = "category_bar_card") {
                    AnalyticsChartCard(
                        title = "Spending by Category (Bar Chart)",
                        subtitle = "Tap any bar or legend pill to reveal exact category value, share & count"
                    ) {
                        CategorySpendingBarChart(
                            categories = snapshot.categoryBreakdown,
                            trimZeroPaise = trimZeroPaise
                        )
                    }
                }
            }

            // Day-of-Week Spending Pattern Chart
            if (snapshot.dayOfWeekBreakdown.isNotEmpty() && snapshot.totals.expensePaise > 0L) {
                item(key = "dow_bar_card") {
                    AnalyticsChartCard(
                        title = "Day-of-Week Spending Pattern",
                        subtitle = "Tap Weekdays / Weekend legend or any bar for exact total & average"
                    ) {
                        DayOfWeekBarChart(
                            points = snapshot.dayOfWeekBreakdown,
                            trimZeroPaise = trimZeroPaise
                        )
                    }
                }
            }

            // Period-Adaptive Insights Grid (4 tailored 2-column rows)
            item(key = "insights_header") {
                val insightsTitle = when (state.periodType) {
                    PeriodType.WEEK -> "Weekly Insights"
                    PeriodType.MONTH -> "Monthly Insights"
                    PeriodType.YEAR -> "Yearly Insights (${snapshot.periodRange.label})"
                    PeriodType.CUSTOM -> "Custom Range Insights"
                }
                SectionHeader(title = insightsTitle)
            }

            val refMonth = snapshot.budgetForecast?.referenceMonth
            val refDays = snapshot.budgetForecast?.daysInMonth ?: snapshot.totalPeriodDays
            val refMonthShort = refMonth?.let { DateUtils.formatShortMonth(it.monthValue) } ?: "Month"

            // Row 1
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
                    if (state.periodType == PeriodType.YEAR) {
                        InsightMetricCard(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "Highest Spend Month",
                            value = snapshot.highestMonth?.let {
                                MoneyFormatter.formatInr(it.totalPaise, trimZeroPaise = trimZeroPaise)
                            } ?: "—",
                            detail = snapshot.highestMonth?.let {
                                DateUtils.formatMonthYear(it.yearMonth)
                            } ?: "No expenses",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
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
            }

            // Row 2
            item(key = "insights_row_2") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (state.periodType) {
                        PeriodType.WEEK -> {
                            InsightMetricCard(
                                icon = Icons.Rounded.Speed,
                                title = "Daily Average",
                                value = MoneyFormatter.formatInr(snapshot.averageDailySpendPaise, trimZeroPaise = trimZeroPaise),
                                detail = "Across ${snapshot.elapsedDays}/${snapshot.totalPeriodDays} days",
                                modifier = Modifier.weight(1f)
                            )
                            InsightMetricCard(
                                icon = Icons.Rounded.TrendingUp,
                                title = if (snapshot.isPeriodCompleted) "Week Total" else "Projected Week",
                                value = MoneyFormatter.formatInr(snapshot.projectedWeekSpendPaise, trimZeroPaise = trimZeroPaise),
                                detail = if (snapshot.isPeriodCompleted) "Full 7-day week" else "At current 7-day pace",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        PeriodType.YEAR -> {
                            InsightMetricCard(
                                icon = Icons.Rounded.CalendarMonth,
                                title = "Avg Active Month",
                                value = if (snapshot.activeMonthsInYear > 0) {
                                    MoneyFormatter.formatInr(snapshot.activeMonthAverageSpendPaise, trimZeroPaise = trimZeroPaise)
                                } else {
                                    "—"
                                },
                                detail = if (snapshot.activeMonthsInYear > 0) {
                                    "Across ${snapshot.activeMonthsInYear} active mo${if (snapshot.activeMonthsInYear == 1) "" else "s"}"
                                } else {
                                    "No spending months yet"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            InsightMetricCard(
                                icon = Icons.Rounded.TrendingUp,
                                title = if (snapshot.isPeriodCompleted) "Year Total" else "Projected Year",
                                value = formatTileInr(snapshot.projectedYearSpendPaise, trimZeroPaise),
                                detail = "${snapshot.daysInReferenceYear}-day year",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        PeriodType.MONTH, PeriodType.CUSTOM -> {
                            val dailyAvgDetail = if (snapshot.isPeriodCompleted) {
                                "Across ${snapshot.totalPeriodDays} day${if (snapshot.totalPeriodDays == 1) "" else "s"}"
                            } else {
                                "Across ${snapshot.elapsedDays}/${snapshot.totalPeriodDays} days"
                            }
                            val activeDayDetail = if (snapshot.activeSpendingDays > 0) {
                                "Across ${snapshot.activeSpendingDays} active day${if (snapshot.activeSpendingDays == 1) "" else "s"}"
                            } else {
                                "No spending days yet"
                            }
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
                }
            }

            // Row 3
            item(key = "insights_row_3") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (state.periodType) {
                        PeriodType.WEEK -> {
                            InsightMetricCard(
                                icon = Icons.Rounded.Today,
                                title = "Avg Per Spend Day",
                                value = if (snapshot.activeSpendingDays > 0) {
                                    MoneyFormatter.formatInr(snapshot.activeDayAverageSpendPaise, trimZeroPaise = trimZeroPaise)
                                } else {
                                    "—"
                                },
                                detail = if (snapshot.activeSpendingDays > 0) {
                                    "Across ${snapshot.activeSpendingDays} active day${if (snapshot.activeSpendingDays == 1) "" else "s"}"
                                } else {
                                    "No spending days yet"
                                },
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
                        PeriodType.YEAR -> {
                            InsightMetricCard(
                                icon = Icons.Rounded.Speed,
                                title = "Calendar Mo Avg",
                                value = MoneyFormatter.formatInr(snapshot.averageMonthlySpendPaise, trimZeroPaise = trimZeroPaise),
                                detail = "Across ${snapshot.elapsedMonthsInYear} elapsed mo${if (snapshot.elapsedMonthsInYear == 1) "" else "s"}",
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
                        PeriodType.MONTH -> {
                            val (monthlyTitle, monthlyDetail) = if (snapshot.isPeriodCompleted) {
                                "Month Total Spend" to "Full ${snapshot.totalPeriodDays}-day month"
                            } else {
                                "Projected Month" to "At pace (${snapshot.totalPeriodDays}-day $refMonthShort)"
                            }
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
                        PeriodType.CUSTOM -> {
                            InsightMetricCard(
                                icon = Icons.Rounded.CalendarMonth,
                                title = "Est. Month Pace",
                                value = MoneyFormatter.formatInr(snapshot.averageMonthlySpendPaise, trimZeroPaise = trimZeroPaise),
                                detail = "For $refDays-day $refMonthShort",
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
                }
            }

            // Row 4: Period-over-Period Comparison & Period-specific final card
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
                val annualBudget = snapshot.periodAnnualBudgetPaise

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

                    when {
                        state.periodType == PeriodType.WEEK -> {
                            InsightMetricCard(
                                icon = Icons.Rounded.CalendarMonth,
                                title = "Est. Month Pace",
                                value = MoneyFormatter.formatInr(snapshot.averageMonthlySpendPaise, trimZeroPaise = trimZeroPaise),
                                detail = "For $refDays-day $refMonthShort",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        state.periodType == PeriodType.MONTH && monthlyBudget != null -> {
                            val rawEffective = monthlyBudget + snapshot.totals.incomePaise
                            val remaining = rawEffective - snapshot.totals.expensePaise
                            val usedPct = if (rawEffective > 0L) {
                                (snapshot.totals.expensePaise.toDouble() / rawEffective.toDouble()) * 100.0
                            } else {
                                null
                            }
                            val displayValue = when {
                                usedPct != null -> AnalyticsCalculator.roundPercentOneDecimal(usedPct)
                                snapshot.totals.expensePaise > 0L -> "Over"
                                else -> "0%"
                            }
                            InsightMetricCard(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                title = "Budget Used",
                                value = displayValue,
                                detail = if (remaining >= 0L) {
                                    "${MoneyFormatter.formatInr(remaining, trimZeroPaise = true)} left"
                                } else {
                                    "Over by ${MoneyFormatter.formatInr(abs(remaining), trimZeroPaise = true)}"
                                },
                                valueColor = when {
                                    remaining < 0L || (usedPct ?: 0.0) > 100.0 -> semantic.expense
                                    (usedPct ?: 0.0) >= 80.0 -> semantic.warning
                                    else -> semantic.income
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        state.periodType == PeriodType.YEAR && annualBudget != null -> {
                            val rawEffective = annualBudget + snapshot.totals.incomePaise
                            val remaining = rawEffective - snapshot.totals.expensePaise
                            val usedPct = if (rawEffective > 0L) {
                                (snapshot.totals.expensePaise.toDouble() / rawEffective.toDouble()) * 100.0
                            } else {
                                null
                            }
                            val displayValue = when {
                                usedPct != null -> AnalyticsCalculator.roundPercentOneDecimal(usedPct)
                                snapshot.totals.expensePaise > 0L -> "Over"
                                else -> "0%"
                            }
                            val moSuffix = if (snapshot.budgetedMonthsInYear > 0) " (${snapshot.budgetedMonthsInYear}m)" else ""
                            InsightMetricCard(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                title = "Year Budget Used",
                                value = displayValue,
                                detail = if (remaining >= 0L) {
                                    "${MoneyFormatter.formatInr(remaining, trimZeroPaise = true)} left$moSuffix"
                                } else {
                                    "Over ${MoneyFormatter.formatInr(abs(remaining), trimZeroPaise = true)}$moSuffix"
                                },
                                valueColor = when {
                                    remaining < 0L || (usedPct ?: 0.0) > 100.0 -> semantic.expense
                                    (usedPct ?: 0.0) >= 80.0 -> semantic.warning
                                    else -> semantic.income
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        else -> {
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
            }

            // Clickable Payment Method Breakdown Card (when enabled for mode)
            if (state.activeMode.enablePaymentMethods && snapshot.paymentMethodBreakdown.isNotEmpty()) {
                item(key = "payment_methods") {
                    PaymentMethodBreakdownCard(
                        items = snapshot.paymentMethodBreakdown,
                        trimZeroPaise = trimZeroPaise,
                        onMethodClick = { summary -> selectedPaymentSummary = summary }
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

    // Payment Method Transactions Drilldown Sheet
    val activeSummary = selectedPaymentSummary
    if (activeSummary != null && snapshot != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedPaymentSummary = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("payment_method_transactions_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                // Sheet Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeSummary.paymentMethod.label} Expenses",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${snapshot.periodRange.label} · ${activeSummary.transactionCount} expense${if (activeSummary.transactionCount == 1) "" else "s"} (${AnalyticsCalculator.roundPercentOneDecimal(activeSummary.percentage)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.expense.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = MoneyFormatter.formatInr(activeSummary.totalPaise, trimZeroPaise = trimZeroPaise),
                            style = SpendWiseTextStyles.AmountRow,
                            color = semantic.expense,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .testTag("payment_method_tx_list")
                ) {
                    items(activeSummary.transactions, key = { it.id }) { tx ->
                        TransactionRowItem(
                            transaction = tx,
                            category = state.categoriesById[tx.categoryId],
                            dateFormat = state.settings.dateFormat,
                            showDate = true,
                            onClick = {
                                selectedPaymentSummary = null
                                onTransactionClick(tx.id)
                            },
                            modifier = Modifier.testTag("payment_method_tx_item_${tx.id}")
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val method = activeSummary.paymentMethod
                        selectedPaymentSummary = null
                        onPaymentMethodDrilldown(
                            method,
                            snapshot.periodRange.startMillis,
                            snapshot.periodRange.endExclusiveMillis
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("payment_method_filter_transactions_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = null,
                        tint = semantic.iconAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Filter in Transactions")
                }
            }
        }
    }

    detailPayload?.let { MetricDetailBottomSheet(payload = it, onDismiss = { detailPayload = null }) }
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
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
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
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val semantic = SpendWiseThemeExtras.colors
    var showLocalDetail by remember { mutableStateOf(false) }
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable {
                if (onClick != null) onClick() else showLocalDetail = true
            },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = semantic.iconAccent,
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
    if (showLocalDetail) {
        MetricDetailBottomSheet(
            payload = MetricDetailPayload(
                title = title,
                highlightValue = value,
                subtitle = detail,
                highlightColor = valueColor
            ),
            onDismiss = { showLocalDetail = false }
        )
    }
}
