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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ModeRecordEntity
import com.example.domain.analytics.RentalPropertyCalculator
import com.example.domain.analytics.RentalPropertySummary
import com.example.domain.analytics.SavingsGoalCalculator
import com.example.domain.analytics.SavingsGoalSummary
import com.example.domain.analytics.SplitBillCalculator
import com.example.domain.analytics.TravelBudgetCalculator
import com.example.domain.model.SplitType
import com.example.domain.model.TravelCategories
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
import com.example.ui.viewmodel.SpecializedRecordsUiState
import java.time.LocalDate
import java.time.ZoneId

@Composable
private fun ModeHeaderRow(
    state: SpecializedRecordsUiState,
    subtitle: String,
    onOpenModeSwitcher: () -> Unit
) {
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
                Text(state.activeMode.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        ModeSwitcherPillButton(activeMode = state.activeMode, onClick = onOpenModeSwitcher)
    }
}

@Composable
private fun ModeHeroCard(
    eyebrow: String,
    heroValue: String,
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
    testTag: String,
    onClick: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(semantic.heroGradientStart, semantic.heroGradientMid, semantic.heroGradientEnd)))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(eyebrow, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.82f))
                Text(heroValue, style = SpendWiseTextStyles.AmountHero, color = Color.White)
                HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(leftLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                        Text(leftValue, style = SpendWiseTextStyles.AmountRow, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(rightLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                        Text(rightValue, style = SpendWiseTextStyles.AmountRow, color = Color.White)
                    }
                }
            }
        }
    }
}

// ===========================================================================
// 1. SAVINGS GOALS & SIP MODE
// ===========================================================================

@Composable
fun SavingsGoalsHomeScreen(
    state: SpecializedRecordsUiState,
    onOpenModeSwitcher: () -> Unit,
    onSaveRecord: (ModeRecordEntity, String) -> Unit,
    onDeleteRecord: (ModeRecordEntity, String) -> Unit,
    bottomContentPadding: Dp = 96.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val snap = state.goalsSnapshot
    val hide = state.settings.hideBalances
    val trim = !state.settings.showDecimals
    fun fmt(p: Long) = if (hide) "••••" else MoneyFormatter.formatInr(p, trimZeroPaise = trim)

    var editingGoal by remember { mutableStateOf<ModeRecordEntity?>(null) }
    var showGoalSheet by remember { mutableStateOf(false) }
    var contribGoal by remember { mutableStateOf<SavingsGoalSummary?>(null) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("savings_goals_home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ModeHeaderRow(state, "${snap.achievedCount}/${snap.goals.size} goals reached", onOpenModeSwitcher)
        }
        item {
            ModeHeroCard(
                eyebrow = "TOTAL SAVED TOWARDS GOALS",
                heroValue = fmt(snap.totalSavedPaise),
                leftLabel = "Target Total",
                leftValue = fmt(snap.totalTargetPaise),
                rightLabel = "Monthly SIP Needed",
                rightValue = fmt(snap.totalMonthlySipNeededPaise),
                testTag = "goals_hero_card",
                onClick = {
                    detailPayload = MetricDetailPayload(
                        title = "Savings Goals Breakdown",
                        highlightValue = "${String.format("%.1f", snap.overallProgressPercent)}%",
                        subtitle = "Overall funding progress across ${snap.goals.size} goal(s)",
                        formula = "PMT = (FV − PV·(1+r)^n) · r / ((1+r)^n − 1)",
                        rows = listOf(
                            DetailBreakdownRow("Total Saved", fmt(snap.totalSavedPaise), valueColor = semantic.income),
                            DetailBreakdownRow("Total Target", fmt(snap.totalTargetPaise)),
                            DetailBreakdownRow("Remaining Shortfall", fmt(snap.totalRemainingPaise), valueColor = semantic.warning),
                            DetailBreakdownRow("Total Monthly SIP Needed", fmt(snap.totalMonthlySipNeededPaise), valueColor = primaryColor)
                        )
                    )
                }
            )
        }
        item {
            SectionHeader(title = "Your Goals", actionLabel = "+ Add Goal", onActionClick = { editingGoal = null; showGoalSheet = true })
        }
        if (snap.goals.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = "No savings goals yet",
                    subtitle = "Set a target, deadline, and expected annual return % to compute your exact required monthly & weekly SIP.",
                    actionLabel = "Create First Goal",
                    onAction = { editingGoal = null; showGoalSheet = true },
                    showIllustration = false
                )
            }
        } else {
            items(snap.goals, key = { it.goal.id }) { g ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            detailPayload = MetricDetailPayload(
                                title = g.goal.title,
                                highlightValue = fmt(g.currentSavedPaise),
                                subtitle = "Target ${fmt(g.targetAmountPaise)} · ${String.format("%.1f", g.expectedAnnualReturnPercent)}% expected return",
                                formula = "Est. Completion: ${g.estimatedCompletionDate?.let { DateUtils.formatLocalDate(it, state.settings.dateFormat) } ?: "-"}",
                                rows = buildList {
                                    add(DetailBreakdownRow("Remaining", fmt(g.remainingPaise)))
                                    add(DetailBreakdownRow("Monthly SIP Required", fmt(g.requiredMonthlySipPaise), valueColor = primaryColor))
                                    add(DetailBreakdownRow("Weekly Equivalent", fmt(g.requiredWeeklyPaise)))
                                    add(DetailBreakdownRow("Months Remaining", "${g.monthsRemaining} mo"))
                                    g.contributions.forEach { c ->
                                        add(DetailBreakdownRow("Contribution · ${DateUtils.formatDate(c.dateMillis, state.settings.dateFormat)}", fmt(c.amountPaise), valueColor = semantic.income))
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(g.goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("${String.format("%.1f", g.progressPercent)}%", style = SpendWiseTextStyles.AmountRow, color = if (g.isAchieved) semantic.income else MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(
                            progress = { (g.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)),
                            color = if (g.isAchieved) semantic.income else MaterialTheme.colorScheme.primary
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${fmt(g.currentSavedPaise)} of ${fmt(g.targetAmountPaise)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("SIP: ${fmt(g.requiredMonthlySipPaise)}/mo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { contribGoal = g }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Savings")
                            }
                            Row {
                                IconButton(onClick = { editingGoal = g.goal; showGoalSheet = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit goal", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteRecord(g.goal, "Goal") }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = semantic.expense, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGoalSheet) {
        GoalEditorSheet(state.activeMode.id, editingGoal, state.modeSettings.defaultExpectedReturnPercent, { showGoalSheet = false }) {
            onSaveRecord(it, "Goal")
            showGoalSheet = false
        }
    }
    contribGoal?.let { g ->
        SimpleAmountSheet("Add Savings · ${g.goal.title}", "Save Contribution", { contribGoal = null }) { amountPaise, note ->
            onSaveRecord(
                ModeRecordEntity(
                    modeId = state.activeMode.id,
                    recordType = SavingsGoalCalculator.RECORD_GOAL_CONTRIB,
                    title = "Contribution",
                    parentId = g.goal.id,
                    amountPaise = amountPaise,
                    dateMillis = System.currentTimeMillis(),
                    notes = note
                ),
                "Contribution"
            )
            contribGoal = null
        }
    }
    detailPayload?.let { MetricDetailBottomSheet(it) { detailPayload = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorSheet(
    modeId: Long,
    existing: ModeRecordEntity?,
    defaultReturn: Double,
    onDismiss: () -> Unit,
    onSave: (ModeRecordEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var targetText by remember { mutableStateOf(existing?.let { MoneyFormatter.paiseToEditableString(it.amountPaise) }.orEmpty()) }
    var initialText by remember { mutableStateOf(existing?.let { MoneyFormatter.paiseToEditableString(it.secondaryAmountPaise) }.orEmpty()) }
    var monthsText by remember { mutableStateOf("12") }
    var rateText by remember { mutableStateOf(existing?.ratePercent?.takeIf { it > 0.0 }?.toString() ?: defaultReturn.toString()) }

    val target = MoneyFormatter.parseRupeeInputToPaise(targetText) ?: 0L
    val initial = MoneyFormatter.parseRupeeInputToPaise(initialText) ?: 0L
    val months = (monthsText.toIntOrNull() ?: 12).coerceIn(1, 600)
    val rate = (rateText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 50.0)
    val previewSip = SavingsGoalCalculator.calculateRequiredMonthlySipPaise(target, initial, months, rate)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (existing == null) "New Savings Goal" else "Edit Goal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(title, { title = it }, label = { Text("Goal Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(targetText, { targetText = it }, label = { Text("Target Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(initialText, { initialText = it }, label = { Text("Already Saved (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(monthsText, { monthsText = it }, label = { Text("Timeline (months)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(rateText, { rateText = it }, label = { Text("Expected Return %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            if (previewSip > 0L) {
                Text("Required Monthly SIP: ${MoneyFormatter.formatInr(previewSip)}", style = SpendWiseTextStyles.AmountRow, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {
                    val deadlineMillis = LocalDate.now().plusMonths(months.toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    onSave(
                        ModeRecordEntity(
                            id = existing?.id ?: 0L,
                            modeId = existing?.modeId ?: modeId,
                            recordType = SavingsGoalCalculator.RECORD_GOAL,
                            title = title.trim(),
                            amountPaise = target,
                            secondaryAmountPaise = initial,
                            ratePercent = rate,
                            targetDateMillis = existing?.targetDateMillis?.takeIf { it > 0L && monthsText == "12" } ?: deadlineMillis
                        )
                    )
                },
                enabled = title.isNotBlank() && target > 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Save Goal") }
        }
    }
}

// ===========================================================================
// 2. TRIP & TRAVEL MODE
// ===========================================================================

@Composable
fun TripTravelHomeScreen(
    state: SpecializedRecordsUiState,
    onOpenModeSwitcher: () -> Unit,
    onSaveRecord: (ModeRecordEntity, String) -> Unit,
    onDeleteRecord: (ModeRecordEntity, String) -> Unit,
    bottomContentPadding: Dp = 96.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val snap = state.travelSnapshot
    val hide = state.settings.hideBalances
    val trim = !state.settings.showDecimals
    fun fmt(p: Long) = if (hide) "••••" else MoneyFormatter.formatInr(p, trimZeroPaise = trim)

    var showExpenseSheet by remember { mutableStateOf(false) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("trip_travel_home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ModeHeaderRow(state, "FX: 1 ${snap.currencyCode} = ₹${String.format("%.2f", snap.exchangeRate)}", onOpenModeSwitcher) }
        item {
            ModeHeroCard(
                eyebrow = "REMAINING TRIP BUDGET",
                heroValue = fmt(snap.remainingBudgetPaise),
                leftLabel = "Spent",
                leftValue = fmt(snap.totalSpentPaise),
                rightLabel = "Daily Burn",
                rightValue = fmt(snap.dailyBurnRatePaise) + "/day",
                testTag = "trip_hero_card",
                onClick = {
                    detailPayload = MetricDetailPayload(
                        title = "Trip Budget Projection",
                        highlightValue = fmt(snap.projectedTotalPaise),
                        subtitle = "Projected total over ${snap.totalTripDays} trip day(s)",
                        formula = "Projected = Spent + (Daily Burn × Remaining Days)",
                        rows = listOf(
                            DetailBreakdownRow("Total Budget", fmt(snap.budgetPaise)),
                            DetailBreakdownRow("Total Spent", fmt(snap.totalSpentPaise), valueColor = semantic.expense),
                            DetailBreakdownRow("Remaining Budget", fmt(snap.remainingBudgetPaise), valueColor = if (snap.remainingBudgetPaise >= 0L) semantic.income else semantic.expense),
                            DetailBreakdownRow("Safe Daily Allowance", fmt(snap.safeDailyRemainingPaise)),
                            DetailBreakdownRow("Elapsed Days", "${snap.elapsedDays} days"),
                            DetailBreakdownRow("Currency Rate", "1 ${snap.currencyCode} = ₹${snap.exchangeRate}")
                        )
                    )
                }
            )
        }
        if (snap.categoryBreakdown.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Category Spend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        snap.categoryBreakdown.forEach { cat ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val matching = snap.expenses.filter { it.category.ifBlank { "Other" } == cat.category }
                                        detailPayload = MetricDetailPayload(
                                            title = cat.category,
                                            highlightValue = fmt(cat.amountPaise),
                                            subtitle = "${String.format("%.1f", cat.percentage)}% of trip spend (${cat.count} items)",
                                            rows = matching.map { e -> DetailBreakdownRow(e.title, fmt(e.amountPaise), subtitle = DateUtils.formatDate(e.dateMillis, state.settings.dateFormat)) }
                                        )
                                    }
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat.category, style = MaterialTheme.typography.bodyMedium)
                                    Text("${fmt(cat.amountPaise)} (${String.format("%.0f", cat.percentage)}%)", style = MaterialTheme.typography.labelMedium)
                                }
                                LinearProgressIndicator(
                                    progress = { (cat.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            SectionHeader(title = "Trip Expenses", actionLabel = "+ Add Expense", onActionClick = { showExpenseSheet = true })
        }
        if (snap.expenses.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = "No trip expenses yet",
                    subtitle = "Log flights, lodging, dining, and activities in INR or your destination currency.",
                    actionLabel = "Add Trip Expense",
                    onAction = { showExpenseSheet = true },
                    showIllustration = false
                )
            }
        } else {
            items(snap.expenses, key = { it.id }) { e ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${e.category} · ${DateUtils.formatDate(e.dateMillis, state.settings.dateFormat)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(fmt(e.amountPaise), style = SpendWiseTextStyles.AmountRow, color = semantic.expense)
                        IconButton(onClick = { onDeleteRecord(e, "Expense") }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete expense", tint = semantic.expense, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showExpenseSheet) {
        TripExpenseSheet(state.activeMode.id, snap.currencyCode, snap.exchangeRate, { showExpenseSheet = false }) {
            onSaveRecord(it, "Trip Expense")
            showExpenseSheet = false
        }
    }
    detailPayload?.let { MetricDetailBottomSheet(it) { detailPayload = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripExpenseSheet(
    modeId: Long,
    currencyCode: String,
    fxRate: Double,
    onDismiss: () -> Unit,
    onSave: (ModeRecordEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TravelCategories.PRESETS.first()) }
    var amountText by remember { mutableStateOf("") }
    var useForeignCurrency by remember { mutableStateOf(currencyCode != "INR") }

    val inrPaise = if (useForeignCurrency) {
        TravelBudgetCalculator.convertForeignToInrPaise(amountText.toDoubleOrNull() ?: 0.0, fxRate)
    } else {
        MoneyFormatter.parseRupeeInputToPaise(amountText) ?: 0L
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Add Trip Expense", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(title, { title = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TravelCategories.PRESETS.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            if (currencyCode != "INR") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = useForeignCurrency, onClick = { useForeignCurrency = true }, label = { Text("In $currencyCode") })
                    FilterChip(selected = !useForeignCurrency, onClick = { useForeignCurrency = false }, label = { Text("In INR (₹)") })
                }
            }
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text(if (useForeignCurrency) "Amount ($currencyCode)" else "Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (useForeignCurrency && inrPaise > 0L) {
                Text("Converted: ${MoneyFormatter.formatInr(inrPaise)} (@ ₹$fxRate/$currencyCode)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {
                    onSave(
                        ModeRecordEntity(
                            modeId = modeId,
                            recordType = TravelBudgetCalculator.RECORD_TRIP_EXPENSE,
                            title = title.trim(),
                            category = category,
                            amountPaise = inrPaise,
                            dateMillis = System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.isNotBlank() && inrPaise > 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Save Expense") }
        }
    }
}

// ===========================================================================
// 3. SPLIT BILL & DEBT SIMPLIFICATION MODE
// ===========================================================================

@Composable
fun SplitBillHomeScreen(
    state: SpecializedRecordsUiState,
    onOpenModeSwitcher: () -> Unit,
    onSaveRecord: (ModeRecordEntity, String) -> Unit,
    onDeleteRecord: (ModeRecordEntity, String) -> Unit,
    bottomContentPadding: Dp = 96.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val snap = state.splitSnapshot
    val hide = state.settings.hideBalances
    val trim = !state.settings.showDecimals
    fun fmt(p: Long, plus: Boolean = false) = if (hide) "••••" else MoneyFormatter.formatInr(p, showPlusSign = plus, trimZeroPaise = trim)

    var showSplitSheet by remember { mutableStateOf(false) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("split_bill_home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ModeHeaderRow(state, "${snap.members.size} members · ${snap.settlements.size} transfers to settle", onOpenModeSwitcher) }
        item {
            ModeHeroCard(
                eyebrow = "TOTAL GROUP SPEND",
                heroValue = fmt(snap.totalGroupSpendPaise),
                leftLabel = "Members",
                leftValue = "${snap.members.size}",
                rightLabel = "Settlements",
                rightValue = "${snap.settlements.size} transfer${if (snap.settlements.size == 1) "" else "s"}",
                testTag = "split_hero_card",
                onClick = {
                    detailPayload = MetricDetailPayload(
                        title = "Member Balances",
                        highlightValue = fmt(snap.totalGroupSpendPaise),
                        subtitle = "Positive = gets back · Negative = owes group",
                        formula = "Net Balance = Total Paid − Total Share Owed",
                        rows = snap.memberBalances.map { m ->
                            DetailBreakdownRow(
                                label = m.member,
                                value = fmt(m.netBalancePaise, plus = true),
                                subtitle = "Paid ${fmt(m.totalPaidPaise)} · Share ${fmt(m.totalOwedPaise)}",
                                valueColor = if (m.netBalancePaise >= 0L) semantic.income else semantic.expense
                            )
                        }
                    )
                }
            )
        }
        if (snap.settlements.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Simplified Settlement Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        snap.settlements.forEach { t ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${t.fromMember} → ${t.toMember}", style = MaterialTheme.typography.bodyMedium)
                                Text(fmt(t.amountPaise), style = SpendWiseTextStyles.AmountRow, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
        item { SectionHeader(title = "Shared Expenses", actionLabel = "+ Split Expense", onActionClick = { showSplitSheet = true }) }
        if (snap.expenses.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = "No shared bills yet",
                    subtitle = "Add dinner, rent, or trip expenses and split equally, by exact ₹, or by %. We auto-simplify who pays whom.",
                    actionLabel = "Add First Split",
                    onAction = { showSplitSheet = true },
                    showIllustration = false
                )
            }
        } else {
            items(snap.expenses, key = { it.id }) { e ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Paid by ${e.partyName} · ${e.metaText.substringBefore("|")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(fmt(e.amountPaise), style = SpendWiseTextStyles.AmountRow)
                        IconButton(onClick = { onDeleteRecord(e, "Split Expense") }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete split", tint = semantic.expense, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showSplitSheet) {
        SplitExpenseSheet(state.activeMode.id, snap.members.ifEmpty { listOf("You", "Friend 1", "Friend 2") }, { showSplitSheet = false }) {
            onSaveRecord(it, "Split Expense")
            showSplitSheet = false
        }
    }
    detailPayload?.let { MetricDetailBottomSheet(it) { detailPayload = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SplitExpenseSheet(
    modeId: Long,
    members: List<String>,
    onDismiss: () -> Unit,
    onSave: (ModeRecordEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var payer by remember { mutableStateOf(members.firstOrNull() ?: "You") }
    var splitType by remember { mutableStateOf(SplitType.EQUAL) }
    var customCsv by remember { mutableStateOf(members.joinToString(", ")) }

    val amountPaise = MoneyFormatter.parseRupeeInputToPaise(amountText) ?: 0L

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Add Shared Expense", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(title, { title = it }, label = { Text("What was it for?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(amountText, { amountText = it }, label = { Text("Total Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Paid By", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                members.forEach { m ->
                    FilterChip(selected = payer == m, onClick = { payer = m }, label = { Text(m) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SplitType.entries.forEach { st ->
                    FilterChip(selected = splitType == st, onClick = {
                        splitType = st
                        customCsv = when (st) {
                            SplitType.EQUAL -> members.joinToString(", ")
                            SplitType.EXACT -> members.joinToString(", ") { "$it:0" }
                            SplitType.PERCENT -> members.joinToString(", ") { "$it:${100 / members.size.coerceAtLeast(1)}" }
                        }
                    }, label = { Text(st.label) })
                }
            }
            OutlinedTextField(
                value = customCsv,
                onValueChange = { customCsv = it },
                label = {
                    Text(
                        when (splitType) {
                            SplitType.EQUAL -> "Participants (comma separated)"
                            SplitType.EXACT -> "Shares in paise/rupees (Name:Amt, ...)"
                            SplitType.PERCENT -> "Percentages (Name:%, ...)"
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val encoded = if (splitType == SplitType.EXACT) {
                        // Convert rupee inputs in Name:Rupees to paise for SplitBillCalculator
                        val parts = customCsv.split(",").mapNotNull { token ->
                            val kv = token.split(":", limit = 2)
                            if (kv.size == 2) {
                                val paise = MoneyFormatter.parseRupeeInputToPaise(kv[1].trim()) ?: 0L
                                "${kv[0].trim()}:$paise"
                            } else null
                        }.joinToString(",")
                        "${splitType.name}|$parts"
                    } else {
                        "${splitType.name}|${customCsv.trim()}"
                    }
                    onSave(
                        ModeRecordEntity(
                            modeId = modeId,
                            recordType = SplitBillCalculator.RECORD_SPLIT_EXPENSE,
                            title = title.trim(),
                            partyName = payer,
                            amountPaise = amountPaise,
                            metaText = encoded,
                            dateMillis = System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.isNotBlank() && amountPaise > 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Save Split") }
        }
    }
}

// ===========================================================================
// 4. RENTAL PROPERTY & REAL ESTATE ROI MODE
// ===========================================================================

@Composable
fun RentalPropertyHomeScreen(
    state: SpecializedRecordsUiState,
    onOpenModeSwitcher: () -> Unit,
    onSaveRecord: (ModeRecordEntity, String) -> Unit,
    onDeleteRecord: (ModeRecordEntity, String) -> Unit,
    bottomContentPadding: Dp = 96.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val snap = state.rentalSnapshot
    val hide = state.settings.hideBalances
    val trim = !state.settings.showDecimals
    fun fmt(p: Long, plus: Boolean = false) = if (hide) "••••" else MoneyFormatter.formatInr(p, showPlusSign = plus, trimZeroPaise = trim)

    var showPropertySheet by remember { mutableStateOf(false) }
    var entryProperty by remember { mutableStateOf<RentalPropertySummary?>(null) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("rental_property_home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ModeHeaderRow(state, "${snap.properties.size} propert${if (snap.properties.size == 1) "y" else "ies"}", onOpenModeSwitcher) }
        item {
            ModeHeroCard(
                eyebrow = "PORTFOLIO CASH FLOW",
                heroValue = fmt(snap.totalCashFlowPaise, plus = true),
                leftLabel = "Cap Rate",
                leftValue = "${String.format("%.2f", snap.portfolioCapRatePercent)}%",
                rightLabel = "Cash-on-Cash ROI",
                rightValue = "${String.format("%.2f", snap.portfolioCashOnCashPercent)}%",
                testTag = "rental_hero_card",
                onClick = {
                    detailPayload = MetricDetailPayload(
                        title = "Rental Portfolio Metrics",
                        highlightValue = fmt(snap.totalNoiPaise),
                        subtitle = "Net Operating Income (Rent − OpEx)",
                        formula = "Cap Rate = Annual NOI ÷ Value · CoC ROI = Annual CF ÷ Cash Invested",
                        rows = listOf(
                            DetailBreakdownRow("Total Rent Income", fmt(snap.totalRentIncomePaise), valueColor = semantic.income),
                            DetailBreakdownRow("Operating Expenses", fmt(snap.totalOperatingExpensesPaise), valueColor = semantic.expense),
                            DetailBreakdownRow("Mortgage / Debt Service", fmt(snap.totalDebtServicePaise), valueColor = semantic.warning),
                            DetailBreakdownRow("Net Cash Flow", fmt(snap.totalCashFlowPaise, plus = true)),
                            DetailBreakdownRow("Cap Rate vs Target", "${String.format("%.2f", snap.portfolioCapRatePercent)}% (target ${state.modeSettings.targetCapRatePercent}%)"),
                            DetailBreakdownRow("CoC ROI vs Target", "${String.format("%.2f", snap.portfolioCashOnCashPercent)}% (target ${state.modeSettings.targetCashOnCashPercent}%)")
                        )
                    )
                }
            )
        }
        item { SectionHeader(title = "Properties", actionLabel = "+ Add Property", onActionClick = { showPropertySheet = true }) }
        if (snap.properties.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = "No rental properties yet",
                    subtitle = "Add property value, cash invested, and log rent, operating expenses, and mortgage payments to track Cap Rate & Cash-on-Cash ROI.",
                    actionLabel = "Add First Property",
                    onAction = { showPropertySheet = true },
                    showIllustration = false
                )
            }
        } else {
            items(snap.properties, key = { it.property.id }) { p ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            detailPayload = MetricDetailPayload(
                                title = p.property.title,
                                highlightValue = fmt(p.cashFlowPaise, plus = true),
                                subtitle = "Cap ${String.format("%.2f", p.capRatePercent)}% · CoC ${String.format("%.2f", p.cashOnCashRoiPercent)}%",
                                rows = buildList {
                                    add(DetailBreakdownRow("Value", fmt(p.propertyValuePaise)))
                                    add(DetailBreakdownRow("Cash Invested", fmt(p.cashInvestedPaise)))
                                    add(DetailBreakdownRow("Rent Collected", fmt(p.grossRentIncomePaise), valueColor = semantic.income))
                                    add(DetailBreakdownRow("OpEx (Ratio ${String.format("%.1f", p.expenseRatioPercent)}%)", fmt(p.operatingExpensesPaise), valueColor = semantic.expense))
                                    add(DetailBreakdownRow("Mortgage Paid", fmt(p.debtServicePaidPaise), valueColor = semantic.warning))
                                    p.entries.forEach { e ->
                                        add(DetailBreakdownRow("${e.status} · ${e.title}", fmt(e.amountPaise), subtitle = DateUtils.formatDate(e.dateMillis, state.settings.dateFormat)))
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.property.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(fmt(p.cashFlowPaise, plus = true), style = SpendWiseTextStyles.AmountRow, color = if (p.cashFlowPaise >= 0L) semantic.income else semantic.expense)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cap: ${String.format("%.2f", p.capRatePercent)}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("CoC ROI: ${String.format("%.2f", p.cashOnCashRoiPercent)}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("NOI: ${fmt(p.noiPaise)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { entryProperty = p }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Log Rent / Cost")
                            }
                            IconButton(onClick = { onDeleteRecord(p.property, "Property") }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete property", tint = semantic.expense, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPropertySheet) {
        PropertyEditorSheet(state.activeMode.id, { showPropertySheet = false }) {
            onSaveRecord(it, "Property")
            showPropertySheet = false
        }
    }
    entryProperty?.let { p ->
        RentalEntrySheet(state.activeMode.id, p.property, { entryProperty = null }) {
            onSaveRecord(it, "Rental Entry")
            entryProperty = null
        }
    }
    detailPayload?.let { MetricDetailBottomSheet(it) { detailPayload = null } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PropertyEditorSheet(modeId: Long, onDismiss: () -> Unit, onSave: (ModeRecordEntity) -> Unit) {
    var name by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }
    var cashText by remember { mutableStateOf("") }
    var mortgageText by remember { mutableStateOf("") }
    val propVal = MoneyFormatter.parseRupeeInputToPaise(valueText) ?: 0L
    val cash = MoneyFormatter.parseRupeeInputToPaise(cashText) ?: 0L
    val mortgage = MoneyFormatter.parseRupeeInputToPaise(mortgageText) ?: 0L

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Add Rental Property", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(name, { name = it }, label = { Text("Property Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(valueText, { valueText = it }, label = { Text("Market Value (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(cashText, { cashText = it }, label = { Text("Total Cash Invested / Down Payment (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(mortgageText, { mortgageText = it }, label = { Text("Monthly Mortgage (optional, ₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        ModeRecordEntity(
                            modeId = modeId,
                            recordType = RentalPropertyCalculator.RECORD_PROPERTY,
                            title = name.trim(),
                            amountPaise = propVal,
                            secondaryAmountPaise = cash,
                            tertiaryAmountPaise = mortgage
                        )
                    )
                },
                enabled = name.isNotBlank() && propVal > 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Save Property") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RentalEntrySheet(modeId: Long, prop: ModeRecordEntity, onDismiss: () -> Unit, onSave: (ModeRecordEntity) -> Unit) {
    var status by remember { mutableStateOf(RentalPropertyCalculator.STATUS_RENT) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    val amountPaise = MoneyFormatter.parseRupeeInputToPaise(amountText) ?: 0L

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Log Entry · ${prop.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    RentalPropertyCalculator.STATUS_RENT to "Rent Income",
                    RentalPropertyCalculator.STATUS_OPEX to "Expense / OpEx",
                    RentalPropertyCalculator.STATUS_MORTGAGE to "Mortgage"
                ).forEach { (key, label) ->
                    FilterChip(selected = status == key, onClick = { status = key }, label = { Text(label) })
                }
            }
            OutlinedTextField(title, { title = it }, label = { Text("Description") }, placeholder = { Text("e.g. Monthly Rent") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(amountText, { amountText = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        ModeRecordEntity(
                            modeId = modeId,
                            recordType = RentalPropertyCalculator.RECORD_ENTRY,
                            parentId = prop.id,
                            status = status,
                            title = title.trim().ifBlank { status },
                            amountPaise = amountPaise,
                            dateMillis = System.currentTimeMillis()
                        )
                    )
                },
                enabled = amountPaise > 0L,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Save Entry") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleAmountSheet(
    title: String,
    buttonLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val paise = MoneyFormatter.parseRupeeInputToPaise(amountText) ?: 0L
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(amountText, { amountText = it }, label = { Text("Amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { onConfirm(paise, note.trim()) }, enabled = paise > 0L, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                Text(buttonLabel)
            }
        }
    }
}
