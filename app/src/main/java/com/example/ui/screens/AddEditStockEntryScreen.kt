package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.StockEntryEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.StockAction
import com.example.domain.model.StockExchange
import com.example.domain.model.StockSectors
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditStockEntryScreen(
    existingEntry: StockEntryEntity?,
    activeModeId: Long,
    settings: AppSettings,
    modeSettings: ModeSpecificSettings,
    onSave: (StockEntryEntity) -> Unit,
    onDelete: ((StockEntryEntity) -> Unit)? = null,
    onBack: () -> Unit
) {
    val isEditing = existingEntry != null
    var action by remember(existingEntry) { mutableStateOf(existingEntry?.action ?: StockAction.BUY) }
    var symbol by remember(existingEntry) { mutableStateOf(existingEntry?.symbol ?: "") }
    var companyName by remember(existingEntry) { mutableStateOf(existingEntry?.companyName ?: "") }
    var exchange by remember(existingEntry) {
        mutableStateOf(existingEntry?.exchange ?: modeSettings.defaultExchange.label)
    }
    var sector by remember(existingEntry) {
        mutableStateOf(existingEntry?.sector ?: StockSectors.PRESETS.first())
    }
    var quantityText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.let { formatQtyEditable(it.quantity) } ?: "1"
        )
    }
    var priceText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.takeIf { it.buyPricePaise > 0L }
                ?.let { MoneyFormatter.paiseToEditableString(it.buyPricePaise) } ?: ""
        )
    }
    var investedAmountText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.takeIf { it.investedAmountPaise > 0L }
                ?.let { MoneyFormatter.paiseToEditableString(it.investedAmountPaise) } ?: ""
        )
    }
    var currentPriceText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.takeIf { it.currentPricePaise > 0L }
                ?.let { MoneyFormatter.paiseToEditableString(it.currentPricePaise) } ?: ""
        )
    }
    var chargesText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.takeIf { it.chargesPaise > 0L }
                ?.let { MoneyFormatter.paiseToEditableString(it.chargesPaise) } ?: ""
        )
    }
    var isRealizedLoss by remember(existingEntry) {
        mutableStateOf((existingEntry?.realizedPnlPaise ?: 0L) < 0L)
    }
    var realizedPnlText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.takeIf { it.realizedPnlPaise != 0L }
                ?.let { MoneyFormatter.paiseToEditableString(abs(it.realizedPnlPaise)) } ?: ""
        )
    }
    var tradeDateMillis by remember(existingEntry) {
        mutableLongStateOf(existingEntry?.tradeDateMillis ?: System.currentTimeMillis())
    }
    var notes by remember(existingEntry) { mutableStateOf(existingEntry?.notes ?: "") }

    var errorText by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun recalculateTotalFromQtyAndPrice(qtyStr: String, prcStr: String) {
        val qty = qtyStr.toDoubleOrNull()
        val pricePaise = MoneyFormatter.parseRupeeInputToPaise(prcStr)
        if (qty != null && qty > 0.0 && pricePaise != null && pricePaise > 0L) {
            val totalPaise = (qty * pricePaise).roundToLong()
            investedAmountText = MoneyFormatter.paiseToEditableString(totalPaise)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Investment" else "Log Stock / Investment") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("stock_form_back_button")
                    ) {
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
                                    onDelete(existingEntry!!)
                                }
                            },
                            modifier = Modifier.testTag("stock_form_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete entry",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Action Selector: BUY / SELL / DIVIDEND
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_action_selector")
            ) {
                StockAction.entries.forEachIndexed { idx, act ->
                    SegmentedButton(
                        selected = action == act,
                        onClick = { action = act; errorText = null },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = StockAction.entries.size),
                        modifier = Modifier.testTag("stock_action_${act.name.lowercase()}")
                    ) {
                        Text(act.shortLabel)
                    }
                }
            }

            // Ticker & Company Name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = symbol,
                    onValueChange = { symbol = it.uppercase().take(16); errorText = null },
                    label = { Text("Ticker / Symbol *") },
                    placeholder = { Text("e.g. TCS, RELIANCE") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_symbol_input")
                )
                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it.take(60) },
                    label = { Text("Company / Fund") },
                    placeholder = { Text("Optional name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("stock_company_input")
                )
            }

            // Trade Date & Month selector
            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_date_picker_button")
            ) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Investment Date: ${DateUtils.formatDate(tradeDateMillis, settings.dateFormat)}",
                    fontWeight = FontWeight.Medium
                )
            }

            // Quantity & Price (for BUY / SELL)
            if (action != StockAction.DIVIDEND) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { next ->
                            quantityText = next
                            recalculateTotalFromQtyAndPrice(next, priceText)
                            errorText = null
                        },
                        label = { Text("Quantity *") },
                        placeholder = { Text("e.g. 10") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("stock_qty_input")
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { next ->
                            priceText = next
                            recalculateTotalFromQtyAndPrice(quantityText, next)
                            if (action == StockAction.BUY && !isEditing && currentPriceText.isBlank()) {
                                // Hint: CMP defaults to buy price on save if left blank
                            }
                            errorText = null
                        },
                        label = { Text(if (action == StockAction.BUY) "Buy Price (₹) *" else "Sell Price (₹) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("stock_price_input")
                    )
                }
            }

            // Total Invested / Sale Value / Dividend Amount
            OutlinedTextField(
                value = investedAmountText,
                onValueChange = { investedAmountText = it; errorText = null },
                label = {
                    Text(
                        when (action) {
                            StockAction.BUY -> "Total Invested Amount (₹) *"
                            StockAction.SELL -> "Total Sale Value (₹) *"
                            StockAction.DIVIDEND -> "Dividend Received (₹) *"
                        }
                    )
                },
                supportingText = {
                    Text(
                        when (action) {
                            StockAction.BUY -> "Auto-calculated from Qty × Price or enter exact invested amount"
                            StockAction.SELL -> "Total proceeds from selling these shares"
                            StockAction.DIVIDEND -> "Total cash dividend credited to your account"
                        }
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_invested_amount_input")
            )

            // Current Market Price (CMP) for BUY
            if (action == StockAction.BUY) {
                OutlinedTextField(
                    value = currentPriceText,
                    onValueChange = { currentPriceText = it },
                    label = { Text("Current Market Price / CMP (₹)") },
                    placeholder = { Text("Defaults to Buy Price if blank") },
                    supportingText = { Text("Update anytime to calculate live unrealized profit or loss") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stock_cmp_input")
                )
            }

            // Realized P&L for SELL
            if (action == StockAction.SELL) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Realized Outcome (Optional — auto-calculated from Avg Buy if blank)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !isRealizedLoss,
                            onClick = { isRealizedLoss = false },
                            label = { Text("Profit (+)") },
                            modifier = Modifier.testTag("stock_realized_profit_chip")
                        )
                        FilterChip(
                            selected = isRealizedLoss,
                            onClick = { isRealizedLoss = true },
                            label = { Text("Loss (-)") },
                            modifier = Modifier.testTag("stock_realized_loss_chip")
                        )
                        OutlinedTextField(
                            value = realizedPnlText,
                            onValueChange = { realizedPnlText = it },
                            label = { Text("Realized P&L (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stock_realized_pnl_input")
                        )
                    }
                }
            }

            // Brokerage / Charges with one-tap auto-calc
            if (action != StockAction.DIVIDEND) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chargesText,
                        onValueChange = { chargesText = it },
                        label = { Text("Brokerage & Taxes (₹)") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stock_charges_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val totalPaise = MoneyFormatter.parseRupeeInputToPaise(investedAmountText) ?: 0L
                            if (totalPaise > 0L) {
                                val feePaise = (totalPaise * (modeSettings.defaultBrokeragePercent / 100.0)).roundToLong()
                                chargesText = MoneyFormatter.paiseToEditableString(feePaise)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("stock_auto_brokerage_button")
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${String.format(Locale.ENGLISH, "%.2f", modeSettings.defaultBrokeragePercent)}%")
                    }
                }
            }

            // Exchange chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Exchange / Asset Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StockExchange.entries.forEach { ex ->
                        FilterChip(
                            selected = exchange == ex.label,
                            onClick = { exchange = ex.label },
                            label = { Text(ex.label) }
                        )
                    }
                }
            }

            // Sector chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sector",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StockSectors.PRESETS.forEach { sec ->
                        FilterChip(
                            selected = sector == sec,
                            onClick = { sector = sec },
                            label = { Text(sec) }
                        )
                    }
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(500) },
                label = { Text("Notes / Strategy (Optional)") },
                placeholder = { Text("e.g. Monthly SIP, swing entry, Q3 breakout") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_notes_input")
            )

            errorText?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val cleanSymbol = symbol.trim().uppercase()
                    if (cleanSymbol.isBlank()) {
                        errorText = "Please enter a stock ticker or fund symbol."
                        return@Button
                    }

                    val qty = if (action == StockAction.DIVIDEND) {
                        quantityText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                    } else {
                        val parsed = quantityText.toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0) {
                            errorText = "Enter a quantity greater than 0."
                            return@Button
                        }
                        parsed
                    }

                    val parsedPrice = MoneyFormatter.parseRupeeInputToPaise(priceText) ?: 0L
                    val parsedTotal = MoneyFormatter.parseRupeeInputToPaise(investedAmountText)
                        ?: if (parsedPrice > 0L) (qty * parsedPrice).roundToLong() else 0L

                    if (parsedTotal <= 0L) {
                        errorText = "Enter an investment or payout amount greater than ₹0."
                        return@Button
                    }

                    val effectiveUnitPrice = when {
                        parsedPrice > 0L -> parsedPrice
                        qty > 0.0 -> (parsedTotal.toDouble() / qty).roundToLong()
                        else -> parsedTotal
                    }
                    val parsedCmp = MoneyFormatter.parseRupeeInputToPaise(currentPriceText)?.takeIf { it > 0L }
                        ?: effectiveUnitPrice
                    val parsedCharges = MoneyFormatter.parseRupeeInputToPaise(chargesText)?.coerceAtLeast(0L) ?: 0L

                    val realizedPaise = when (action) {
                        StockAction.BUY -> 0L
                        StockAction.DIVIDEND -> parsedTotal
                        StockAction.SELL -> {
                            val mag = MoneyFormatter.parseRupeeInputToPaise(realizedPnlText)?.coerceAtLeast(0L) ?: 0L
                            if (isRealizedLoss) -mag else mag
                        }
                    }

                    val entry = StockEntryEntity(
                        id = existingEntry?.id ?: 0L,
                        modeId = existingEntry?.modeId ?: activeModeId,
                        symbol = cleanSymbol,
                        companyName = companyName.trim(),
                        sector = sector,
                        exchange = exchange,
                        action = action,
                        quantity = qty,
                        buyPricePaise = effectiveUnitPrice,
                        currentPricePaise = parsedCmp,
                        investedAmountPaise = parsedTotal,
                        chargesPaise = parsedCharges,
                        realizedPnlPaise = realizedPaise,
                        tradeDateMillis = tradeDateMillis,
                        notes = notes.trim(),
                        createdAtMillis = existingEntry?.createdAtMillis ?: System.currentTimeMillis()
                    )
                    onSave(entry)
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .navigationBarsPadding()
                    .testTag("stock_form_save_button")
            ) {
                Text(
                    text = if (isEditing) "Update Entry" else "Save ${action.label}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showDatePicker) {
        val currentLocalDate = DateUtils.toLocalDate(tradeDateMillis)
        val initialUtcMillis = currentLocalDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val picked = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            tradeDateMillis = DateUtils.toEpochMillis(picked, LocalTime.NOON)
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && existingEntry != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${existingEntry.symbol} entry?") },
            text = { Text("This will permanently remove this trade from your portfolio and recalculate all totals.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingEntry)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatQtyEditable(qty: Double): String {
    return if (qty == qty.toLong().toDouble()) {
        qty.toLong().toString()
    } else {
        String.format(Locale.ENGLISH, "%.4f", qty).trimEnd('0').trimEnd('.')
    }
}
