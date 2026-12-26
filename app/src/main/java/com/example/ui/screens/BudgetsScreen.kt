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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.BudgetProgress
import com.example.domain.analytics.CategoryAllocationSummary
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DetailBreakdownRow
import com.example.ui.components.MetricDetailBottomSheet
import com.example.ui.components.MetricDetailPayload
import com.example.ui.components.SectionHeader
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.BudgetsUiState
import kotlin.math.abs

private data class BudgetEditTarget(
    val categoryId: Long,
    val title: String,
    val currentLimitPaise: Long?
)

private data class PendingOverBudgetSave(
    val categoryId: Long,
    val categoryName: String,
    val limitPaise: Long,
    val overByPaise: Long,
    val monthlyBudgetPaise: Long,
    val totalAllocatedPaise: Long
)

@Composable
fun BudgetsScreen(
    state: BudgetsUiState,
    onShiftMonth: (Long) -> Unit,
    onResetMonth: () -> Unit,
    onSaveBudget: (year: Int, month: Int, categoryId: Long, limitPaise: Long) -> Unit,
    onDeleteBudget: (Long) -> Unit,
    onCopyLastMonth: () -> Unit,
    onOverBudgetWarning: () -> Unit = {},
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    var editTarget by remember { mutableStateOf<BudgetEditTarget?>(null) }
    var showAddCategoryBudgetDialog by remember { mutableStateOf(false) }
    var budgetToDelete by remember { mutableStateOf<BudgetProgress?>(null) }
    var pendingOverBudgetSave by remember { mutableStateOf<PendingOverBudgetSave?>(null) }
    var detailPayload by remember { mutableStateOf<MetricDetailPayload?>(null) }
    val semantic = SpendWiseThemeExtras.colors

    val existingBudgetCatIds = remember(state.categoryBudgets) {
        state.categoryBudgets.map { it.budget.categoryId }.toSet()
    }
    val unbudgetedCategories = remember(state.expenseCategories, existingBudgetCatIds) {
        state.expenseCategories.filter { it.id !in existingBudgetCatIds }
    }
    val categoryBudgetEntities = remember(state.categoryBudgets) {
        state.categoryBudgets.map { it.budget }
    }
    val allocationSummary = remember(state.overallBudget, categoryBudgetEntities) {
        state.overallBudget?.let { overall ->
            AnalyticsCalculator.calculateCategoryAllocation(
                monthlyBudgetPaise = overall.budget.limitPaise,
                categoryBudgets = categoryBudgetEntities
            )
        }
    }
    val noBudgetsSetYet = state.overallBudget == null && state.categoryBudgets.isEmpty()

    fun attemptSaveBudget(categoryId: Long, categoryName: String, limitPaise: Long) {
        val overall = state.overallBudget
        if (categoryId != BudgetEntity.OVERALL_CATEGORY_ID && overall != null) {
            val projected = AnalyticsCalculator.calculateCategoryAllocation(
                monthlyBudgetPaise = overall.budget.limitPaise,
                categoryBudgets = categoryBudgetEntities,
                pendingCategoryId = categoryId,
                pendingLimitPaise = limitPaise
            )
            if (projected.isOverAllocated) {
                onOverBudgetWarning()
                pendingOverBudgetSave = PendingOverBudgetSave(
                    categoryId = categoryId,
                    categoryName = categoryName,
                    limitPaise = limitPaise,
                    overByPaise = projected.overByPaise,
                    monthlyBudgetPaise = overall.budget.limitPaise,
                    totalAllocatedPaise = projected.totalAllocatedPaise
                )
                return
            }
        }
        onSaveBudget(
            state.selectedMonth.year,
            state.selectedMonth.monthValue,
            categoryId,
            limitPaise
        )
    }

    val layoutDirection = LocalLayoutDirection.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("budgets_screen_list"),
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
                Text(
                    text = "Budgets",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (state.hasPreviousMonthBudgets) {
                    TextButton(
                        onClick = onCopyLastMonth,
                        modifier = Modifier.testTag("budgets_copy_top_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy last month")
                    }
                }
            }
        }

        // Month selector
        item(key = "month_switcher") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { onShiftMonth(-1L) },
                        modifier = Modifier.testTag("budget_prev_month")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = DateUtils.formatMonthYear(state.selectedMonth),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetMonth)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    IconButton(
                        onClick = { onShiftMonth(1L) },
                        modifier = Modifier.testTag("budget_next_month")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Start-of-month copy suggestion banner
        if (noBudgetsSetYet && state.hasPreviousMonthBudgets) {
            item(key = "copy_banner") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Start ${DateUtils.formatMonthYear(state.selectedMonth)} quickly",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Copy your overall and category budgets from last month in one tap. You can adjust any limit afterwards.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onCopyLastMonth,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("copy_last_month_budgets_cta")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Copy last month's budgets")
                        }
                    }
                }
            }
        }

        // Overall Monthly Budget Card
        item(key = "overall_budget") {
            if (state.overallBudget == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Overall Monthly Budget",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Total spent so far in ${DateUtils.formatMonthYear(state.selectedMonth)}: ${MoneyFormatter.formatInr(state.monthTotalExpensePaise)}. Set your monthly budget here — all expenses and income for the month calculate directly against it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        FilledTonalButton(
                            onClick = {
                                editTarget = BudgetEditTarget(
                                    categoryId = BudgetEntity.OVERALL_CATEGORY_ID,
                                    title = "Overall Monthly Budget",
                                    currentLimitPaise = null
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("set_overall_budget_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Set Monthly Budget")
                        }
                    }
                }
            } else {
                val overallHighlightColor = MaterialTheme.colorScheme.primary
                BudgetProgressCard(
                    progress = state.overallBudget,
                    title = "Overall Monthly Budget",
                    isOverall = true,
                    allocationSummary = allocationSummary,
                    lowMoneyThresholdPaise = if (state.warnOnInsufficientBalance) state.lowBalanceThresholdPaise else 0L,
                    onCardClick = {
                        val p = state.overallBudget
                        val allocRows = allocationSummary?.let { alloc ->
                            val statusLabel = when {
                                alloc.unallocatedPaise > 0L -> "Remaining to Allocate"
                                alloc.unallocatedPaise == 0L -> "Allocation Remaining"
                                else -> "Over Allocated"
                            }
                            val statusVal = when {
                                alloc.unallocatedPaise > 0L -> MoneyFormatter.formatInr(alloc.unallocatedPaise, trimZeroPaise = true)
                                alloc.unallocatedPaise == 0L -> "₹0"
                                else -> MoneyFormatter.formatInr(alloc.unallocatedPaise, trimZeroPaise = true)
                            }
                            listOf(
                                DetailBreakdownRow("Total Allocated to Categories", MoneyFormatter.formatInr(alloc.totalAllocatedPaise, trimZeroPaise = true)),
                                DetailBreakdownRow(
                                    label = statusLabel,
                                    value = statusVal,
                                    valueColor = if (alloc.isOverAllocated) semantic.expense else semantic.income
                                )
                            )
                        }.orEmpty()
                        detailPayload = MetricDetailPayload(
                            title = "Overall Monthly Budget",
                            highlightValue = MoneyFormatter.formatInr(p.budget.limitPaise, trimZeroPaise = true),
                            subtitle = "${DateUtils.formatMonthYear(state.selectedMonth)} · ${AnalyticsCalculator.roundPercentOneDecimal(p.percentageUsed)} spent",
                            formula = "Remaining Spend = (Budget + Income) − Spent",
                            highlightColor = overallHighlightColor,
                            rows = listOf(
                                DetailBreakdownRow("Base Monthly Budget", MoneyFormatter.formatInr(p.budget.limitPaise, trimZeroPaise = true))
                            ) + allocRows + listOf(
                                DetailBreakdownRow("Income Added", MoneyFormatter.formatInr(p.incomeAddedPaise, showPlusSign = true), valueColor = semantic.income),
                                DetailBreakdownRow("Total Available", MoneyFormatter.formatInr(p.budget.limitPaise + p.incomeAddedPaise)),
                                DetailBreakdownRow("Total Spent", MoneyFormatter.formatInr(p.spentPaise), valueColor = semantic.expense),
                                DetailBreakdownRow(
                                    label = if (p.remainingPaise < 0L) "Spend Exceeded By" else "Spend Remaining",
                                    value = MoneyFormatter.formatInr(abs(p.remainingPaise)),
                                    valueColor = if (p.remainingPaise < 0L) semantic.expense else semantic.income
                                ),
                                DetailBreakdownRow("Low Money Threshold", MoneyFormatter.formatInr(state.lowBalanceThresholdPaise))
                            )
                        )
                    },
                    onEdit = {
                        editTarget = BudgetEditTarget(
                            categoryId = BudgetEntity.OVERALL_CATEGORY_ID,
                            title = "Overall Monthly Budget",
                            currentLimitPaise = state.overallBudget.budget.limitPaise
                        )
                    },
                    onDelete = { budgetToDelete = state.overallBudget }
                )
            }
        }

        // Category Budgets Header
        item(key = "category_budgets_header") {
            SectionHeader(
                title = "Category Budgets",
                actionLabel = if (unbudgetedCategories.isNotEmpty()) "+ Add" else null,
                onActionClick = if (unbudgetedCategories.isNotEmpty()) {
                    { showAddCategoryBudgetDialog = true }
                } else null
            )
        }

        if (state.categoryBudgets.isEmpty()) {
            item(key = "empty_category_budgets") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No category budgets yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Optionally set individual monthly limits for categories like Food, Groceries, or Shopping.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (unbudgetedCategories.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = { showAddCategoryBudgetDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("add_category_budget_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Category Budget")
                            }
                        }
                    }
                }
            }
        } else {
            items(
                items = state.categoryBudgets,
                key = { it.budget.id }
            ) { progress ->
                BudgetProgressCard(
                    progress = progress,
                    title = progress.category?.name ?: "Category",
                    isOverall = false,
                    onCardClick = {
                        val name = progress.category?.name ?: "Category"
                        detailPayload = MetricDetailPayload(
                            title = "$name Budget",
                            highlightValue = MoneyFormatter.formatInr(progress.remainingPaise),
                            subtitle = "${DateUtils.formatMonthYear(state.selectedMonth)} · ${AnalyticsCalculator.roundPercentOneDecimal(progress.percentageUsed)} used",
                            formula = "Remaining = Limit − Category Spend",
                            highlightColor = if (progress.remainingPaise < 0L) semantic.expense else semantic.income,
                            rows = listOf(
                                DetailBreakdownRow("Monthly Limit", MoneyFormatter.formatInr(progress.budget.limitPaise)),
                                DetailBreakdownRow("Spent", MoneyFormatter.formatInr(progress.spentPaise), valueColor = semantic.expense),
                                DetailBreakdownRow(
                                    label = if (progress.remainingPaise < 0L) "Exceeded By" else "Remaining",
                                    value = MoneyFormatter.formatInr(abs(progress.remainingPaise)),
                                    valueColor = if (progress.remainingPaise < 0L) semantic.expense else semantic.income
                                ),
                                DetailBreakdownRow("Alert State", progress.alertState.name.lowercase().replaceFirstChar { it.uppercase() })
                            )
                        )
                    },
                    onEdit = {
                        editTarget = BudgetEditTarget(
                            categoryId = progress.budget.categoryId,
                            title = progress.category?.name ?: "Category",
                            currentLimitPaise = progress.budget.limitPaise
                        )
                    },
                    onDelete = { budgetToDelete = progress }
                )
            }
        }
    }

    // Edit budget dialog
    editTarget?.let { target ->
        val helperLine = if (target.categoryId != BudgetEntity.OVERALL_CATEGORY_ID && allocationSummary != null) {
            val availableForThis = allocationSummary.unallocatedPaise + (target.currentLimitPaise ?: 0L)
            if (availableForThis >= 0L) {
                "Available before exceeding Monthly Budget: ${MoneyFormatter.formatInr(availableForThis, trimZeroPaise = true)}"
            } else {
                "Monthly Budget is already over-allocated by ${MoneyFormatter.formatInr(abs(allocationSummary.unallocatedPaise), trimZeroPaise = true)}"
            }
        } else null

        BudgetAmountDialog(
            title = target.title,
            initialLimitPaise = target.currentLimitPaise,
            helperText = helperLine,
            onDismiss = { editTarget = null },
            onSave = { limitPaise ->
                editTarget = null
                attemptSaveBudget(target.categoryId, target.title, limitPaise)
            }
        )
    }

    // Add category budget picker + amount dialog
    if (showAddCategoryBudgetDialog) {
        val helperLine = allocationSummary?.let { alloc ->
            when {
                alloc.unallocatedPaise > 0L ->
                    "Remaining to allocate: ${MoneyFormatter.formatInr(alloc.unallocatedPaise, trimZeroPaise = true)}"
                alloc.unallocatedPaise == 0L ->
                    "Monthly Budget fully allocated (₹0 remaining)"
                else ->
                    "Already over budget by ${MoneyFormatter.formatInr(alloc.overByPaise, trimZeroPaise = true)}"
            }
        }
        AddCategoryBudgetDialog(
            categories = unbudgetedCategories,
            helperText = helperLine,
            onDismiss = { showAddCategoryBudgetDialog = false },
            onSave = { catId, limitPaise ->
                val catName = unbudgetedCategories.firstOrNull { it.id == catId }?.name ?: "Category"
                showAddCategoryBudgetDialog = false
                attemptSaveBudget(catId, catName, limitPaise)
            }
        )
    }

    // Over-budget allocation warning confirmation dialog
    pendingOverBudgetSave?.let { pending ->
        val overText = MoneyFormatter.formatInr(pending.overByPaise, trimZeroPaise = true)
        val monthlyText = MoneyFormatter.formatInr(pending.monthlyBudgetPaise, trimZeroPaise = true)
        val totalText = MoneyFormatter.formatInr(pending.totalAllocatedPaise, trimZeroPaise = true)
        AlertDialog(
            onDismissRequest = { pendingOverBudgetSave = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = semantic.expense
                )
            },
            title = { Text("Exceeds Monthly Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This amount will exceed your monthly budget by $overText. Are you sure you want to continue?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.expenseContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Budget: $monthlyText",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Allocated: $totalText",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = semantic.expense
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBudget(
                            state.selectedMonth.year,
                            state.selectedMonth.monthValue,
                            pending.categoryId,
                            pending.limitPaise
                        )
                        pendingOverBudgetSave = null
                    },
                    modifier = Modifier.testTag("over_budget_confirm_button")
                ) {
                    Text("Yes / Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingOverBudgetSave = null },
                    modifier = Modifier.testTag("over_budget_cancel_button")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("over_budget_confirmation_dialog")
        )
    }

    // Delete budget confirmation
    budgetToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { budgetToDelete = null },
            title = { Text("Remove budget?") },
            text = {
                val label = item.category?.name ?: "Overall Monthly Budget"
                Text("Remove the $label limit for ${DateUtils.formatMonthYear(state.selectedMonth)}? Your transactions will not be affected.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteBudget(item.budget.id)
                    budgetToDelete = null
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { budgetToDelete = null }) { Text("Cancel") }
            }
        )
    }

    detailPayload?.let { MetricDetailBottomSheet(payload = it, onDismiss = { detailPayload = null }) }
}

@Composable
private fun BudgetProgressCard(
    progress: BudgetProgress,
    title: String,
    isOverall: Boolean,
    onCardClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    allocationSummary: CategoryAllocationSummary? = null,
    lowMoneyThresholdPaise: Long = 0L
) {
    val semantic = SpendWiseThemeExtras.colors
    val hitLowMoneyThreshold = isOverall && lowMoneyThresholdPaise > 0L && progress.remainingPaise <= lowMoneyThresholdPaise
    val barColor = when {
        progress.alertState == BudgetAlertState.EXCEEDED -> semantic.expense
        progress.alertState == BudgetAlertState.WARNING || hitLowMoneyThreshold -> semantic.warning
        else -> semantic.income
    }
    val pctLabel = AnalyticsCalculator.roundPercentOneDecimal(progress.percentageUsed)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .testTag(if (isOverall) "overall_budget_card" else "category_budget_card_${progress.budget.categoryId}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (progress.alertState == BudgetAlertState.EXCEEDED) 1.5.dp else 1.dp,
            color = if (progress.alertState == BudgetAlertState.EXCEEDED) {
                semantic.expense.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (progress.category != null) {
                    CategoryBadge(
                        iconKey = progress.category.iconKey,
                        colorArgb = progress.category.colorArgb,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val budgetSubtitle = if (isOverall && progress.incomeAddedPaise > 0L) {
                        "Budget ${MoneyFormatter.formatInr(progress.budget.limitPaise, trimZeroPaise = true)} + Income ${MoneyFormatter.formatInr(progress.incomeAddedPaise, trimZeroPaise = true)} · $pctLabel used"
                    } else if (isOverall) {
                        "Budget ${MoneyFormatter.formatInr(progress.budget.limitPaise, trimZeroPaise = true)} · $pctLabel used"
                    } else {
                        "Limit ${MoneyFormatter.formatInr(progress.budget.limitPaise, trimZeroPaise = true)} · $pctLabel used"
                    }
                    Text(
                        text = budgetSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit $title budget",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Delete $title budget",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Main unchanged Monthly Budget value + secondary allocation status line
            if (isOverall && allocationSummary != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = MoneyFormatter.formatInr(progress.budget.limitPaise, trimZeroPaise = true),
                        style = SpendWiseTextStyles.AmountCard,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("overall_budget_main_amount")
                    )
                    val (statusText, statusColor) = when {
                        allocationSummary.unallocatedPaise > 0L ->
                            "${MoneyFormatter.formatInr(allocationSummary.unallocatedPaise, trimZeroPaise = true)} remaining to allocate" to semantic.income
                        allocationSummary.unallocatedPaise == 0L ->
                            "₹0 remaining" to MaterialTheme.colorScheme.onSurfaceVariant
                        else ->
                            "${MoneyFormatter.formatInr(allocationSummary.unallocatedPaise, trimZeroPaise = true)} over budget" to semantic.expense
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (allocationSummary.isOverAllocated) FontWeight.SemiBold else FontWeight.Medium,
                        color = statusColor,
                        modifier = Modifier.testTag("monthly_budget_allocation_status")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { (progress.percentageUsed / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = MoneyFormatter.formatInr(progress.spentPaise),
                        style = SpendWiseTextStyles.AmountRow,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    val over = progress.remainingPaise < 0L
                    Text(
                        text = if (over) "Exceeded by" else "Remaining",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (over) semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MoneyFormatter.formatInr(abs(progress.remainingPaise)),
                        style = SpendWiseTextStyles.AmountRow,
                        color = if (over) semantic.expense else semantic.income
                    )
                }
            }

            if (progress.alertState != BudgetAlertState.NORMAL || hitLowMoneyThreshold) {
                Spacer(modifier = Modifier.height(12.dp))
                val isExceeded = progress.alertState == BudgetAlertState.EXCEEDED
                val bg = if (isExceeded) semantic.expenseContainer else semantic.warningContainer
                val fg = if (isExceeded) semantic.expense else semantic.warning
                val msg = when {
                    isExceeded ->
                        "Budget exceeded by ${MoneyFormatter.formatInr(abs(progress.remainingPaise))} ($pctLabel used)"
                    progress.alertState == BudgetAlertState.WARNING ->
                        "Approaching budget limit — $pctLabel used, ${MoneyFormatter.formatInr(progress.remainingPaise)} left"
                    else ->
                        "Low money alert: Remaining budget (${MoneyFormatter.formatInr(progress.remainingPaise, trimZeroPaise = true)}) is at or below your ${MoneyFormatter.formatInr(lowMoneyThresholdPaise, trimZeroPaise = true)} threshold"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isExceeded) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = fg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetAmountDialog(
    title: String,
    initialLimitPaise: Long?,
    helperText: String? = null,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var input by remember {
        mutableStateOf(initialLimitPaise?.let { MoneyFormatter.paiseToEditableString(it) } ?: "")
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your monthly limit in Indian Rupees (₹).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!helperText.isNullOrBlank()) {
                    Text(
                        text = helperText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            input = cleaned
                            error = null
                        }
                    },
                    prefix = { Text("₹ ") },
                    label = { Text("Monthly limit") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_limit_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val paise = MoneyFormatter.parseRupeeInputToPaise(input)
                    val validationError = ValidationUtils.validateBudgetLimit(paise)
                    if (validationError != null) {
                        error = validationError
                    } else {
                        onSave(paise!!)
                    }
                },
                modifier = Modifier.testTag("budget_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddCategoryBudgetDialog(
    categories: List<CategoryEntity>,
    helperText: String? = null,
    onDismiss: () -> Unit,
    onSave: (Long, Long) -> Unit
) {
    var selectedId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    var amountInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Category Budget") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!helperText.isNullOrBlank()) {
                    Text(
                        text = helperText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            amountInput = cleaned
                            error = null
                        }
                    },
                    prefix = { Text("₹ ") },
                    label = { Text("Monthly limit") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Select Expense Category", style = MaterialTheme.typography.labelLarge)

                categories.forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedId = cat.id }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedId == cat.id,
                            onClick = { selectedId = cat.id }
                        )
                        CategoryBadge(
                            iconKey = cat.iconKey,
                            colorArgb = cat.colorArgb,
                            size = 32.dp,
                            iconSize = 16.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val catId = selectedId ?: return@TextButton
                    val paise = MoneyFormatter.parseRupeeInputToPaise(amountInput)
                    val validationErr = ValidationUtils.validateBudgetLimit(paise)
                    if (validationErr != null) {
                        error = validationErr
                    } else {
                        onSave(catId, paise!!)
                    }
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
