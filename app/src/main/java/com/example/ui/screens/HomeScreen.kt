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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.viewmodel.MonthCarryoverPrompt
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenModeSwitcher: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onAddStockClick: () -> Unit = {},
    onTransactionClick: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onTypeDrilldown: (TransactionType, Long, Long) -> Unit = { _, _, _ -> },
    onOpenBudgets: () -> Unit,
    onCategoryDrilldown: (Long, Long, Long) -> Unit,
    onReferenceDateChange: (LocalDate) -> Unit = {},
    onResetReferenceDate: () -> Unit = {},
    onConfirmSurplusCarryover: (MonthCarryoverPrompt) -> Unit = {},
    onConfirmDeficitCarryover: (MonthCarryoverPrompt) -> Unit = {},
    onSkipCarryover: (MonthCarryoverPrompt) -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val analytics = state.analytics
    val periodLabel = analytics?.periodRange?.label ?: ""
    val activeDate = state.referenceDate
    val activeDateLabel = DateUtils.formatLocalDate(activeDate, state.settings.dateFormat)
    val trimDecimals = !state.settings.showDecimals
    val mode = state.activeMode
    val semantic = SpendWiseThemeExtras.colors
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }
    var visibleRecentCount by remember { mutableIntStateOf(6) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var pendingCarryoverAction by remember { mutableStateOf<Pair<MonthCarryoverPrompt, Boolean>?>(null) }

    fun fmtHome(paise: Long, plus: Boolean = false): String =
        MoneyFormatter.formatInr(paise, showPlusSign = plus, trimZeroPaise = trimDecimals)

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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mode.kind == AppModeKind.PERSONAL) "SpendWise" else mode.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (state.isCurrentMonth) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (state.isCurrentMonth) {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showDatePickerDialog = true }
                                    .testTag("home_date_selector_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EditCalendar,
                                        contentDescription = "Change app month",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = DateUtils.formatMonthYear(YearMonth.from(activeDate)),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (state.isCurrentMonth) FontWeight.Medium else FontWeight.SemiBold,
                                        color = if (state.isCurrentMonth) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!state.isCurrentMonth) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onResetReferenceDate() }
                                        .testTag("home_date_reset_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = "Reset to current month",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Reset",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                ModeSwitcherPillButton(
                    activeMode = mode,
                    onClick = onOpenModeSwitcher
                )
            }
        }

        state.carryoverPrompt?.let { prompt ->
            item(key = "month_carryover_banner") {
                MonthCarryoverBannerCard(
                    prompt = prompt,
                    trimDecimals = trimDecimals,
                    onApplyClick = { pendingCarryoverAction = prompt to true },
                    onSkipClick = { pendingCarryoverAction = prompt to false }
                )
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
                        val range = analytics.periodRange
                        onTypeDrilldown(TransactionType.INCOME, range.startMillis, range.endExclusiveMillis)
                    },
                    onExpenseClick = {
                        val range = analytics.periodRange
                        onTypeDrilldown(TransactionType.EXPENSE, range.startMillis, range.endExclusiveMillis)
                    },
                    onTodayClick = {
                        val dayStart = DateUtils.startOfDayMillis(activeDate)
                        val dayEnd = DateUtils.endOfDayExclusiveMillis(activeDate)
                        val dayTxs = state.recentTransactions.filter { it.timestampMillis in dayStart until dayEnd }
                        detailPayload = MetricDetailPayload(
                            title = if (state.isCurrentMonth) "Today's Activity ($activeDateLabel)" else "Activity ($activeDateLabel)",
                            highlightValue = fmtHome(state.todaySpendPaise),
                            subtitle = if (state.isCurrentMonth) "Total spent today" else "Total spent on selected date",
                            rows = if (dayTxs.isEmpty()) {
                                listOf(DetailBreakdownRow("No entries on this date", "Open Ledger", onClick = onSeeAllTransactions))
                            } else {
                                dayTxs.map { tx ->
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
            // Compact Top Categories Ranked List (Circular Donut Chart moved to Analytics)
            val topBreakdown = analytics?.categoryBreakdown.orEmpty().take(4)
            if (topBreakdown.isNotEmpty()) {
                item(key = "top_categories_compact") {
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
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeader(title = "Top Spending ($periodLabel)")
                            topBreakdown.forEach { catItem ->
                                val barColor = Color(catItem.category.colorArgb.toInt())
                                val pct = catItem.percentage.toFloat().coerceIn(0f, 100f)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val range = analytics?.periodRange ?: return@clickable
                                            onCategoryDrilldown(catItem.category.id, range.startMillis, range.endExclusiveMillis)
                                        }
                                        .padding(vertical = 4.dp),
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
                                            CategoryBadge(
                                                iconKey = catItem.category.iconKey,
                                                colorArgb = catItem.category.colorArgb,
                                                size = 34.dp,
                                                iconSize = 18.dp
                                            )
                                            Column {
                                                Text(
                                                    text = catItem.category.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${AnalyticsCalculator.roundPercentOneDecimal(catItem.percentage)} · ${catItem.transactionCount} tx",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = MoneyFormatter.formatInr(catItem.totalPaise, trimZeroPaise = trimDecimals),
                                            style = SpendWiseTextStyles.AmountRow,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (pct / 100f).coerceIn(0f, 1f) },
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

            if (topBreakdown.isNotEmpty()) {
                item(key = "top_recent_divider") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Text(
                            text = if (state.isCurrentMonth) "RECENT" else periodLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            fontWeight = FontWeight.SemiBold
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }

            item(key = "recent_transactions") {
                val allRecent = state.recentTransactions
                val displayedTxs = allRecent.take(visibleRecentCount)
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
                                text = "No transactions in $periodLabel yet.",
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
                            if (allRecent.size > displayedTxs.size) {
                                TextButton(
                                    onClick = { visibleRecentCount += 6 },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .testTag("home_recent_load_more")
                                ) {
                                    Text("Show more (${displayedTxs.size} of ${allRecent.size})")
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

    pendingCarryoverAction?.let { (prompt, isApply) ->
        val prevLabel = DateUtils.formatMonthYear(prompt.previousMonth)
        val targetLabel = DateUtils.formatMonthYear(prompt.targetMonth)
        val absAmountStr = MoneyFormatter.formatInr(abs(prompt.balancePaise), trimZeroPaise = trimDecimals)

        val dialogTitle = when {
            !isApply -> "Skip $prevLabel Deficit?"
            else -> "Keep $prevLabel Deficit?"
        }
        val dialogBody = when {
            !isApply -> "The -$absAmountStr deficit from $prevLabel will not be carried over to $targetLabel.\n\nNote: This action cannot be reverted."
            else -> "This will automatically record $absAmountStr as an Expense transaction titled \"Previous Month Deficit\" in $targetLabel.\n\nNote: This action cannot be reverted."
        }
        AlertDialog(
            onDismissRequest = { pendingCarryoverAction = null },
            title = { Text(dialogTitle) },
            text = { Text(dialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingCarryoverAction = null
                        if (!isApply) {
                            onSkipCarryover(prompt)
                        } else {
                            onConfirmDeficitCarryover(prompt)
                        }
                    },
                    modifier = Modifier.testTag("carryover_confirm_button")
                ) {
                    Text(
                        text = if (!isApply) "Yes, Skip" else "Yes, Keep",
                        color = if (isApply) semantic.expense else MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingCarryoverAction = null },
                    modifier = Modifier.testTag("carryover_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDatePickerDialog) {
        val currentRealYm = remember { YearMonth.now() }
        val activeYm = remember(activeDate) { YearMonth.from(activeDate) }
        MonthYearPickerDialog(
            selectedMonth = activeYm,
            currentRealMonth = currentRealYm,
            onSelectMonth = { chosenYm ->
                val targetDate = if (chosenYm == currentRealYm) LocalDate.now() else chosenYm.atDay(1)
                onReferenceDateChange(targetDate)
                showDatePickerDialog = false
            },
            onResetCurrentMonth = {
                onResetReferenceDate()
                showDatePickerDialog = false
            },
            onDismiss = { showDatePickerDialog = false }
        )
    }
}

@Composable
private fun MonthYearPickerDialog(
    selectedMonth: YearMonth,
    currentRealMonth: YearMonth,
    onSelectMonth: (YearMonth) -> Unit,
    onResetCurrentMonth: () -> Unit,
    onDismiss: () -> Unit
) {
    var pickerYear by remember(selectedMonth) { mutableIntStateOf(selectedMonth.year) }
    val monthRows = remember { Month.entries.chunked(3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Month",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { pickerYear -= 1 },
                            modifier = Modifier.testTag("home_month_picker_prev_year")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous year"
                            )
                        }
                        Text(
                            text = pickerYear.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { pickerYear += 1 },
                            modifier = Modifier.testTag("home_month_picker_next_year")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next year"
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    monthRows.forEach { rowMonths ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowMonths.forEach { month ->
                                val ym = YearMonth.of(pickerYear, month)
                                val isSelected = ym == selectedMonth
                                val isRealCurrent = ym == currentRealMonth
                                val label = month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                                Surface(
                                    onClick = { onSelectMonth(ym) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        isRealCurrent -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected || isRealCurrent) 1.5.dp else 1.dp,
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isRealCurrent -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("home_month_picker_${pickerYear}_${month.value}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isSelected || isRealCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            if (selectedMonth != currentRealMonth) {
                TextButton(
                    onClick = onResetCurrentMonth,
                    modifier = Modifier.testTag("home_month_picker_current_button")
                ) {
                    Text("Current Month")
                }
            }
        }
    )
}

@Composable
private fun HybridInvestmentsCard(
    summary: StockPortfolioSnapshot,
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
                            text = MoneyFormatter.formatInr(summary.totalInvestedAllTimePaise, trimZeroPaise = trimDecimals),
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
                            text = MoneyFormatter.formatInr(summary.netPnlPaise, showPlusSign = isGain, trimZeroPaise = trimDecimals),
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
                val statusDetail = if (isOver) {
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
    val availText = MoneyFormatter.formatInr(health.availableBalancePaise, trimZeroPaise = trimDecimals)
    val thresholdText = MoneyFormatter.formatInr(health.lowBalanceThresholdPaise, trimZeroPaise = true)

    val message = if (isInsufficient) {
        if (health.availableBalancePaise < 0L) {
            val overAmt = MoneyFormatter.formatInr(abs(health.availableBalancePaise), trimZeroPaise = trimDecimals)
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
                text = MoneyFormatter.formatInr(heroAmountPaise, trimZeroPaise = trimDecimals),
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
                        text = MoneyFormatter.formatInr(totals.incomePaise, trimZeroPaise = trimDecimals),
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
                        text = MoneyFormatter.formatInr(totals.expensePaise, trimZeroPaise = trimDecimals),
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
                        text = "Today: ${MoneyFormatter.formatInr(todaySpendPaise, trimZeroPaise = true)}",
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

@Composable
private fun MonthCarryoverBannerCard(
    prompt: MonthCarryoverPrompt,
    trimDecimals: Boolean,
    onApplyClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val prevLabel = DateUtils.formatMonthYear(prompt.previousMonth)
    val targetLabel = DateUtils.formatMonthYear(prompt.targetMonth)
    val amountText = MoneyFormatter.formatInr(abs(prompt.balancePaise), trimZeroPaise = trimDecimals)
    val accent = if (prompt.isSurplus) semantic.income else semantic.expense
    val container = if (prompt.isSurplus) semantic.incomeContainer else semantic.expenseContainer

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("month_carryover_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (prompt.isSurplus) {
                            Icons.AutoMirrored.Rounded.TrendingUp
                        } else {
                            Icons.AutoMirrored.Rounded.TrendingDown
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (prompt.isSurplus) {
                            "$prevLabel Saving: $amountText"
                        } else {
                            "$prevLabel Deficit: -$amountText"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Record this overspend as a \"Previous Month Deficit\" expense in $targetLabel? No budget needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onSkipClick,
                    modifier = Modifier.testTag("carryover_skip_button")
                ) {
                    Text("Skip")
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onApplyClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("carryover_apply_button")
                ) {
                    Text("Keep Deficit")
                }
            }
        }
    }
}
