package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.export.PdfBillData
import com.example.data.export.PdfBillExporter
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.DateFormatOption
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionFilter
import com.example.domain.model.TransactionSortOption
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.example.ui.components.BankEmblemBadge
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.ui.viewmodel.TransactionsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: TransactionsUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: ((TransactionFilter) -> TransactionFilter) -> Unit,
    onSortChange: (TransactionSortOption) -> Unit,
    onClearAllFilters: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onSwipeDelete: (TransactionEntity) -> Unit,
    onOpenTrash: () -> Unit = {},
    onAddTransactionClick: () -> Unit,
    onExportFilteredCsv: suspend () -> Pair<String, Int>,
    onBuildFilteredPdfBill: suspend () -> PdfBillData,
    onShowMessage: (String) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var pendingDeleteTx by remember { mutableStateOf<TransactionEntity?>(null) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val (csv, count) = onExportFilteredCsv()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
                onShowMessage("Exported $count transaction${if (count == 1) "" else "s"} to CSV")
            } catch (e: Exception) {
                onShowMessage("CSV export failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val billData = onBuildFilteredPdfBill()
                val accent = state.settings.themePalette.previewPrimaryArgb.toInt()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        PdfBillExporter.writeBillPdf(os, billData, accentColorArgb = accent)
                    } ?: error("Unable to open destination file")
                }
                val count = billData.rows.size
                onShowMessage("Saved PDF bill (${count} item${if (count == 1) "" else "s"})")
            } catch (e: Exception) {
                onShowMessage("PDF export failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(top = 12.dp)
    ) {
        // Header + actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Transactions",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(
                        onClick = {
                            if (state.filteredCount == 0) {
                                onShowMessage("No transactions to export")
                            } else {
                                showExportMenu = true
                            }
                        },
                        modifier = Modifier.testTag("transactions_export_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = "Export filtered transactions",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export as PDF Bill") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showExportMenu = false
                                val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                                pdfExportLauncher.launch("spendwise_bill_$stamp.pdf")
                            },
                            modifier = Modifier.testTag("transactions_export_pdf_item")
                        )
                        DropdownMenuItem(
                            text = { Text("Export as CSV") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showExportMenu = false
                                val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                                csvExportLauncher.launch("spendwise_transactions_$stamp.csv")
                            },
                            modifier = Modifier.testTag("transactions_export_csv_button")
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("transactions_sort_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = "Sort transactions",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        TransactionSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        color = if (state.filter.sortOption == option) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    onSortChange(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenTrash,
                    modifier = Modifier.testTag("transactions_trash_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (state.deletedCount > 0) {
                                Badge {
                                    Text(if (state.deletedCount > 99) "99+" else state.deletedCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestoreFromTrash,
                            contentDescription = "Open Trash / Bin",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.testTag("transactions_filter_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (state.filter.hasNonDateFilters) {
                                Badge(containerColor = MaterialTheme.colorScheme.primary)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Filter transactions",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search input
        OutlinedTextField(
            value = state.filter.searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("transactions_search_input"),
            placeholder = { Text("Search title, description, bank, or method") },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (state.filter.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )

        // Active filter chips
        if (state.filter.hasActiveFilters) {
            Spacer(modifier = Modifier.height(8.dp))
            ActiveFilterChipsRow(
                filter = state.filter,
                categoriesById = state.categoriesById,
                knownBanks = state.banks,
                dateFormat = state.settings.dateFormat,
                onUpdateFilter = onFilterChange,
                onClearAll = onClearAllFilters
            )
        }

        // Filtered summary strip
        if (state.totalCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${state.filteredCount} ${if (state.filteredCount == 1) "entry" else "entries"} · ${state.filter.sortOption.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.filteredIncomePaise > 0L) {
                        Text(
                            text = "+${MoneyFormatter.formatCompactInr(state.filteredIncomePaise)}",
                            style = SpendWiseTextStyles.AmountSmall,
                            color = SpendWiseThemeExtras.colors.income
                        )
                    }
                    if (state.filteredExpensePaise > 0L) {
                        Text(
                            text = "-${MoneyFormatter.formatCompactInr(state.filteredExpensePaise)}",
                            style = SpendWiseTextStyles.AmountSmall,
                            color = SpendWiseThemeExtras.colors.expense
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (state.groups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (state.totalCount == 0) {
                    EmptyLedgerCard(
                        title = "No transactions yet",
                        subtitle = "Add your daily expenses or income to see them neatly grouped by date.",
                        actionLabel = "Add transaction",
                        onAction = onAddTransactionClick
                    )
                } else {
                    EmptyLedgerCard(
                        title = "No matching transactions",
                        subtitle = "Try clearing one or more active filters or adjusting your search query.",
                        actionLabel = "Clear filters",
                        onAction = {
                            onSearchChange("")
                            onClearAllFilters()
                        },
                        showIllustration = false
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("transactions_lazy_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding + 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.groups.forEach { group ->
                    item(key = "header_${group.date}") {
                        DayGroupHeader(
                            title = group.headerLabel,
                            expensePaise = group.dayExpensePaise,
                            incomePaise = group.dayIncomePaise
                        )
                    }
                    items(
                        items = group.transactions,
                        key = { tx -> "tx_${tx.id}" }
                    ) { tx ->
                        SwipeableTransactionCard(
                            transaction = tx,
                            category = state.categoriesById[tx.categoryId],
                            knownBanks = state.banks,
                            dateFormat = state.settings.dateFormat,
                            onClick = { onTransactionClick(tx.id) },
                            onRequestDelete = { pendingDeleteTx = tx }
                        )
                    }
                }
            }
        }
    }

    pendingDeleteTx?.let { tx ->
        val label = tx.displayTitle.ifBlank { state.categoriesById[tx.categoryId]?.name ?: tx.type.label }
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text("Move to Trash?") },
            text = {
                Text("\"$label\" (${MoneyFormatter.formatInr(tx.amountPaise)}) will be moved to Trash. You can restore it or delete it permanently from Trash.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onSwipeDelete(tx)
                        pendingDeleteTx = null
                    },
                    modifier = Modifier.testTag("confirm_swipe_delete_button")
                ) { Text("Move to Trash") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTx = null }) { Text("Cancel") }
            }
        )
    }

    if (showFilterSheet) {
        FilterTransactionsSheet(
            initialFilter = state.filter,
            categories = state.categories,
            paymentMethods = state.paymentMethods,
            banks = state.banks,
            dateFormat = state.settings.dateFormat,
            onDismiss = { showFilterSheet = false },
            onApply = { updated ->
                onFilterChange { updated }
                showFilterSheet = false
            }
        )
    }
}

@Composable
private fun DayGroupHeader(
    title: String,
    expensePaise: Long,
    incomePaise: Long
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (incomePaise > 0L) {
                Text(
                    text = "+${MoneyFormatter.formatInr(incomePaise, trimZeroPaise = true)}",
                    style = SpendWiseTextStyles.AmountSmall,
                    color = SpendWiseThemeExtras.colors.income
                )
            }
            if (expensePaise > 0L) {
                Text(
                    text = "-${MoneyFormatter.formatInr(expensePaise, trimZeroPaise = true)}",
                    style = SpendWiseTextStyles.AmountSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransactionCard(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    knownBanks: List<UserBankEntity>,
    dateFormat: DateFormatOption,
    onClick: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onRequestDelete()
                // Snap card back until user confirms in the AlertDialog
                false
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete transaction",
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transaction_card_${transaction.id}"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            TransactionRowItem(
                transaction = transaction,
                category = category,
                dateFormat = dateFormat,
                showDate = false,
                knownBanks = knownBanks,
                onClick = onClick
            )
        }
    }
}

@Composable
private fun ActiveFilterChipsRow(
    filter: TransactionFilter,
    categoriesById: Map<Long, CategoryEntity>,
    knownBanks: List<UserBankEntity>,
    dateFormat: DateFormatOption,
    onUpdateFilter: ((TransactionFilter) -> TransactionFilter) -> Unit,
    onClearAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        filter.type?.let { type ->
            RemovableFilterChip(label = type.label) {
                onUpdateFilter { it.copy(type = null) }
            }
        }
        filter.categoryId?.let { catId ->
            val name = categoriesById[catId]?.name ?: "Category"
            RemovableFilterChip(label = name) {
                onUpdateFilter { it.copy(categoryId = null) }
            }
        }
        filter.paymentMethod?.let { method ->
            RemovableFilterChip(label = method.label) {
                onUpdateFilter { it.copy(paymentMethod = null) }
            }
        }
        filter.paymentMethodName?.let { methodName ->
            RemovableFilterChip(label = methodName) {
                onUpdateFilter { it.copy(paymentMethodName = null) }
            }
        }
        filter.bankKey?.let { key ->
            val bankLabel = knownBanks.firstOrNull { it.bankKey == key }?.shortCode ?: key.uppercase()
            RemovableFilterChip(label = "Bank: $bankLabel") {
                onUpdateFilter { it.copy(bankKey = null) }
            }
        }
        if (filter.startDateMillis != null || filter.endDateExclusiveMillis != null) {
            val startText = filter.startDateMillis?.let { DateUtils.formatDate(it, dateFormat) } ?: "Any"
            val endText = filter.endDateExclusiveMillis?.let { DateUtils.formatDate(it - 1L, dateFormat) } ?: "Any"
            RemovableFilterChip(label = "$startText – $endText") {
                onUpdateFilter { it.copy(startDateMillis = null, endDateExclusiveMillis = null) }
            }
        }
        filter.selectedMonth?.let { month ->
            RemovableFilterChip(label = "Month: ${DateUtils.formatShortMonth(month)}") {
                onUpdateFilter { it.copy(selectedMonth = null) }
            }
        }
        filter.selectedYear?.let { year ->
            RemovableFilterChip(label = "Year: $year") {
                onUpdateFilter { it.copy(selectedYear = null) }
            }
        }
        filter.minAmountPaise?.let { min ->
            RemovableFilterChip(label = "Min ${MoneyFormatter.formatInr(min, trimZeroPaise = true)}") {
                onUpdateFilter { it.copy(minAmountPaise = null) }
            }
        }
        filter.maxAmountPaise?.let { max ->
            RemovableFilterChip(label = "Max ${MoneyFormatter.formatInr(max, trimZeroPaise = true)}") {
                onUpdateFilter { it.copy(maxAmountPaise = null) }
            }
        }
        TextButton(
            onClick = onClearAll,
            modifier = Modifier.testTag("clear_all_filters_button")
        ) {
            Text("Reset to month")
        }
    }
}

@Composable
private fun RemovableFilterChip(
    label: String,
    onRemove: () -> Unit
) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove $label filter",
                modifier = Modifier.size(16.dp)
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterTransactionsSheet(
    initialFilter: TransactionFilter,
    categories: List<CategoryEntity>,
    paymentMethods: List<CustomPaymentMethodEntity>,
    banks: List<UserBankEntity>,
    dateFormat: DateFormatOption,
    onDismiss: () -> Unit,
    onApply: (TransactionFilter) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(initialFilter.type) }
    var categoryId by remember { mutableStateOf(initialFilter.categoryId) }
    var paymentMethod by remember { mutableStateOf(initialFilter.paymentMethod) }
    var paymentMethodName by remember { mutableStateOf(initialFilter.paymentMethodName) }
    var bankKey by remember { mutableStateOf(initialFilter.bankKey) }
    var startDate by remember {
        mutableStateOf(initialFilter.startDateMillis?.let { DateUtils.toLocalDate(it) })
    }
    var endDate by remember {
        mutableStateOf(initialFilter.endDateExclusiveMillis?.let { DateUtils.toLocalDate(it - 1L) })
    }
    var selectedMonth by remember { mutableStateOf(initialFilter.selectedMonth) }
    var selectedYear by remember { mutableStateOf(initialFilter.selectedYear) }
    var minAmountText by remember {
        mutableStateOf(initialFilter.minAmountPaise?.let { MoneyFormatter.paiseToEditableString(it) } ?: "")
    }
    var maxAmountText by remember {
        mutableStateOf(initialFilter.maxAmountPaise?.let { MoneyFormatter.paiseToEditableString(it) } ?: "")
    }

    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val currentYear = LocalDate.now().year
    val selectableYears = (currentYear downTo currentYear - 5).toList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filter Transactions", style = MaterialTheme.typography.titleLarge)
                TextButton(
                    onClick = {
                        type = null
                        categoryId = null
                        paymentMethod = null
                        paymentMethodName = null
                        bankKey = null
                        startDate = null
                        endDate = null
                        selectedMonth = null
                        selectedYear = null
                        minAmountText = ""
                        maxAmountText = ""
                    }
                ) {
                    Text("Reset")
                }
            }

            // Type
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == null,
                        onClick = { type = null },
                        label = { Text("All") }
                    )
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = if (type == t) null else t
                                if (type != null) {
                                    val chosen = categories.firstOrNull { it.id == categoryId }
                                    if (chosen != null && chosen.type != type) categoryId = null
                                }
                            },
                            label = { Text(t.label) }
                        )
                    }
                }
            }

            // Date range
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Date Range", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingStartDate = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(startDate?.let { DateUtils.formatLocalDate(it, dateFormat) } ?: "From date")
                    }
                    OutlinedButton(
                        onClick = { pickingEndDate = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(endDate?.let { DateUtils.formatLocalDate(it, dateFormat) } ?: "To date")
                    }
                }
            }

            // Month & Year
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Month", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..12).forEach { m ->
                        FilterChip(
                            selected = selectedMonth == m,
                            onClick = { selectedMonth = if (selectedMonth == m) null else m },
                            label = { Text(DateUtils.formatShortMonth(m)) }
                        )
                    }
                }
                Text("Year", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectableYears.forEach { y ->
                        FilterChip(
                            selected = selectedYear == y,
                            onClick = { selectedYear = if (selectedYear == y) null else y },
                            label = { Text(y.toString()) }
                        )
                    }
                }
            }

            // Category
            val filteredCategories = if (type != null) categories.filter { it.type == type } else categories
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = if (categoryId == cat.id) null else cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            // Payment Method (dynamic from user payment methods)
            val methodLabels = remember(paymentMethods) {
                if (paymentMethods.isNotEmpty()) paymentMethods.map { it.name } else listOf("UPI", "Cash")
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Payment Method", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    methodLabels.forEach { methodLabel ->
                        val isSelected = paymentMethodName?.equals(methodLabel, ignoreCase = true) == true
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                paymentMethod = null
                                paymentMethodName = if (isSelected) null else methodLabel
                            },
                            label = { Text(methodLabel) }
                        )
                    }
                }
            }

            // Bank Filter
            if (banks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Bank", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        banks.forEach { bank ->
                            val isSelected = bankKey == bank.bankKey
                            FilterChip(
                                selected = isSelected,
                                onClick = { bankKey = if (isSelected) null else bank.bankKey },
                                leadingIcon = {
                                    BankEmblemBadge(
                                        bankKey = bank.bankKey,
                                        shortCode = bank.shortCode,
                                        primaryColorArgb = bank.primaryColorArgb,
                                        secondaryColorArgb = bank.secondaryColorArgb,
                                        iconKey = bank.iconKey,
                                        size = 20.dp
                                    )
                                },
                                label = { Text(bank.shortCode.ifBlank { bank.name }) }
                            )
                        }
                    }
                }
            }

            // Min / Max Amount
            val parsedMinP = minAmountText.takeIf { it.isNotBlank() }?.let { MoneyFormatter.parseRupeeInputToPaise(it) }
            val parsedMaxP = maxAmountText.takeIf { it.isNotBlank() }?.let { MoneyFormatter.parseRupeeInputToPaise(it) }
            val minInvalid = minAmountText.isNotBlank() && parsedMinP == null
            val maxInvalid = maxAmountText.isNotBlank() && parsedMaxP == null
            val amountRangeError = when {
                minInvalid -> "Enter a valid minimum rupee amount"
                maxInvalid -> "Enter a valid maximum rupee amount"
                else -> ValidationUtils.validateAmountRange(parsedMinP, parsedMaxP)
            }
            val dateRangeError = ValidationUtils.validateDateRange(startDate, endDate)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Amount Range (₹)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = minAmountText,
                        onValueChange = { minAmountText = it },
                        label = { Text("Min ₹") },
                        singleLine = true,
                        isError = minInvalid || amountRangeError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = maxAmountText,
                        onValueChange = { maxAmountText = it },
                        label = { Text("Max ₹") },
                        singleLine = true,
                        isError = maxInvalid || amountRangeError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                if (amountRangeError != null) {
                    Text(amountRangeError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (dateRangeError != null) {
                    Text(dateRangeError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            Button(
                enabled = amountRangeError == null && dateRangeError == null,
                onClick = {
                    onApply(
                        initialFilter.copy(
                            type = type,
                            categoryId = categoryId,
                            paymentMethod = paymentMethod,
                            paymentMethodName = paymentMethodName,
                            bankKey = bankKey,
                            startDateMillis = startDate?.let { DateUtils.startOfDayMillis(it) },
                            endDateExclusiveMillis = endDate?.let { DateUtils.endOfDayExclusiveMillis(it) },
                            selectedMonth = selectedMonth,
                            selectedYear = selectedYear,
                            minAmountPaise = parsedMinP,
                            maxAmountPaise = parsedMaxP
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("apply_filters_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Apply Filters")
            }
        }
    }

    if (pickingStartDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        startDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingStartDate = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartDate = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickingEndDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        endDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingEndDate = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { pickingEndDate = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
