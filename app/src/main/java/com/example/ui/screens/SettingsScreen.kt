package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.export.BackupParseResult
import com.example.data.export.ValidatedBackupData
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.ThemeMode
import com.example.domain.util.DateUtils
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.widget.SpendWiseWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    canUseBiometricLock: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDateFormatChange: (DateFormatOption) -> Unit,
    onFirstDayChange: (FirstDayOfWeekOption) -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAbout: () -> Unit,
    onGenerateCsv: suspend (startMillis: Long, endExclusiveMillis: Long) -> Pair<String, Int>,
    onGenerateFullBackup: suspend () -> String,
    onParseBackup: (String) -> BackupParseResult,
    onConfirmRestore: (ValidatedBackupData) -> Unit,
    onDeleteAllData: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = SpendWiseThemeExtras.colors

    var showThemeDialog by remember { mutableStateOf(false) }
    var showDateFormatDialog by remember { mutableStateOf(false) }
    var showFirstDayDialog by remember { mutableStateOf(false) }
    var showCsvRangeDialog by remember { mutableStateOf(false) }
    var pendingCsvRange by remember { mutableStateOf<Pair<Long, Long>?>(null) }

    var pendingRestoreData by remember { mutableStateOf<ValidatedBackupData?>(null) }
    var restoreErrorMsg by remember { mutableStateOf<String?>(null) }

    var deleteAllStep by remember { mutableStateOf(0) } // 0 = hidden, 1 = first warning, 2 = type DELETE

    val dateStamp = remember { LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val range = pendingCsvRange
        pendingCsvRange = null
        if (uri == null || range == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val (csvText, count) = onGenerateCsv(range.first, range.second)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(csvText.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
                onShowMessage("Exported $count transaction${if (count == 1) "" else "s"} to CSV")
            } catch (e: Exception) {
                onShowMessage("CSV export failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = onGenerateFullBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to write backup file")
                }
                onShowMessage("Full backup saved successfully")
            } catch (e: Exception) {
                onShowMessage("Backup failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    val restoreOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: ""
                }
                when (val result = onParseBackup(raw)) {
                    is BackupParseResult.Valid -> pendingRestoreData = result.data
                    is BackupParseResult.Invalid -> restoreErrorMsg = result.reason
                }
            } catch (e: Exception) {
                restoreErrorMsg = "Could not open file: ${e.message ?: "Unreadable file"}"
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Monthly Backup Reminder Card
        item(key = "backup_reminder") {
            val lastBackup = settings.lastBackupTimestampMillis
            val daysSinceBackup = lastBackup?.let {
                ChronoUnit.DAYS.between(DateUtils.toLocalDate(it), LocalDate.now()).coerceAtLeast(0L)
            }
            val needsBackup = lastBackup == null || (daysSinceBackup != null && daysSinceBackup >= 30L)
            val cardBg = if (needsBackup) semantic.warningContainer else MaterialTheme.colorScheme.primaryContainer
            val accentColor = if (needsBackup) semantic.warning else MaterialTheme.colorScheme.primary

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_backup_reminder_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = accentColor
                        )
                        Text(
                            text = if (needsBackup) "Monthly Backup Reminder" else "Backup Up to Date",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val lastText = if (lastBackup == null) {
                        "Last backup: Never. Because SpendWise stores everything privately on this device, saving a monthly JSON backup protects your records if you change phones."
                    } else {
                        val dateStr = DateUtils.formatDate(lastBackup, settings.dateFormat)
                        val age = if (daysSinceBackup == 0L) "today" else "$daysSinceBackup day${if (daysSinceBackup == 1L) "" else "s"} ago"
                        "Last backup: $dateStr ($age). We recommend creating a fresh backup at least once a month."
                    }
                    Text(
                        text = lastText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { backupCreateLauncher.launch("spendwise_backup_$dateStamp.json") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("reminder_backup_now_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Backup Now")
                    }
                }
            }
        }

        // Preferences group
        item(key = "preferences_group") {
            SettingsSectionCard(title = "Preferences") {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "Theme",
                    subtitle = settings.themeMode.label,
                    onClick = { showThemeDialog = true },
                    testTag = "settings_theme_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.DateRange,
                    title = "Date Format",
                    subtitle = "${settings.dateFormat.label} (${settings.dateFormat.example})",
                    onClick = { showDateFormatDialog = true },
                    testTag = "settings_date_format_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "First Day of Week",
                    subtitle = settings.firstDayOfWeek.label,
                    onClick = { showFirstDayDialog = true },
                    testTag = "settings_first_day_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.Category,
                    title = "Manage Categories",
                    subtitle = "Create, edit, or delete expense & income categories",
                    onClick = onOpenCategories,
                    testTag = "settings_categories_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.Widgets,
                    title = "Add Home Screen Widget",
                    subtitle = "Pin monthly remaining budget & quick + Add shortcut",
                    onClick = {
                        val pinned = SpendWiseWidgetUpdater.requestPinWidget(context)
                        if (!pinned) {
                            onShowMessage("Long-press your home screen and select Widgets → SpendWise")
                        }
                    },
                    testTag = "settings_pin_widget_row"
                )
            }
        }

        // Security group
        item(key = "security_group") {
            SettingsSectionCard(title = "Privacy & Security") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Lock",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (canUseBiometricLock) {
                                "Require fingerprint, face, or device PIN when opening SpendWise"
                            } else {
                                "Set up a screen lock in Android Settings to enable App Lock"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = settings.biometricLockEnabled,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable && !canUseBiometricLock) {
                                onShowMessage("Please enable a screen lock or biometric in Android Settings first")
                            } else {
                                onBiometricToggle(wantEnable)
                            }
                        },
                        modifier = Modifier.testTag("settings_applock_switch")
                    )
                }
            }
        }

        // Export & Backup group
        item(key = "data_group") {
            SettingsSectionCard(title = "Export & Backup (Device Storage)") {
                SettingsRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "Export Transactions to CSV",
                    subtitle = "UTF-8 spreadsheet for Excel & Google Sheets",
                    onClick = { showCsvRangeDialog = true },
                    testTag = "settings_export_csv_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.Backup,
                    title = "Full Backup (JSON)",
                    subtitle = "Save all transactions, categories, budgets & settings",
                    onClick = { backupCreateLauncher.launch("spendwise_backup_$dateStamp.json") },
                    testTag = "settings_full_backup_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.Restore,
                    title = "Restore from Backup",
                    subtitle = "Import a SpendWise JSON backup file",
                    onClick = { restoreOpenLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    testTag = "settings_restore_backup_row"
                )
            }
        }

        // Danger Zone & About
        item(key = "danger_about_group") {
            SettingsSectionCard(title = "Data Management & About") {
                SettingsRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Delete All Data",
                    subtitle = "Permanently wipe all transactions, budgets & custom categories",
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { deleteAllStep = 1 },
                    testTag = "settings_delete_all_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = "About SpendWise",
                    subtitle = "Version, privacy architecture & database summary",
                    onClick = onOpenAbout,
                    testTag = "settings_about_row"
                )
            }
        }
    }

    // Theme Picker Dialog
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Choose Theme") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeModeChange(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.themeMode == mode, onClick = {
                                onThemeModeChange(mode)
                                showThemeDialog = false
                            })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text("Close") } }
        )
    }

    // Date Format Dialog
    if (showDateFormatDialog) {
        AlertDialog(
            onDismissRequest = { showDateFormatDialog = false },
            title = { Text("Date Format") },
            text = {
                Column {
                    DateFormatOption.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDateFormatChange(opt)
                                    showDateFormatDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.dateFormat == opt, onClick = {
                                onDateFormatChange(opt)
                                showDateFormatDialog = false
                            })
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(opt.label, style = MaterialTheme.typography.bodyLarge)
                                Text("Example: ${opt.example}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDateFormatDialog = false }) { Text("Close") } }
        )
    }

    // First Day of Week Dialog
    if (showFirstDayDialog) {
        AlertDialog(
            onDismissRequest = { showFirstDayDialog = false },
            title = { Text("First Day of Week") },
            text = {
                Column {
                    FirstDayOfWeekOption.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onFirstDayChange(opt)
                                    showFirstDayDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = settings.firstDayOfWeek == opt, onClick = {
                                onFirstDayChange(opt)
                                showFirstDayDialog = false
                            })
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(opt.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFirstDayDialog = false }) { Text("Close") } }
        )
    }

    // CSV Date Range Dialog
    if (showCsvRangeDialog) {
        CsvExportRangeDialog(
            dateFormat = settings.dateFormat,
            onDismiss = { showCsvRangeDialog = false },
            onExport = { startMillis, endExclusiveMillis, fileTag ->
                showCsvRangeDialog = false
                pendingCsvRange = startMillis to endExclusiveMillis
                csvCreateLauncher.launch("spendwise_transactions_$fileTag.csv")
            }
        )
    }

    // Restore Confirmation Dialog
    pendingRestoreData?.let { data ->
        AlertDialog(
            onDismissRequest = { pendingRestoreData = null },
            title = { Text("Replace existing data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Restoring this backup will permanently replace all current transactions, categories, and budgets on this phone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Backup contains:\n• ${data.transactions.size} transactions\n• ${data.categories.size} categories\n• ${data.budgets.size} budgets\n• Created on ${DateUtils.formatDate(data.exportedAtMillis, settings.dateFormat)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmRestore(data)
                        pendingRestoreData = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Replace & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreData = null }) { Text("Cancel") }
            }
        )
    }

    // Restore Error Dialog
    restoreErrorMsg?.let { reason ->
        AlertDialog(
            onDismissRequest = { restoreErrorMsg = null },
            title = { Text("Invalid Backup File") },
            text = { Text(reason) },
            confirmButton = {
                TextButton(onClick = { restoreErrorMsg = null }) { Text("OK") }
            }
        )
    }

    // Double Confirmation Delete All — Step 1
    if (deleteAllStep == 1) {
        AlertDialog(
            onDismissRequest = { deleteAllStep = 0 },
            title = { Text("Delete all data?") },
            text = {
                Text("This will permanently erase every transaction, budget, and custom category from SpendWise. Default categories will be restored. Make sure you have saved a backup first.")
            },
            confirmButton = {
                TextButton(onClick = { deleteAllStep = 2 }) {
                    Text("Continue", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteAllStep = 0 }) { Text("Cancel") }
            }
        )
    }

    // Double Confirmation Delete All — Step 2
    if (deleteAllStep == 2) {
        var confirmText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { deleteAllStep = 0 },
            title = { Text("Final Confirmation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Type DELETE below to permanently wipe all SpendWise data. This cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = confirmText,
                        onValueChange = { confirmText = it },
                        placeholder = { Text("Type DELETE") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmText.trim().equals("DELETE", ignoreCase = true),
                    onClick = {
                        deleteAllStep = 0
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteAllStep = 0 }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = titleColor)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CsvExportRangeDialog(
    dateFormat: DateFormatOption,
    onDismiss: () -> Unit,
    onExport: (startMillis: Long, endExclusiveMillis: Long, fileTag: String) -> Unit
) {
    val today = remember { LocalDate.now() }
    var startDate by remember { mutableStateOf(YearMonth.from(today).atDay(1)) }
    var endDate by remember { mutableStateOf(today) }
    var allTime by remember { mutableStateOf(false) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export CSV Date Range") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Choose a preset or pick custom dates. Amounts export as plain INR numbers for Excel & Google Sheets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !allTime && startDate == YearMonth.from(today).atDay(1) && endDate == today,
                        onClick = {
                            allTime = false
                            startDate = YearMonth.from(today).atDay(1)
                            endDate = today
                        },
                        label = { Text("This Month") }
                    )
                    FilterChip(
                        selected = !allTime && startDate == YearMonth.from(today).minusMonths(1).atDay(1) &&
                            endDate == YearMonth.from(today).minusMonths(1).atEndOfMonth(),
                        onClick = {
                            allTime = false
                            val prev = YearMonth.from(today).minusMonths(1)
                            startDate = prev.atDay(1)
                            endDate = prev.atEndOfMonth()
                        },
                        label = { Text("Last Month") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !allTime && startDate == LocalDate.of(today.year, 1, 1) && endDate == today,
                        onClick = {
                            allTime = false
                            startDate = LocalDate.of(today.year, 1, 1)
                            endDate = today
                        },
                        label = { Text("This Year") }
                    )
                    FilterChip(
                        selected = allTime,
                        onClick = { allTime = true },
                        label = { Text("All Time") }
                    )
                }

                if (!allTime) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pickingStart = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(DateUtils.formatLocalDate(startDate, dateFormat), style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { pickingEnd = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(DateUtils.formatLocalDate(endDate, dateFormat), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (allTime) {
                        onExport(0L, Long.MAX_VALUE, "all_${today.format(DateTimeFormatter.BASIC_ISO_DATE)}")
                    } else {
                        val effectiveStart = minOf(startDate, endDate)
                        val effectiveEnd = maxOf(startDate, endDate)
                        val tag = "${effectiveStart.format(DateTimeFormatter.BASIC_ISO_DATE)}_to_${effectiveEnd.format(DateTimeFormatter.BASIC_ISO_DATE)}"
                        onExport(
                            DateUtils.startOfDayMillis(effectiveStart),
                            DateUtils.endOfDayExclusiveMillis(effectiveEnd),
                            tag
                        )
                    }
                }
            ) { Text("Export CSV") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (pickingStart) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        startDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingStart = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingStart = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (pickingEnd) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        endDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingEnd = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}
