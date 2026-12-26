package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.BankColorSwatches
import com.example.domain.model.BankIconKeys
import com.example.domain.model.BankSector
import com.example.domain.model.IndianBankTemplate
import com.example.domain.model.IndianBanksCatalog
import com.example.domain.model.PaymentMethodIconKeys
import com.example.ui.components.BankEmblemBadge
import com.example.ui.components.PaymentMethodIcon
import com.example.ui.components.bankIconVector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentMethodsScreen(
    paymentMethods: List<CustomPaymentMethodEntity>,
    onBack: () -> Unit,
    onAddPaymentMethod: (name: String, iconKey: String, isBankLinked: Boolean) -> Unit,
    onUpdatePaymentMethod: (entity: CustomPaymentMethodEntity, name: String, iconKey: String, isBankLinked: Boolean) -> Unit,
    onDeletePaymentMethod: (CustomPaymentMethodEntity) -> Unit,
    onManageBanks: () -> Unit
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingMethod by remember { mutableStateOf<CustomPaymentMethodEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<CustomPaymentMethodEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Payment Methods", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("payment_methods_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingMethod = null
                    showEditor = true
                },
                modifier = Modifier.testTag("add_payment_method_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add payment method")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onManageBanks)
                        .testTag("open_banks_from_methods_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bank Name Tags (Offline Only)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Optional labels to note which bank you used. SpendWise never connects to real bank accounts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            items(paymentMethods, key = { it.id }) { method ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            PaymentMethodIcon(
                                iconKey = method.iconKey,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = method.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (method.isDefault) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "Default",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (method.isBankLinked) "Shows offline bank tag picker" else "Direct entry · No bank tag",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                editingMethod = method
                                showEditor = true
                            },
                            modifier = Modifier.testTag("edit_payment_method_${method.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit ${method.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!method.isDefault) {
                            IconButton(
                                onClick = { pendingDelete = method },
                                modifier = Modifier.testTag("delete_payment_method_${method.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${method.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        PaymentMethodEditorDialog(
            existing = editingMethod,
            onDismiss = { showEditor = false },
            onSave = { name, iconKey, isBankLinked ->
                val current = editingMethod
                if (current == null) {
                    onAddPaymentMethod(name, iconKey, isBankLinked)
                } else {
                    onUpdatePaymentMethod(current, name, iconKey, isBankLinked)
                }
                showEditor = false
            }
        )
    }

    pendingDelete?.let { method ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete \"${method.name}\"?") },
            text = { Text("Existing transactions will keep their saved label, but this method will no longer appear when creating new entries.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeletePaymentMethod(method)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_payment_method")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentMethodEditorDialog(
    existing: CustomPaymentMethodEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, isBankLinked: Boolean) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "bank") }
    var isBankLinked by remember(existing) { mutableStateOf(existing?.isBankLinked ?: true) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Payment Method" else "Edit Payment Method") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text("Method Name") },
                    placeholder = { Text("e.g., Debit Card, NEFT, Wallet") },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    enabled = existing?.isDefault != true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_method_name_input")
                )

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethodIconKeys.PRESETS.forEach { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            leadingIcon = {
                                PaymentMethodIcon(
                                    iconKey = key,
                                    tint = if (iconKey == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .clickable { isBankLinked = !isBankLinked }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Show Bank Name Tag", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Let me pick a saved bank label on Expense & Income forms. No bank account is connected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isBankLinked,
                        onCheckedChange = { isBankLinked = it },
                        modifier = Modifier.testTag("payment_method_bank_linked_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = "Enter a payment method name."
                        return@Button
                    }
                    onSave(trimmed, iconKey, isBankLinked)
                },
                modifier = Modifier.testTag("save_payment_method_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BanksManagementScreen(
    banks: List<UserBankEntity>,
    onBack: () -> Unit,
    onAddCatalogBank: (IndianBankTemplate) -> Unit,
    onAddCustomBank: (name: String, shortCode: String, primaryColorArgb: Long, secondaryColorArgb: Long, iconKey: String) -> Unit,
    onUpdateBank: (bank: UserBankEntity, name: String, shortCode: String, primaryColorArgb: Long, secondaryColorArgb: Long, iconKey: String) -> Unit = { _, _, _, _, _, _ -> },
    onToggleBankEnabled: (UserBankEntity, Boolean) -> Unit,
    onDeleteBank: (UserBankEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSector by remember { mutableStateOf<BankSector?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var editingBank by remember { mutableStateOf<UserBankEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<UserBankEntity?>(null) }
    var catalogPageSize by remember(searchQuery, selectedSector) { mutableIntStateOf(15) }

    val addedKeys = remember(banks) { banks.map { it.bankKey }.toSet() }
    val filteredCatalog = remember(searchQuery, selectedSector, addedKeys) {
        val q = searchQuery.trim().lowercase()
        IndianBanksCatalog.ALL.filter { template ->
            template.bankKey !in addedKeys &&
                (selectedSector == null || template.sector == selectedSector) &&
                (q.isEmpty() ||
                    template.name.lowercase().contains(q) ||
                    template.shortCode.lowercase().contains(q) ||
                    template.sector.label.lowercase().contains(q))
        }
    }
    val pagedCatalog = remember(filteredCatalog, catalogPageSize) {
        filteredCatalog.take(catalogPageSize)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Indian Banks", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("banks_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCustomDialog = true },
                modifier = Modifier.testTag("add_custom_bank_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add custom bank")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Your Banks (${banks.count { it.isEnabled }} active)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(banks, key = { "user_${it.id}" }) { bank ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BankEmblemBadge(
                            bankKey = bank.bankKey,
                            shortCode = bank.shortCode,
                            primaryColorArgb = bank.primaryColorArgb,
                            secondaryColorArgb = bank.secondaryColorArgb,
                            iconKey = bank.iconKey,
                            size = 40.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bank.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${bank.sector} · ${bank.shortCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = bank.isEnabled,
                            onCheckedChange = { onToggleBankEnabled(bank, it) },
                            modifier = Modifier.testTag("toggle_bank_${bank.bankKey}")
                        )
                        if (bank.isCustom) {
                            IconButton(
                                onClick = { editingBank = bank },
                                modifier = Modifier.testTag("edit_bank_${bank.bankKey}")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit ${bank.name}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (bank.bankKey !in IndianBanksCatalog.DEFAULT_KEYS) {
                            IconButton(
                                onClick = { pendingDelete = bank },
                                modifier = Modifier.testTag("delete_bank_${bank.bankKey}")
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove ${bank.name}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Add Indian Bank (${filteredCatalog.size} available)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search HDFC, Axis, Kotak, PNB, AU...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_catalog_search")
                )
            }

            item {
                val sectors = listOf(null to "All") +
                    listOf(
                        BankSector.PUBLIC to "Public",
                        BankSector.PRIVATE to "Private",
                        BankSector.PAYMENTS to "Payments",
                        BankSector.SMALL_FINANCE to "Small Finance"
                    )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sectors) { (sector, label) ->
                        FilterChip(
                            selected = selectedSector == sector,
                            onClick = { selectedSector = sector },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filteredCatalog.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No matching catalog banks left to add.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { showCustomDialog = true }) {
                                Text("Add Your Own Custom Bank")
                            }
                        }
                    }
                }
            } else {
                items(pagedCatalog, key = { "cat_${it.bankKey}" }) { template ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAddCatalogBank(template) }
                            .testTag("add_catalog_bank_${template.bankKey}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BankEmblemBadge(
                                bankKey = template.bankKey,
                                shortCode = template.shortCode,
                                primaryColorArgb = template.primaryColorArgb,
                                secondaryColorArgb = template.secondaryColorArgb,
                                size = 38.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = template.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${template.sector.label} · ${template.shortCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
                if (filteredCatalog.size > pagedCatalog.size) {
                    item(key = "bank_catalog_load_more") {
                        TextButton(
                            onClick = { catalogPageSize += 15 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bank_catalog_load_more_button")
                        ) {
                            Text("Show more banks (${pagedCatalog.size} of ${filteredCatalog.size})")
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog || editingBank != null) {
        val currentEdit = editingBank
        AddCustomBankDialog(
            existing = currentEdit,
            onDismiss = {
                showCustomDialog = false
                editingBank = null
            },
            onSave = { name, shortCode, primary, secondary, iconKey ->
                if (currentEdit == null) {
                    onAddCustomBank(name, shortCode, primary, secondary, iconKey)
                } else {
                    onUpdateBank(currentEdit, name, shortCode, primary, secondary, iconKey)
                }
                showCustomDialog = false
                editingBank = null
            }
        )
    }

    pendingDelete?.let { bank ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove ${bank.name}?") },
            text = { Text("Past transactions will keep showing this bank name, but it won't appear in the bank selector.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteBank(bank)
                        pendingDelete = null
                    }
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomBankDialog(
    existing: UserBankEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, shortCode: String, primaryColorArgb: Long, secondaryColorArgb: Long, iconKey: String) -> Unit
) {
    val initialSwatchIdx = remember(existing) {
        if (existing == null) 0
        else BankColorSwatches.PALETTE.indexOfFirst { it.first == existing.primaryColorArgb }.takeIf { it >= 0 } ?: 0
    }
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var shortCode by remember(existing) { mutableStateOf(existing?.shortCode ?: "") }
    var selectedSwatchIndex by remember(existing) { mutableIntStateOf(initialSwatchIdx) }
    var selectedIconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "monogram") }
    var nameError by remember { mutableStateOf<String?>(null) }

    val (primaryColor, secondaryColor) = BankColorSwatches.PALETTE[selectedSwatchIndex]
    val previewCode = shortCode.trim().uppercase().take(4).ifBlank {
        name.trim().split(" ").filter { it.isNotBlank() }.take(3).joinToString("") { it.first().uppercase() }.ifBlank { "BK" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Custom Bank" else "Edit Custom Bank") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BankEmblemBadge(
                        bankKey = "custom",
                        shortCode = previewCode,
                        primaryColorArgb = primaryColor,
                        secondaryColorArgb = secondaryColor,
                        iconKey = selectedIconKey,
                        size = 48.dp
                    )
                    Column {
                        Text(
                            text = name.ifBlank { "Your Bank Name" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Preview badge ($previewCode)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text("Bank Name") },
                    placeholder = { Text("e.g., Saraswat Co-op Bank") },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_bank_name_input")
                )

                OutlinedTextField(
                    value = shortCode,
                    onValueChange = { if (it.length <= 4) shortCode = it.uppercase() },
                    label = { Text("Short Code (up to 4 chars)") },
                    placeholder = { Text("e.g., SCB") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_bank_code_input")
                )

                Text("Color Theme", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BankColorSwatches.PALETTE.forEachIndexed { idx, (c1, c2) ->
                        val isSelected = idx == selectedSwatchIndex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(c1.toInt()), Color(c2.toInt()))))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable { selectedSwatchIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Text("Icon Style", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BankIconKeys.PRESETS.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedIconKey == key,
                            onClick = { selectedIconKey = key },
                            leadingIcon = if (key != "monogram") {
                                {
                                    Icon(
                                        bankIconVector(key),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        nameError = "Enter a bank name."
                        return@Button
                    }
                    onSave(trimmed, previewCode, primaryColor, secondaryColor, selectedIconKey)
                },
                modifier = Modifier.testTag("save_custom_bank_button")
            ) {
                Text(if (existing == null) "Add Bank" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
