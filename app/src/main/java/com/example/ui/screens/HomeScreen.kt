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
import com.example.domain.analytics.AnalyticsSnapshot
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.BudgetProgress
import com.example.domain.analytics.PeriodComparison
import com.example.domain.analytics.PeriodTotals
import com.example.domain.model.BalanceHealth
import com.example.domain.model.BalanceStatus
import com.example.domain.model.PeriodType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CustomDateRangeDialog
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.PeriodSwitcherBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpendWiseLogoBadge
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.HomeUiState
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private const val MASKED_INR = "₹ ••••••"

@Composable
fun HomeScreen(
    state: HomeUiState,
    onPeriodTypeChange: (PeriodType) -> Unit,
    onCustomDateRangeSelected: (LocalDate, LocalDate) -> Unit,
    onShiftPeriod: (Long) -> Unit,
    onResetPeriod: () -> Unit,
    onToggleHideBalances: (Boolean) -> Unit,
    onAddTransactionClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onSeeRangeInTransactions: (Long, Long) -> Unit,
    onOpenBudgets: () -> Unit,
    onCategoryDrilldown: (Long, Long, Long) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val analytics = state.analytics
    val periodLabel = analytics?.periodRange?.label ?: ""
    val todayLabel = DateUtils.formatLocalDate(LocalDate.now(), state.settings.dateFormat)
    val hideBalances = state.settings.hideBalances
    val trimDecimals = !state.settings.showDecimals
    var showCustomRangeDialog by remember { mutableStateOf(false) }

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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SpendWiseLogoBadge(
                        size = 42.dp,
                        cornerRadius = 13.dp,
                        borderWidth = 1.5.dp,
                        shadowElevation = 3.dp
                    )
                    Column {
                        Text(
                            text = "SpendWise",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = todayLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
        }

        item(key = "period_switcher") {
            PeriodSwitcherBar(
                selectedType = state.periodType,
                periodLabel = periodLabel,
                onTypeSelected = onPeriodTypeChange,
                onPrevious = { onShiftPeriod(-1L) },
                onNext = { onShiftPeriod(1L) },
                onResetToday = onResetPeriod,
                onOpenCustomRange = { showCustomRangeDialog = true }
            )
        }

        if (analytics != null) {
            item(key = "hero_summary") {
                HeroSummaryCard(
                    periodType = state.periodType,
                    analytics = analytics,
                    totals = analytics.totals,
                    comparison = analytics.comparison,
                    balanceHealth = state.balanceHealth,
                    todaySpendPaise = state.todaySpendPaise,
                    overallMonthlyBudget = state.overallMonthlyBudget,
                    hideBalances = hideBalances,
                    trimDecimals = trimDecimals,
                    onOpenBudgets = onOpenBudgets
                )
            }
        }

        // Low / Exceeded Budgets Watch Card
        if (state.lowOrExceededBudgets.isNotEmpty()) {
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
        if (state.settings.warnOnInsufficientBalance &&
            (state.balanceHealth.status == BalanceStatus.LOW || state.balanceHealth.status == BalanceStatus.INSUFFICIENT)
        ) {
            item(key = "balance_alert_banner") {
                BalanceHealthAlertCard(
                    health = state.balanceHealth,
                    hideBalances = hideBalances,
                    trimDecimals = trimDecimals,
                    onOpenBudgets = onOpenBudgets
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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

            item(key = "recent_or_range_transactions") {
                val isCustom = state.periodType == PeriodType.CUSTOM
                val displayedTxs = if (isCustom) state.periodTransactions else state.recentTransactions
                val headerTitle = if (isCustom) "Transactions in Range" else "Recent Transactions"

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(
                            title = headerTitle,
                            actionLabel = if (isCustom) "Open in Ledger" else "See all",
                            onActionClick = {
                                if (isCustom && analytics != null) {
                                    onSeeRangeInTransactions(
                                        analytics.periodRange.startMillis,
                                        analytics.periodRange.endExclusiveMillis
                                    )
                                } else {
                                    onSeeAllTransactions()
                                }
                            },
                            modifier = Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 6.dp)
                        )
                        if (displayedTxs.isEmpty()) {
                            Text(
                                text = "No transactions recorded in $periodLabel.",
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
            .clickable(onClick = onOpenBudgets)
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

@Composable
private fun HeroSummaryCard(
    periodType: PeriodType,
    analytics: AnalyticsSnapshot,
    totals: PeriodTotals,
    comparison: PeriodComparison,
    balanceHealth: BalanceHealth,
    todaySpendPaise: Long,
    overallMonthlyBudget: BudgetProgress?,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onOpenBudgets: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val gradient = Brush.linearGradient(
        colors = listOf(
            semantic.heroGradientStart,
            semantic.heroGradientMid,
            semantic.heroGradientEnd
        )
    )

    val currentYm = YearMonth.now()
    val viewingDifferentMonth = periodType == PeriodType.MONTH &&
        YearMonth.from(analytics.periodRange.startDate) != currentYm

    val heroTitle: String
    val heroAmountPaise: Long
    val subtitleText: String

    when {
        periodType == PeriodType.YEAR -> {
            val yearLabel = analytics.periodRange.label
            val annualBudget = analytics.periodAnnualBudgetPaise
            if (annualBudget != null) {
                heroTitle = "Remaining Annual Budget ($yearLabel)"
                heroAmountPaise = annualBudget + totals.incomePaise - totals.expensePaise
                subtitleText = when {
                    hideBalances -> "Annual summary hidden in privacy mode"
                    totals.incomePaise > 0L -> {
                        val bText = MoneyFormatter.formatInr(annualBudget, trimZeroPaise = trimDecimals)
                        val iText = MoneyFormatter.formatInr(totals.incomePaise, trimZeroPaise = trimDecimals)
                        val eText = MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals)
                        "${analytics.budgetedMonthsInYear} mo budget $bText + Income $iText − Spent $eText"
                    }
                    else -> {
                        val bText = MoneyFormatter.formatInr(annualBudget, trimZeroPaise = trimDecimals)
                        val eText = MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals)
                        "${analytics.budgetedMonthsInYear} budgeted month${if (analytics.budgetedMonthsInYear == 1) "" else "s"} ($bText) · Spent: $eText"
                    }
                }
            } else {
                heroTitle = "Yearly Net Balance ($yearLabel)"
                heroAmountPaise = totals.savingsPaise
                subtitleText = if (hideBalances) {
                    "Annual summary hidden in privacy mode"
                } else {
                    val iText = MoneyFormatter.formatInr(totals.incomePaise, trimZeroPaise = trimDecimals)
                    val eText = MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals)
                    "Income $iText − Spent $eText in $yearLabel"
                }
            }
        }

        viewingDifferentMonth -> {
            val mLabel = analytics.periodRange.label
            val mBudget = analytics.periodMonthlyBudgetPaise
            if (mBudget != null) {
                heroTitle = "Remaining Budget ($mLabel)"
                heroAmountPaise = mBudget + totals.incomePaise - totals.expensePaise
                subtitleText = when {
                    hideBalances -> "Monthly summary hidden in privacy mode"
                    totals.incomePaise > 0L -> {
                        val bText = MoneyFormatter.formatInr(mBudget, trimZeroPaise = trimDecimals)
                        val iText = MoneyFormatter.formatInr(totals.incomePaise, trimZeroPaise = trimDecimals)
                        val eText = MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals)
                        "Budget $bText + Income $iText − Spent $eText"
                    }
                    else -> {
                        val bText = MoneyFormatter.formatInr(mBudget, trimZeroPaise = trimDecimals)
                        val eText = MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals)
                        "Budget $bText · Spent in $mLabel: $eText"
                    }
                }
            } else {
                heroTitle = "Monthly Balance ($mLabel)"
                heroAmountPaise = totals.savingsPaise
                subtitleText = if (hideBalances) {
                    "Monthly summary hidden in privacy mode"
                } else {
                    val iText = MoneyFormatter.formatInr(totals.incomePaise, trimZeroPaise = trimDecimals)
                    val eText = MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals)
                    "Income $iText − Spent $eText in $mLabel"
                }
            }
        }

        else -> {
            // Unified Monthly Balance = Overall Monthly Budget + This Month's Income - This Month's Expenses
            heroTitle = if (balanceHealth.hasMonthlyBudget) "Remaining Monthly Budget" else "Monthly Balance"
            heroAmountPaise = balanceHealth.availableBalancePaise
            subtitleText = when {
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
                else -> "Set your monthly budget in Budgets to track remaining funds"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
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
                    if (periodType != PeriodType.YEAR && !viewingDifferentMonth &&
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

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (hideBalances) MASKED_INR else MoneyFormatter.formatInr(heroAmountPaise, trimZeroPaise = trimDecimals),
                style = SpendWiseTextStyles.AmountHero,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("home_savings_amount")
            )

            // Breakdown subtitle
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.84f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Period Income & Expenses glass panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.12f))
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
                    .clickable(onClick = onOpenBudgets)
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
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val prevLabel = when (periodType) {
                PeriodType.WEEK -> "last week"
                PeriodType.MONTH -> "last month"
                PeriodType.YEAR -> "last year"
                PeriodType.CUSTOM -> "previous range"
            }
            ComparisonRow(comparison = comparison, previousLabel = prevLabel, hideBalances = hideBalances)
        }
    }
}

@Composable
private fun ComparisonRow(
    comparison: PeriodComparison,
    previousLabel: String,
    hideBalances: Boolean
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
        hideBalances -> "Comparison hidden in privacy mode"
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
        AnimatedVisibility(visible = !hideBalances && (isUp || isDown)) {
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
