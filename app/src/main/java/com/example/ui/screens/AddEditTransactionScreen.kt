package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.model.TransactionType
import com.example.domain.util.CategoryIcons
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.example.ui.components.BankEmblemBadge
import com.example.ui.components.PaymentMethodIcon
import com.example.ui.theme.LocalIconPack
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionScreen(
    existingTransaction: TransactionEntity?,
    initialTypeOverride: TransactionType? = null,
    categories: List<CategoryEntity>,
    settings: AppSettings,
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    paymentMethods: List<CustomPaymentMethodEntity> = emptyList(),
    enabledBanks: List<UserBankEntity> = emptyList(),
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null,
    onOpenBudgets: () -> Unit,
    onManageCategories: () -> Unit,
    onManagePaymentMethods: () -> Unit = {},
    onManageBanks: () -> Unit = {},
    onBack: () -> Unit
) {
    val isEditing = existingTransaction != null
    val semantic = SpendWiseThemeExtras.colors
    val iconPack = LocalIconPack.current

    val effectivePaymentMethods = remember(paymentMethods) {
        if (paymentMethods.isNotEmpty()) {
            paymentMethods
        } else {
            listOf(
                CustomPaymentMethodEntity(id = -1L, name = "UPI", iconKey = "upi", isBankLinked = true, isDefault = true, baseMethod = PaymentMethod.UPI, sortOrder = 0),
                CustomPaymentMethodEntity(id = -2L, name = "Cash", iconKey = "cash", isBankLinked = false, isDefault = true, baseMethod = PaymentMethod.CASH, sortOrder = 1)
            )
        }
    }

    // Use rememberSaveable so navigating to Add Bank / Payment Method / Category / Budgets
    // and returning NEVER wipes out the user's entered form values.
    val localDateSaver = remember {
        Saver<LocalDate, String>(
            save = { it.toString() },
            restore = { runCatching { LocalDate.parse(it) }.getOrDefault(LocalDate.now()) }
        )
    }
    val localTimeSaver = remember {
        Saver<LocalTime, String>(
            save = { it.toString() },
            restore = { runCatching { LocalTime.parse(it) }.getOrDefault(LocalTime.now().withSecond(0).withNano(0)) }
        )
    }
    val nullableLongSaver = remember {
        Saver<Long?, Long>(
            save = { it ?: -1L },
            restore = { it.takeIf { v -> v > 0L } }
        )
    }

    var initializedForTxId by rememberSaveable { mutableLongStateOf(-999L) }
    var type by rememberSaveable {
        mutableStateOf(
            existingTransaction?.type ?: initialTypeOverride ?: settings.defaultTransactionType
        )
    }
    var amountInput by rememberSaveable {
        mutableStateOf(existingTransaction?.let { MoneyFormatter.paiseToEditableString(it.amountPaise) } ?: "")
    }
    var selectedCategoryId by rememberSaveable(stateSaver = nullableLongSaver) {
        mutableStateOf(existingTransaction?.categoryId)
    }
    var title by rememberSaveable {
        mutableStateOf(existingTransaction?.title ?: "")
    }
    var description by rememberSaveable {
        mutableStateOf(existingTransaction?.description ?: "")
    }
    var selectedDate by rememberSaveable(stateSaver = localDateSaver) {
        mutableStateOf(
            existingTransaction?.let { DateUtils.toLocalDate(it.timestampMillis) } ?: LocalDate.now()
        )
    }
    var selectedTime by rememberSaveable(stateSaver = localTimeSaver) {
        mutableStateOf(
            existingTransaction?.let { DateUtils.toLocalDateTime(it.timestampMillis).toLocalTime() }
                ?: LocalTime.now().withSecond(0).withNano(0)
        )
    }
    var selectedMethodName by rememberSaveable {
        mutableStateOf(
            existingTransaction?.displayPaymentMethodLabel
                ?: effectivePaymentMethods.firstOrNull {
                    it.baseMethod == settings.defaultPaymentMethod || it.name.equals(settings.defaultPaymentMethod.label, ignoreCase = true)
                }?.name
                ?: effectivePaymentMethods.firstOrNull()?.name
                ?: "UPI"
        )
    }
    var selectedBankKey by rememberSaveable {
        mutableStateOf(existingTransaction?.bankKey ?: "")
    }
    var selectedBankName by rememberSaveable {
        mutableStateOf(existingTransaction?.bankName ?: "")
    }

    // Only hydrate fields when switching to a genuinely different existingTransaction id
    LaunchedEffect(existingTransaction?.id) {
        val targetId = existingTransaction?.id ?: -1L
        if (existingTransaction != null && initializedForTxId != targetId) {
            initializedForTxId = targetId
            type = existingTransaction.type
            amountInput = MoneyFormatter.paiseToEditableString(existingTransaction.amountPaise)
            selectedCategoryId = existingTransaction.categoryId
            title = existingTransaction.title
            description = existingTransaction.description
            selectedDate = DateUtils.toLocalDate(existingTransaction.timestampMillis)
            selectedTime = DateUtils.toLocalDateTime(existingTransaction.timestampMillis).toLocalTime()
            selectedMethodName = existingTransaction.displayPaymentMethodLabel
            selectedBankKey = existingTransaction.bankKey
            selectedBankName = existingTransaction.bankName
        } else if (existingTransaction == null && initializedForTxId == -999L) {
            initializedForTxId = -1L
        }
    }

    val activeMethod = remember(effectivePaymentMethods, selectedMethodName) {
        effectivePaymentMethods.firstOrNull { it.name.equals(selectedMethodName, ignoreCase = true) }
            ?: effectivePaymentMethods.firstOrNull()
    }
    val showBankSelector = activeMethod?.isBankLinked == true

    LaunchedEffect(showBankSelector, enabledBanks) {
        if (showBankSelector && selectedBankKey.isBlank() && enabledBanks.isNotEmpty()) {
            val defaultBank = enabledBanks.firstOrNull { it.bankKey == "icici" } ?: enabledBanks.first()
            selectedBankKey = defaultBank.bankKey
            selectedBankName = defaultBank.name
        } else if (showBankSelector && selectedBankKey.isNotBlank()) {
            val match = enabledBanks.firstOrNull { it.bankKey == selectedBankKey }
            if (match != null && selectedBankName != match.name) {
                selectedBankName = match.name
            }
        }
    }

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
    val selectedYm = remember(selectedDate) { YearMonth.from(selectedDate) }

    // Single source of truth for funds in the selected month:
    // Remaining Monthly Budget = Overall Monthly Budget + Month Income - Month Expenses (excluding existing tx when editing)
    val monthOverallBudgetPaise = remember(budgets, selectedYm) {
        budgets.firstOrNull {
            it.year == selectedYm.year &&
                it.month == selectedYm.monthValue &&
                it.categoryId == BudgetEntity.OVERALL_CATEGORY_ID
        }?.limitPaise
    }
    val hasOverallBudget = monthOverallBudgetPaise != null

    val monthTotalsExcludingExisting = remember(transactions, selectedYm, existingTransaction?.id, settings.firstDayOfWeek) {
        val zone = ZoneId.systemDefault()
        val monthRange = DateUtils.getPeriodRange(PeriodType.MONTH, selectedYm.atDay(1), settings.firstDayOfWeek, zone)
        var inc = 0L
        var exp = 0L
        transactions.forEach { tx ->
            if (tx.id != existingTransaction?.id &&
                tx.timestampMillis >= monthRange.startMillis &&
                tx.timestampMillis < monthRange.endExclusiveMillis
            ) {
                if (tx.type == TransactionType.INCOME) inc += tx.amountPaise else exp += tx.amountPaise
            }
        }
        inc to exp
    }
    val monthIncomeBeforeTx = monthTotalsExcludingExisting.first
    val monthExpenseBeforeTx = monthTotalsExcludingExisting.second
    val availableBeforeThisTx = (monthOverallBudgetPaise ?: 0L) + monthIncomeBeforeTx - monthExpenseBeforeTx

    // Only enforce over-budget checks on new expenses, switching Income -> Expense,
    // or editing an existing expense to a strictly HIGHER amount.
    val shouldCheckBudget = remember(type, parsedPaise, existingTransaction?.type, existingTransaction?.amountPaise) {
        ValidationUtils.shouldCheckExpenseBudget(
            newType = type,
            newAmountPaise = parsedPaise,
            existingType = existingTransaction?.type,
            existingAmountPaise = existingTransaction?.amountPaise
        )
    }

    // Live budget impact evaluation while typing an expense
    val liveBalanceCheck = remember(
        parsedPaise,
        type,
        availableBeforeThisTx,
        shouldCheckBudget,
        settings
    ) {
        if (!shouldCheckBudget || parsedPaise == null || parsedPaise <= 0L) {
            null
        } else {
            ValidationUtils.validateTransaction(
                amountPaise = parsedPaise,
                categoryId = 1L,
                description = "",
                notes = "",
                type = TransactionType.EXPENSE,
                availableBalanceBeforeTxPaise = availableBeforeThisTx,
                lowBalanceThresholdPaise = settings.lowBalanceThresholdPaise,
                warnOnInsufficientBalance = settings.warnOnInsufficientBalance,
                blockInsufficientBalance = settings.blockInsufficientBalance,
                fundLabel = "monthly budget"
            )
        }
    }

    val isFutureDate = remember(selectedDate) { selectedDate.isAfter(LocalDate.now()) }

    fun attemptSave() {
        val enforceBudgetCheck = ValidationUtils.shouldCheckExpenseBudget(
            newType = type,
            newAmountPaise = parsedPaise,
            existingType = existingTransaction?.type,
            existingAmountPaise = existingTransaction?.amountPaise
        )
        val result = ValidationUtils.validateTransaction(
            amountPaise = parsedPaise,
            categoryId = selectedCategoryId,
            description = description.trim(),
            notes = "",
            type = type,
            title = title.trim(),
            availableBalanceBeforeTxPaise = if (enforceBudgetCheck) availableBeforeThisTx else null,
            lowBalanceThresholdPaise = settings.lowBalanceThresholdPaise,
            warnOnInsufficientBalance = settings.warnOnInsufficientBalance,
            blockInsufficientBalance = settings.blockInsufficientBalance,
            fundLabel = "monthly budget"
        )
        validation = result
        if (!result.isValid) return

        val chosenMethod = activeMethod
        val baseEnum = chosenMethod?.baseMethod ?: when (selectedMethodName.lowercase()) {
            "upi" -> PaymentMethod.UPI
            "cash" -> PaymentMethod.CASH
            else -> PaymentMethod.OTHER
        }
        val finalBankKey = if (chosenMethod?.isBankLinked == true) selectedBankKey else ""
        val finalBankName = if (chosenMethod?.isBankLinked == true) selectedBankName else ""

        val timestamp = DateUtils.toEpochMillis(selectedDate, selectedTime)
        val now = System.currentTimeMillis()
        val entity = TransactionEntity(
            id = existingTransaction?.id ?: 0L,
            type = type,
            amountPaise = parsedPaise!!,
            categoryId = selectedCategoryId!!,
            description = description.trim(),
            timestampMillis = timestamp,
            paymentMethod = baseEnum,
            notes = "",
            tags = "",
            createdAtMillis = existingTransaction?.createdAtMillis ?: now,
            updatedAtMillis = now,
            modeId = existingTransaction?.modeId ?: 1L,
            paymentMethodName = chosenMethod?.name ?: selectedMethodName,
            bankName = finalBankName,
            bankKey = finalBankKey,
            title = title.trim()
        )

        // If expense exceeds remaining budget (non-blocking mode), ask user to confirm
        // only for new expenses or when an edit raises the expense amount (or flips income to expense).
        val exceedsBalance = enforceBudgetCheck && (availableBeforeThisTx - parsedPaise) < 0L
        if (exceedsBalance && settings.warnOnInsufficientBalance && !settings.blockInsufficientBalance) {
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
                            onClick = { showDeleteConfirm = true },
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
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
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
                            val pillColor = when {
                                !hasOverallBudget && monthIncomeBeforeTx == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                                availableBeforeThisTx <= 0L -> semantic.expense
                                settings.lowBalanceThresholdPaise > 0L && availableBeforeThisTx <= settings.lowBalanceThresholdPaise -> semantic.warning
                                else -> semantic.income
                            }
                            val pillLabel = if (!hasOverallBudget && monthIncomeBeforeTx == 0L) {
                                "No Budget Set"
                            } else {
                                "Budget Left: ${MoneyFormatter.formatInr(availableBeforeThisTx, trimZeroPaise = true)}"
                            }
                            Text(
                                text = pillLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = pillColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("tx_available_balance_label")
                            )
                        } else {
                            val projectedAfterIncome = availableBeforeThisTx + (parsedPaise ?: 0L)
                            val incomePillLabel = if (parsedPaise != null && parsedPaise > 0L) {
                                "New Left: ${MoneyFormatter.formatInr(projectedAfterIncome, trimZeroPaise = true)}"
                            } else {
                                "Adds to monthly budget"
                            }
                            Text(
                                text = incomePillLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.income,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("tx_available_balance_label")
                            )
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
                        val isInsufficientWarn = activeWarning.startsWith("Insufficient") ||
                            activeWarning.startsWith("Over monthly budget")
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

                    // Helpful shortcut when no monthly budget is set for the chosen month yet
                    if (type == TransactionType.EXPENSE && !hasOverallBudget && !isEditing) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No monthly budget set for ${DateUtils.formatMonthYear(selectedYm)} ·",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Set Budget",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable(onClick = onOpenBudgets)
                                    .testTag("tx_set_budget_shortcut")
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
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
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
                                    imageVector = CategoryIcons.iconFor(cat.iconKey, iconPack),
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else catColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                validation.categoryError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            // Title (shown in transaction listing)
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= ValidationUtils.MAX_TITLE_LENGTH) {
                        title = it
                        validation = validation.copy(titleError = null)
                    }
                },
                label = { Text("Title") },
                placeholder = {
                    Text(
                        if (type == TransactionType.INCOME) {
                            "e.g. Monthly salary, Freelance payout"
                        } else {
                            "e.g. Swiggy dinner, Metro recharge, Rent"
                        }
                    )
                },
                supportingText = {
                    Text(validation.titleError ?: "Shown in listing (${title.length} / ${ValidationUtils.MAX_TITLE_LENGTH})")
                },
                isError = validation.titleError != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
                shape = RoundedCornerShape(14.dp)
            )

            // Description (optional detailed information)
            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= ValidationUtils.MAX_DESCRIPTION_LENGTH) {
                        description = it
                        validation = validation.copy(descriptionError = null)
                    }
                },
                label = { Text("Description (optional)") },
                placeholder = { Text("Add detailed information if any") },
                supportingText = {
                    Text(validation.descriptionError ?: "${description.length} / ${ValidationUtils.MAX_DESCRIPTION_LENGTH}")
                },
                isError = validation.descriptionError != null,
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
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

            // Payment Method (UPI & Cash by default, plus user-added custom methods)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Payment Method", style = MaterialTheme.typography.titleSmall)
                    TextButton(
                        onClick = onManagePaymentMethods,
                        modifier = Modifier.testTag("tx_manage_payment_methods_button")
                    ) {
                        Text("Manage")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    effectivePaymentMethods.forEach { method ->
                        val isSelected = selectedMethodName.equals(method.name, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedMethodName = method.name
                                if (!method.isBankLinked) {
                                    selectedBankKey = ""
                                    selectedBankName = ""
                                } else if (selectedBankKey.isBlank() && enabledBanks.isNotEmpty()) {
                                    val defaultBank = enabledBanks.firstOrNull { it.bankKey == "icici" } ?: enabledBanks.first()
                                    selectedBankKey = defaultBank.bankKey
                                    selectedBankName = defaultBank.name
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                                selectedBorderWidth = 1.8.dp
                            ),
                            leadingIcon = {
                                PaymentMethodIcon(
                                    iconKey = method.iconKey,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = method.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("tx_payment_${method.name.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            // Dynamic Bank Selector when chosen payment method is bank-linked (works on Expense & Income)
            AnimatedVisibility(
                visible = showBankSelector,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Select Bank", style = MaterialTheme.typography.titleSmall)
                        TextButton(
                            onClick = onManageBanks,
                            modifier = Modifier.testTag("tx_manage_banks_button")
                        ) {
                            Text("+ Add / Manage")
                        }
                    }
                    if (enabledBanks.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onManageBanks)
                        ) {
                            Text(
                                text = "No active banks. Tap to enable ICICI, BoB, SBI, or add your bank.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            enabledBanks.forEach { bank ->
                                val isBankSelected = selectedBankKey == bank.bankKey
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isBankSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isBankSelected) 2.dp else 1.dp,
                                        color = if (isBankSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedBankKey = bank.bankKey
                                            selectedBankName = bank.name
                                        }
                                        .testTag("tx_bank_chip_${bank.bankKey}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BankEmblemBadge(
                                            bankKey = bank.bankKey,
                                            shortCode = bank.shortCode,
                                            primaryColorArgb = bank.primaryColorArgb,
                                            secondaryColorArgb = bank.secondaryColorArgb,
                                            iconKey = bank.iconKey,
                                            size = 26.dp
                                        )
                                        Text(
                                            text = bank.shortCode.ifBlank { bank.name },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isBankSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (isBankSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (isBankSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected bank",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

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
        val shortfall = MoneyFormatter.formatInr(entityToSave.amountPaise - availableBeforeThisTx)
        val avail = MoneyFormatter.formatInr(availableBeforeThisTx.coerceAtLeast(0L))
        val dialogMessage = if (existingTransaction != null && existingTransaction.type == TransactionType.EXPENSE) {
            val increase = MoneyFormatter.formatInr((entityToSave.amountPaise - existingTransaction.amountPaise).coerceAtLeast(0L))
            "Increasing this expense from ${MoneyFormatter.formatInr(existingTransaction.amountPaise)} to ${MoneyFormatter.formatInr(entityToSave.amountPaise)} (+$increase) exceeds your remaining monthly budget ($avail) by $shortfall. Do you still want to update it?"
        } else {
            "This ${MoneyFormatter.formatInr(entityToSave.amountPaise)} expense exceeds your remaining monthly budget ($avail) by $shortfall. Do you still want to record it?"
        }
        AlertDialog(
            onDismissRequest = { pendingInsufficientSave = null },
            title = { Text("Exceeds Monthly Budget") },
            text = { Text(dialogMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingInsufficientSave = null
                        onSave(entityToSave)
                    }
                ) {
                    Text(if (isEditing) "Update Anyway" else "Save Anyway")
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
            title = { Text("Move to Trash?") },
            text = { Text("This transaction will be moved to Trash. You can restore it or delete it permanently from Trash.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingTransaction)
                    },
                    modifier = Modifier.testTag("confirm_delete_tx_button")
                ) {
                    Text("Move to Trash", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
