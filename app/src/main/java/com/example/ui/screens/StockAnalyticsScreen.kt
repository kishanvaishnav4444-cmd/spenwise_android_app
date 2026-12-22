package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.MonthlyInvestmentSummary
import com.example.domain.analytics.StockPeriodFilter
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.DetailBreakdownRow
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.MetricDetailBottomSheet
import com.example.ui.components.MetricDetailPayload
import com.example.ui.components.MonthlyInvestmentBarChart
import com.example.ui.components.PortfolioGrowthLineChart
import com.example.ui.components.SectorAllocationDonutChart
import com.example.ui.components.StockPnlDivergingChart
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.StockPortfolioUiState
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockAnalyticsScreen(
    state: StockPortfolioUiState,
    onPeriodFilterChange: (StockPeriodFilter) -> Unit,
    onAddStockClick: () -> Unit,
    onEditEntryClick: (Long) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val snapshot = state.periodSnapshot
    val trimDecimals = !state.settings.showDecimals
    val semantic = SpendWiseThemeExtras.colors
    var inspectedMonth by remember { mutableStateOf<MonthlyInvestmentSummary?>(null) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }

    val layoutDirection = LocalLayoutDirection.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("stock_analytics_screen_list"),
        contentPadding = PaddingValues(
            start = 16.dp + horizontalSafe.calculateStartPadding(layoutDirection),
            end = 16.dp + horizontalSafe.calculateEndPadding(layoutDirection),
            top = statusBarTop + 12.dp,
            bottom = bottomContentPadding + 92.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "stock_analytics_header") {
            Column {
                Text(
                    text = "Portfolio Analytics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Invested capital by month, profit/loss breakdown & ROI insights",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Period Filter: Month / Year / All Time
        item(key = "stock_period_switcher") {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_analytics_period_selector")
            ) {
                StockPeriodFilter.entries.forEachIndexed { idx, filter ->
                    SegmentedButton(
                        selected = state.periodFilter == filter,
                        onClick = { onPeriodFilterChange(filter) },
                        shape = SegmentedButtonDefaults.itemShape(idx, StockPeriodFilter.entries.size),
                        modifier = Modifier.testTag("stock_period_${filter.name.lowercase()}")
                    ) {
                        Text(filter.label)
                    }
                }
            }
        }

        if (snapshot.totalTradeCount == 0) {
            item(key = "stock_analytics_empty") {
                EmptyLedgerCard(
                    title = "No Portfolio Data in ${state.periodFilter.label}",
                    subtitle = "Log stock or mutual fund entries to unlock monthly investment charts, growth curves, sector allocation, and win-rate analytics.",
                    actionLabel = "Log Investment",
                    onAction = onAddStockClick
                )
            }
        } else {
            // 3-Column KPI Summary Strip: Total Invested | Total Profit | Total Loss
            item(key = "stock_kpi_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StockKpiMiniCard(
                        label = "Invested",
                        value = MoneyFormatter.formatCompactInr(snapshot.totalInvestedAllTimePaise),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            detailPayload = MetricDetailPayload(
                                title = "Total Capital Invested",
                                highlightValue = MoneyFormatter.formatInr(snapshot.totalInvestedAllTimePaise, trimZeroPaise = trimDecimals),
                                subtitle = "${snapshot.totalTradeCount} trade(s) in ${state.periodFilter.label}",
                                rows = snapshot.holdings.sortedByDescending { it.openInvestedPaise }.map { h ->
                                    DetailBreakdownRow(h.symbol, MoneyFormatter.formatInr(h.openInvestedPaise, trimZeroPaise = trimDecimals), subtitle = h.sector)
                                }
                            )
                        }
                    )
                    StockKpiMiniCard(
                        label = "Total Profit",
                        value = "+${MoneyFormatter.formatCompactInr(snapshot.totalProfitPaise)}",
                        accent = semantic.income,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            detailPayload = MetricDetailPayload(
                                title = "Total Profit Breakdown",
                                highlightValue = MoneyFormatter.formatInr(snapshot.totalProfitPaise, showPlusSign = true, trimZeroPaise = trimDecimals),
                                highlightColor = semantic.income,
                                rows = snapshot.holdings.filter { it.netPnlPaise > 0L }.sortedByDescending { it.netPnlPaise }.map { h ->
                                    DetailBreakdownRow(h.symbol, MoneyFormatter.formatInr(h.netPnlPaise, showPlusSign = true, trimZeroPaise = trimDecimals), valueColor = semantic.income)
                                }
                            )
                        }
                    )
                    StockKpiMiniCard(
                        label = "Total Loss",
                        value = "-${MoneyFormatter.formatCompactInr(snapshot.totalLossPaise)}",
                        accent = semantic.expense,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            detailPayload = MetricDetailPayload(
                                title = "Total Loss Breakdown",
                                highlightValue = MoneyFormatter.formatInr(-snapshot.totalLossPaise, trimZeroPaise = trimDecimals),
                                highlightColor = semantic.expense,
                                rows = snapshot.holdings.filter { it.netPnlPaise < 0L }.sortedBy { it.netPnlPaise }.map { h ->
                                    DetailBreakdownRow(h.symbol, MoneyFormatter.formatInr(h.netPnlPaise, trimZeroPaise = trimDecimals), valueColor = semantic.expense)
                                }
                            )
                        }
                    )
                }
            }

            // Chart 1: Interactive Monthly Investment Bar Chart (tap month -> exact dates)
            item(key = "monthly_invest_chart") {
                MonthlyInvestmentBarChart(
                    months = snapshot.monthlyInvestments,
                    trimZeroPaise = trimDecimals,
                    onMonthClick = { inspectedMonth = it }
                )
            }

            // Chart 2: Cumulative Invested vs Portfolio Value Line Chart
            item(key = "growth_line_chart") {
                PortfolioGrowthLineChart(
                    points = snapshot.growthCurve,
                    trimZeroPaise = trimDecimals
                )
            }

            // Chart 3: Profit vs Loss by Stock Diverging Bars (clickable)
            item(key = "pnl_diverging_chart") {
                StockPnlDivergingChart(
                    items = snapshot.pnlByStock,
                    trimZeroPaise = trimDecimals,
                    onItemClick = { item ->
                        detailPayload = MetricDetailPayload(
                            title = "${item.symbol} Net P&L",
                            highlightValue = MoneyFormatter.formatInr(item.netPnlPaise, showPlusSign = item.netPnlPaise >= 0L, trimZeroPaise = trimDecimals),
                            subtitle = String.format(Locale.ENGLISH, "ROI %+.2f%%", item.returnPercent),
                            highlightColor = if (item.netPnlPaise >= 0L) semantic.income else semantic.expense
                        )
                    }
                )
            }

            // Chart 4: Sector Allocation Donut Chart (clickable)
            item(key = "sector_donut_chart") {
                SectorAllocationDonutChart(
                    sectors = snapshot.sectorAllocations,
                    totalValuePaise = snapshot.currentPortfolioValuePaise,
                    trimZeroPaise = trimDecimals,
                    onSectorClick = { sector ->
                        val stocksInSector = snapshot.holdings.filter { it.sector == sector.sector }
                        detailPayload = MetricDetailPayload(
                            title = "${sector.sector} Allocation",
                            highlightValue = MoneyFormatter.formatInr(sector.valuePaise, trimZeroPaise = trimDecimals),
                            subtitle = String.format(Locale.ENGLISH, "%.1f%% of portfolio", sector.percentage),
                            rows = stocksInSector.map { h ->
                                DetailBreakdownRow(h.symbol, MoneyFormatter.formatInr(h.currentValuePaise, trimZeroPaise = trimDecimals), subtitle = String.format(Locale.ENGLISH, "ROI %+.1f%%", h.returnPercent))
                            }
                        )
                    }
                )
            }

            // Advanced Portfolio Insights Card
            item(key = "advanced_insights") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_advanced_insights_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Advanced Portfolio Metrics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        val roiDiff = snapshot.overallReturnPercent - state.modeSettings.targetAnnualReturnPercent
                        val roiColor = if (snapshot.overallReturnPercent >= 0.0) semantic.income else semantic.expense

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InsightTile(
                                title = "Overall ROI",
                                value = String.format(Locale.ENGLISH, "%+.2f%%", snapshot.overallReturnPercent),
                                subtitle = "Target ${state.modeSettings.targetAnnualReturnPercent.toInt()}% (${String.format(Locale.ENGLISH, "%+.1f%%", roiDiff)})",
                                valueColor = roiColor,
                                modifier = Modifier.weight(1f)
                            )
                            InsightTile(
                                title = "Win Rate",
                                value = snapshot.winRatePercent?.let { String.format(Locale.ENGLISH, "%.0f%%", it) } ?: "—",
                                subtitle = "${snapshot.winCount} gainers · ${snapshot.lossCount} losers",
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val unrealSign = if (snapshot.unrealizedPnlPaise >= 0L) "+" else "-"
                            InsightTile(
                                title = "Unrealized P&L",
                                value = "$unrealSign${MoneyFormatter.formatCompactInr(abs(snapshot.unrealizedPnlPaise))}",
                                subtitle = "Open holdings live value",
                                valueColor = if (snapshot.unrealizedPnlPaise >= 0L) semantic.income else semantic.expense,
                                modifier = Modifier.weight(1f)
                            )
                            val realSign = if (snapshot.realizedPnlPaise >= 0L) "+" else "-"
                            InsightTile(
                                title = "Realized P&L",
                                value = "$realSign${MoneyFormatter.formatCompactInr(abs(snapshot.realizedPnlPaise))}",
                                subtitle = "Booked exits & trades",
                                valueColor = if (snapshot.realizedPnlPaise >= 0L) semantic.income else semantic.expense,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InsightTile(
                                title = "Avg Monthly Invested",
                                value = MoneyFormatter.formatCompactInr(snapshot.avgMonthlyInvestedPaise),
                                subtitle = snapshot.highestInvestmentMonth?.let {
                                    "Peak: ${it.label} (${MoneyFormatter.formatCompactInr(it.investedPaise)})"
                                } ?: "Across active months",
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            InsightTile(
                                title = "Dividends / Charges",
                                value = "+${MoneyFormatter.formatCompactInr(snapshot.totalDividendPaise)}",
                                subtitle = "Charges: ${MoneyFormatter.formatCompactInr(snapshot.totalChargesPaise)}",
                                valueColor = semantic.income,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (snapshot.bestPerformer != null || snapshot.worstPerformer != null) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                snapshot.bestPerformer?.let { best ->
                                    InsightTile(
                                        title = "Best Performer",
                                        value = best.symbol,
                                        subtitle = "+${MoneyFormatter.formatCompactInr(best.netPnlPaise)} (${String.format(Locale.ENGLISH, "%+.1f%%", best.returnPercent)})",
                                        valueColor = semantic.income,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                snapshot.worstPerformer?.let { worst ->
                                    InsightTile(
                                        title = "Biggest Drag",
                                        value = worst.symbol,
                                        subtitle = "-${MoneyFormatter.formatCompactInr(abs(worst.netPnlPaise))} (${String.format(Locale.ENGLISH, "%.1f%%", worst.returnPercent)})",
                                        valueColor = semantic.expense,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Month Drill-Down ModalBottomSheet: exact dates & stocks invested in the selected month
    inspectedMonth?.let { month ->
        ModalBottomSheet(
            onDismissRequest = { inspectedMonth = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = month.fullLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Invested ${MoneyFormatter.formatInr(month.investedPaise, trimZeroPaise = trimDecimals)} across ${month.tradeCount} trade${if (month.tradeCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                month.entries.forEachIndexed { idx, entry ->
                    StockEntryRow(
                        entry = entry,
                        dateFormat = state.settings.dateFormat,
                        hideBalances = false,
                        trimDecimals = trimDecimals,
                        onClick = {
                            inspectedMonth = null
                            onEditEntryClick(entry.id)
                        }
                    )
                    if (idx < month.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    detailPayload?.let { MetricDetailBottomSheet(payload = it, onDismiss = { detailPayload = null }) }
}

@Composable
private fun StockKpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                text = value,
                style = SpendWiseTextStyles.AmountCard,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InsightTile(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    var showDetail by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { showDetail = true },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (showDetail) {
        MetricDetailBottomSheet(
            payload = MetricDetailPayload(
                title = title,
                highlightValue = value,
                subtitle = subtitle,
                highlightColor = valueColor
            ),
            onDismiss = { showDetail = false }
        )
    }
}
