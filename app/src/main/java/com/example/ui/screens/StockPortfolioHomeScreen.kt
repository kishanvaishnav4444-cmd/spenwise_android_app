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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.StockEntryEntity
import com.example.domain.analytics.StockHoldingSummary
import com.example.domain.analytics.StockPortfolioSnapshot
import com.example.domain.model.DateFormatOption
import com.example.domain.model.StockAction
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.DetailBreakdownRow
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.MetricDetailBottomSheet
import com.example.ui.components.MetricDetailPayload
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpendWiseLogoBadge
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.StockPortfolioUiState
import java.util.Locale
import kotlin.math.abs

private const val STOCK_MASKED_INR = "₹ ••••••"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockPortfolioHomeScreen(
    state: StockPortfolioUiState,
    onOpenModeSwitcher: () -> Unit,
    onToggleHideBalances: (Boolean) -> Unit,
    onAddStockClick: () -> Unit,
    onEditEntryClick: (Long) -> Unit,
    onUpdateCurrentPrice: (symbol: String, newPricePaise: Long) -> Unit,
    onSeeAllTrades: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val snapshot = state.allTimeSnapshot
    val hideBalances = state.settings.hideBalances
    val trimDecimals = !state.settings.showDecimals
    val semantic = SpendWiseThemeExtras.colors

    var selectedHolding by remember { mutableStateOf<StockHoldingSummary?>(null) }
    var editingCmpHolding by remember { mutableStateOf<StockHoldingSummary?>(null) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }
    fun fmtStock(p: Long, plus: Boolean = false) =
        if (hideBalances) STOCK_MASKED_INR else MoneyFormatter.formatInr(p, showPlusSign = plus, trimZeroPaise = trimDecimals)

    val layoutDirection = LocalLayoutDirection.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("stock_portfolio_home_list"),
        contentPadding = PaddingValues(
            start = 16.dp + horizontalSafe.calculateStartPadding(layoutDirection),
            end = 16.dp + horizontalSafe.calculateEndPadding(layoutDirection),
            top = statusBarTop + 12.dp,
            bottom = bottomContentPadding + 92.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Mode Switcher Pill + Privacy Eye Toggle
        item(key = "stock_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SpendWiseLogoBadge(size = 42.dp, cornerRadius = 13.dp, shadowElevation = 4.dp)
                    Column {
                        Text(
                            text = state.activeMode.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${snapshot.holdings.size} stock${if (snapshot.holdings.size == 1) "" else "s"} · ${snapshot.totalTradeCount} trade${if (snapshot.totalTradeCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModeSwitcherPillButton(
                        activeMode = state.activeMode,
                        onClick = onOpenModeSwitcher
                    )
                    IconButton(
                        onClick = { onToggleHideBalances(!hideBalances) },
                        modifier = Modifier.testTag("stock_toggle_privacy_button")
                    ) {
                        Icon(
                            imageVector = if (hideBalances) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (hideBalances) "Show portfolio values" else "Hide portfolio values",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Hero Portfolio Card
        item(key = "stock_hero_card") {
            StockHeroPortfolioCard(
                snapshot = snapshot,
                hideBalances = hideBalances,
                trimDecimals = trimDecimals,
                onAddStockClick = onAddStockClick,
                onHeroClick = {
                    detailPayload = MetricDetailPayload(
                        title = "Portfolio Summary",
                        highlightValue = fmtStock(snapshot.currentPortfolioValuePaise),
                        subtitle = "${snapshot.holdings.size} holding(s) · ROI ${String.format(Locale.ENGLISH, "%+.2f%%", snapshot.overallReturnPercent)}",
                        formula = "Net P&L = Realized + Unrealized + Dividends − Charges",
                        rows = listOf(
                            DetailBreakdownRow("Total Invested", fmtStock(snapshot.totalInvestedAllTimePaise)),
                            DetailBreakdownRow("Current Value", fmtStock(snapshot.currentPortfolioValuePaise)),
                            DetailBreakdownRow("Total Profit", fmtStock(snapshot.totalProfitPaise, plus = true), valueColor = semantic.income),
                            DetailBreakdownRow("Total Loss", fmtStock(snapshot.totalLossPaise), valueColor = semantic.expense),
                            DetailBreakdownRow("Dividends", fmtStock(snapshot.totalDividendPaise, plus = true), valueColor = semantic.income),
                            DetailBreakdownRow("Charges / Brokerage", fmtStock(snapshot.totalChargesPaise), valueColor = semantic.warning)
                        )
                    )
                },
                onProfitClick = {
                    val gainers = snapshot.holdings.filter { it.netPnlPaise > 0L }.sortedByDescending { it.netPnlPaise }
                    detailPayload = MetricDetailPayload(
                        title = "Gainers (${gainers.size})",
                        highlightValue = fmtStock(snapshot.totalProfitPaise, plus = true),
                        highlightColor = semantic.income,
                        rows = gainers.map { h ->
                            DetailBreakdownRow(
                                label = h.symbol,
                                value = fmtStock(h.netPnlPaise, plus = true),
                                subtitle = String.format(Locale.ENGLISH, "%+.1f%% ROI · Qty %.2f", h.returnPercent, h.openQuantity),
                                valueColor = semantic.income,
                                onClick = { selectedHolding = h }
                            )
                        }
                    )
                },
                onLossClick = {
                    val losers = snapshot.holdings.filter { it.netPnlPaise < 0L }.sortedBy { it.netPnlPaise }
                    detailPayload = MetricDetailPayload(
                        title = "Losers (${losers.size})",
                        highlightValue = fmtStock(snapshot.totalLossPaise),
                        highlightColor = semantic.expense,
                        rows = losers.map { h ->
                            DetailBreakdownRow(
                                label = h.symbol,
                                value = fmtStock(h.netPnlPaise),
                                subtitle = String.format(Locale.ENGLISH, "%.1f%% ROI · Qty %.2f", h.returnPercent, h.openQuantity),
                                valueColor = semantic.expense,
                                onClick = { selectedHolding = h }
                            )
                        }
                    )
                }
            )
        }

        // Stop-Loss Warning Banner
        if (snapshot.stopLossAlerts.isNotEmpty()) {
            item(key = "stop_loss_alert") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            detailPayload = MetricDetailPayload(
                                title = "Stop-Loss Breached",
                                highlightValue = "${snapshot.stopLossAlerts.size} Stock${if (snapshot.stopLossAlerts.size == 1) "" else "s"}",
                                subtitle = "Threshold: −${state.modeSettings.stopLossWarningPercent.toInt()}%",
                                highlightColor = semantic.expense,
                                rows = snapshot.stopLossAlerts.map { h ->
                                    DetailBreakdownRow(
                                        label = h.symbol,
                                        value = fmtStock(h.netPnlPaise),
                                        subtitle = String.format(Locale.ENGLISH, "%.1f%% ROI · Tap to inspect", h.returnPercent),
                                        valueColor = semantic.expense,
                                        onClick = { selectedHolding = h }
                                    )
                                }
                            )
                        }
                        .testTag("stock_stop_loss_alert_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.expenseContainer),
                    border = BorderStroke(1.dp, semantic.expense.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = semantic.expense,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stop-Loss Alert (≤ -${state.modeSettings.stopLossWarningPercent.toInt()}%)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.expense
                            )
                            val names = snapshot.stopLossAlerts.joinToString(", ") {
                                "${it.symbol} (${String.format(Locale.ENGLISH, "%.1f%%", it.returnPercent)})"
                            }
                            Text(
                                text = names,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Empty State or Holdings Section
        if (snapshot.totalTradeCount == 0) {
            item(key = "empty_portfolio") {
                EmptyLedgerCard(
                    title = "Start Your Stock Portfolio",
                    subtitle = "Log your stock, ETF, or mutual fund buys with exact month & date to track total invested, profit, loss, ROI, and advanced graphs.",
                    actionLabel = "Log First Investment",
                    onAction = onAddStockClick
                )
            }
        } else {
            item(key = "holdings_header") {
                SectionHeader(
                    title = "Your Holdings (${snapshot.holdings.size})",
                    actionLabel = "+ Add Trade",
                    onActionClick = onAddStockClick
                )
            }

            items(items = snapshot.holdings, key = { "holding_${it.symbol}" }) { holding ->
                StockHoldingCard(
                    holding = holding,
                    hideBalances = hideBalances,
                    trimDecimals = trimDecimals,
                    onClick = { selectedHolding = holding },
                    onUpdateCmpClick = { editingCmpHolding = holding }
                )
            }

            // Recent Trades preview
            val recentEntries = snapshot.dayGroups.flatMap { it.entries }.take(5)
            if (recentEntries.isNotEmpty()) {
                item(key = "recent_trades_header") {
                    SectionHeader(
                        title = "Recent Trades",
                        actionLabel = "See All",
                        onActionClick = onSeeAllTrades
                    )
                }
                item(key = "recent_trades_card") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            recentEntries.forEachIndexed { idx, entry ->
                                StockEntryRow(
                                    entry = entry,
                                    dateFormat = state.settings.dateFormat,
                                    hideBalances = hideBalances,
                                    trimDecimals = trimDecimals,
                                    onClick = { onEditEntryClick(entry.id) }
                                )
                                if (idx < recentEntries.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailPayload?.let { MetricDetailBottomSheet(payload = it, onDismiss = { detailPayload = null }) }

    // Holding Details Bottom Sheet (shows every date, month & invested amount for that stock)
    selectedHolding?.let { holding ->
        ModalBottomSheet(
            onDismissRequest = { selectedHolding = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = holding.symbol,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = listOfNotNull(
                                holding.companyName.takeIf { it.isNotBlank() },
                                holding.exchange,
                                holding.sector
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            val target = holding
                            selectedHolding = null
                            editingCmpHolding = target
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update CMP")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MoneyFormatter.formatInr(holding.openInvestedPaise, trimZeroPaise = trimDecimals),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Current Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                MoneyFormatter.formatInr(holding.currentValuePaise, trimZeroPaise = trimDecimals),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Net P&L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val sign = if (holding.netPnlPaise >= 0L) "+" else "-"
                            Text(
                                "$sign${MoneyFormatter.formatInr(abs(holding.netPnlPaise), trimZeroPaise = trimDecimals)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (holding.netPnlPaise >= 0L) semantic.income else semantic.expense
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Trade History (${holding.entries.size} entries — tap to edit)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                holding.entries.forEachIndexed { idx, entry ->
                    StockEntryRow(
                        entry = entry,
                        dateFormat = state.settings.dateFormat,
                        hideBalances = false,
                        trimDecimals = trimDecimals,
                        onClick = {
                            selectedHolding = null
                            onEditEntryClick(entry.id)
                        }
                    )
                    if (idx < holding.entries.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Quick CMP Update Dialog
    editingCmpHolding?.let { holding ->
        var cmpInput by remember(holding.symbol) {
            mutableStateOf(MoneyFormatter.paiseToEditableString(holding.currentPricePaise))
        }
        var cmpError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingCmpHolding = null },
            title = { Text("Update CMP — ${holding.symbol}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Avg Buy: ${MoneyFormatter.formatInr(holding.avgBuyPricePaise, trimZeroPaise = trimDecimals)} · Open Qty: ${formatDisplayQty(holding.openQuantity)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = cmpInput,
                        onValueChange = { cmpInput = it; cmpError = null },
                        label = { Text("Current Market Price (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = cmpError != null,
                        supportingText = cmpError?.let { { Text(it) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stock_update_cmp_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val paise = MoneyFormatter.parseRupeeInputToPaise(cmpInput)
                        if (paise == null || paise <= 0L) {
                            cmpError = "Enter a valid market price greater than ₹0"
                        } else {
                            onUpdateCurrentPrice(holding.symbol, paise)
                            editingCmpHolding = null
                        }
                    },
                    modifier = Modifier.testTag("stock_update_cmp_save")
                ) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { editingCmpHolding = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StockHeroPortfolioCard(
    snapshot: StockPortfolioSnapshot,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onAddStockClick: () -> Unit,
    onHeroClick: () -> Unit,
    onProfitClick: () -> Unit,
    onLossClick: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val gradient = Brush.linearGradient(
        colors = listOf(semantic.heroGradientStart, semantic.heroGradientMid, semantic.heroGradientEnd)
    )
    val isGain = snapshot.netPnlPaise >= 0L
    val pnlSign = if (isGain) "+" else "-"
    val roiText = String.format(Locale.ENGLISH, "%+.2f%%", snapshot.overallReturnPercent)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(gradient)
            .clickable(onClick = onHeroClick)
            .padding(20.dp)
            .testTag("stock_hero_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Current Portfolio Value",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.84f)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isGain) Color(0x3834D399) else Color(0x38F87171)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isGain) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = if (isGain) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = roiText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isGain) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (hideBalances) STOCK_MASKED_INR else MoneyFormatter.formatInr(snapshot.currentPortfolioValuePaise, trimZeroPaise = trimDecimals),
                style = SpendWiseTextStyles.AmountHero,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (hideBalances) {
                    "Invested $STOCK_MASKED_INR · Net P&L $STOCK_MASKED_INR"
                } else {
                    "Total Invested: ${MoneyFormatter.formatInr(snapshot.totalInvestedAllTimePaise, trimZeroPaise = trimDecimals)} · Net P&L: $pnlSign${MoneyFormatter.formatInr(abs(snapshot.netPnlPaise), trimZeroPaise = trimDecimals)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.86f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Explicit Total Profit & Total Loss tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroPnlMetricTile(
                    label = "Total Profit",
                    amountText = if (hideBalances) "••••" else "+${MoneyFormatter.formatInr(snapshot.totalProfitPaise, trimZeroPaise = trimDecimals)}",
                    accent = Color(0xFF6EE7B7),
                    modifier = Modifier.weight(1f),
                    onClick = onProfitClick
                )
                HeroPnlMetricTile(
                    label = "Total Loss",
                    amountText = if (hideBalances) "••••" else "-${MoneyFormatter.formatInr(snapshot.totalLossPaise, trimZeroPaise = trimDecimals)}",
                    accent = Color(0xFFFCA5A5),
                    modifier = Modifier.weight(1f),
                    onClick = onLossClick
                )
            }

            if (snapshot.totalDividendPaise > 0L || snapshot.totalChargesPaise > 0L) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Dividends: ${if (hideBalances) "••••" else MoneyFormatter.formatInr(snapshot.totalDividendPaise, trimZeroPaise = trimDecimals)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                    Text(
                        text = "Charges: ${if (hideBalances) "••••" else MoneyFormatter.formatInr(snapshot.totalChargesPaise, trimZeroPaise = trimDecimals)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPnlMetricTile(
    label: String,
    amountText: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.13f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amountText,
                style = SpendWiseTextStyles.AmountCard,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StockHoldingCard(
    holding: StockHoldingSummary,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onClick: () -> Unit,
    onUpdateCmpClick: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val isProfit = holding.netPnlPaise >= 0L
    val pnlColor = if (isProfit) semantic.income else semantic.expense
    val sign = if (isProfit) "+" else "-"
    val roiLabel = String.format(Locale.ENGLISH, "%+.1f%%", holding.returnPercent)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("stock_holding_card_${holding.symbol}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (holding.isStopLossBreached) BorderStroke(1.dp, semantic.expense.copy(alpha = 0.45f)) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = holding.symbol,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = holding.exchange,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            if (holding.companyName.isNotBlank()) {
                                append(holding.companyName)
                                append(" · ")
                            }
                            append(holding.sector)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (hideBalances) "••••" else "$sign${MoneyFormatter.formatInr(abs(holding.netPnlPaise), trimZeroPaise = trimDecimals)}",
                        style = SpendWiseTextStyles.AmountCard,
                        color = pnlColor
                    )
                    Text(
                        text = roiLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = pnlColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Qty ${formatDisplayQty(holding.openQuantity)} · Avg ${MoneyFormatter.formatInr(holding.avgBuyPricePaise, trimZeroPaise = trimDecimals)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (hideBalances) "Inv •••• · Val ••••" else "Inv ${MoneyFormatter.formatCompactInr(holding.openInvestedPaise)} → Val ${MoneyFormatter.formatCompactInr(holding.currentValuePaise)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clickable(onClick = onUpdateCmpClick)
                        .testTag("stock_cmp_button_${holding.symbol}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CMP ${MoneyFormatter.formatInr(holding.currentPricePaise, trimZeroPaise = true)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Update current market price",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StockTradesLedgerScreen(
    state: StockPortfolioUiState,
    onSearchChange: (String) -> Unit,
    onActionFilterChange: (StockAction?) -> Unit,
    onAddStockClick: () -> Unit,
    onEditEntryClick: (Long) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val trimDecimals = !state.settings.showDecimals
    val hideBalances = state.settings.hideBalances
    val layoutDirection = LocalLayoutDirection.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("stock_trades_ledger_list"),
        contentPadding = PaddingValues(
            start = 16.dp + horizontalSafe.calculateStartPadding(layoutDirection),
            end = 16.dp + horizontalSafe.calculateEndPadding(layoutDirection),
            top = statusBarTop + 12.dp,
            bottom = bottomContentPadding + 92.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "trades_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Trades & Investments",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.filteredTradeCount} of ${state.totalTradeCount} entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onAddStockClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("stock_trades_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Trade")
                }
            }
        }

        item(key = "trades_search") {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search ticker, company, sector, notes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_trades_search_input")
            )
        }

        item(key = "trades_filter_chips") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.actionFilter == null,
                    onClick = { onActionFilterChange(null) },
                    label = { Text("All") }
                )
                StockAction.entries.forEach { act ->
                    FilterChip(
                        selected = state.actionFilter == act,
                        onClick = { onActionFilterChange(if (state.actionFilter == act) null else act) },
                        label = { Text(act.shortLabel) }
                    )
                }
            }
        }

        if (state.filteredDayGroups.isEmpty()) {
            item(key = "trades_empty") {
                EmptyLedgerCard(
                    title = if (state.totalTradeCount == 0) "No Investments Logged" else "No Matching Trades",
                    subtitle = if (state.totalTradeCount == 0) {
                        "Record your stock purchases, exits, and dividends with exact dates."
                    } else {
                        "Try clearing your search or action filter."
                    },
                    actionLabel = if (state.totalTradeCount == 0) "Log Trade" else null,
                    onAction = if (state.totalTradeCount == 0) onAddStockClick else null
                )
            }
        } else {
            items(items = state.filteredDayGroups, key = { "day_${it.date}" }) { group ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.headerLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (group.dayInvestedPaise > 0L) {
                            Text(
                                text = "Invested ${if (hideBalances) "••••" else MoneyFormatter.formatInr(group.dayInvestedPaise, trimZeroPaise = trimDecimals)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                            group.entries.forEachIndexed { idx, entry ->
                                StockEntryRow(
                                    entry = entry,
                                    dateFormat = state.settings.dateFormat,
                                    hideBalances = hideBalances,
                                    trimDecimals = trimDecimals,
                                    onClick = { onEditEntryClick(entry.id) }
                                )
                                if (idx < group.entries.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StockEntryRow(
    entry: StockEntryEntity,
    dateFormat: DateFormatOption,
    hideBalances: Boolean,
    trimDecimals: Boolean,
    onClick: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val badgeBg = when (entry.action) {
        StockAction.BUY -> MaterialTheme.colorScheme.primaryContainer
        StockAction.SELL -> if (entry.realizedPnlPaise >= 0L) semantic.incomeContainer else semantic.expenseContainer
        StockAction.DIVIDEND -> semantic.incomeContainer
    }
    val badgeFg = when (entry.action) {
        StockAction.BUY -> MaterialTheme.colorScheme.primary
        StockAction.SELL -> if (entry.realizedPnlPaise >= 0L) semantic.income else semantic.expense
        StockAction.DIVIDEND -> semantic.income
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag("stock_entry_row_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = badgeBg
        ) {
            Text(
                text = entry.action.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.symbol,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (entry.companyName.isNotBlank()) {
                    Text(
                        text = entry.companyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            val meta = buildString {
                append(DateUtils.formatDate(entry.tradeDateMillis, dateFormat))
                if (entry.action != StockAction.DIVIDEND) {
                    append(" · ")
                    append("${formatDisplayQty(entry.quantity)} × ${MoneyFormatter.formatInr(entry.buyPricePaise, trimZeroPaise = trimDecimals)}")
                }
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (hideBalances) "••••" else MoneyFormatter.formatInr(entry.investedAmountPaise, trimZeroPaise = trimDecimals),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (entry.action == StockAction.SELL && entry.realizedPnlPaise != 0L) {
                val sign = if (entry.realizedPnlPaise >= 0L) "+" else "-"
                Text(
                    text = if (hideBalances) "••••" else "P&L $sign${MoneyFormatter.formatInr(abs(entry.realizedPnlPaise), trimZeroPaise = trimDecimals)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (entry.realizedPnlPaise >= 0L) semantic.income else semantic.expense
                )
            } else {
                Text(
                    text = entry.exchange,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

internal fun formatDisplayQty(qty: Double): String {
    return if (qty == qty.toLong().toDouble()) {
        qty.toLong().toString()
    } else {
        String.format(Locale.ENGLISH, "%.3f", qty).trimEnd('0').trimEnd('.')
    }
}
