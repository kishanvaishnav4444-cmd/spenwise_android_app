package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.BudgetProgress
import com.example.domain.analytics.PeriodComparison
import com.example.domain.analytics.PeriodTotals
import com.example.domain.analytics.StockPortfolioSnapshot
import com.example.domain.model.AppModeKind
import com.example.domain.model.BalanceHealth
import com.example.domain.model.BalanceStatus
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DetailBreakdownRow
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.MetricDetailBottomSheet
import com.example.ui.components.MetricDetailPayload
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpendWiseLogoBadge
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.HomeUiState
import java.time.LocalDate
import kotlin.math.abs

private const val MASKED_INR = "₹ ••••••"

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenModeSwitcher: () -> Unit,
    onToggleHideBalances: (Boolean) -> Unit,
    onAddTransactionClick: () -> Unit,
    onAddStockClick: () -> Unit = {},
    onTransactionClick: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenBudgets: () -> Unit,
    onCategoryDrilldown: (Long, Long, Long) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val analytics = state.analytics
    val periodLabel = analytics?.periodRange?.label ?: ""
    val today = LocalDate.now()
    val todayLabel = DateUtils.formatLocalDate(today, state.settings.dateFormat)
    val hideBalances = state.settings.hideBalances
    val trimDecimals = !state.settings.showDecimals
    val mode = state.activeMode
    val semantic = SpendWiseThemeExtras.colors
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }

    fun fmtHome(paise: Long, plus: Boolean = false): String =
        if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(paise, showPlusSign = plus, trimZeroPaise = trimDecimals)

    val layoutDirection = LocalLayoutDirection.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(
            start = 16.dp + horizontalSafe.calculateStartPadding(layoutDirection),
            end = 16.dp + horizontalSafe.calculateEndPadding(layoutDirection),
            top = statusBarTop + 12.dp,
            bottom = bottomContentPadding + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SpendWiseLogoBadge(
                        size = 42.dp,
                        cornerRadius = 13.dp,
                        borderWidth = 1.5.dp,
                        shadowElevation = 3.dp
                    )
                    Column {
                        Text(
                            text = if (mode.kind == AppModeKind.PERSONAL) "SpendWise" else mode.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$todayLabel · $periodLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onToggleHideBalances(!hideBalances) },
                        modifier = Modifier.testTag("home_privacy_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (hideBalances) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                            tint = SpendWiseThemeExtras.colors.iconAccent
                        )
                    }
                    ModeSwitcherPillButton(
                        activeMode = mode,
                        onClick = onOpenModeSwitcher
                    )
                }
            }
        }

        if (analytics != null) {
            item(key = "hero_summary") {
                HeroSummaryCard(
                    totals = analytics.totals,
                    comparison = analytics.comparison,
                    balanceHealth = state.balanceHealth,
                    todaySpendPaise = state.todaySpendPaise,
                    overallMonthlyBudget = state.overallMonthlyBudget,
                    showBudgetControls = mode.enableBudgets,
                    showLowMoneyBadges = mode.enableLowMoneyAlerts,
                    hideBalances = hideBalances,
                    trimDecimals = trimDecimals,
                    onOpenBudgets = onOpenBudgets,
                    onHeroClick = {
                        val bh = state.balanceHealth
                        detailPayload = MetricDetailPayload(
                            title = if (bh.hasMonthlyBudget) "Remaining Monthly Budget" else "Monthly Balance",
                            highlightValue = fmtHome(bh.availableBalancePaise),
                            subtitle = "$periodLabel · Live formula breakdown",
                            formula = if (bh.hasMonthlyBudget) "Budget + Month Income − Month Expenses" else "Month Income − Month Expenses",
                            rows = listOf(
                                DetailBreakdownRow("Monthly Budget", fmtHome(bh.monthlyBudgetPaise)),
                                DetailBreakdownRow("Month Income Added", fmtHome(bh.totalIncomePaise, plus = true), valueColor = semantic.income),
                                DetailBreakdownRow("Month Expenses", fmtHome(bh.totalExpensePaise), valueColor = semantic.expense),
                                DetailBreakdownRow("Today's Spend", fmtHome(state.todaySpendPaise)),
                                DetailBreakdownRow("Daily Average", fmtHome(analytics.averageDailySpendPaise), subtitle = "Across ${analytics.elapsedDays}/${analytics.totalPeriodDays} days"),
                                DetailBreakdownRow(
                                    label = "Status",
                                    value = bh.status.name.lowercase().replaceFirstChar { it.uppercase() },
                                    subtitle = "Low money threshold: ${fmtHome(bh.lowBalanceThresholdPaise)}",
                                    onClick = if (mode.enableBudgets) onOpenBudgets else null
                                )
                            )
                        )
                    },
                    onIncomeClick = {
                        val incomeTxs = state.recentTransactions.filter { it.type == TransactionType.INCOME }
                        detailPayload = MetricDetailPayload(
                            title = "Month Income ($periodLabel)",
                            highlightValue = fmtHome(analytics.totals.incomePaise, plus = true),
                            subtitle = "Total income recorded this month",
                            highlightColor = semantic.income,
                            rows = if (incomeTxs.isEmpty()) {
                                listOf(DetailBreakdownRow("View all transactions", "Open Ledger", onClick = onSeeAllTransactions))
                            } else {
                                incomeTxs.map { tx ->
                                    DetailBreakdownRow(
                                        label = tx.displayTitle.ifBlank { state.categoriesById[tx.categoryId]?.name ?: "Income" },
                                        value = fmtHome(tx.amountPaise, plus = true),
                                        subtitle = DateUtils.formatDate(tx.timestampMillis, state.settings.dateFormat),
                                        valueColor = semantic.income,
                                        onClick = { onTransactionClick(tx.id) }
                                    )
                                }
                            }
                        )
                    },
                    onExpenseClick = {
                        val expTxs = state.recentTransactions.filter { it.type == TransactionType.EXPENSE }
                        detailPayload = MetricDetailPayload(
                            title = "Month Expenses ($periodLabel)",
                            highlightValue = fmtHome(analytics.totals.expensePaise),
                            subtitle = "${analytics.expenseTransactionCount} expense${if (analytics.expenseTransactionCount == 1) "" else "s"} this month",
                            highlightColor = semantic.expense,
                            rows = if (expTxs.isEmpty()) {
                                listOf(DetailBreakdownRow("View all transactions", "Open Ledger", onClick = onSeeAllTransactions))
                            } else {
                                expTxs.map { tx ->
                                    DetailBreakdownRow(
                                        label = tx.displayTitle.ifBlank { state.categoriesById[tx.categoryId]?.name ?: "Expense" },
                                        value = fmtHome(tx.amountPaise),
                                        subtitle = DateUtils.formatDate(tx.timestampMillis, state.settings.dateFormat),
                                        valueColor = semantic.expense,
                                        onClick = { onTransactionClick(tx.id) }
                                    )
                                }
                            }
                        )
                    },
                    onTodayClick = {
                        val todayStart = DateUtils.startOfDayMillis(today)
                        val todayEnd = DateUtils.endOfDayExclusiveMillis(today)
                        val todayTxs = state.recentTransactions.filter { it.timestampMillis in todayStart until todayEnd }
                        detailPayload = MetricDetailPayload(
                            title = "Today's Activity ($todayLabel)",
                            highlightValue = fmtHome(state.todaySpendPaise),
                            subtitle = "Total spent today",
                            rows = if (todayTxs.isEmpty()) {
                                listOf(DetailBreakdownRow("No recent entries today", "Open Ledger", onClick = onSeeAllTransactions))
                            } else {
                                todayTxs.map { tx ->
                                    DetailBreakdownRow(
                                        label = tx.displayTitle.ifBlank { state.categoriesById[tx.categoryId]?.name ?: tx.type.name },
                                        value = fmtHome(tx.amountPaise),
                                        subtitle = DateUtils.formatTime(tx.timestampMillis),
                                        valueColor = if (tx.type == TransactionType.INCOME) semantic.income else semantic.expense,
                                        onClick = { onTransactionClick(tx.id) }
                                    )
                                }
                            }
                        )
                    }
                )
            }
        }

        // Hybrid Custom Mode Investment Snapshot Card
        if (mode.enableInvestments && state.stockSummary != null) {
            item(key = "hybrid_investments_card") {
                val stockSnap = state.stockSummary
                HybridInvestmentsCard(
                    summary = stockSnap,
                    hideBalances = hideBalances,
                    trimDecimals = trimDecimals,
                    onAddStockClick = onAddStockClick,
                    onCardClick = {
                        detailPayload = MetricDetailPayload(
                            title = "Investments Snapshot",
                            highlightValue = fmtHome(stockSnap.currentPortfolioValuePaise),
                            subtitle = "${stockSnap.holdings.size} holding(s) · ${stockSnap.totalTradeCount} trade(s)",
                            rows = listOf(
                                DetailBreakdownRow("Total Invested", fmtHome(stockSnap.totalInvestedAllTimePaise)),
                                DetailBreakdownRow("Total Profit", fmtHome(stockSnap.totalProfitPaise, plus = true), valueColor = semantic.income),
                                DetailBreakdownRow("Total Loss", fmtHome(stockSnap.totalLossPaise), valueColor = semantic.expense),
                                DetailBreakdownRow("Net P&L", fmtHome(stockSnap.netPnlPaise, plus = stockSnap.netPnlPaise >= 0L), valueColor = if (stockSnap.netPnlPaise >= 0L) semantic.income else semantic.expense)
                            )
                        )
                    }
                )
            }
        }

        // Low / Exceeded Budgets Watch Card
        if (mode.enableBudgets && state.lowOrExceededBudgets.isNotEmpty()) {
            item(key = "low_budgets_watch") {
                LowBudgetsAlertCard(
                    alerts = state.lowOrExceededBudgets,
                    hideBalances = hideBalances,
                    trimDecimals = trimDecimals,
                    onOpenBudgets = onOpenBudgets
                )
            }
        }

        // Low Money / Insufficient Money Indicator Banner (Monthly Budget + Income - Expenses)
        if (mode.enableLowMoneyAlerts &&
            state.settings.warnOnInsufficientBalance &&
            (state.balanceHealth.status == BalanceStatus.LOW || state.balanceHealth.status == BalanceStatus.INSUFFICIENT)
        ) {
            item(key = "balance_alert_banner") {
                BalanceHealthAlertCard(
                    health = state.balanceHealth,
                    showBudgetButton = mode.enableBudgets,
                    hideBalances = hideBalances,
                    trimDecimals = trimDecimals,
                    onOpenBudgets = onOpenBudgets
                )
            }
        }

        if (state.totalTransactionCount == 0) {
            item(key = "empty_ledger") {
                EmptyLedgerCard(
                    title = "Your ${mode.name.lowercase()} ledger is ready",
                    subtitle = "Record your first expense or income in ${mode.name} mode to unlock real-time insights, budgets, and spending trends — stored privately on your phone.",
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        SectionHeader(title = "Top Spending Categories ($periodLabel)")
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
                val displayedTxs = state.recentTransactions
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(
                            title = "Recent Transactions",
                            actionLabel = "See all",
                            onActionClick = onSeeAllTransactions,
                            modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 6.dp)
                        )
                        if (displayedTxs.isEmpty()) {
                            Text(
                                text = "No transactions recorded yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                            )
                        } else {
                            displayedTxs.forEachIndexed { idx, tx ->
                                TransactionRowItem(
                                    transaction = tx,
                                    category = state.categoriesById[tx.categoryId],
                                    dateFormat = state.settings.dateFormat,
                                    showDate = true,
                                    onClick = { onTransactionClick(tx.id) },
                                    modifier = Modifier.testTag("home_recent_tx_${tx.id}")
                                )
                                if (idx < displayedTxs.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }

    detailPayload?.let { MetricDetailBottomSheet(payload = it, onDismiss = { detailPayload = null }) }
}

@Composable
private fun HybridInvestmentsCard(
    summary: StockPortfolioSnapshot,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onAddStockClick: () -> Unit,
    onCardClick: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onCardClick)
            .testTag("hybrid_investments_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Investments Snapshot",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FilledTonalButton(
                    onClick = onAddStockClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Trade", style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(summary.totalInvestedAllTimePaise, trimZeroPaise = trimDecimals),
                            style = SpendWiseTextStyles.AmountSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Net P&L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val isGain = summary.netPnlPaise >= 0L
                        Text(
                            text = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(summary.netPnlPaise, showPlusSign = isGain, trimZeroPaise = trimDecimals),
                            style = SpendWiseTextStyles.AmountSmall,
                            color = if (isGain) semantic.income else semantic.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LowBudgetsAlertCard(
    alerts: List<BudgetProgress>,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onOpenBudgets: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val hasExceeded = alerts.any { it.alertState == BudgetAlertState.EXCEEDED }
    val headerTint = if (hasExceeded) semantic.expense else semantic.warning
    val containerBg = if (hasExceeded) semantic.expenseContainer else semantic.warningContainer

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenBudgets)
            .testTag("home_low_budgets_alert_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        border = BorderStroke(1.dp, headerTint.copy(alpha = 0.38f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (hasExceeded) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = headerTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (hasExceeded) "Budgets Reached Limit" else "Budgets Running Low",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = headerTint
                    )
                }
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = headerTint
                )
            }

            alerts.forEach { progress ->
                val isOver = progress.alertState == BudgetAlertState.EXCEEDED
                val barColor = if (isOver) semantic.expense else semantic.warning
                val title = progress.category?.name ?: "Overall Monthly Budget"
                val pctText = AnalyticsCalculator.roundPercentOneDecimal(progress.percentageUsed)
                val statusDetail = if (hideBalances) {
                    "$pctText used"
                } else if (isOver) {
                    "Over by ${MoneyFormatter.formatInr(abs(progress.remainingPaise), trimZeroPaise = trimDecimals)}"
                } else {
                    "${MoneyFormatter.formatInr(progress.remainingPaise, trimZeroPaise = trimDecimals)} left"
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (progress.category != null) {
                                    CategoryBadge(
                                        iconKey = progress.category.iconKey,
                                        colorArgb = progress.category.colorArgb,
                                        size = 34.dp,
                                        iconSize = 18.dp
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(barColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = barColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = statusDetail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = barColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = barColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = pctText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (progress.percentageUsed / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceHealthAlertCard(
    health: BalanceHealth,
    showBudgetButton: Boolean,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onOpenBudgets: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val isInsufficient = health.status == BalanceStatus.INSUFFICIENT
    val bgColor = if (isInsufficient) semantic.expenseContainer else semantic.warningContainer
    val fgColor = if (isInsufficient) semantic.expense else semantic.warning

    val title = if (isInsufficient) {
        if (health.hasMonthlyBudget) "Monthly Budget Exhausted" else "Insufficient Monthly Balance"
    } else {
        "Low Money Indicator"
    }
    val availText = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(health.availableBalancePaise, trimZeroPaise = trimDecimals)
    val thresholdText = MoneyFormatter.formatInr(health.lowBalanceThresholdPaise, trimZeroPaise = true)

    val message = if (isInsufficient) {
        if (health.availableBalancePaise < 0L) {
            val overAmt = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(abs(health.availableBalancePaise), trimZeroPaise = trimDecimals)
            if (health.hasMonthlyBudget) {
                "Your spending this month exceeds your monthly budget by $overAmt. Adjust your budget in Budgets or add income."
            } else {
                "Your expenses exceed recorded funds by $overAmt. Set your monthly budget in Budgets."
            }
        } else {
            "Your remaining monthly budget has reached ₹0. Adjust your budget in Budgets before adding more expenses."
        }
    } else {
        "Remaining monthly budget is $availText — at or below your $thresholdText low-money threshold."
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (showBudgetButton) Modifier.clickable(onClick = onOpenBudgets) else Modifier)
            .testTag(if (isInsufficient) "home_insufficient_money_card" else "home_low_money_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isInsufficient) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = fgColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (showBudgetButton) {
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onOpenBudgets,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("balance_alert_open_budgets_button")
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (health.hasMonthlyBudget) "Open Budgets" else "Set Monthly Budget")
                }
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    totals: PeriodTotals,
    comparison: PeriodComparison,
    balanceHealth: BalanceHealth,
    todaySpendPaise: Long,
    overallMonthlyBudget: BudgetProgress?,
    showBudgetControls: Boolean,
    showLowMoneyBadges: Boolean,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onOpenBudgets: () -> Unit,
    onHeroClick: () -> Unit,
    onIncomeClick: () -> Unit,
    onExpenseClick: () -> Unit,
    onTodayClick: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val gradient = Brush.linearGradient(
        colors = listOf(
            semantic.heroGradientStart,
            semantic.heroGradientMid,
            semantic.heroGradientEnd
        )
    )

    val heroTitle = if (balanceHealth.hasMonthlyBudget) "Remaining Monthly Budget" else "Monthly Balance"
    val heroAmountPaise = balanceHealth.availableBalancePaise
    val subtitleText = when {
        hideBalances -> "Monthly budget summary hidden in privacy mode"
        balanceHealth.hasMonthlyBudget && balanceHealth.totalIncomePaise > 0L -> {
            val bText = MoneyFormatter.formatInr(balanceHealth.monthlyBudgetPaise, trimZeroPaise = trimDecimals)
            val iText = MoneyFormatter.formatInr(balanceHealth.totalIncomePaise, trimZeroPaise = trimDecimals)
            val eText = MoneyFormatter.formatInr(balanceHealth.totalExpensePaise, trimZeroPaise = trimDecimals)
            "Budget $bText + Income $iText − Spent $eText"
        }
        balanceHealth.hasMonthlyBudget -> {
            val bText = MoneyFormatter.formatInr(balanceHealth.monthlyBudgetPaise, trimZeroPaise = trimDecimals)
            val eText = MoneyFormatter.formatInr(balanceHealth.totalExpensePaise, trimZeroPaise = trimDecimals)
            "Budget $bText · Spent this month: $eText"
        }
        else -> if (showBudgetControls) "Set your monthly budget in Budgets to track remaining funds" else "Current month income minus expenses"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(gradient)
            .clickable(onClick = onHeroClick)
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
                    text = heroTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showLowMoneyBadges &&
                        (balanceHealth.status == BalanceStatus.LOW || balanceHealth.status == BalanceStatus.INSUFFICIENT)
                    ) {
                        val pillBg = if (balanceHealth.status == BalanceStatus.INSUFFICIENT) {
                            Color(0xFFEF4444).copy(alpha = 0.34f)
                        } else {
                            Color(0xFFF59E0B).copy(alpha = 0.34f)
                        }
                        val pillText = if (balanceHealth.status == BalanceStatus.INSUFFICIENT) {
                            if (balanceHealth.availableBalancePaise < 0L) "Over Budget" else "Exhausted"
                        } else {
                            "Low Money"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pillBg
                        ) {
                            Text(
                                text = pillText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (showBudgetControls) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.20f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenBudgets)
                                .testTag("home_budget_action_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (balanceHealth.hasMonthlyBudget) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (balanceHealth.hasMonthlyBudget) "Edit Budget" else "Set Budget",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(heroAmountPaise, trimZeroPaise = trimDecimals),
                style = SpendWiseTextStyles.AmountHero,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("home_savings_amount")
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.84f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // This Month Income & Expenses glass panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onIncomeClick)
                        .padding(4.dp)
                ) {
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
                            text = "Month Income",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(totals.incomePaise, trimZeroPaise = trimDecimals),
                        style = SpendWiseTextStyles.AmountCard,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_income_amount")
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onExpenseClick)
                        .padding(4.dp)
                ) {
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
                            text = "Month Expenses",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals),
                        style = SpendWiseTextStyles.AmountCard,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_expense_amount")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact inline strip for Today's Spend & Monthly Budget Remaining
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.16f))
                    .clickable(onClick = onTodayClick)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Today: ${if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(todaySpendPaise, trimZeroPaise = true)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }

                if (showBudgetControls) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = when (overallMonthlyBudget?.alertState) {
                                BudgetAlertState.EXCEEDED -> Color(0xFFFCA5A5)
                                BudgetAlertState.WARNING -> Color(0xFFFDE68A)
                                else -> Color(0xFF6EE7B7)
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        val budgetLabel = when {
                            overallMonthlyBudget == null -> "Set Budget"
                            hideBalances -> "Budget: $MASKED_INR"
                            overallMonthlyBudget.remainingPaise < 0L ->
                                "Over ${MoneyFormatter.formatInr(abs(overallMonthlyBudget.remainingPaise), trimZeroPaise = true)}"
                            else ->
                                "Left ${MoneyFormatter.formatInr(overallMonthlyBudget.remainingPaise, trimZeroPaise = true)}"
                        }
                        Text(
                            text = budgetLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                } else {
                    val compIcon = if (comparison.deltaPaise <= 0L) {
                        Icons.AutoMirrored.Rounded.TrendingDown
                    } else {
                        Icons.AutoMirrored.Rounded.TrendingUp
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = compIcon,
                            contentDescription = null,
                            tint = if (comparison.deltaPaise <= 0L) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                            modifier = Modifier.size(15.dp)
                        )
                        val compText = when {
                            comparison.deltaPaise == 0L -> "Even vs last mo"
                            comparison.deltaPaise < 0L -> "${MoneyFormatter.formatCompactInr(abs(comparison.deltaPaise))} less"
                            else -> "+${MoneyFormatter.formatCompactInr(comparison.deltaPaise)} more"
                        }
                        Text(
                            text = compText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
