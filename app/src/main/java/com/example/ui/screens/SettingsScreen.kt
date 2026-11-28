package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.export.BackupParseResult
import com.example.data.export.PdfBillData
import com.example.data.export.PdfBillExporter
import com.example.data.export.ValidatedBackupData
import com.example.domain.model.AppSettings
import com.example.domain.model.BalanceHealth
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.example.notifications.DailyReminderScheduler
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

private data class CsvExportRequest(
    val startMillis: Long,
    val endExclusiveMillis: Long,
    val typeFilter: TransactionType?,
    val includeSummaryRow: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    balanceHealth: BalanceHealth,
    canUseBiometricLock: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onThemePaletteChange: (ThemePalette) -> Unit,
    onTextColorThemeChange: (TextColorTheme) -> Unit,
    onDateFormatChange: (DateFormatOption) -> Unit,
    onFirstDayChange: (FirstDayOfWeekOption) -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onInitialBalanceChange: (Long) -> Unit,
    onLowBalanceThresholdChange: (Long) -> Unit,
    onBudgetWarningPercentChange: (Int) -> Unit,
    onWarnInsufficientToggle: (Boolean) -> Unit,
    onBlockInsufficientToggle: (Boolean) -> Unit,
    onDefaultPaymentMethodChange: (PaymentMethod) -> Unit,
    onDefaultTransactionTypeChange: (TransactionType) -> Unit,
    onHideBalancesToggle: (Boolean) -> Unit,
    onShowDecimalsToggle: (Boolean) -> Unit,
    onConfirmBeforeDeleteToggle: (Boolean) -> Unit,
    onDailyReminderConfigChange: (enabled: Boolean, count: Int, times: List<String>) -> Unit,
    onResetSettings: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAbout: () -> Unit,
    onCountRangeMatches: suspend (startMillis: Long, endExclusiveMillis: Long, typeFilter: TransactionType?) -> Int,
    onGenerateCsv: suspend (startMillis: Long, endExclusiveMillis: Long, typeFilter: TransactionType?, includeSummaryRow: Boolean) -> Pair<String, Int>,
    onBuildPdfBill: suspend (startMillis: Long, endExclusiveMillis: Long, periodLabel: String, typeFilter: TransactionType?, includeCategorySummary: Boolean) -> PdfBillData,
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
    val isDarkPreview = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showTextColorDialog by remember { mutableStateOf(false) }
    var showReminderScheduleDialog by remember { mutableStateOf(false) }
    var showDateFormatDialog by remember { mutableStateOf(false) }
    var showFirstDayDialog by remember { mutableStateOf(false) }
    var showInitialBalanceDialog by remember { mutableStateOf(false) }
    var showLowBalanceDialog by remember { mutableStateOf(false) }
    var showBudgetAlertPctDialog by remember { mutableStateOf(false) }
    var showDefaultPaymentDialog by remember { mutableStateOf(false) }
    var showDefaultTypeDialog by remember { mutableStateOf(false) }
    var showResetSettingsConfirm by remember { mutableStateOf(false) }

    var showCsvRangeDialog by remember { mutableStateOf(false) }
    var pendingCsvRequest by remember { mutableStateOf<CsvExportRequest?>(null) }

    var showPdfBillDialog by remember { mutableStateOf(false) }
    var pendingPdfRequest by remember { mutableStateOf<PdfExportRequest?>(null) }

    var pendingRestoreData by remember { mutableStateOf<ValidatedBackupData?>(null) }
    var restoreErrorMsg by remember { mutableStateOf<String?>(null) }

    var deleteAllStep by remember { mutableStateOf(0) }
    var pendingReminderAction by remember { mutableStateOf<String?>(null) }

    val dateStamp = remember { LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingReminderAction
        pendingReminderAction = null
        if (granted) {
            when (action) {
                "enable" -> {
                    val activeTimes = DailyReminderScheduler.adjustTimesForCount(
                        settings.dailyReminderTimes,
                        settings.dailyReminderCount
                    )
                    onDailyReminderConfigChange(true, settings.dailyReminderCount, activeTimes)
                }
                "test" -> {
                    val sent = DailyReminderScheduler.postReminderNotification(context, isTest = true)
                    onShowMessage(
                        if (sent) "Test reminder notification sent"
                        else "Could not post notification — check Android notification settings"
                    )
                }
            }
        } else {
            onShowMessage("Notification permission is needed for daily expense reminders")
        }
    }

    fun requestNotificationPermission(action: String) {
        pendingReminderAction = action
        runCatching {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }.onFailure {
            pendingReminderAction = null
            onShowMessage("Unable to open permission dialog — enable notifications in Android Settings")
        }
    }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val req = pendingCsvRequest
        pendingCsvRequest = null
        if (uri == null || req == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val (csvText, count) = onGenerateCsv(
                    req.startMillis,
                    req.endExclusiveMillis,
                    req.typeFilter,
                    req.includeSummaryRow
                )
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

    val pdfCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val req = pendingPdfRequest
        pendingPdfRequest = null
        if (uri == null || req == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val billData = onBuildPdfBill(
                    req.startMillis,
                    req.endExclusiveMillis,
                    req.periodLabel,
                    req.typeFilter,
                    req.includeCategorySummary
                )
                val accent = settings.themePalette.previewPrimaryArgb.toInt()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        PdfBillExporter.writeBillPdf(os, billData, accentColorArgb = accent)
                    } ?: error("Unable to open destination file")
                }
                val count = billData.rows.size
                onShowMessage("Saved PDF bill ($count item${if (count == 1) "" else "s"})")
            } catch (e: Exception) {
                onShowMessage("PDF export failed: ${e.message ?: "unknown error"}")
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
                        "Last backup: Never. SpendWise stores everything privately on this phone — saving a monthly JSON backup protects your records."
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

        // Appearance & Display
        item(key = "appearance_group") {
            SettingsSectionCard(title = "Appearance & Display") {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "Theme Mode",
                    subtitle = settings.themeMode.label,
                    onClick = { showThemeDialog = true },
                    testTag = "settings_theme_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPaletteDialog = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_color_theme_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ColorLens,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Color Theme",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = settings.themePalette.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaletteSwatchDot(Color(settings.themePalette.previewPrimaryArgb))
                        PaletteSwatchDot(Color(settings.themePalette.previewAccentArgb))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.FormatColorText,
                    title = "Text Color",
                    subtitle = settings.textColorTheme.label,
                    onClick = { showTextColorDialog = true },
                    testTag = "settings_text_color_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsToggleRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = "Privacy Mode (Hide Balances)",
                    subtitle = "Mask rupee totals on the Home dashboard",
                    checked = settings.hideBalances,
                    onCheckedChange = onHideBalancesToggle,
                    testTag = "settings_hide_balances_switch"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsToggleRow(
                    icon = Icons.Rounded.Pin,
                    title = "Show Paise Decimals",
                    subtitle = if (settings.showDecimals) "Display exact decimals (e.g. ₹1,250.00)" else "Hide .00 on whole rupees (e.g. ₹1,250)",
                    checked = settings.showDecimals,
                    onCheckedChange = onShowDecimalsToggle,
                    testTag = "settings_show_decimals_switch"
                )
            }
        }

        // Daily Expense & Income Reminders
        item(key = "daily_reminders_group") {
            val activeTimes = DailyReminderScheduler.adjustTimesForCount(
                settings.dailyReminderTimes,
                settings.dailyReminderCount
            )
            val formattedTimes = activeTimes.joinToString(", ") { DailyReminderScheduler.formatTime12Hour(it) }
            SettingsSectionCard(title = "Daily Reminders") {
                SettingsToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Daily Expense Reminders",
                    subtitle = if (settings.dailyReminderEnabled) {
                        "Active · ${settings.dailyReminderCount}x daily ($formattedTimes)"
                    } else {
                        "Get reminded to log your daily expenses or income"
                    },
                    checked = settings.dailyReminderEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !DailyReminderScheduler.hasNotificationPermission(context)
                            ) {
                                requestNotificationPermission("enable")
                            } else {
                                onDailyReminderConfigChange(true, settings.dailyReminderCount, activeTimes)
                            }
                        } else {
                            onDailyReminderConfigChange(false, settings.dailyReminderCount, activeTimes)
                        }
                    },
                    testTag = "settings_daily_reminder_switch"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.Alarm,
                    title = "Reminder Frequency & Times",
                    subtitle = "${settings.dailyReminderCount} time${if (settings.dailyReminderCount == 1) "" else "s"} a day · $formattedTimes",
                    onClick = { showReminderScheduleDialog = true },
                    testTag = "settings_reminder_schedule_row"
                )
            }
        }

        // Money & Balance Alerts
        item(key = "money_alerts_group") {
            SettingsSectionCard(title = "Money & Balance Alerts") {
                val initialText = MoneyFormatter.formatInr(settings.initialBalancePaise, trimZeroPaise = true)
                val availText = MoneyFormatter.formatInr(balanceHealth.availableBalancePaise, trimZeroPaise = true)
                SettingsRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Initial / Wallet Balance",
                    subtitle = "Opening seed: $initialText · Available now: $availText",
                    onClick = { showInitialBalanceDialog = true },
                    testTag = "settings_initial_balance_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                val thresholdText = if (settings.lowBalanceThresholdPaise == 0L) {
                    "Off (₹0)"
                } else {
                    MoneyFormatter.formatInr(settings.lowBalanceThresholdPaise, trimZeroPaise = true)
                }
                SettingsRow(
                    icon = Icons.Rounded.WarningAmber,
                    title = "Low Money Threshold",
                    subtitle = "Alert when available balance or monthly budget drops to $thresholdText or below",
                    onClick = { showLowBalanceDialog = true },
                    testTag = "settings_low_balance_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Budget Warning Threshold",
                    subtitle = "Turn budget bar amber at ${settings.budgetWarningPercent}% used",
                    onClick = { showBudgetAlertPctDialog = true },
                    testTag = "settings_budget_warning_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsToggleRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Low & Insufficient Money Indicators",
                    subtitle = "Show balance warnings on Home and while adding expenses",
                    checked = settings.warnOnInsufficientBalance,
                    onCheckedChange = onWarnInsufficientToggle,
                    testTag = "settings_warn_insufficient_switch"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsToggleRow(
                    icon = Icons.Rounded.Block,
                    title = "Block Insufficient Balance Expenses",
                    subtitle = "Prevent saving an expense when it exceeds available balance",
                    checked = settings.blockInsufficientBalance,
                    onCheckedChange = onBlockInsufficientToggle,
                    testTag = "settings_block_insufficient_switch"
                )
            }
        }

        // Transaction Defaults
        item(key = "defaults_group") {
            SettingsSectionCard(title = "Transaction Defaults") {
                SettingsRow(
                    icon = Icons.Rounded.Payments,
                    title = "Default Payment Method",
                    subtitle = settings.defaultPaymentMethod.label,
                    onClick = { showDefaultPaymentDialog = true },
                    testTag = "settings_default_payment_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.SwapVert,
                    title = "Default Transaction Type",
                    subtitle = settings.defaultTransactionType.label,
                    onClick = { showDefaultTypeDialog = true },
                    testTag = "settings_default_type_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsToggleRow(
                    icon = Icons.Rounded.Shield,
                    title = "Confirm Before Deleting",
                    subtitle = "Ask for confirmation before deleting transactions",
                    checked = settings.confirmBeforeDelete,
                    onCheckedChange = onConfirmBeforeDeleteToggle,
                    testTag = "settings_confirm_delete_switch"
                )
            }
        }

        // Calendar, Categories & Widget
        item(key = "preferences_group") {
            SettingsSectionCard(title = "Calendar, Categories & Widget") {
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
                SettingsToggleRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "App Lock",
                    subtitle = if (canUseBiometricLock) {
                        "Require fingerprint, face, or device PIN when opening SpendWise"
                    } else {
                        "Set up a screen lock in Android Settings to enable App Lock"
                    },
                    checked = settings.biometricLockEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable && !canUseBiometricLock) {
                            onShowMessage("Please enable a screen lock or biometric in Android Settings first")
                        } else {
                            onBiometricToggle(wantEnable)
                        }
                    },
                    testTag = "settings_applock_switch"
                )
            }
        }

        // Export & Backup group
        item(key = "data_group") {
            SettingsSectionCard(title = "Export & Backup (Device Storage)") {
                SettingsRow(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "Export Bill / Statement (PDF)",
                    subtitle = "Formatted SpendWise bill with app header, totals & itemized list",
                    onClick = { showPdfBillDialog = true },
                    testTag = "settings_export_pdf_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "Export Transactions to CSV",
                    subtitle = "UTF-8 Excel & Google Sheets file with plain INR numbers & summary",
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
                    subtitle = "Import and validate a SpendWise JSON backup file",
                    onClick = { restoreOpenLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    testTag = "settings_restore_backup_row"
                )
            }
        }

        // Danger Zone & About
        item(key = "danger_about_group") {
            SettingsSectionCard(title = "Data Management & About") {
                SettingsRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "Reset Settings to Defaults",
                    subtitle = "Restore default preferences without deleting transactions",
                    onClick = { showResetSettingsConfirm = true },
                    testTag = "settings_reset_prefs_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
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
        SingleChoiceSettingsDialog(
            title = "Choose Theme Mode",
            options = ThemeMode.entries,
            selected = settings.themeMode,
            labelOf = { it.label },
            onSelect = {
                onThemeModeChange(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    // Color Palette Picker Dialog
    if (showPaletteDialog) {
        ThemePaletteDialog(
            selected = settings.themePalette,
            onSelect = { palette ->
                onThemePaletteChange(palette)
                showPaletteDialog = false
            },
            onDismiss = { showPaletteDialog = false }
        )
    }

    // Text Color Picker Dialog
    if (showTextColorDialog) {
        TextColorThemeDialog(
            selected = settings.textColorTheme,
            isDarkTheme = isDarkPreview,
            onSelect = { textTheme ->
                onTextColorThemeChange(textTheme)
                showTextColorDialog = false
            },
            onDismiss = { showTextColorDialog = false }
        )
    }

    // Daily Reminder Schedule Dialog
    if (showReminderScheduleDialog) {
        DailyReminderScheduleDialog(
            initialCount = settings.dailyReminderCount,
            initialTimes = settings.dailyReminderTimes,
            onSave = { count, times ->
                showReminderScheduleDialog = false
                if (!settings.dailyReminderEnabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !DailyReminderScheduler.hasNotificationPermission(context)
                ) {
                    onDailyReminderConfigChange(false, count, times)
                    requestNotificationPermission("enable")
                } else {
                    onDailyReminderConfigChange(true, count, times)
                }
            },
            onSendTestNotification = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !DailyReminderScheduler.hasNotificationPermission(context)
                ) {
                    requestNotificationPermission("test")
                } else {
                    val sent = DailyReminderScheduler.postReminderNotification(context, isTest = true)
                    onShowMessage(
                        if (sent) "Test reminder notification sent"
                        else "Could not post notification — check Android notification settings"
                    )
                }
            },
            onDismiss = { showReminderScheduleDialog = false }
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
        SingleChoiceSettingsDialog(
            title = "First Day of Week",
            options = FirstDayOfWeekOption.entries,
            selected = settings.firstDayOfWeek,
            labelOf = { it.label },
            onSelect = {
                onFirstDayChange(it)
                showFirstDayDialog = false
            },
            onDismiss = { showFirstDayDialog = false }
        )
    }

    // Default Payment Method Dialog
    if (showDefaultPaymentDialog) {
        SingleChoiceSettingsDialog(
            title = "Default Payment Method",
            options = PaymentMethod.entries,
            selected = settings.defaultPaymentMethod,
            labelOf = { it.label },
            onSelect = {
                onDefaultPaymentMethodChange(it)
                showDefaultPaymentDialog = false
            },
            onDismiss = { showDefaultPaymentDialog = false }
        )
    }

    // Default Transaction Type Dialog
    if (showDefaultTypeDialog) {
        SingleChoiceSettingsDialog(
            title = "Default Transaction Type",
            options = TransactionType.entries,
            selected = settings.defaultTransactionType,
            labelOf = { it.label },
            onSelect = {
                onDefaultTransactionTypeChange(it)
                showDefaultTypeDialog = false
            },
            onDismiss = { showDefaultTypeDialog = false }
        )
    }

    // Initial / Current Wallet Balance Dialog
    if (showInitialBalanceDialog) {
        var useCurrentWalletMode by remember { mutableStateOf(false) }
        var input by remember(useCurrentWalletMode) {
            mutableStateOf(
                if (useCurrentWalletMode) {
                    val cur = balanceHealth.availableBalancePaise.coerceAtLeast(0L)
                    if (cur == 0L) "0" else MoneyFormatter.paiseToEditableString(cur)
                } else {
                    if (settings.initialBalancePaise == 0L) "0"
                    else MoneyFormatter.paiseToEditableString(settings.initialBalancePaise)
                }
            )
        }
        var err by remember { mutableStateOf<String?>(null) }

        val parsedInputPaise = if (input.trim() == "0") 0L else MoneyFormatter.parseRupeeInputToPaise(input)
        val netTransactionsPaise = balanceHealth.totalIncomePaise - balanceHealth.totalExpensePaise
        val previewInitialPaise = when {
            parsedInputPaise == null -> settings.initialBalancePaise
            useCurrentWalletMode -> parsedInputPaise - netTransactionsPaise
            else -> parsedInputPaise
        }
        val previewAvailablePaise = previewInitialPaise + netTransactionsPaise

        AlertDialog(
            onDismissRequest = { showInitialBalanceDialog = false },
            title = { Text("Initial / Wallet Balance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Available Balance is calculated as Initial Balance + All Income − All Expenses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useCurrentWalletMode,
                            onClick = {
                                useCurrentWalletMode = false
                                err = null
                            },
                            label = { Text("Initial Balance") },
                            modifier = Modifier.testTag("wallet_mode_initial")
                        )
                        FilterChip(
                            selected = useCurrentWalletMode,
                            onClick = {
                                useCurrentWalletMode = true
                                err = null
                            },
                            label = { Text("Current Wallet") },
                            modifier = Modifier.testTag("wallet_mode_current")
                        )
                    }
                    OutlinedTextField(
                        value = input,
                        onValueChange = { raw ->
                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                            if (cleaned.count { it == '.' } <= 1) {
                                input = cleaned
                                err = null
                            }
                        },
                        prefix = { Text("₹ ") },
                        label = {
                            Text(if (useCurrentWalletMode) "Desired current wallet balance" else "Opening / initial balance")
                        },
                        singleLine = true,
                        isError = err != null,
                        supportingText = err?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_initial_balance_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Initial Balance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatter.formatInr(previewInitialPaise.coerceAtLeast(0L), trimZeroPaise = true),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("+ All Income", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatter.formatInr(balanceHealth.totalIncomePaise, trimZeroPaise = true),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.income
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("− All Expenses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    MoneyFormatter.formatInr(balanceHealth.totalExpensePaise, trimZeroPaise = true),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.expense
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Available Balance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    MoneyFormatter.formatInr(previewAvailablePaise, trimZeroPaise = true),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (previewAvailablePaise >= 0L) MaterialTheme.colorScheme.primary else semantic.expense
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val paise = if (input.trim() == "0") 0L else MoneyFormatter.parseRupeeInputToPaise(input)
                        val baseErr = ValidationUtils.validateLowBalanceThreshold(paise)
                        if (baseErr != null) {
                            err = baseErr
                        } else {
                            val computedInitial = if (useCurrentWalletMode) {
                                paise!! - netTransactionsPaise
                            } else {
                                paise!!
                            }
                            if (computedInitial < 0L) {
                                err = "Recorded net income (${MoneyFormatter.formatInr(netTransactionsPaise, trimZeroPaise = true)}) already exceeds this wallet balance."
                            } else if (computedInitial > MoneyFormatter.MAX_AMOUNT_PAISE) {
                                err = "Resulting initial balance exceeds ₹99,99,99,999"
                            } else {
                                onInitialBalanceChange(computedInitial)
                                showInitialBalanceDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("settings_initial_balance_save")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showInitialBalanceDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Low Balance Threshold Dialog
    if (showLowBalanceDialog) {
        var input by remember {
            mutableStateOf(
                if (settings.lowBalanceThresholdPaise == 0L) "0"
                else MoneyFormatter.paiseToEditableString(settings.lowBalanceThresholdPaise)
            )
        }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showLowBalanceDialog = false },
            title = { Text("Low Money Threshold") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Show a Low Money indicator whenever your available balance or monthly budget remaining is at or below this amount. Set ₹0 to disable low-money alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = { raw ->
                            val cleaned = raw.filter { it.isDigit() || it == '.' }
                            if (cleaned.count { it == '.' } <= 1) {
                                input = cleaned
                                err = null
                            }
                        },
                        prefix = { Text("₹ ") },
                        label = { Text("Threshold amount") },
                        singleLine = true,
                        isError = err != null,
                        supportingText = err?.let { msg -> { Text(msg) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val paise = if (input.trim() == "0") 0L else MoneyFormatter.parseRupeeInputToPaise(input)
                    val validationErr = ValidationUtils.validateLowBalanceThreshold(paise)
                    if (validationErr != null) {
                        err = validationErr
                    } else {
                        onLowBalanceThresholdChange(paise!!)
                        showLowBalanceDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showLowBalanceDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Budget Warning Threshold % Dialog
    if (showBudgetAlertPctDialog) {
        val choices = listOf(60, 70, 75, 80, 85, 90, 95)
        SingleChoiceSettingsDialog(
            title = "Budget Warning Threshold",
            options = choices,
            selected = settings.budgetWarningPercent,
            labelOf = { "$it% of monthly budget" },
            onSelect = {
                onBudgetWarningPercentChange(it)
                showBudgetAlertPctDialog = false
            },
            onDismiss = { showBudgetAlertPctDialog = false }
        )
    }

    // Reset Settings Confirmation
    if (showResetSettingsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSettingsConfirm = false },
            title = { Text("Reset settings to defaults?") },
            text = { Text("Your theme, alerts, defaults, and display preferences will return to defaults. All transactions, categories, and budgets stay untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetSettingsConfirm = false
                    onResetSettings()
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetSettingsConfirm = false }) { Text("Cancel") }
            }
        )
    }

    // Upgraded CSV Export Dialog
    if (showCsvRangeDialog) {
        CsvExportRangeDialog(
            dateFormat = settings.dateFormat,
            onCountMatches = onCountRangeMatches,
            onDismiss = { showCsvRangeDialog = false },
            onExport = { req, fileTag ->
                showCsvRangeDialog = false
                pendingCsvRequest = req
                csvCreateLauncher.launch("spendwise_transactions_$fileTag.csv")
            }
        )
    }

    // PDF Bill Export Dialog
    if (showPdfBillDialog) {
        PdfBillExportDialog(
            dateFormat = settings.dateFormat,
            onCountMatches = onCountRangeMatches,
            onDismiss = { showPdfBillDialog = false },
            onExport = { req, fileTag ->
                showPdfBillDialog = false
                pendingPdfRequest = req
                pdfCreateLauncher.launch("spendwise_bill_$fileTag.pdf")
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
private fun <T> SingleChoiceSettingsDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == option, onClick = { onSelect(option) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(labelOf(option), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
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

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CsvExportRangeDialog(
    dateFormat: DateFormatOption,
    onCountMatches: suspend (startMillis: Long, endExclusiveMillis: Long, typeFilter: TransactionType?) -> Int,
    onDismiss: () -> Unit,
    onExport: (request: CsvExportRequest, fileTag: String) -> Unit
) {
    val today = remember { LocalDate.now() }
    var startDate by remember { mutableStateOf(YearMonth.from(today).atDay(1)) }
    var endDate by remember { mutableStateOf(today) }
    var allTime by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var includeSummary by remember { mutableStateOf(true) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var matchCount by remember { mutableIntStateOf(-1) }

    val dateError = if (allTime) null else ValidationUtils.validateDateRange(startDate, endDate)

    LaunchedEffect(startDate, endDate, allTime, typeFilter, dateError) {
        if (dateError != null) {
            matchCount = 0
        } else {
            val s = if (allTime) 0L else DateUtils.startOfDayMillis(startDate)
            val e = if (allTime) Long.MAX_VALUE else DateUtils.endOfDayExclusiveMillis(endDate)
            matchCount = onCountMatches(s, e, typeFilter)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Proper CSV File") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "UTF-8 spreadsheet with BOM, plain numeric INR columns (signed & unsigned), and formula-safe text for Excel and Google Sheets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Date Range", style = MaterialTheme.typography.labelLarge)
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
                    if (dateError != null) {
                        Text(dateError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                Text("Include Type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                    FilterChip(selected = typeFilter == TransactionType.EXPENSE, onClick = { typeFilter = TransactionType.EXPENSE }, label = { Text("Expenses") })
                    FilterChip(selected = typeFilter == TransactionType.INCOME, onClick = { typeFilter = TransactionType.INCOME }, label = { Text("Income") })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includeSummary = !includeSummary },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = includeSummary, onCheckedChange = { includeSummary = it })
                    Text(
                        text = "Append Income / Expense / Net summary rows",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (matchCount >= 0 && dateError == null) {
                    Text(
                        text = if (matchCount == 0) {
                            "No transactions found for the selected criteria."
                        } else {
                            "$matchCount transaction${if (matchCount == 1) "" else "s"} ready to export."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (matchCount == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = dateError == null && matchCount > 0,
                onClick = {
                    val req = if (allTime) {
                        CsvExportRequest(0L, Long.MAX_VALUE, typeFilter, includeSummary)
                    } else {
                        CsvExportRequest(
                            DateUtils.startOfDayMillis(startDate),
                            DateUtils.endOfDayExclusiveMillis(endDate),
                            typeFilter,
                            includeSummary
                        )
                    }
                    val tag = if (allTime) {
                        "all_${today.format(DateTimeFormatter.BASIC_ISO_DATE)}"
                    } else {
                        "${startDate.format(DateTimeFormatter.BASIC_ISO_DATE)}_to_${endDate.format(DateTimeFormatter.BASIC_ISO_DATE)}"
                    }
                    onExport(req, tag)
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
