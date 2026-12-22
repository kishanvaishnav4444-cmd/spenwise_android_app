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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AppModeEntity
import com.example.domain.model.AppModeKind
import com.example.domain.model.CustomModeTemplate
import com.example.domain.model.GstSlabs
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.ThemePalette
import com.example.domain.util.MoneyFormatter

data class ModeIconOption(val key: String, val label: String, val icon: ImageVector)

val MODE_ICON_OPTIONS: List<ModeIconOption> = listOf(
    ModeIconOption("account_balance_wallet", "Wallet", Icons.Rounded.AccountBalanceWallet),
    ModeIconOption("account_balance", "Loan", Icons.Rounded.AccountBalance),
    ModeIconOption("work", "Business", Icons.Rounded.Work),
    ModeIconOption("trending_up", "Market", Icons.AutoMirrored.Rounded.TrendingUp),
    ModeIconOption("storefront", "Shop", Icons.Rounded.Storefront),
    ModeIconOption("savings", "Savings", Icons.Rounded.Savings),
    ModeIconOption("flight", "Travel", Icons.Rounded.Flight),
    ModeIconOption("groups", "Split", Icons.Rounded.Groups),
    ModeIconOption("home", "Rental", Icons.Rounded.Home),
    ModeIconOption("school", "Education", Icons.Rounded.School),
    ModeIconOption("directions_car", "Auto", Icons.Rounded.DirectionsCar),
    ModeIconOption("favorite", "Health", Icons.Rounded.Favorite),
    ModeIconOption("stars", "Custom", Icons.Rounded.Stars)
)

fun modeIconVector(iconKey: String): ImageVector =
    MODE_ICON_OPTIONS.firstOrNull { it.key == iconKey }?.icon ?: Icons.Rounded.Stars

fun modeFeatureSummary(mode: AppModeEntity): String = when (mode.specializedType) {
    SpecializedModeType.LOAN_TRACKER -> "EMI · Amortization · Prepayments · Payoff"
    SpecializedModeType.BUSINESS -> "Sales · COGS · GST (CGST/SGST/IGST) · P&L"
    SpecializedModeType.STOCK_MARKET -> "Stocks · Profit/Loss · Sectors · ROI Graphs"
    SpecializedModeType.SAVINGS_GOALS -> "Targets · Required SIP · Deadlines"
    SpecializedModeType.TRIP_TRAVEL -> "Budget · FX Converter · Daily Burn"
    SpecializedModeType.SPLIT_BILL -> "Group Splits · Balances · Settlements"
    SpecializedModeType.RENTAL_PROPERTY -> "Rent · NOI · Cap Rate · Cash-on-Cash"
    SpecializedModeType.HYBRID, SpecializedModeType.PERSONAL -> {
        val parts = buildList {
            if (mode.enableExpenses) add("Expenses")
            if (mode.enableIncome) add("Income")
            if (mode.enableBudgets) add("Budgets")
            if (mode.enableInvestments) add("Stocks & P&L")
            if (mode.enableAnalytics) add("Graphs")
        }
        if (parts.isEmpty()) mode.kind.subtitle else parts.joinToString(" · ")
    }
}

/**
 * Reliable, accessible (>= 48.dp touch target) Mode Switcher button shared across ALL mode home screens.
 */
@Composable
fun ModeSwitcherPillButton(
    activeMode: AppModeEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(activeMode.colorArgb)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("home_mode_switcher_pill_container"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            modifier = Modifier
                .heightIn(min = 40.dp)
                .testTag("home_mode_switcher_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = modeIconVector(activeMode.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = activeMode.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 108.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Switch mode",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeSwitcherSheet(
    modes: List<AppModeEntity>,
    activeModeId: Long,
    onSelectMode: (Long) -> Unit,
    onCreateCustomMode: () -> Unit,
    onEditCustomMode: (Long) -> Unit,
    onDeleteCustomMode: (AppModeEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var modePendingDelete by remember { mutableStateOf<AppModeEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .testTag("mode_switcher_sheet")
        ) {
            Text(
                text = "Workspace Modes",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Switch between Personal and custom modes. Each keeps its own records, calculations, theme & settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modes.forEach { mode ->
                    val isSelected = mode.id == activeModeId
                    val modeColor = Color(mode.colorArgb)
                    Surface(
                        onClick = {
                            onSelectMode(mode.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_switcher_item_${mode.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(modeColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = modeIconVector(mode.iconKey),
                                    contentDescription = null,
                                    tint = modeColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = mode.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (mode.kind == AppModeKind.CUSTOM) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = mode.specializedType.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = modeFeatureSummary(mode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!mode.isDefault) {
                                IconButton(
                                    onClick = {
                                        onDismiss()
                                        onEditCustomMode(mode.id)
                                    },
                                    modifier = Modifier.testTag("mode_edit_button_${mode.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit ${mode.name}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { modePendingDelete = mode },
                                    modifier = Modifier.testTag("mode_delete_button_${mode.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${mode.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active mode",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onDismiss()
                    onCreateCustomMode()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("mode_create_custom_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create Custom Mode",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    modePendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { modePendingDelete = null },
            title = { Text("Delete ${target.name} Mode?") },
            text = {
                Text("This permanently deletes '${target.name}' along with all records inside it. Your Personal mode will not be affected.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomMode(target)
                        modePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Mode") }
            },
            dismissButton = {
                TextButton(onClick = { modePendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomModeBuilderScreen(
    existingMode: AppModeEntity?,
    onCreateMode: (
        name: String,
        iconKey: String,
        colorArgb: Long,
        modeType: SpecializedModeType,
        enableExpenses: Boolean,
        enableIncome: Boolean,
        enableBudgets: Boolean,
        enableAnalytics: Boolean,
        enableInvestments: Boolean,
        enablePaymentMethods: Boolean,
        enableNoSpendPlanner: Boolean,
        enableLowMoneyAlerts: Boolean,
        initialSettings: ModeSpecificSettings
    ) -> Unit,
    onUpdateMode: (AppModeEntity) -> Unit,
    onBack: () -> Unit
) {
    val isEditing = existingMode != null
    val initialType = existingMode?.specializedType ?: SpecializedModeType.PERSONAL
    val initialPrefs = remember(existingMode) {
        existingMode?.parsedSettings() ?: ModeSpecificSettings(themePalette = ThemePalette.SAPPHIRE)
    }

    var name by remember(existingMode) { mutableStateOf(existingMode?.name ?: "") }
    var selectedTemplate by remember { mutableStateOf(if (isEditing) null else CustomModeTemplate.LEDGER_BUDGET) }
    var selectedType by remember(existingMode) { mutableStateOf(initialType) }
    var iconKey by remember(existingMode) { mutableStateOf(existingMode?.iconKey ?: "work") }
    var selectedPalette by remember(existingMode) { mutableStateOf(initialPrefs.themePalette) }

    var enableExpenses by remember(existingMode) { mutableStateOf(existingMode?.enableExpenses ?: true) }
    var enableIncome by remember(existingMode) { mutableStateOf(existingMode?.enableIncome ?: true) }
    var enableBudgets by remember(existingMode) { mutableStateOf(existingMode?.enableBudgets ?: true) }
    var enableAnalytics by remember(existingMode) { mutableStateOf(existingMode?.enableAnalytics ?: true) }
    var enableInvestments by remember(existingMode) { mutableStateOf(existingMode?.enableInvestments ?: false) }
    var enablePaymentMethods by remember(existingMode) { mutableStateOf(existingMode?.enablePaymentMethods ?: true) }
    var enableNoSpendPlanner by remember(existingMode) { mutableStateOf(existingMode?.enableNoSpendPlanner ?: true) }
    var enableLowMoneyAlerts by remember(existingMode) { mutableStateOf(existingMode?.enableLowMoneyAlerts ?: true) }

    // Mode-specific setup fields
    var loanRateInput by remember(existingMode) { mutableStateOf(initialPrefs.defaultInterestRatePercent.toString()) }
    var loanTenureInput by remember(existingMode) { mutableStateOf(initialPrefs.defaultLoanTenureMonths.toString()) }
    var businessNameInput by remember(existingMode) { mutableStateOf(initialPrefs.businessName) }
    var gstEnabled by remember(existingMode) { mutableStateOf(initialPrefs.gstEnabled) }
    var gstInterState by remember(existingMode) { mutableStateOf(initialPrefs.gstInterState) }
    var gstRate by remember(existingMode) { mutableStateOf(initialPrefs.defaultGstRatePercent) }
    var goalReturnInput by remember(existingMode) { mutableStateOf(initialPrefs.defaultExpectedReturnPercent.toString()) }
    var tripCurrencyInput by remember(existingMode) { mutableStateOf(initialPrefs.tripCurrencyCode) }
    var tripFxInput by remember(existingMode) { mutableStateOf(initialPrefs.tripExchangeRate.toString()) }
    var tripBudgetInput by remember(existingMode) {
        mutableStateOf(MoneyFormatter.paiseToEditableString(initialPrefs.tripBudgetPaise))
    }
    var splitMembersInput by remember(existingMode) { mutableStateOf(initialPrefs.splitDefaultMembers) }
    var rentalCapTargetInput by remember(existingMode) { mutableStateOf(initialPrefs.targetCapRatePercent.toString()) }
    var rentalCocTargetInput by remember(existingMode) { mutableStateOf(initialPrefs.targetCashOnCashPercent.toString()) }

    var errorText by remember { mutableStateOf<String?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Customize Mode" else "Create Custom Mode") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("custom_mode_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            if (!isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose Mode Type",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomModeTemplate.entries.forEach { tpl ->
                            FilterChip(
                                selected = selectedTemplate == tpl,
                                onClick = {
                                    selectedTemplate = tpl
                                    selectedType = tpl.modeType
                                    if (name.isBlank() || CustomModeTemplate.entries.any { it.defaultNameSuggestion == name }) {
                                        name = tpl.defaultNameSuggestion
                                    }
                                    iconKey = tpl.modeType.defaultIconKey
                                    selectedPalette = tpl.modeType.defaultPalette
                                    enableExpenses = tpl.enableExpenses
                                    enableIncome = tpl.enableIncome
                                    enableBudgets = tpl.enableBudgets
                                    enableAnalytics = tpl.enableAnalytics
                                    enableInvestments = tpl.enableInvestments
                                    enablePaymentMethods = tpl.enablePaymentMethods
                                    enableNoSpendPlanner = tpl.enableNoSpendPlanner
                                    enableLowMoneyAlerts = tpl.enableLowMoneyAlerts
                                    errorText = null
                                },
                                label = { Text(tpl.label) },
                                modifier = Modifier.testTag("custom_mode_tpl_${tpl.name.lowercase()}")
                            )
                        }
                    }
                    selectedTemplate?.let { tpl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tpl.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(28); errorText = null },
                label = { Text("Mode Name *") },
                placeholder = { Text("e.g. Home Loan, My Shop, Goa Trip, Stocks") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_mode_name_input")
            )

            // Specialized Mode Setup Card
            when (selectedType) {
                SpecializedModeType.LOAN_TRACKER -> {
                    ModeConfigCard(title = "Loan & EMI Defaults") {
                        OutlinedTextField(
                            value = loanRateInput,
                            onValueChange = { loanRateInput = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Default Annual Interest Rate (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = loanTenureInput,
                            onValueChange = { loanTenureInput = it.filter { c -> c.isDigit() } },
                            label = { Text("Default Tenure (Months)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                SpecializedModeType.BUSINESS -> {
                    ModeConfigCard(title = "Business & GST Defaults") {
                        OutlinedTextField(
                            value = businessNameInput,
                            onValueChange = { businessNameInput = it.take(40) },
                            label = { Text("Business / Shop Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ModeFeatureToggleRow(
                            title = "Enable GST Tracking",
                            subtitle = "Track Output GST, Input Tax Credit & Net Payable",
                            checked = gstEnabled,
                            onCheckedChange = { gstEnabled = it },
                            testTag = "builder_gst_enabled"
                        )
                        if (gstEnabled) {
                            ModeFeatureToggleRow(
                                title = "Inter-State Supply (IGST)",
                                subtitle = if (gstInterState) "Full IGST" else "Split equally into CGST + SGST",
                                checked = gstInterState,
                                onCheckedChange = { gstInterState = it },
                                testTag = "builder_gst_interstate"
                            )
                            Text("Default GST Slab", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GstSlabs.PRESETS.forEach { slab ->
                                    FilterChip(
                                        selected = gstRate == slab,
                                        onClick = { gstRate = slab },
                                        label = { Text("${slab.toInt()}%") }
                                    )
                                }
                            }
                        }
                    }
                }
                SpecializedModeType.SAVINGS_GOALS -> {
                    ModeConfigCard(title = "Savings Goal Defaults") {
                        OutlinedTextField(
                            value = goalReturnInput,
                            onValueChange = { goalReturnInput = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Expected Annual Return (% for SIP)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                SpecializedModeType.TRIP_TRAVEL -> {
                    ModeConfigCard(title = "Trip Budget & Currency") {
                        OutlinedTextField(
                            value = tripBudgetInput,
                            onValueChange = { tripBudgetInput = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Trip Budget (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = tripCurrencyInput,
                                onValueChange = { tripCurrencyInput = it.uppercase().take(4) },
                                label = { Text("Foreign Code") },
                                placeholder = { Text("USD") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = tripFxInput,
                                onValueChange = { tripFxInput = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("1 FX = ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                SpecializedModeType.SPLIT_BILL -> {
                    ModeConfigCard(title = "Default Group Members") {
                        OutlinedTextField(
                            value = splitMembersInput,
                            onValueChange = { splitMembersInput = it },
                            label = { Text("Members (comma-separated)") },
                            placeholder = { Text("You,Riya,Arjun,Sam") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                SpecializedModeType.RENTAL_PROPERTY -> {
                    ModeConfigCard(title = "Rental Target Benchmarks") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = rentalCapTargetInput,
                                onValueChange = { rentalCapTargetInput = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Target Cap Rate %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rentalCocTargetInput,
                                onValueChange = { rentalCocTargetInput = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Target ROI %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                else -> Unit
            }

            // Icon Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mode Icon",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MODE_ICON_OPTIONS.forEach { opt ->
                        val selected = iconKey == opt.key
                        val accent = Color(selectedPalette.previewPrimaryArgb)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { iconKey = opt.key }
                                .testTag("custom_mode_icon_${opt.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.label,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Independent Color Theme
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mode Color Theme (Independent per Mode)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemePalette.entries.forEach { palette ->
                        val isSelected = selectedPalette == palette
                        val swatch = Color(palette.previewPrimaryArgb)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedPalette = palette }
                                .testTag("custom_mode_palette_${palette.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = palette.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Selected: ${selectedPalette.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Granular Feature Toggles shown for Personal / Hybrid / Stock modes
            if (selectedType == SpecializedModeType.PERSONAL ||
                selectedType == SpecializedModeType.HYBRID ||
                selectedType == SpecializedModeType.STOCK_MARKET
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "Select Features Needed in This Mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                        ModeFeatureToggleRow("Expenses Tracking", "Log expenses, categories & daily outflow", enableExpenses, { enableExpenses = it; errorText = null }, "feature_toggle_expenses")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ModeFeatureToggleRow("Income Tracking", "Record salary, freelance, or revenue", enableIncome, { enableIncome = it; errorText = null }, "feature_toggle_income")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ModeFeatureToggleRow("Monthly Budgets", "Set monthly & category spending limits", enableBudgets, { enableBudgets = it }, "feature_toggle_budgets")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ModeFeatureToggleRow("Stock & Investment Portfolio", "Track capital by date, profit, loss & ROI graphs", enableInvestments, { enableInvestments = it; errorText = null }, "feature_toggle_investments")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ModeFeatureToggleRow("Analytics & Graphs", "Charts, trends, averages & comparisons", enableAnalytics, { enableAnalytics = it }, "feature_toggle_analytics")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ModeFeatureToggleRow("Payment Methods Breakdown", "UPI, Cash, Card & Net Banking analytics", enablePaymentMethods, { enablePaymentMethods = it }, "feature_toggle_payment_methods")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ModeFeatureToggleRow("Budget Planner & No-Spend Days", "Projected monthly need & zero-spend day guidance", enableNoSpendPlanner, { enableNoSpendPlanner = it }, "feature_toggle_nospend")
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ModeFeatureToggleRow("Low-Money & Over-Budget Alerts", "Warnings & optional strict expense guard", enableLowMoneyAlerts, { enableLowMoneyAlerts = it }, "feature_toggle_low_alerts")
                    }
                }
            }

            errorText?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        errorText = "Please enter a name for your custom mode."
                        return@Button
                    }
                    if (selectedType == SpecializedModeType.PERSONAL &&
                        !enableExpenses && !enableIncome && !enableInvestments
                    ) {
                        errorText = "Enable at least one tracking feature (Expenses, Income, or Investments)."
                        return@Button
                    }

                    val updatedPrefs = initialPrefs.copy(
                        themePalette = selectedPalette,
                        defaultInterestRatePercent = loanRateInput.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: initialPrefs.defaultInterestRatePercent,
                        defaultLoanTenureMonths = loanTenureInput.toIntOrNull()?.coerceIn(1, 600) ?: initialPrefs.defaultLoanTenureMonths,
                        businessName = businessNameInput.trim(),
                        gstEnabled = gstEnabled,
                        gstInterState = gstInterState,
                        defaultGstRatePercent = gstRate,
                        defaultExpectedReturnPercent = goalReturnInput.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: initialPrefs.defaultExpectedReturnPercent,
                        tripCurrencyCode = tripCurrencyInput.trim().uppercase().ifBlank { "INR" }.take(6),
                        tripExchangeRate = tripFxInput.toDoubleOrNull()?.coerceIn(0.001, 10000.0) ?: 1.0,
                        tripBudgetPaise = MoneyFormatter.parseRupeeInputToPaise(tripBudgetInput) ?: initialPrefs.tripBudgetPaise,
                        splitDefaultMembers = splitMembersInput.trim().ifBlank { "You,Friend 1,Friend 2" },
                        targetCapRatePercent = rentalCapTargetInput.toDoubleOrNull()?.coerceIn(0.5, 50.0) ?: initialPrefs.targetCapRatePercent,
                        targetCashOnCashPercent = rentalCocTargetInput.toDoubleOrNull()?.coerceIn(0.5, 100.0) ?: initialPrefs.targetCashOnCashPercent
                    )
                    val colorArgb = selectedPalette.previewPrimaryArgb

                    if (existingMode == null) {
                        onCreateMode(
                            trimmed,
                            iconKey,
                            colorArgb,
                            selectedType,
                            enableExpenses,
                            enableIncome,
                            enableBudgets,
                            enableAnalytics,
                            enableInvestments,
                            enablePaymentMethods,
                            enableNoSpendPlanner,
                            enableLowMoneyAlerts,
                            updatedPrefs
                        )
                    } else {
                        onUpdateMode(
                            existingMode.copy(
                                name = trimmed,
                                iconKey = iconKey,
                                colorArgb = colorArgb,
                                enableExpenses = enableExpenses,
                                enableIncome = enableIncome,
                                enableBudgets = enableBudgets,
                                enableAnalytics = enableAnalytics,
                                enableInvestments = enableInvestments,
                                enablePaymentMethods = enablePaymentMethods,
                                enableNoSpendPlanner = enableNoSpendPlanner,
                                enableLowMoneyAlerts = enableLowMoneyAlerts,
                                settingsJson = updatedPrefs.toJson(),
                                modeType = selectedType.name
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .navigationBarsPadding()
                    .testTag("custom_mode_save_button")
            ) {
                Text(
                    text = if (isEditing) "Save Mode Changes" else "Create & Switch to Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ModeConfigCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun ModeFeatureToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
