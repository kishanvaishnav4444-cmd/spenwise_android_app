package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.export.MonthlyArchiveSummary
import com.example.domain.model.AppSettings
import com.example.domain.model.DataRetentionOption
import com.example.domain.util.MoneyFormatter
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MonthlyArchivesScreen(
    settings: AppSettings,
    activeModeName: String,
    archives: List<MonthlyArchiveSummary>,
    onBack: () -> Unit,
    onRetentionMonthsChange: (Int) -> Unit,
    onAutoArchiveToggle: (Boolean) -> Unit,
    onApplyRetentionNow: () -> Unit,
    onArchiveMonth: (YearMonth, removeFromDb: Boolean) -> Unit,
    onRestoreMonth: (YearMonth) -> Unit,
    onDeleteArchiveFile: (YearMonth) -> Unit,
    onReadArchiveJson: suspend (YearMonth) -> String?,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = SpendWiseThemeExtras.colors
    val currentYm = remember { YearMonth.now() }

    var visibleCount by remember { mutableIntStateOf(12) }
    var showCustomMonthsDialog by remember { mutableStateOf(false) }
    var pendingArchivePrune by remember { mutableStateOf<MonthlyArchiveSummary?>(null) }
    var pendingDeleteFile by remember { mutableStateOf<MonthlyArchiveSummary?>(null) }
    var pendingExportYm by remember { mutableStateOf<YearMonth?>(null) }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val ym = pendingExportYm
        pendingExportYm = null
        if (uri == null || ym == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = onReadArchiveJson(ym)
            if (raw.isNullOrBlank()) {
                onShowMessage("No saved archive file found for $ym")
                return@launch
            }
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(raw.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot write file")
                }
            }.onSuccess {
                onShowMessage("Exported $ym archive JSON")
            }.onFailure {
                onShowMessage("Export failed: ${it.message ?: "unknown error"}")
            }
        }
    }

    val presetMatch = remember(settings.dataRetentionMonths) {
        DataRetentionOption.entries.firstOrNull {
            it != DataRetentionOption.CUSTOM && it.months == settings.dataRetentionMonths
        } ?: DataRetentionOption.CUSTOM
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column {
                        Text("Monthly Archives & Retention", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "$activeModeName · Month-wise JSON files",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("archives_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("monthly_archives_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "how_it_works") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderZip,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "How Month Rollover Works",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Every new month automatically starts fresh from ₹0 spent while keeping old months safe in the ledger. Use retention below to save older months as compact YYYY-MM.json files and restore or export them anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            item(key = "retention_policy_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoDelete, contentDescription = null, tint = semantic.iconAccent)
                            Column {
                                Text("Active Data Retention", style = MaterialTheme.typography.titleMedium)
                                val currentLabel = if (settings.dataRetentionMonths <= 0) {
                                    "Keeping all months in active database"
                                } else {
                                    "Keeping last ${settings.dataRetentionMonths} month${if (settings.dataRetentionMonths == 1) "" else "s"} active"
                                }
                                Text(
                                    text = currentLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DataRetentionOption.entries.forEach { opt ->
                                val selected = presetMatch == opt
                                val chipLabel = if (opt == DataRetentionOption.CUSTOM && selected && settings.dataRetentionMonths > 0) {
                                    "Custom (${settings.dataRetentionMonths}m)"
                                } else {
                                    opt.label
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (opt == DataRetentionOption.CUSTOM) {
                                            showCustomMonthsDialog = true
                                        } else {
                                            onRetentionMonthsChange(opt.months)
                                        }
                                    },
                                    label = { Text(chipLabel, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("retention_chip_${opt.name.lowercase()}")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-archive older months", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "Automatically saves YYYY-MM.json before pruning older records",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = settings.autoArchiveEnabled,
                                onCheckedChange = onAutoArchiveToggle,
                                modifier = Modifier.testTag("auto_archive_switch")
                            )
                        }

                        if (settings.dataRetentionMonths > 0) {
                            Button(
                                onClick = onApplyRetentionNow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_retention_now_button")
                            ) {
                                Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Archive Older Months Now")
                            }
                        }
                    }
                }
            }

            item(key = "months_header") {
                Text(
                    text = "Month-wise Files & Ledger (${archives.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            if (archives.isEmpty()) {
                item(key = "empty_archives") {
                    EmptyLedgerCard(
                        title = "No monthly history yet",
                        subtitle = "Once you record transactions or save monthly snapshots, each month will appear here as its own archiveable JSON file.",
                        showIllustration = false
                    )
                }
            } else {
                val shown = archives.take(visibleCount)
                items(shown, key = { it.yearMonth.toString() }) { summary ->
                    val isCurrent = summary.yearMonth == currentYm
                    MonthlyArchiveCard(
                        summary = summary,
                        isCurrentMonth = isCurrent,
                        trimZeroPaise = !settings.showDecimals,
                        onSaveSnapshot = { onArchiveMonth(summary.yearMonth, false) },
                        onRequestArchiveAndFree = { pendingArchivePrune = summary },
                        onRestore = { onRestoreMonth(summary.yearMonth) },
                        onExportJson = {
                            val tag = "${summary.yearMonth.year}-${summary.yearMonth.monthValue.toString().padStart(2, '0')}"
                            pendingExportYm = summary.yearMonth
                            jsonExportLauncher.launch("spendwise_archive_$tag.json")
                        },
                        onRequestDeleteFile = { pendingDeleteFile = summary }
                    )
                }

                if (visibleCount < archives.size) {
                    item(key = "archives_load_more") {
                        OutlinedButton(
                            onClick = { visibleCount += 12 },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("archives_load_more_button")
                        ) {
                            Text("Load more (${visibleCount.coerceAtMost(archives.size)} of ${archives.size})")
                        }
                    }
                }
            }
        }
    }

    if (showCustomMonthsDialog) {
        var text by remember {
            mutableStateOf(if (settings.dataRetentionMonths > 0) settings.dataRetentionMonths.toString() else "18")
        }
        AlertDialog(
            onDismissRequest = { showCustomMonthsDialog = false },
            title = { Text("Custom Retention Window") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "How many recent months should stay in the active database? Older months are archived to JSON files first (1–120 months).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.filter(Char::isDigit).take(3) },
                        label = { Text("Months to keep active") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = text.toIntOrNull()?.coerceIn(1, 120) ?: 12
                    onRetentionMonthsChange(m)
                    showCustomMonthsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomMonthsDialog = false }) { Text("Cancel") }
            }
        )
    }

    pendingArchivePrune?.let { summary ->
        AlertDialog(
            onDismissRequest = { pendingArchivePrune = null },
            title = { Text("Archive & Free ${summary.label}?") },
            text = {
                Text(
                    "All ${summary.activeTxCount} entries for ${summary.label} will be saved to a local JSON file and removed from the active ledger to keep SpendWise fast. You can restore them anytime from this screen."
                )
            },
            confirmButton = {
                Button(onClick = {
                    onArchiveMonth(summary.yearMonth, true)
                    pendingArchivePrune = null
                }) { Text("Archive & Free") }
            },
            dismissButton = {
                TextButton(onClick = { pendingArchivePrune = null }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteFile?.let { summary ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFile = null },
            title = { Text("Delete ${summary.label} archive file?") },
            text = {
                Text(
                    "This deletes only the saved YYYY-MM.json archive file (${formatFileSize(summary.archiveFileSizeBytes)}). Active entries in your ledger stay untouched."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDeleteArchiveFile(summary.yearMonth)
                        pendingDeleteFile = null
                    }
                ) { Text("Delete File") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFile = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyArchiveCard(
    summary: MonthlyArchiveSummary,
    isCurrentMonth: Boolean,
    trimZeroPaise: Boolean,
    onSaveSnapshot: () -> Unit,
    onRequestArchiveAndFree: () -> Unit,
    onRestore: () -> Unit,
    onExportJson: () -> Unit,
    onRequestDeleteFile: () -> Unit
) {
    val semantic = SpendWiseThemeExtras.colors
    val income = if (summary.activeTxCount > 0) summary.activeIncomePaise else summary.archivedIncomePaise
    val expense = if (summary.activeTxCount > 0) summary.activeExpensePaise else summary.archivedExpensePaise

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("archive_card_${summary.yearMonth}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = summary.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isCurrentMonth) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Current",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("${summary.activeTxCount} active")
                            if (summary.hasArchiveFile) {
                                append(" · Archived (${summary.archivedTxCount} items, ${formatFileSize(summary.archiveFileSizeBytes)})")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (summary.hasArchiveFile) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Archive file saved",
                        tint = semantic.income,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column {
                    Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = MoneyFormatter.formatInr(income, showPlusSign = true, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountSmall,
                        color = semantic.income
                    )
                }
                Column {
                    Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = MoneyFormatter.formatInr(expense, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountSmall,
                        color = semantic.expense
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (summary.activeTxCount > 0) {
                    OutlinedButton(
                        onClick = onSaveSnapshot,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save JSON", style = MaterialTheme.typography.labelMedium)
                    }
                    if (!isCurrentMonth) {
                        OutlinedButton(
                            onClick = onRequestArchiveAndFree,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Archive & Free DB", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (summary.hasArchiveFile) {
                    OutlinedButton(
                        onClick = onRestore,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onExportJson,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onRequestDeleteFile) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete archive file",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.ENGLISH, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.ENGLISH, "%.2f MB", bytes / (1024.0 * 1024.0))
}
