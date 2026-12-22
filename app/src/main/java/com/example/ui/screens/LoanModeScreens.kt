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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanPaymentEntity
import com.example.domain.analytics.LoanCalculator
import com.example.domain.analytics.LoanSummary
import com.example.domain.model.LoanCategory
import com.example.domain.model.LoanDirection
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
import com.example.ui.viewmodel.LoanModeUiState
import java.time.LocalDate

@Composable
fun LoanModeHomeScreen(
    state: LoanModeUiState,
    onOpenModeSwitcher: () -> Unit,
    onSaveLoan: (LoanEntity) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit,
    onSavePayment: (LoanPaymentEntity) -> Unit,
    onDeletePayment: (LoanPaymentEntity) -> Unit,
    bottomContentPadding: Dp = 96.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val snapshot = state.snapshot
    val hide = state.settings.hideBalances
    val trimZero = !state.settings.showDecimals
    fun fmt(paise: Long, plus: Boolean = false) =
        if (hide) "••••" else MoneyFormatter.formatInr(paise, showPlusSign = plus, trimZeroPaise = trimZero)

    var directionFilter by remember { mutableStateOf<LoanDirection?>(null) }
    var editingLoan by remember { mutableStateOf<LoanEntity?>(null) }
    var showAddLoanSheet by remember { mutableStateOf(false) }
    var paymentLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var scheduleLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }
    var deleteConfirmLoan by remember { mutableStateOf<LoanEntity?>(null) }

    val filteredLoans = remember(snapshot.loans, directionFilter) {
        if (directionFilter == null) snapshot.loans
        else snapshot.loans.filter { it.loan.direction == directionFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("loan_mode_home_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with shared Mode Switcher Pill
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
                        Text(
                            text = state.activeMode.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${snapshot.activeLoanCount} active · ${snapshot.completedLoanCount} closed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                ModeSwitcherPillButton(
                    activeMode = state.activeMode,
                    onClick = onOpenModeSwitcher
                )
            }
        }

        // Hero Debt / Lending Card (clickable for full breakdown)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        detailPayload = MetricDetailPayload(
                            title = "Loan Portfolio Summary",
                            highlightValue = fmt(snapshot.totalBorrowedRemainingPaise),
                            subtitle = "Total remaining debt across borrowed loans",
                            formula = "Remaining Debt = Borrowed Principal − Principal Repaid",
                            rows = listOf(
                                DetailBreakdownRow("Total Borrowed Principal", fmt(snapshot.totalBorrowedPrincipalPaise)),
                                DetailBreakdownRow("Total Lent Principal", fmt(snapshot.totalLentPrincipalPaise)),
                                DetailBreakdownRow("Remaining Borrowed", fmt(snapshot.totalBorrowedRemainingPaise), valueColor = semantic.expense),
                                DetailBreakdownRow("Remaining to Collect (Lent)", fmt(snapshot.totalLentRemainingPaise), valueColor = semantic.income),
                                DetailBreakdownRow("Principal Paid (All Loans)", fmt(snapshot.totalPrincipalPaidPaise), valueColor = semantic.income),
                                DetailBreakdownRow("All-Time Amount Paid", fmt(snapshot.totalPaidAllTimePaise)),
                                DetailBreakdownRow("Scheduled Interest Remaining", fmt(snapshot.totalInterestPayablePaise), valueColor = semantic.warning),
                                DetailBreakdownRow("Interest Saved via Prepay", fmt(snapshot.totalInterestSavedPaise), valueColor = semantic.income)
                            )
                        )
                    }
                    .testTag("loan_hero_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    semantic.heroGradientStart,
                                    semantic.heroGradientMid,
                                    semantic.heroGradientEnd
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "REMAINING DEBT",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Tap details",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = fmt(snapshot.totalBorrowedRemainingPaise),
                            style = SpendWiseTextStyles.AmountHero,
                            color = Color.White
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Monthly EMI Out", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(fmt(snapshot.totalMonthlyEmiOutflowPaise), style = SpendWiseTextStyles.AmountRow, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Lent Remaining", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                                Text(fmt(snapshot.totalLentRemainingPaise), style = SpendWiseTextStyles.AmountRow, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // 2x KPI Row (clickable)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LoanKpiTile(
                    label = "Total Interest",
                    value = fmt(snapshot.totalInterestPayablePaise),
                    subtitle = "Across borrowed",
                    valueColor = semantic.expense,
                    modifier = Modifier.weight(1f),
                    testTag = "loan_kpi_interest",
                    onClick = {
                        detailPayload = MetricDetailPayload(
                            title = "Total Interest Payable",
                            highlightValue = fmt(snapshot.totalInterestPayablePaise),
                            subtitle = "Projected reducing-balance interest after prepayments",
                            rows = snapshot.loans.filter { it.loan.direction == LoanDirection.TAKEN }.map { s ->
                                DetailBreakdownRow(
                                    label = s.loan.name,
                                    value = fmt(s.totalActualInterestWithPrepaymentsPaise),
                                    subtitle = "${String.format("%.2f", s.loan.annualInterestRatePercent)}% p.a. · ${s.monthsSaved} mo saved",
                                    valueColor = semantic.expense,
                                    onClick = { scheduleLoan = s }
                                )
                            }
                        )
                    }
                )
                LoanKpiTile(
                    label = "Interest Saved",
                    value = fmt(snapshot.totalInterestSavedPaise),
                    subtitle = "From prepayments",
                    valueColor = semantic.income,
                    modifier = Modifier.weight(1f),
                    testTag = "loan_kpi_saved",
                    onClick = {
                        detailPayload = MetricDetailPayload(
                            title = "Interest Saved via Prepayments",
                            highlightValue = fmt(snapshot.totalInterestSavedPaise),
                            subtitle = "Savings compared to original amortization schedule",
                            rows = snapshot.loans.map { s ->
                                DetailBreakdownRow(
                                    label = s.loan.name,
                                    value = fmt(s.interestSavedPaise),
                                    subtitle = "Prepaid: ${fmt(s.totalPrepaidPaise)} · ${s.monthsSaved} months shorter",
                                    valueColor = semantic.income,
                                    onClick = { scheduleLoan = s }
                                )
                            }
                        )
                    }
                )
            }
        }

        // Overdue / Due-Soon Alert Banner (clickable)
        if (snapshot.overdueCount > 0 || snapshot.dueSoonCount > 0) {
            item {
                val isOverdue = snapshot.overdueCount > 0
                val alertColor = if (isOverdue) semantic.expense else semantic.warning
                val alertBg = if (isOverdue) semantic.expenseContainer else semantic.warningContainer
                val alertLoans = snapshot.loans.filter { it.isOverdue || it.isDueSoon }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = alertBg,
                    border = BorderStroke(1.dp, alertColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            detailPayload = MetricDetailPayload(
                                title = if (isOverdue) "Overdue & Upcoming EMIs" else "EMIs Due Within 7 Days",
                                highlightValue = "${alertLoans.size} Loan${if (alertLoans.size == 1) "" else "s"}",
                                subtitle = "Tap any loan to view its amortization schedule",
                                highlightColor = alertColor,
                                rows = alertLoans.map { s ->
                                    DetailBreakdownRow(
                                        label = s.loan.name,
                                        value = fmt(s.monthlyEmiPaise),
                                        subtitle = "Due ${s.nextDueDate?.let { DateUtils.formatLocalDate(it, state.settings.dateFormat) } ?: "-"} • ${if (s.isOverdue) "OVERDUE" else "Due soon"}",
                                        valueColor = if (s.isOverdue) semantic.expense else semantic.warning,
                                        onClick = { scheduleLoan = s }
                                    )
                                }
                            )
                        }
                        .testTag("loan_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = alertColor)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isOverdue) "${snapshot.overdueCount} Overdue EMI${if (snapshot.overdueCount > 1) "s" else ""}" else "${snapshot.dueSoonCount} EMI${if (snapshot.dueSoonCount > 1) "s" else ""} Due Soon",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap to inspect upcoming due dates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section Header + Filter Chips + Add button
        item {
            SectionHeader(
                title = "Your Loans",
                actionLabel = "+ Add Loan",
                onActionClick = {
                    editingLoan = null
                    showAddLoanSheet = true
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = directionFilter == null,
                    onClick = { directionFilter = null },
                    label = { Text("All (${snapshot.loans.size})") },
                    modifier = Modifier.testTag("loan_filter_all")
                )
                FilterChip(
                    selected = directionFilter == LoanDirection.TAKEN,
                    onClick = { directionFilter = LoanDirection.TAKEN },
                    label = { Text("Borrowed") },
                    modifier = Modifier.testTag("loan_filter_taken")
                )
                FilterChip(
                    selected = directionFilter == LoanDirection.GIVEN,
                    onClick = { directionFilter = LoanDirection.GIVEN },
                    label = { Text("Lent") },
                    modifier = Modifier.testTag("loan_filter_given")
                )
            }
        }

        if (filteredLoans.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = "No loans tracked yet",
                    subtitle = "Add home, car, personal, or friends & family loans to calculate exact EMIs, amortization schedules, and prepayment interest savings.",
                    actionLabel = "Add First Loan",
                    onAction = {
                        editingLoan = null
                        showAddLoanSheet = true
                    },
                    showIllustration = false
                )
            }
        } else {
            items(filteredLoans, key = { it.loan.id }) { summary ->
                LoanSummaryCard(
                    summary = summary,
                    fmt = { p -> fmt(p) },
                    dateFormat = state.settings.dateFormat,
                    onOpenSchedule = { scheduleLoan = summary },
                    onRecordPayment = { paymentLoan = summary },
                    onEdit = {
                        editingLoan = summary.loan
                        showAddLoanSheet = true
                    },
                    onDelete = { deleteConfirmLoan = summary.loan }
                )
            }
        }
    }

    if (showAddLoanSheet) {
        LoanEditorBottomSheet(
            modeId = state.activeMode.id,
            existing = editingLoan,
            defaultRate = state.modeSettings.defaultInterestRatePercent,
            defaultTenure = state.modeSettings.defaultLoanTenureMonths,
            onDismiss = { showAddLoanSheet = false },
            onSave = {
                onSaveLoan(it)
                showAddLoanSheet = false
            }
        )
    }

    paymentLoan?.let { summary ->
        LoanPaymentBottomSheet(
            summary = summary,
            onDismiss = { paymentLoan = null },
            onSave = {
                onSavePayment(it)
                paymentLoan = null
            }
        )
    }

    scheduleLoan?.let { current ->
        val fresh = snapshot.loans.firstOrNull { it.loan.id == current.loan.id } ?: current
        LoanScheduleBottomSheet(
            summary = fresh,
            fmt = { p -> fmt(p) },
            dateFormat = state.settings.dateFormat,
            onDismiss = { scheduleLoan = null },
            onRecordPayment = {
                scheduleLoan = null
                paymentLoan = fresh
            },
            onDeletePayment = onDeletePayment
        )
    }

    detailPayload?.let { payload ->
        MetricDetailBottomSheet(payload = payload, onDismiss = { detailPayload = null })
    }

    deleteConfirmLoan?.let { loan ->
        AlertDialog(
            onDismissRequest = { deleteConfirmLoan = null },
            title = { Text("Delete Loan?") },
            text = { Text("Remove \"${loan.name}\" and all recorded EMI/prepayment history?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteLoan(loan)
                        deleteConfirmLoan = null
                    },
                    modifier = Modifier.testTag("confirm_delete_loan")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmLoan = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LoanKpiTile(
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
private fun LoanSummaryCard(
    summary: LoanSummary,
    fmt: (Long) -> String,
    dateFormat: com.example.domain.model.DateFormatOption,
    onOpenSchedule: () -> Unit,
    onRecordPayment: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val isBorrowed = summary.loan.direction == LoanDirection.TAKEN
    val badgeColor = when {
        summary.isCompleted -> semantic.income
        summary.isOverdue -> semantic.expense
        summary.isDueSoon -> semantic.warning
        isBorrowed -> MaterialTheme.colorScheme.primary
        else -> semantic.income
    }
    val badgeText = when {
        summary.isCompleted -> "Paid Off"
        summary.isOverdue -> "Overdue"
        summary.isDueSoon -> "Due Soon"
        isBorrowed -> "Borrowed"
        else -> "Lent"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenSchedule)
            .testTag("loan_card_${summary.loan.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(summary.loan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = buildString {
                                append(summary.loan.category.label)
                                if (summary.loan.lenderOrBorrower.isNotBlank()) append(" · ${summary.loan.lenderOrBorrower}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = badgeColor.copy(alpha = 0.14f)) {
                    Text(badgeText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = badgeColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Remaining Principal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt(summary.remainingPrincipalPaise), style = SpendWiseTextStyles.AmountCard, color = MaterialTheme.colorScheme.onSurface)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Monthly EMI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt(summary.monthlyEmiPaise), style = SpendWiseTextStyles.AmountRow, color = badgeColor)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { (summary.paidPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
                    color = badgeColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${String.format("%.1f", summary.paidPercent)}% repaid · ${String.format("%.2f", summary.loan.annualInterestRatePercent)}% p.a.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = summary.nextDueDate?.let { "Next: ${DateUtils.formatLocalDate(it, dateFormat)}" } ?: "Completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (summary.interestSavedPaise > 0L) {
                Text(
                    text = "Saved ${fmt(summary.interestSavedPaise)} interest (${summary.monthsSaved} mo earlier payoff)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = semantic.income
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onRecordPayment,
                    enabled = !summary.isCompleted,
                    modifier = Modifier.testTag("loan_pay_button_${summary.loan.id}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Log EMI / Prepay")
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("loan_edit_${summary.loan.id}")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit loan", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("loan_delete_${summary.loan.id}")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete loan", tint = semantic.expense, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoanEditorBottomSheet(
    modeId: Long,
    existing: LoanEntity?,
    defaultRate: Double,
    defaultTenure: Int,
    onDismiss: () -> Unit,
    onSave: (LoanEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var party by remember { mutableStateOf(existing?.lenderOrBorrower.orEmpty()) }
    var direction by remember { mutableStateOf(existing?.direction ?: LoanDirection.TAKEN) }
    var category by remember { mutableStateOf(existing?.category ?: LoanCategory.PERSONAL) }
    var principalText by remember { mutableStateOf(existing?.let { MoneyFormatter.paiseToEditableString(it.principalPaise) }.orEmpty()) }
    var rateText by remember { mutableStateOf(existing?.annualInterestRatePercent?.toString() ?: defaultRate.toString()) }
    var tenureText by remember { mutableStateOf(existing?.tenureMonths?.toString() ?: defaultTenure.toString()) }
    var emiDayText by remember { mutableStateOf((existing?.emiDayOfMonth ?: 5).toString()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    val parsedPrincipal = MoneyFormatter.parseRupeeInputToPaise(principalText) ?: 0L
    val parsedRate = (rateText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 60.0)
    val parsedTenure = (tenureText.toIntOrNull() ?: 0).coerceIn(0, 600)
    val previewEmi = LoanCalculator.calculateMonthlyEmiPaise(parsedPrincipal, parsedRate, parsedTenure)
    val previewInterest = LoanCalculator.buildAmortizationSchedule(
        parsedPrincipal, parsedRate, parsedTenure, LocalDate.now(), emiDayText.toIntOrNull() ?: 5
    ).sumOf { it.interestPaidPaise }
    val canSave = name.isNotBlank() && parsedPrincipal > 0L && parsedTenure > 0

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Add Loan" else "Edit Loan",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LoanDirection.entries.forEach { dir ->
                    FilterChip(
                        selected = direction == dir,
                        onClick = { direction = dir },
                        label = { Text(dir.shortLabel) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Loan Name") },
                placeholder = { Text("e.g. Home Loan HDFC") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("loan_name_input")
            )

            OutlinedTextField(
                value = party,
                onValueChange = { party = it },
                label = { Text(if (direction == LoanDirection.TAKEN) "Lender / Bank" else "Borrower Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LoanCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            OutlinedTextField(
                value = principalText,
                onValueChange = { principalText = it },
                label = { Text("Principal Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("loan_principal_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("Interest % p.a.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("loan_rate_input")
                )
                OutlinedTextField(
                    value = tenureText,
                    onValueChange = { tenureText = it },
                    label = { Text("Tenure (mo)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("loan_tenure_input")
                )
                OutlinedTextField(
                    value = emiDayText,
                    onValueChange = { emiDayText = it },
                    label = { Text("EMI Day") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            if (previewEmi > 0L) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Live EMI Preview", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(MoneyFormatter.formatInr(previewEmi) + " / month", style = SpendWiseTextStyles.AmountCard, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Total interest: ${MoneyFormatter.formatInr(previewInterest)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val loan = LoanEntity(
                        id = existing?.id ?: 0L,
                        modeId = existing?.modeId ?: modeId,
                        name = name.trim(),
                        lenderOrBorrower = party.trim(),
                        direction = direction,
                        category = category,
                        principalPaise = parsedPrincipal,
                        annualInterestRatePercent = parsedRate,
                        tenureMonths = parsedTenure.coerceAtLeast(1),
                        startDateMillis = existing?.startDateMillis ?: System.currentTimeMillis(),
                        emiDayOfMonth = (emiDayText.toIntOrNull() ?: 5).coerceIn(1, 28),
                        notes = notes.trim()
                    )
                    onSave(loan)
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_loan_button")
            ) {
                Text(if (existing == null) "Save Loan" else "Update Loan", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoanPaymentBottomSheet(
    summary: LoanSummary,
    onDismiss: () -> Unit,
    onSave: (LoanPaymentEntity) -> Unit
) {
    var isPrepayment by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf(MoneyFormatter.paiseToEditableString(summary.monthlyEmiPaise)) }
    var notes by remember { mutableStateOf("") }
    val amountPaise = MoneyFormatter.parseRupeeInputToPaise(amountText) ?: 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Log Payment · ${summary.loan.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mark as Extra Prepayment", style = MaterialTheme.typography.titleSmall)
                    Text("Directly reduces principal & saves future interest", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = isPrepayment, onCheckedChange = { isPrepayment = it })
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("loan_payment_amount_input")
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        LoanPaymentEntity(
                            modeId = summary.loan.modeId,
                            loanId = summary.loan.id,
                            amountPaise = amountPaise,
                            isPrepayment = isPrepayment,
                            paymentDateMillis = System.currentTimeMillis(),
                            notes = notes.trim()
                        )
                    )
                },
                enabled = amountPaise > 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_loan_payment_button")
            ) {
                Text(if (isPrepayment) "Record Prepayment" else "Record EMI Payment", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoanScheduleBottomSheet(
    summary: LoanSummary,
    fmt: (Long) -> String,
    dateFormat: com.example.domain.model.DateFormatOption,
    onDismiss: () -> Unit,
    onRecordPayment: () -> Unit,
    onDeletePayment: (LoanPaymentEntity) -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    var showPaymentsTab by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(summary.loan.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                text = "Principal ${fmt(summary.loan.principalPaise)} · ${String.format("%.2f", summary.loan.annualInterestRatePercent)}% p.a. · Payoff ${DateUtils.formatLocalDate(summary.projectedPayoffDate, dateFormat)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showPaymentsTab, onClick = { showPaymentsTab = false }, label = { Text("Schedule (${summary.schedule.size})") })
                FilterChip(selected = showPaymentsTab, onClick = { showPaymentsTab = true }, label = { Text("Payments (${summary.payments.size})") })
            }

            if (!showPaymentsTab) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    Text("#", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp), fontWeight = FontWeight.Bold)
                    Text("Principal", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text("Interest", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text("Balance", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                }
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                    items(summary.schedule, key = { it.installmentNumber }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${row.installmentNumber}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fmt(row.principalPaidPaise + row.prepaymentPaise), style = MaterialTheme.typography.labelMedium, color = semantic.income)
                                if (row.prepaymentPaise > 0L) {
                                    Text("incl. ${fmt(row.prepaymentPaise)} prepay", style = MaterialTheme.typography.labelSmall, color = semantic.income)
                                }
                            }
                            Text(fmt(row.interestPaidPaise), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), color = semantic.expense)
                            Text(fmt(row.closingBalancePaise), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            } else {
                if (summary.payments.isEmpty()) {
                    Text("No payments logged yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
                        items(summary.payments, key = { it.id }) { pay ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (pay.isPrepayment) "Extra Prepayment" else "EMI Payment", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(DateUtils.formatDate(pay.paymentDateMillis, dateFormat) + (if (pay.notes.isNotBlank()) " · ${pay.notes}" else ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(fmt(pay.amountPaise), style = SpendWiseTextStyles.AmountRow, color = semantic.income)
                                IconButton(onClick = { onDeletePayment(pay) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete payment", tint = semantic.expense, modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }

            if (!summary.isCompleted) {
                OutlinedButton(
                    onClick = onRecordPayment,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Log EMI / Prepayment")
                }
            }
        }
    }
}
