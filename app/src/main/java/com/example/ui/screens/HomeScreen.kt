package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.BudgetProgress
import com.example.domain.analytics.PeriodComparison
import com.example.domain.analytics.PeriodTotals
import com.example.domain.model.PeriodType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.PeriodSwitcherBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.HomeUiState
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun HomeScreen(
    state: HomeUiState,
    onPeriodTypeChange: (PeriodType) -> Unit,
    onShiftPeriod: (Long) -> Unit,
    onResetPeriod: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenBudgets: () -> Unit,
    onCategoryDrilldown: (Long, Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val analytics = state.analytics
    val periodLabel = analytics?.periodRange?.label ?: ""
    val todayLabel = DateUtils.formatLocalDate(LocalDate.now(), state.settings.dateFormat)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SpendWise",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = todayLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "INR ₹",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        item(key = "period_switcher") {
            PeriodSwitcherBar(
                selectedType = state.periodType,
                periodLabel = periodLabel,
                onTypeSelected = onPeriodTypeChange,
                onPrevious = { onShiftPeriod(-1L) },
                onNext = { onShiftPeriod(1L) },
                onResetToday = onResetPeriod
            )
        }

        if (analytics != null) {
            item(key = "hero_summary") {
                HeroSummaryCard(
                    periodType = state.periodType,
                    totals = analytics.totals,
                    comparison = analytics.comparison
                )
            }
        }

        item(key = "quick_metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TodaySpendCard(
                    todaySpendPaise = state.todaySpendPaise,
                    modifier = Modifier.weight(1f)
                )
                MonthlyBudgetSummaryCard(
                    budgetProgress = state.overallMonthlyBudget,
                    onClick = onOpenBudgets,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.totalTransactionCount == 0) {
            item(key = "empty_ledger") {
                EmptyLedgerCard(
                    title = "Your personal ledger is ready",
                    subtitle = "Record your first expense or income to unlock real-time insights, monthly budgets, and spending trends — stored privately on your phone.",
                    actionLabel = "Add first transaction",
                    onAction = onAddTransactionClick
                )
            }
        } else {
            item(key = "top_categories") {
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
                        SectionHeader(title = "Top Spending Categories")
                        Spacer(modifier = Modifier.height(14.dp))
                        val breakdown = analytics?.categoryBreakdown.orEmpty()
                        if (breakdown.isEmpty()) {
                            Text(
                                text = "No expenses recorded in $periodLabel.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            CategoryDonutChart(
                                categories = breakdown,
                                totalExpensePaise = analytics?.totals?.expensePaise ?: 0L,
                                maxLegendItems = 5,
                                chartSize = 168.dp,
                                onCategoryClick = { catId ->
                                    val range = analytics?.periodRange ?: return@CategoryDonutChart
                                    onCategoryDrilldown(catId, range.startMillis, range.endExclusiveMillis)
                                }
                            )
                        }
                    }
                }
            }

            item(key = "recent_transactions") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(
                            title = "Recent Transactions",
                            actionLabel = "See all",
                            onActionClick = onSeeAllTransactions,
                            modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 6.dp)
                        )
                        state.recentTransactions.forEachIndexed { idx, tx ->
                            TransactionRowItem(
                                transaction = tx,
                                category = state.categoriesById[tx.categoryId],
                                dateFormat = state.settings.dateFormat,
                                showDate = true,
                                onClick = { onTransactionClick(tx.id) },
                                modifier = Modifier.testTag("home_recent_tx_${tx.id}")
                            )
                            if (idx < state.recentTransactions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    periodType: PeriodType,
    totals: PeriodTotals,
    comparison: PeriodComparison
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF0A4736),
            Color(0xFF0E624A),
            Color(0xFF14765A)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
            .testTag("home_hero_summary_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net Savings",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.78f)
                )
                totals.savingsPercentage?.let { pct ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${AnalyticsCalculator.roundPercentOneDecimal(pct)} saved",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = MoneyFormatter.formatInr(totals.savingsPaise),
                style = SpendWiseTextStyles.AmountHero,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("home_savings_amount")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.11f))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF34D399).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Income",
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Income",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = MoneyFormatter.formatInr(totals.incomePaise),
                        style = SpendWiseTextStyles.AmountCard,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_income_amount")
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF87171).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Expenses",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Expenses",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = MoneyFormatter.formatInr(totals.expensePaise),
                        style = SpendWiseTextStyles.AmountCard,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_expense_amount")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val prevLabel = when (periodType) {
                PeriodType.WEEK -> "last week"
                PeriodType.MONTH -> "last month"
                PeriodType.YEAR -> "last year"
            }
            ComparisonRow(comparison = comparison, previousLabel = prevLabel)
        }
    }
}

@Composable
private fun ComparisonRow(
    comparison: PeriodComparison,
    previousLabel: String
) {
    val isUp = comparison.deltaPaise > 0L
    val isDown = comparison.deltaPaise < 0L
    val icon = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown
    val tint = when {
        isUp -> Color(0xFFFCD34D)
        isDown -> Color(0xFF6EE7B7)
        else -> Color.White.copy(alpha = 0.78f)
    }

    val text = when {
        comparison.currentExpensePaise == 0L && comparison.previousExpensePaise == 0L ->
            "No expenses yet compared to $previousLabel"
        comparison.previousExpensePaise == 0L ->
            "Up ${MoneyFormatter.formatInr(comparison.currentExpensePaise, trimZeroPaise = true)} vs ₹0 in $previousLabel"
        comparison.deltaPaise == 0L ->
            "Same spending as $previousLabel"
        else -> {
            val dir = if (isUp) "more" else "less"
            val absAmt = MoneyFormatter.formatInr(abs(comparison.deltaPaise), trimZeroPaise = true)
            val pctStr = comparison.percentageChange?.let {
                " (${AnalyticsCalculator.roundPercentOneDecimal(abs(it))})"
            } ?: ""
            "$absAmt$pctStr $dir than $previousLabel"
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnimatedVisibility(visible = isUp || isDown) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.88f)
        )
    }
}

@Composable
private fun TodaySpendCard(
    todaySpendPaise: Long,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.testTag("home_today_spend_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Today's Spend",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = MoneyFormatter.formatInr(todaySpendPaise),
                style = SpendWiseTextStyles.AmountCard,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Local day total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonthlyBudgetSummaryCard(
    budgetProgress: BudgetProgress?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("home_budget_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = when (budgetProgress?.alertState) {
                        BudgetAlertState.EXCEEDED -> semantic.expense
                        BudgetAlertState.WARNING -> semantic.warning
                        else -> MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Monthly Budget",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (budgetProgress == null) {
                Text(
                    text = "Not set",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap to set limit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                val barColor = when (budgetProgress.alertState) {
                    BudgetAlertState.EXCEEDED -> semantic.expense
                    BudgetAlertState.WARNING -> semantic.warning
                    BudgetAlertState.NORMAL -> semantic.income
                }
                val isOver = budgetProgress.remainingPaise < 0L
                Text(
                    text = if (isOver) {
                        "-${MoneyFormatter.formatInr(abs(budgetProgress.remainingPaise), trimZeroPaise = true)}"
                    } else {
                        MoneyFormatter.formatInr(budgetProgress.remainingPaise, trimZeroPaise = true)
                    },
                    style = SpendWiseTextStyles.AmountCard,
                    color = if (isOver) semantic.expense else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (budgetProgress.percentageUsed / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}
