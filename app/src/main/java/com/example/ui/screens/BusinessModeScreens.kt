package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BusinessEntryEntity
import com.example.domain.analytics.BusinessFinanceCalculator
import com.example.domain.model.BusinessEntryKind
import com.example.domain.model.BusinessPaymentStatus
import com.example.domain.model.GstSlabs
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
import com.example.ui.viewmodel.BusinessModeUiState

private enum class BusinessFilter(val label: String) {
    ALL("All"),
    SALE("Sales"),
    COGS("COGS"),
    EXPENSE("Expenses"),
    PENDING("Pending")
}

@Composable
fun BusinessModeHomeScreen(
    state: BusinessModeUiState,
    onOpenModeSwitcher: () -> Unit,
    onSaveEntry: (BusinessEntryEntity) -> Unit,
    onDeleteEntry: (BusinessEntryEntity) -> Unit,
    bottomContentPadding: Dp = 96.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val snapshot = state.snapshot
    val hide = state.settings.hideBalances
    val trimZero = !state.settings.showDecimals
    fun fmt(paise: Long, plus: Boolean = false) =
        if (hide) "••••" else MoneyFormatter.formatInr(paise, showPlusSign = plus, trimZeroPaise = trimZero)

    var filter by remember { mutableStateOf(BusinessFilter.ALL) }
    var editingEntry by remember { mutableStateOf<BusinessEntryEntity?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }
    var deleteConfirmEntry by remember { mutableStateOf<BusinessEntryEntity?>(null) }

    val filteredEntries = remember(snapshot.entries, filter) {
        when (filter) {
            BusinessFilter.ALL -> snapshot.entries
            BusinessFilter.SALE -> snapshot.entries.filter { it.kind == BusinessEntryKind.SALE }
            BusinessFilter.COGS -> snapshot.entries.filter { it.kind == BusinessEntryKind.COGS }
            BusinessFilter.EXPENSE -> snapshot.entries.filter { it.kind == BusinessEntryKind.EXPENSE }
            BusinessFilter.PENDING -> snapshot.entries.filter { BusinessFinanceCalculator.outstandingAmountPaise(it) > 0L }
        }
    }

    val titleText = state.modeSettings.businessName.ifBlank { state.activeMode.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("business_mode_home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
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
                    SpendWiseLogoBadge(size = 40.dp, cornerRadius = 12.dp, borderWidth = 1.dp, shadowElevation = 2.dp)
                    Column {
                        Text(titleText, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (state.modeSettings.gstEnabled) {
                                "GST ${if (state.modeSettings.gstInterState) "Inter-State (IGST)" else "Intra-State (CGST/SGST)"}"
                            } else "Business P&L Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ModeSwitcherPillButton(activeMode = state.activeMode, onClick = onOpenModeSwitcher)
            }
        }

        // Hero P&L Card (clickable)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        detailPayload = MetricDetailPayload(
                            title = "Business Profit & Loss",
                            highlightValue = fmt(snapshot.netProfitPaise, plus = true),
                            subtitle = "All amounts shown on taxable base value (excluding GST)",
                            formula = "Net Profit = Revenue − COGS − Operating Expenses",
                            highlightColor = if (snapshot.netProfitPaise >= 0L) semantic.income else semantic.expense,
                            rows = listOf(
                                DetailBreakdownRow("Total Revenue (Base)", fmt(snapshot.totalRevenuePaise), valueColor = semantic.income),
                                DetailBreakdownRow("Cost of Goods Sold (COGS)", fmt(snapshot.totalCogsPaise), valueColor = semantic.expense),
                                DetailBreakdownRow("Gross Profit", fmt(snapshot.grossProfitPaise, plus = true), subtitle = "Markup: ${String.format("%.1f", snapshot.markupPercent)}%"),
                                DetailBreakdownRow("Operating Expenses", fmt(snapshot.totalOperatingExpensesPaise), valueColor = semantic.expense),
                                DetailBreakdownRow("Net Profit", fmt(snapshot.netProfitPaise, plus = true), subtitle = "Margin: ${String.format("%.1f", snapshot.profitMarginPercent)}%", valueColor = if (snapshot.netProfitPaise >= 0L) semantic.income else semantic.expense),
                                DetailBreakdownRow("Collected Sales (incl. GST)", fmt(snapshot.paidSalesPaise), valueColor = semantic.income)
                            )
                        )
                    }
                    .testTag("business_hero_pnl_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(semantic.heroGradientStart, semantic.heroGradientMid, semantic.heroGradientEnd)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("NET PROFIT", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.82f))
                            Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = 0.16f)) {
                                Text("Margin ${String.format("%.1f", snapshot.profitMarginPercent)}%", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Text(fmt(snapshot.netProfitPaise, plus = true), style = SpendWiseTextStyles.AmountHero, color = Color.White)
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Revenue (Base)", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(fmt(snapshot.totalRevenuePaise), style = SpendWiseTextStyles.AmountRow, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Gross Profit", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(fmt(snapshot.grossProfitPaise), style = SpendWiseTextStyles.AmountRow, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Markup", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text("${String.format("%.1f", snapshot.markupPercent)}%", style = SpendWiseTextStyles.AmountRow, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // GST Payable Card (clickable)
        if (state.modeSettings.gstEnabled || snapshot.outputGstPaise > 0L || snapshot.inputGstPaise > 0L) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            detailPayload = MetricDetailPayload(
                                title = "GST Summary & Slab Breakdown",
                                highlightValue = fmt(snapshot.netGstPayablePaise),
                                subtitle = if (snapshot.netGstPayablePaise >= 0L) "Net GST Payable to Government" else "Input Tax Credit (ITC) Surplus",
                                formula = "Net GST = Output GST (Sales) − Input GST (COGS/Expenses)",
                                highlightColor = if (snapshot.netGstPayablePaise >= 0L) semantic.warning else semantic.income,
                                rows = buildList {
                                    add(DetailBreakdownRow("Output CGST", fmt(snapshot.outputCgstPaise)))
                                    add(DetailBreakdownRow("Output SGST", fmt(snapshot.outputSgstPaise)))
                                    add(DetailBreakdownRow("Output IGST", fmt(snapshot.outputIgstPaise)))
                                    add(DetailBreakdownRow("Total Input GST (ITC)", fmt(snapshot.inputGstPaise), valueColor = semantic.income))
                                    snapshot.gstSlabSummaries.forEach { slab ->
                                        add(
                                            DetailBreakdownRow(
                                                label = "Slab ${slab.ratePercent.toInt()}% (${slab.entryCount} entries)",
                                                value = fmt(slab.netGstPaise),
                                                subtitle = "Out: ${fmt(slab.outputGstPaise)} · In: ${fmt(slab.inputGstPaise)}"
                                            )
                                        )
                                    }
                                }
                            )
                        }
                        .testTag("business_gst_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Net GST Payable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                fmt(snapshot.netGstPayablePaise),
                                style = SpendWiseTextStyles.AmountCard,
                                color = if (snapshot.netGstPayablePaise >= 0L) semantic.warning else semantic.income
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Output GST: ${fmt(snapshot.outputGstPaise)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Input ITC: ${fmt(snapshot.inputGstPaise)}", style = MaterialTheme.typography.bodySmall, color = semantic.income)
                        }
                    }
                }
            }
        }

        // Receivables / Payables / Overdue KPIs (all clickable)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BusinessMiniTile(
                    label = "Receivables",
                    value = fmt(snapshot.totalReceivablesPaise),
                    subtitle = if (snapshot.overdueReceivablesCount > 0) "${snapshot.overdueReceivablesCount} overdue" else "Unpaid sales",
                    valueColor = semantic.income,
                    modifier = Modifier.weight(1f),
                    testTag = "business_receivables_tile",
                    onClick = {
                        val list = snapshot.entries.filter { it.kind == BusinessEntryKind.SALE && BusinessFinanceCalculator.outstandingAmountPaise(it) > 0L }
                        detailPayload = MetricDetailPayload(
                            title = "Pending Receivables",
                            highlightValue = fmt(snapshot.totalReceivablesPaise),
                            subtitle = "Overdue: ${fmt(snapshot.overdueReceivablesPaise)}",
                            rows = list.map { e ->
                                DetailBreakdownRow(
                                    label = e.partyName.ifBlank { e.title },
                                    value = fmt(BusinessFinanceCalculator.outstandingAmountPaise(e)),
                                    subtitle = e.invoiceNumber.ifBlank { e.title },
                                    onClick = {
                                        editingEntry = e
                                        showEditorSheet = true
                                    }
                                )
                            }
                        )
                    }
                )
                BusinessMiniTile(
                    label = "Payables",
                    value = fmt(snapshot.totalPayablesPaise),
                    subtitle = "Unpaid bills",
                    valueColor = semantic.expense,
                    modifier = Modifier.weight(1f),
                    testTag = "business_payables_tile",
                    onClick = {
                        val list = snapshot.entries.filter { it.kind != BusinessEntryKind.SALE && BusinessFinanceCalculator.outstandingAmountPaise(it) > 0L }
                        detailPayload = MetricDetailPayload(
                            title = "Pending Payables",
                            highlightValue = fmt(snapshot.totalPayablesPaise),
                            subtitle = "Unpaid COGS & operating expenses",
                            rows = list.map { e ->
                                DetailBreakdownRow(
                                    label = e.partyName.ifBlank { e.title },
                                    value = fmt(BusinessFinanceCalculator.outstandingAmountPaise(e)),
                                    subtitle = "${e.kind.shortLabel} · ${e.title}",
                                    onClick = {
                                        editingEntry = e
                                        showEditorSheet = true
                                    }
                                )
                            }
                        )
                    }
                )
            }
        }

        // Monthly Revenue vs Outflow bars (clickable)
        if (snapshot.monthlyBars.isNotEmpty()) {
            item {
                val maxVal = snapshot.monthlyBars.maxOfOrNull { maxOf(it.revenuePaise, it.outflowPaise) }?.coerceAtLeast(1L) ?: 1L
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Monthly Revenue vs Outflow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            snapshot.monthlyBars.forEach { bar ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            detailPayload = MetricDetailPayload(
                                                title = "Month: ${bar.label}",
                                                highlightValue = fmt(bar.netProfitPaise, plus = true),
                                                formula = "Net = Revenue − (COGS + OpEx)",
                                                highlightColor = if (bar.netProfitPaise >= 0L) semantic.income else semantic.expense,
                                                rows = listOf(
                                                    DetailBreakdownRow("Revenue", fmt(bar.revenuePaise), valueColor = semantic.income),
                                                    DetailBreakdownRow("Outflow (COGS + OpEx)", fmt(bar.outflowPaise), valueColor = semantic.expense),
                                                    DetailBreakdownRow("Net Profit", fmt(bar.netProfitPaise, plus = true), valueColor = if (bar.netProfitPaise >= 0L) semantic.income else semantic.expense)
                                                )
                                            )
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(84.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .width(12.dp)
                                                .height((84f * (bar.revenuePaise.toFloat() / maxVal)).coerceAtLeast(4f).dp)
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(semantic.income)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(12.dp)
                                                .height((84f * (bar.outflowPaise.toFloat() / maxVal)).coerceAtLeast(4f).dp)
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(semantic.expense)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(bar.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Entry List Header + Filter Chips
        item {
            SectionHeader(
                title = "Ledger & Invoices",
                actionLabel = "+ Add Entry",
                onActionClick = {
                    editingEntry = null
                    showEditorSheet = true
                }
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusinessFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) },
                        modifier = Modifier.testTag("business_filter_${f.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = "No business entries yet",
                    subtitle = "Log sales invoices, COGS, and operating expenses with live GST (CGST/SGST/IGST) calculations and receivable tracking.",
                    actionLabel = "Add First Entry",
                    onAction = {
                        editingEntry = null
                        showEditorSheet = true
                    },
                    showIllustration = false
                )
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                BusinessEntryCard(
                    entry = entry,
                    fmt = { fmt(it) },
                    dateFormat = state.settings.dateFormat,
                    onClick = {
                        val outstanding = BusinessFinanceCalculator.outstandingAmountPaise(entry)
                        detailPayload = MetricDetailPayload(
                            title = entry.title,
                            highlightValue = fmt(entry.totalAmountPaise),
                            subtitle = "${entry.kind.label} · ${entry.status.label}",
                            rows = listOf(
                                DetailBreakdownRow("Party", entry.partyName.ifBlank { "-" }),
                                DetailBreakdownRow("Invoice #", entry.invoiceNumber.ifBlank { "-" }),
                                DetailBreakdownRow("Taxable Base", fmt(entry.baseAmountPaise)),
                                DetailBreakdownRow("GST (${entry.gstRatePercent.toInt()}%)", fmt(entry.gstAmountPaise), subtitle = if (entry.isInterState) "IGST" else "CGST + SGST"),
                                DetailBreakdownRow("Paid", fmt(entry.totalAmountPaise - outstanding), valueColor = semantic.income),
                                DetailBreakdownRow("Outstanding", fmt(outstanding), valueColor = if (outstanding > 0L) semantic.warning else semantic.income)
                            )
                        )
                    },
                    onEdit = {
                        editingEntry = entry
                        showEditorSheet = true
                    },
                    onDelete = { deleteConfirmEntry = entry }
                )
            }
        }
    }

    if (showEditorSheet) {
        BusinessEntryEditorSheet(
            modeId = state.activeMode.id,
            existing = editingEntry,
            gstEnabledDefault = state.modeSettings.gstEnabled,
            defaultGstRate = state.modeSettings.defaultGstRatePercent,
            defaultInterState = state.modeSettings.gstInterState,
            onDismiss = { showEditorSheet = false },
            onSave = {
                onSaveEntry(it)
                showEditorSheet = false
            }
        )
    }

    detailPayload?.let { MetricDetailBottomSheet(payload = it, onDismiss = { detailPayload = null }) }

    deleteConfirmEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteConfirmEntry = null },
            title = { Text("Delete Entry?") },
            text = { Text("Remove \"${entry.title}\" from your business ledger?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEntry(entry)
                    deleteConfirmEntry = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmEntry = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BusinessMiniTile(
    label: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = SpendWiseTextStyles.AmountCard, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BusinessEntryCard(
    entry: BusinessEntryEntity,
    fmt: (Long) -> String,
    dateFormat: com.example.domain.model.DateFormatOption,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val isSale = entry.kind == BusinessEntryKind.SALE
    val amtColor = if (isSale) semantic.income else semantic.expense
    val statusColor = when (entry.status) {
        BusinessPaymentStatus.PAID -> semantic.income
        BusinessPaymentStatus.PENDING -> semantic.expense
        BusinessPaymentStatus.PARTIAL -> semantic.warning
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("business_entry_${entry.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = amtColor)
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = buildString {
                        append(entry.kind.shortLabel)
                        if (entry.partyName.isNotBlank()) append(" · ${entry.partyName}")
                        append(" · ${DateUtils.formatDate(entry.dateMillis, dateFormat)}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.14f)) {
                        Text(entry.status.label, style = MaterialTheme.typography.labelSmall, color = statusColor, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    if (entry.gstAmountPaise > 0L) {
                        Text("GST ${entry.gstRatePercent.toInt()}%: ${fmt(entry.gstAmountPaise)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(fmt(entry.totalAmountPaise), style = SpendWiseTextStyles.AmountRow, color = amtColor)
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("business_edit_${entry.id}")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit entry", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("business_delete_${entry.id}")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete entry", modifier = Modifier.size(18.dp), tint = semantic.expense)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BusinessEntryEditorSheet(
    modeId: Long,
    existing: BusinessEntryEntity?,
    gstEnabledDefault: Boolean,
    defaultGstRate: Double,
    defaultInterState: Boolean,
    onDismiss: () -> Unit,
    onSave: (BusinessEntryEntity) -> Unit
) {
    var kind by remember { mutableStateOf(existing?.kind ?: BusinessEntryKind.SALE) }
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var party by remember { mutableStateOf(existing?.partyName.orEmpty()) }
    var invoiceNo by remember { mutableStateOf(existing?.invoiceNumber.orEmpty()) }
    var amountText by remember {
        mutableStateOf(
            existing?.let {
                MoneyFormatter.paiseToEditableString(if (it.gstInclusive) it.totalAmountPaise else it.baseAmountPaise)
            }.orEmpty()
        )
    }
    var gstRate by remember { mutableStateOf(existing?.gstRatePercent ?: if (gstEnabledDefault) defaultGstRate else 0.0) }
    var gstInclusive by remember { mutableStateOf(existing?.gstInclusive ?: false) }
    var isInterState by remember { mutableStateOf(existing?.isInterState ?: defaultInterState) }
    var status by remember { mutableStateOf(existing?.status ?: BusinessPaymentStatus.PAID) }
    var partialPaidText by remember { mutableStateOf(existing?.let { MoneyFormatter.paiseToEditableString(it.paidAmountPaise) }.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    val inputPaise = MoneyFormatter.parseRupeeInputToPaise(amountText) ?: 0L
    val breakdown = BusinessFinanceCalculator.calculateGst(inputPaise, gstRate, gstInclusive, isInterState)
    val partialPaise = MoneyFormatter.parseRupeeInputToPaise(partialPaidText) ?: 0L
    val canSave = title.isNotBlank() && breakdown.totalAmountPaise > 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (existing == null) "Add Business Entry" else "Edit Business Entry", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BusinessEntryKind.entries.forEach { k ->
                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.shortLabel) })
                }
            }

            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Item") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("business_title_input"))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("Client / Vendor") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = invoiceNo, onValueChange = { invoiceNo = it }, label = { Text("Invoice #") }, singleLine = true, modifier = Modifier.weight(0.75f))
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text(if (gstInclusive) "Gross Amount incl. GST (₹)" else "Taxable Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("business_amount_input")
            )

            Text("GST Rate Slab", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GstSlabs.PRESETS.forEach { rate ->
                    FilterChip(selected = gstRate == rate, onClick = { gstRate = rate }, label = { Text("${rate.toInt()}%") })
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Amount includes GST", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = gstInclusive, onCheckedChange = { gstInclusive = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Inter-State (IGST instead of CGST/SGST)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isInterState, onCheckedChange = { isInterState = it })
            }

            if (breakdown.totalAmountPaise > 0L) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Base: ${MoneyFormatter.formatInr(breakdown.baseAmountPaise)}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = if (isInterState) "IGST: ${MoneyFormatter.formatInr(breakdown.igstPaise)}"
                            else "CGST: ${MoneyFormatter.formatInr(breakdown.cgstPaise)} · SGST: ${MoneyFormatter.formatInr(breakdown.sgstPaise)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("Total Invoice: ${MoneyFormatter.formatInr(breakdown.totalAmountPaise)}", style = SpendWiseTextStyles.AmountRow, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BusinessPaymentStatus.entries.forEach { st ->
                    FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                }
            }
            if (status == BusinessPaymentStatus.PARTIAL) {
                OutlinedTextField(
                    value = partialPaidText,
                    onValueChange = { partialPaidText = it },
                    label = { Text("Amount Already Paid (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    val paid = when (status) {
                        BusinessPaymentStatus.PAID -> breakdown.totalAmountPaise
                        BusinessPaymentStatus.PENDING -> 0L
                        BusinessPaymentStatus.PARTIAL -> partialPaise.coerceIn(0L, breakdown.totalAmountPaise)
                    }
                    onSave(
                        BusinessEntryEntity(
                            id = existing?.id ?: 0L,
                            modeId = existing?.modeId ?: modeId,
                            kind = kind,
                            title = title.trim(),
                            partyName = party.trim(),
                            invoiceNumber = invoiceNo.trim(),
                            totalAmountPaise = breakdown.totalAmountPaise,
                            baseAmountPaise = breakdown.baseAmountPaise,
                            gstAmountPaise = breakdown.gstAmountPaise,
                            gstRatePercent = gstRate,
                            gstInclusive = gstInclusive,
                            isInterState = isInterState,
                            status = status,
                            paidAmountPaise = paid,
                            dateMillis = existing?.dateMillis ?: System.currentTimeMillis(),
                            notes = notes.trim()
                        )
                    )
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_business_entry_button")
            ) {
                Text(if (existing == null) "Save Entry" else "Update Entry", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
