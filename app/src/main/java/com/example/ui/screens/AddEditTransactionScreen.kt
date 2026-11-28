package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.BudgetProgress
import com.example.domain.model.AppSettings
import com.example.domain.model.BalanceHealth
import com.example.domain.model.BalanceStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.domain.util.CategoryIcons
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    existingTransaction: TransactionEntity?,
    initialTypeOverride: TransactionType? = null,
    categories: List<CategoryEntity>,
    settings: AppSettings,
    balanceHealth: BalanceHealth,
    overallMonthlyBudget: BudgetProgress? = null,
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null,
    onManageCategories: () -> Unit,
    onBack: () -> Unit
) {
    val isEditing = existingTransaction != null
    val semantic = SpendWiseThemeExtras.colors

    var type by remember(existingTransaction?.id, initialTypeOverride) {
        mutableStateOf(
            existingTransaction?.type ?: initialTypeOverride ?: settings.defaultTransactionType
        )
    }
    var amountInput by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.let { MoneyFormatter.paiseToEditableString(it.amountPaise) } ?: "")
    }
    var selectedCategoryId by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.categoryId)
    }
    var description by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.description ?: "")
    }
    var selectedDate by remember(existingTransaction?.id) {
        mutableStateOf(
            existingTransaction?.let { DateUtils.toLocalDate(it.timestampMillis) } ?: LocalDate.now()
        )
    }
    var selectedTime by remember(existingTransaction?.id) {
        mutableStateOf(
            existingTransaction?.let { DateUtils.toLocalDateTime(it.timestampMillis).toLocalTime() }
                ?: LocalTime.now().withSecond(0).withNano(0)
        )
    }
    var paymentMethod by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.paymentMethod ?: settings.defaultPaymentMethod)
    }
    var notes by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.notes ?: "")
    }
    var tags by remember(existingTransaction?.id) {
        mutableStateOf(
            existingTransaction?.tags
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
        )
    }
    var tagInput by remember { mutableStateOf("") }
    var tagError by remember { mutableStateOf<String?>(null) }

    var validation by remember { mutableStateOf(ValidationUtils.TransactionValidationResult()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingInsufficientSave by remember { mutableStateOf<TransactionEntity?>(null) }

    val availableCategories = remember(categories, type) {
        categories.filter { it.type == type }
    }

    LaunchedEffect(availableCategories, type) {
        if (selectedCategoryId == null || availableCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = availableCategories.firstOrNull()?.id
        }
    }

    val parsedPaise = remember(amountInput) { MoneyFormatter.parseRupeeInputToPaise(amountInput) }

    val hasIncomeRecorded = balanceHealth.totalIncomePaise > 0L
    val useBudgetAsBalance = !hasIncomeRecorded && overallMonthlyBudget != null

    // Available balance excluding the existing transaction if editing
    val availableBeforeThisTx = remember(balanceHealth, existingTransaction) {
        val base = balanceHealth.availableBalancePaise
        if (existingTransaction == null) {
            base
        } else if (existingTransaction.type == TransactionType.EXPENSE) {
            base + existingTransaction.amountPaise
        } else {
            base - existingTransaction.amountPaise
        }
    }

    val budgetRemainingBeforeThisTx = remember(overallMonthlyBudget, existingTransaction) {
        val budget = overallMonthlyBudget ?: return@remember null
        val base = budget.remainingPaise
        if (existingTransaction != null && existingTransaction.type == TransactionType.EXPENSE) {
            val txYm = YearMonth.from(DateUtils.toLocalDate(existingTransaction.timestampMillis))
            if (txYm.year == budget.budget.year && txYm.monthValue == budget.budget.month) {
                base + existingTransaction.amountPaise
            } else {
                base
            }
        } else {
            base
        }
    }

    // Funding basis used for live balance/budget validation:
    // - If user has recorded Income -> validate against real Available Balance
    // - Else if user set a Monthly Budget -> validate against Monthly Budget Remaining
    // - Else (neither income nor budget yet) -> null (do not falsely show "Insufficient money: ₹0")
    val effectiveAvailablePaise: Long? = when {
        hasIncomeRecorded -> availableBeforeThisTx
        useBudgetAsBalance -> budgetRemainingBeforeThisTx
        else -> null
    }

    val effectiveLowThresholdPaise: Long = when {
        hasIncomeRecorded -> settings.lowBalanceThresholdPaise
        useBudgetAsBalance -> {
            val limit = overallMonthlyBudget!!.budget.limitPaise
            ((limit * (100 - settings.budgetWarningPercent)) / 100L).coerceAtLeast(0L)
        }
        else -> 0L
    }

    // Live balance/budget impact evaluation while typing an expense
    val liveBalanceCheck = remember(
        parsedPaise,
        type,
        effectiveAvailablePaise,
        effectiveLowThresholdPaise,
        useBudgetAsBalance,
        settings
    ) {
        if (type != TransactionType.EXPENSE || parsedPaise == null || parsedPaise <= 0L || effectiveAvailablePaise == null) {
            null
        } else {
            ValidationUtils.validateTransaction(
                amountPaise = parsedPaise,
                categoryId = 1L,
                description = "",
                notes = "",
                type = TransactionType.EXPENSE,
                availableBalanceBeforeTxPaise = effectiveAvailablePaise,
                lowBalanceThresholdPaise = effectiveLowThresholdPaise,
                warnOnInsufficientBalance = settings.warnOnInsufficientBalance,
                blockInsufficientBalance = settings.blockInsufficientBalance,
                fundLabel = if (useBudgetAsBalance) "remaining monthly budget" else "available balance"
            )
        }
    }

    val isFutureDate = remember(selectedDate) { selectedDate.isAfter(LocalDate.now()) }

    fun addCurrentTag() {
        val err = ValidationUtils.validateTag(tagInput, tags)
        if (err != null) {
            tagError = err
            return
        }
        tags = tags + tagInput.trim()
        tagInput = ""
        tagError = null
    }

    fun attemptSave() {
        val finalTags = buildList {
            addAll(tags)
            val pending = tagInput.trim()
            if (pending.isNotEmpty()) {
                pending.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { candidate ->
                    if (size < ValidationUtils.MAX_TAGS_COUNT &&
                        candidate.length <= ValidationUtils.MAX_TAG_LENGTH &&
                        none { it.equals(candidate, ignoreCase = true) }
                    ) {
                        add(candidate)
                    }
                }
            }
        }
        val result = ValidationUtils.validateTransaction(
            amountPaise = parsedPaise,
            categoryId = selectedCategoryId,
            description = description.trim(),
            notes = notes.trim(),
            type = type,
            availableBalanceBeforeTxPaise = effectiveAvailablePaise,
            lowBalanceThresholdPaise = effectiveLowThresholdPaise,
            warnOnInsufficientBalance = settings.warnOnInsufficientBalance,
            blockInsufficientBalance = settings.blockInsufficientBalance,
            fundLabel = if (useBudgetAsBalance) "remaining monthly budget" else "available balance"
        )
        validation = result
        if (!result.isValid) return

        val timestamp = DateUtils.toEpochMillis(selectedDate, selectedTime)
        val now = System.currentTimeMillis()
        val entity = TransactionEntity(
            id = existingTransaction?.id ?: 0L,
            type = type,
            amountPaise = parsedPaise!!,
            categoryId = selectedCategoryId!!,
            description = description.trim(),
            timestampMillis = timestamp,
            paymentMethod = paymentMethod,
            notes = notes.trim(),
            tags = finalTags.joinToString(", "),
            createdAtMillis = existingTransaction?.createdAtMillis ?: now,
            updatedAtMillis = now
        )

        // If expense exceeds tracked available balance or monthly budget (non-blocking mode), ask user to confirm
        val exceedsTrackedFunds = type == TransactionType.EXPENSE &&
            effectiveAvailablePaise != null &&
            (effectiveAvailablePaise - parsedPaise) < 0L
        if (exceedsTrackedFunds && settings.warnOnInsufficientBalance && !settings.blockInsufficientBalance) {
            pendingInsufficientSave = entity
        } else {
            onSave(entity)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Transaction" else "New Transaction") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("add_tx_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEditing && onDelete != null) {
                        IconButton(
                            onClick = {
                                if (settings.confirmBeforeDelete) {
                                    showDeleteConfirm = true
                                } else {
                                    onDelete(existingTransaction)
                                }
                            },
                            modifier = Modifier.testTag("edit_tx_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete transaction",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Expense / Income Toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { index, txType ->
                    SegmentedButton(
                        selected = type == txType,
                        onClick = {
                            type = txType
                            validation = validation.copy(balanceError = null, balanceWarning = null)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                        modifier = Modifier.testTag("tx_type_${txType.name.lowercase()}")
                    ) {
                        Text(txType.label)
                    }
                }
            }

            // Amount Entry Card + Live Available Balance Pill
            val hasBalanceError = validation.balanceError != null || liveBalanceCheck?.balanceError != null
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (validation.amountError != null || hasBalanceError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Amount (INR)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (type == TransactionType.EXPENSE) {
                            when {
                                hasIncomeRecorded -> {
                                    val pillColor = when {
                                        availableBeforeThisTx <= 0L -> semantic.expense
                                        settings.lowBalanceThresholdPaise > 0L && availableBeforeThisTx <= settings.lowBalanceThresholdPaise -> semantic.warning
                                        else -> semantic.income
                                    }
                                    Text(
                                        text = "Avail: ${MoneyFormatter.formatInr(availableBeforeThisTx, trimZeroPaise = true)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pillColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("tx_available_balance_label")
                                    )
                                }
                                useBudgetAsBalance && budgetRemainingBeforeThisTx != null -> {
                                    val pillColor = when {
                                        budgetRemainingBeforeThisTx <= 0L -> semantic.expense
                                        budgetRemainingBeforeThisTx <= effectiveLowThresholdPaise -> semantic.warning
                                        else -> semantic.income
                                    }
                                    Text(
                                        text = "Budget left: ${MoneyFormatter.formatInr(budgetRemainingBeforeThisTx, trimZeroPaise = true)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pillColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("tx_available_balance_label")
                                    )
                                }
                                else -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                type = TransactionType.INCOME
                                                validation = validation.copy(balanceError = null, balanceWarning = null)
                                            }
                                            .testTag("tx_add_balance_shortcut")
                                    ) {
                                        Text(
                                            text = "+ Add Balance",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { input ->
                            val cleaned = input.filter { it.isDigit() || it == '.' }
                            val parts = cleaned.split('.')
                            val valid = when {
                                parts.size > 2 -> false
                                parts.size == 2 && parts[1].length > 2 -> false
                                parts[0].length > 9 -> false
                                else -> true
                            }
                            if (valid) {
                                amountInput = cleaned
                                if (validation.amountError != null || validation.balanceError != null) {
                                    validation = validation.copy(amountError = null, balanceError = null)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_amount_input"),
                        prefix = {
                            Text(
                                text = "₹ ",
                                style = SpendWiseTextStyles.AmountHero,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        placeholder = {
                            Text("0.00", style = SpendWiseTextStyles.AmountHero)
                        },
                        textStyle = SpendWiseTextStyles.AmountHero,
                        singleLine = true,
                        isError = validation.amountError != null || hasBalanceError,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (validation.amountError != null) {
                        Text(
                            text = validation.amountError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (parsedPaise != null && parsedPaise > 0L) {
                        Text(
                            text = MoneyFormatter.formatInr(parsedPaise),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = "Exact paise precision · Max ₹99,99,99,999",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Live Insufficient / Low Money Banner
                    val activeError = validation.balanceError ?: liveBalanceCheck?.balanceError
                    val activeWarning = liveBalanceCheck?.balanceWarning
                    if (activeError != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = semantic.expenseContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_insufficient_balance_error")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = semantic.expense, modifier = Modifier.size(18.dp))
                                Text(
                                    text = activeError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.expense,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (activeWarning != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val isInsufficientWarn = activeWarning.startsWith("Insufficient")
                        val bg = if (isInsufficientWarn) semantic.expenseContainer else semantic.warningContainer
                        val fg = if (isInsufficientWarn) semantic.expense else semantic.warning
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tx_balance_warning_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isInsufficientWarn) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = activeWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fg,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Helpful tip so users always know they can add wallet balance via Income
                    if (type == TransactionType.EXPENSE && !hasIncomeRecorded && !isEditing) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (useBudgetAsBalance) {
                                    "Checking against monthly budget ·"
                                } else {
                                    "Want to track wallet balance?"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Add Income",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable {
                                    type = TransactionType.INCOME
                                    validation = validation.copy(balanceError = null, balanceWarning = null)
                                }
                            )
                        }
                    }
                }
            }

            // Category Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Category *", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = onManageCategories) {
                        Text("Manage")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableCategories.forEach { cat ->
                        val selected = selectedCategoryId == cat.id
                        val catColor = Color(cat.colorArgb.toInt())
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) catColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) catColor else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    selectedCategoryId = cat.id
                                    validation = validation.copy(categoryError = null)
                                }
                                .testTag("tx_category_chip_${cat.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = CategoryIcons.iconFor(cat.iconKey),
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) catColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                validation.categoryError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= ValidationUtils.MAX_DESCRIPTION_LENGTH) {
                        description = it
                        validation = validation.copy(descriptionError = null)
                    }
                },
                label = { Text("Description") },
                placeholder = { Text("e.g. Swiggy dinner, Metro recharge, Monthly salary") },
                supportingText = {
                    Text("${description.length} / ${ValidationUtils.MAX_DESCRIPTION_LENGTH}")
                },
                isError = validation.descriptionError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_description_input"),
                shape = RoundedCornerShape(14.dp)
            )

            // Date & Time
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("tx_date_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(DateUtils.formatLocalDate(selectedDate, settings.dateFormat))
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("tx_time_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(DateUtils.formatTime(DateUtils.toEpochMillis(selectedDate, selectedTime)))
                    }
                }
                if (isFutureDate) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Note: Selected date is in the future.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Payment Method
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Payment Method", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.label) },
                            modifier = Modifier.testTag("tx_payment_${method.name.lowercase()}")
                        )
                    }
                }
            }

            // Optional Tags
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Tags (optional · ${tags.size}/${ValidationUtils.MAX_TAGS_COUNT})",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = {
                            if (it.length <= ValidationUtils.MAX_TAG_LENGTH) {
                                tagInput = it
                                tagError = null
                            }
                        },
                        placeholder = { Text("Add tag (e.g. office, weekend)") },
                        singleLine = true,
                        isError = tagError != null,
                        supportingText = tagError?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addCurrentTag() }),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    IconButton(onClick = { addCurrentTag() }) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Add tag",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { tags = tags - tag },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove tag", modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            }

            // Optional Notes
            OutlinedTextField(
                value = notes,
                onValueChange = {
                    if (it.length <= ValidationUtils.MAX_NOTES_LENGTH) {
                        notes = it
                        validation = validation.copy(notesError = null)
                    }
                },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Receipt details, split info, or memo") },
                supportingText = { Text("${notes.length} / ${ValidationUtils.MAX_NOTES_LENGTH}") },
                isError = validation.notesError != null,
                minLines = 3,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_notes_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Button(
                onClick = { attemptSave() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("tx_save_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (isEditing) "Update Transaction" else "Save Transaction",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { ms ->
                        selectedDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    pendingInsufficientSave?.let { entityToSave ->
        val trackedAvail = effectiveAvailablePaise ?: 0L
        val shortfall = MoneyFormatter.formatInr(entityToSave.amountPaise - trackedAvail)
        val avail = MoneyFormatter.formatInr(trackedAvail.coerceAtLeast(0L))
        val dialogTitle = if (useBudgetAsBalance) "Exceeds Monthly Budget" else "Insufficient Balance"
        val sourceLabel = if (useBudgetAsBalance) "remaining monthly budget" else "available balance"
        AlertDialog(
            onDismissRequest = { pendingInsufficientSave = null },
            title = { Text(dialogTitle) },
            text = {
                Text(
                    "This ${MoneyFormatter.formatInr(entityToSave.amountPaise)} expense exceeds your $sourceLabel ($avail) by $shortfall. Do you still want to record it?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingInsufficientSave = null
                        onSave(entityToSave)
                    }
                ) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingInsufficientSave = null }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm && existingTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete transaction?") },
            text = { Text("This will permanently remove this transaction from your ledger.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(existingTransaction)
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
