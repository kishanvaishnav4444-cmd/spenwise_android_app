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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.export.BackupParseResult
import com.example.data.export.PdfBillData
import com.example.data.export.PdfBillExporter
import com.example.data.export.ValidatedBackupData
import com.example.data.local.entity.AppModeEntity
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.StockExchange
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.audio.AppSoundEffect
import com.example.audio.LocalSpendWiseSoundPlayer
import com.example.ui.components.CustomSoundPickerDialog
import com.example.ui.components.CustomSoundRow
import com.example.ui.components.CustomSoundSlot
import com.example.ui.components.ExpandableSettingsCard
import com.example.ui.components.SettingsCompactActionPill
import com.example.ui.components.SettingsInlineGroupLabel
import com.example.ui.components.SettingsQuickTile
import com.example.domain.util.ValidationUtils
import com.example.notifications.DailyReminderScheduler
import com.example.ui.theme.SpendWiseThemeExtras
import com.example.widget.SpendWiseWidgetUpdater
import java.util.Locale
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
    activeMode: AppModeEntity,
    activeMonth: YearMonth = YearMonth.now(),
    modeSettings: ModeSpecificSettings,
    modesCount: Int,
    canUseBiometricLock: Boolean,
    onOpenModeSwitcher: () -> Unit,
    onCreateCustomMode: () -> Unit,
    onEditActiveCustomMode: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onThemePaletteChange: (ThemePalette) -> Unit,
    onTextColorThemeChange: (TextColorTheme) -> Unit,
    onIconColorThemeChange: (IconColorTheme) -> Unit,
    onFontStyleChange: (FontStyleOption) -> Unit = {},
    onFontSizeChange: (FontSizeOption) -> Unit = {},
    onIconPackChange: (IconPackOption) -> Unit = {},
    onDateFormatChange: (DateFormatOption) -> Unit,
    onFirstDayChange: (FirstDayOfWeekOption) -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onLowBalanceThresholdChange: (Long) -> Unit,
    onBudgetWarningPercentChange: (Int) -> Unit,
    onWarnInsufficientToggle: (Boolean) -> Unit,
    onBlockInsufficientToggle: (Boolean) -> Unit,
    onDefaultPaymentMethodChange: (PaymentMethod) -> Unit,
    onDefaultTransactionTypeChange: (TransactionType) -> Unit,
    onShowDecimalsToggle: (Boolean) -> Unit,
    onConfirmBeforeDeleteToggle: (Boolean) -> Unit,
    onStockDefaultExchangeChange: (StockExchange) -> Unit,
    onStockBrokerageChange: (Double) -> Unit,
    onStockTargetReturnChange: (Double) -> Unit,
    onStockStopLossChange: (Double) -> Unit,
    onStockShowUnrealizedChange: (Boolean) -> Unit,
    onLoanDefaultsChange: (Double, Int) -> Unit = { _, _ -> },
    onBusinessSettingsChange: (String?, Boolean?, Boolean?, Double?) -> Unit = { _, _, _, _ -> },
    onSavingsReturnChange: (Double) -> Unit = {},
    onTripSettingsChange: (String?, Double?, Long?) -> Unit = { _, _, _ -> },
    onSplitMembersChange: (String) -> Unit = {},
    onRentalTargetsChange: (Double, Double) -> Unit = { _, _ -> },
    onDailyReminderConfigChange: (enabled: Boolean, count: Int, times: List<String>) -> Unit,
    onTransactionSoundsToggle: (Boolean) -> Unit = {},
    onActionSoundsToggle: (Boolean) -> Unit = {},
    onNotificationSoundToggle: (Boolean) -> Unit = {},
    onCustomExpenseSoundChange: (String?) -> Unit = {},
    onCustomIncomeSoundChange: (String?) -> Unit = {},
    onCustomNotificationSoundChange: (String?) -> Unit = {},
    onResetSettings: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenPaymentMethods: () -> Unit = {},
    onOpenBanks: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenMonthlyArchives: () -> Unit = {},
    monthlyArchiveCount: Int = 0,
    paymentMethods: List<CustomPaymentMethodEntity> = emptyList(),
    banks: List<UserBankEntity> = emptyList(),
    deletedTransactionCount: Int = 0,
    onOpenAbout: () -> Unit,
    onCountRangeMatches: suspend (startMillis: Long, endExclusiveMillis: Long, typeFilter: TransactionType?) -> Int,
    onGenerateCsv: suspend (startMillis: Long, endExclusiveMillis: Long, typeFilter: TransactionType?, includeSummaryRow: Boolean) -> Pair<String, Int>,
    onBuildPdfBill: suspend (startMillis: Long, endExclusiveMillis: Long, periodLabel: String, typeFilter: TransactionType?, includeCategorySummary: Boolean) -> PdfBillData,
    onGenerateFullBackup: suspend (targetMonth: YearMonth?) -> String,
    onParseBackup: (String) -> BackupParseResult,
    onConfirmRestore: (ValidatedBackupData) -> Unit,
    onDeleteAllData: () -> Unit,
    onShowMessage: (String) -> Unit,
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val soundPlayer = LocalSpendWiseSoundPlayer.current
    val semantic = SpendWiseThemeExtras.colors
    val isDarkPreview = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    var isWidgetOnHome by remember { mutableStateOf(SpendWiseWidgetUpdater.isWidgetPinned(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isWidgetOnHome = SpendWiseWidgetUpdater.isWidgetPinned(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var expandedSection by remember { mutableStateOf<String?>(null) }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showTextColorDialog by remember { mutableStateOf(false) }
    var showIconColorDialog by remember { mutableStateOf(false) }
    var showFontStyleDialog by remember { mutableStateOf(false) }
    var activeSoundPickerSlot by remember { mutableStateOf<CustomSoundSlot?>(null) }
    var showFontSizeDialog by remember { mutableStateOf(false) }
    var showIconPackDialog by remember { mutableStateOf(false) }
    var showReminderScheduleDialog by remember { mutableStateOf(false) }
    var showDateFormatDialog by remember { mutableStateOf(false) }
    var showFirstDayDialog by remember { mutableStateOf(false) }
    var showLowBalanceDialog by remember { mutableStateOf(false) }
    var showBudgetAlertPctDialog by remember { mutableStateOf(false) }
    var showDefaultPaymentDialog by remember { mutableStateOf(false) }
    var showDefaultTypeDialog by remember { mutableStateOf(false) }
    var showStockExchangeDialog by remember { mutableStateOf(false) }
    var showStockBrokerageDialog by remember { mutableStateOf(false) }
    var showStockTargetReturnDialog by remember { mutableStateOf(false) }
    var showStockStopLossDialog by remember { mutableStateOf(false) }
    var showLoanDefaultsDialog by remember { mutableStateOf(false) }
    var showBusinessNameDialog by remember { mutableStateOf(false) }
    var showSavingsReturnDialog by remember { mutableStateOf(false) }
    var showTripSettingsDialog by remember { mutableStateOf(false) }
    var showSplitMembersDialog by remember { mutableStateOf(false) }
    var showRentalTargetsDialog by remember { mutableStateOf(false) }
    var showResetSettingsConfirm by remember { mutableStateOf(false) }

    var showCsvRangeDialog by remember { mutableStateOf(false) }
    var pendingCsvRequest by remember { mutableStateOf<CsvExportRequest?>(null) }

    var showPdfBillDialog by remember { mutableStateOf(false) }
    var pendingPdfRequest by remember { mutableStateOf<PdfExportRequest?>(null) }

    var pendingRestoreData by remember { mutableStateOf<ValidatedBackupData?>(null) }
    var restoreErrorMsg by remember { mutableStateOf<String?>(null) }
    var pendingBackupTargetMonth by remember { mutableStateOf<YearMonth?>(null) }
    var showMonthBackupWarning by remember { mutableStateOf(false) }

    var deleteAllStep by remember { mutableStateOf(0) }
    var pendingReminderAction by remember { mutableStateOf<String?>(null) }

    val dateStamp = remember { LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) }
    val currentMonth = YearMonth.now()
    val isViewingOtherMonth = activeMonth != currentMonth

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
                    val sent = DailyReminderScheduler.postReminderNotification(
                        context,
                        isTest = true,
                        soundEnabled = settings.notificationSoundEnabled,
                        customSoundUri = settings.customNotificationSoundUri
                    )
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
        val target = pendingBackupTargetMonth
        pendingBackupTargetMonth = null
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = onGenerateFullBackup(target)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to write backup file")
                }
                val msg = if (target != null) {
                    "${DateUtils.formatMonthYear(target)} backup saved successfully"
                } else {
                    "Full backup saved successfully"
                }
                onShowMessage(msg)
            } catch (e: Exception) {
                onShowMessage("Backup failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    fun startBackupFlow() {
        if (isViewingOtherMonth) {
            showMonthBackupWarning = true
        } else {
            pendingBackupTargetMonth = null
            backupCreateLauncher.launch("spendwise_backup_$dateStamp.json")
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

    val layoutDirection = LocalLayoutDirection.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val horizontalSafe = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(
            start = 16.dp + horizontalSafe.calculateStartPadding(layoutDirection),
            end = 16.dp + horizontalSafe.calculateEndPadding(layoutDirection),
            top = statusBarTop + 12.dp,
            bottom = bottomContentPadding + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Customizing ${activeMode.name} Mode independently",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Compact overdue backup strip (only shown when overdue or never backed up)
        item(key = "backup_reminder") {
            val lastBackup = settings.lastBackupTimestampMillis
            val daysSinceBackup = lastBackup?.let {
                ChronoUnit.DAYS.between(DateUtils.toLocalDate(it), LocalDate.now()).coerceAtLeast(0L)
            }
            val needsBackup = lastBackup == null || (daysSinceBackup != null && daysSinceBackup >= 30L)
            if (needsBackup) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = semantic.warningContainer,
                    border = BorderStroke(1.dp, semantic.warning.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_backup_reminder_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = semantic.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lastBackup == null) "No backup saved yet" else "Backup is $daysSinceBackup days old",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Save a JSON copy to protect all data & settings",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                            )
                        }
                        Button(
                            onClick = { startBackupFlow() },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("reminder_backup_now_button")
                        ) {
                            Text("Backup", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Workspace Mode Card (combined active mode + New/Customize actions)
        item(key = "workspace_modes_group") {
            SettingsSectionCard(title = "Workspace Mode") {
                SettingsRow(
                    icon = modeIconVector(activeMode.iconKey),
                    title = activeMode.name,
                    subtitle = "$modesCount mode${if (modesCount == 1) "" else "s"} · ${modeFeatureSummary(activeMode)}",
                    onClick = onOpenModeSwitcher,
                    testTag = "settings_switch_mode_row"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsCompactActionPill(
                        icon = Icons.Rounded.AddCircleOutline,
                        label = "New Mode",
                        onClick = onCreateCustomMode,
                        testTag = "settings_create_custom_mode_row",
                        modifier = Modifier.weight(1f),
                        emphasized = true
                    )
                    if (!activeMode.isDefault) {
                        SettingsCompactActionPill(
                            icon = Icons.Rounded.Tune,
                            label = "Edit Features",
                            onClick = onEditActiveCustomMode,
                            testTag = "settings_edit_custom_mode_row",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Compact 2x2 Quick Manage Grid (replaces 4 stacked full-width rows)
        if (activeMode.hasLedgerFeatures) {
            item(key = "ledger_manage_grid") {
                val enabledBankCount = remember(banks) { banks.count { it.isEnabled } }
                val methodCount = paymentMethods.size
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Manage Data",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsQuickTile(
                            icon = Icons.Rounded.Category,
                            title = "Categories",
                            subtitle = "Income & expense",
                            onClick = onOpenCategories,
                            testTag = "settings_categories_row",
                            modifier = Modifier.weight(1f)
                        )
                        SettingsQuickTile(
                            icon = Icons.Rounded.Payments,
                            title = "Payments",
                            subtitle = if (methodCount == 0) "UPI, Cash" else "$methodCount method${if (methodCount == 1) "" else "s"}",
                            onClick = onOpenPaymentMethods,
                            testTag = "settings_payment_methods_row",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsQuickTile(
                            icon = Icons.Rounded.AccountBalance,
                            title = "Banks",
                            subtitle = if (enabledBankCount == 0) "ICICI, BoB, SBI" else "$enabledBankCount enabled",
                            onClick = onOpenBanks,
                            testTag = "settings_banks_row",
                            modifier = Modifier.weight(1f)
                        )
                        SettingsQuickTile(
                            icon = Icons.Rounded.DeleteOutline,
                            title = "Trash / Bin",
                            subtitle = if (deletedTransactionCount == 0) "Empty" else "$deletedTransactionCount deleted",
                            onClick = onOpenTrash,
                            testTag = "settings_trash_row",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Personalization: Appearance & Display (Expandable — all 8 settings kept!)
        item(key = "appearance_group") {
            val summary = "${settings.themeMode.label} · ${settings.themePalette.label} · ${settings.fontStyle.label} · ${settings.iconPack.label}"
            ExpandableSettingsCard(
                icon = Icons.Rounded.Palette,
                title = "Appearance & Display",
                summary = summary,
                expanded = expandedSection == "appearance",
                onToggle = { toggleSection("appearance") },
                headerTestTag = "settings_appearance_expand_row",
                badgeText = activeMode.name
            ) {
                SettingsInlineGroupLabel("Theme & Colors")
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
                    Icon(imageVector = Icons.Rounded.ColorLens, contentDescription = null, tint = semantic.iconAccent)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Color Theme", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(settings.themePalette.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        PaletteSwatchDot(Color(settings.themePalette.previewPrimaryArgb))
                        PaletteSwatchDot(Color(settings.themePalette.previewAccentArgb))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showIconColorDialog = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_icon_color_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Rounded.Style, contentDescription = null, tint = semantic.iconAccent)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Icon Color", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(settings.iconColorTheme.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PaletteSwatchDot(semantic.iconAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsInlineGroupLabel("Fonts, Icons & Numbers")
                SettingsRow(
                    icon = Icons.Rounded.FontDownload,
                    title = "Font Style",
                    subtitle = "${settings.fontStyle.label} · ${settings.fontStyle.description}",
                    onClick = { showFontStyleDialog = true },
                    testTag = "settings_font_style_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.FormatSize,
                    title = "Font Size",
                    subtitle = "${settings.fontSize.label} (${settings.fontSize.description})",
                    onClick = { showFontSizeDialog = true },
                    testTag = "settings_font_size_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.GridView,
                    title = "Icon Pack",
                    subtitle = "${settings.iconPack.label} · ${settings.iconPack.description}",
                    onClick = { showIconPackDialog = true },
                    testTag = "settings_icon_pack_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsToggleRow(
                    icon = Icons.Rounded.Pin,
                    title = "Show Paise Decimals",
                    subtitle = if (settings.showDecimals) "Exact decimals (₹1,250.00)" else "Whole rupees (₹1,250)",
                    checked = settings.showDecimals,
                    onCheckedChange = onShowDecimalsToggle,
                    testTag = "settings_show_decimals_switch"
                )
            }
        }

        // Combined Notifications, Reminders & Sound Effects (Expandable)
        item(key = "notifications_sounds_group") {
            val activeTimes = DailyReminderScheduler.adjustTimesForCount(
                settings.dailyReminderTimes,
                settings.dailyReminderCount
            )
            val formattedTimes = activeTimes.joinToString(", ") { DailyReminderScheduler.formatTime12Hour(it) }
            val remStatus = if (settings.dailyReminderEnabled) "Reminders ${settings.dailyReminderCount}x/day" else "Reminders Off"
            val soundStatus = if (settings.transactionSoundsEnabled || settings.actionSoundsEnabled || settings.notificationSoundEnabled) "Sounds On" else "Sounds Off"

            ExpandableSettingsCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notifications & Sounds",
                summary = "$remStatus · $soundStatus",
                expanded = expandedSection == "sounds",
                onToggle = { toggleSection("sounds") },
                headerTestTag = "settings_sounds_expand_row"
            ) {
                SettingsInlineGroupLabel("Daily Reminders")
                SettingsToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Daily Expense Reminders",
                    subtitle = if (settings.dailyReminderEnabled) {
                        "${settings.dailyReminderCount}x daily ($formattedTimes)"
                    } else {
                        "Remind me to log daily expenses or income"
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
                    title = "Reminder Schedule",
                    subtitle = "${settings.dailyReminderCount} time${if (settings.dailyReminderCount == 1) "" else "s"}/day · $formattedTimes",
                    onClick = { showReminderScheduleDialog = true },
                    testTag = "settings_reminder_schedule_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsInlineGroupLabel("Transaction Sounds")
                SettingsToggleRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Transaction Sounds",
                    subtitle = "Play sound when saving expense or income",
                    checked = settings.transactionSoundsEnabled,
                    onCheckedChange = { enabled ->
                        onTransactionSoundsToggle(enabled)
                        if (enabled) soundPlayer?.playPreview(AppSoundEffect.INCOME_CREDIT, settings.customIncomeSoundUri)
                    },
                    testTag = "settings_transaction_sounds_switch"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                CustomSoundRow(
                    icon = Icons.Rounded.ArrowUpward,
                    title = "Expense Sound",
                    customUri = settings.customExpenseSoundUri,
                    onPreview = { soundPlayer?.playPreview(AppSoundEffect.EXPENSE_DEBIT, settings.customExpenseSoundUri) },
                    onClick = { activeSoundPickerSlot = CustomSoundSlot.EXPENSE },
                    testTag = "settings_custom_expense_sound_row",
                    previewTestTag = "settings_preview_expense_sound_button"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                CustomSoundRow(
                    icon = Icons.Rounded.ArrowDownward,
                    title = "Income Sound",
                    customUri = settings.customIncomeSoundUri,
                    onPreview = { soundPlayer?.playPreview(AppSoundEffect.INCOME_CREDIT, settings.customIncomeSoundUri) },
                    onClick = { activeSoundPickerSlot = CustomSoundSlot.INCOME },
                    testTag = "settings_custom_income_sound_row",
                    previewTestTag = "settings_preview_income_sound_button"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsInlineGroupLabel("Action & Notification Sounds")
                SettingsToggleRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Action & Alert Sounds",
                    subtitle = "Saves, deletes, restores & budget warnings",
                    checked = settings.actionSoundsEnabled,
                    onCheckedChange = { enabled ->
                        onActionSoundsToggle(enabled)
                        if (enabled) soundPlayer?.playPreview(AppSoundEffect.ACTION_SAVE)
                    },
                    testTag = "settings_action_sounds_switch"
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Notification Sound",
                    subtitle = "Sound for SpendWise reminder notifications",
                    checked = settings.notificationSoundEnabled,
                    onCheckedChange = { enabled ->
                        onNotificationSoundToggle(enabled)
                        if (enabled) soundPlayer?.playPreview(AppSoundEffect.NOTIFICATION, settings.customNotificationSoundUri)
                    },
                    testTag = "settings_notification_sound_switch"
                )
                CustomSoundRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Custom Notification Sound",
                    customUri = settings.customNotificationSoundUri,
                    onPreview = { soundPlayer?.playPreview(AppSoundEffect.NOTIFICATION, settings.customNotificationSoundUri) },
                    onClick = { activeSoundPickerSlot = CustomSoundSlot.NOTIFICATION },
                    testTag = "settings_custom_notification_sound_row",
                    previewTestTag = "settings_preview_notification_sound_button"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionSoundTestPill(
                        label = "Save",
                        onClick = { soundPlayer?.playPreview(AppSoundEffect.ACTION_SAVE) },
                        modifier = Modifier.weight(1f).testTag("settings_test_sound_save")
                    )
                    ActionSoundTestPill(
                        label = "Delete",
                        onClick = { soundPlayer?.playPreview(AppSoundEffect.DELETE) },
                        modifier = Modifier.weight(1f).testTag("settings_test_sound_delete")
                    )
                    ActionSoundTestPill(
                        label = "Alert",
                        onClick = { soundPlayer?.playPreview(AppSoundEffect.BUDGET_WARNING) },
                        modifier = Modifier.weight(1f).testTag("settings_test_sound_warning")
                    )
                    ActionSoundTestPill(
                        label = "Notify",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !DailyReminderScheduler.hasNotificationPermission(context)
                            ) {
                                requestNotificationPermission("test")
                            } else {
                                val sent = DailyReminderScheduler.postReminderNotification(
                                    context,
                                    isTest = true,
                                    soundEnabled = settings.notificationSoundEnabled,
                                    customSoundUri = settings.customNotificationSoundUri
                                )
                                onShowMessage(
                                    if (sent) "Test notification sent"
                                    else "Could not post notification — check Android notification settings"
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("settings_send_test_notification_sound_row")
                    )
                }
            }
        }

        // Budget Alerts, Transaction Defaults & Mode-Specific Settings (Combined Expandable)
        val hasBudgetOrAlerts = activeMode.enableBudgets || activeMode.enableLowMoneyAlerts
        val hasModeSpecific = activeMode.enableInvestments || activeMode.specializedType in listOf(
            SpecializedModeType.LOAN_TRACKER,
            SpecializedModeType.BUSINESS,
            SpecializedModeType.SAVINGS_GOALS,
            SpecializedModeType.TRIP_TRAVEL,
            SpecializedModeType.SPLIT_BILL,
            SpecializedModeType.RENTAL_PROPERTY
        )
        if (hasBudgetOrAlerts || activeMode.hasLedgerFeatures || hasModeSpecific) {
            item(key = "budget_defaults_group") {
                val thresholdShort = if (settings.lowBalanceThresholdPaise == 0L) "Off"
                else MoneyFormatter.formatInr(settings.lowBalanceThresholdPaise, trimZeroPaise = true)
                val summaryParts = buildList {
                    if (hasBudgetOrAlerts) add("Low $thresholdShort · Warn ${settings.budgetWarningPercent}%")
                    if (activeMode.hasLedgerFeatures) add("${settings.defaultPaymentMethod.label} · ${settings.defaultTransactionType.label}")
                    if (activeMode.enableInvestments) add(modeSettings.defaultExchange.label)
                }.joinToString(" · ")

                ExpandableSettingsCard(
                    icon = Icons.Rounded.Tune,
                    title = "Budgets, Alerts & Defaults",
                    summary = summaryParts.ifBlank { "Mode defaults" },
                    expanded = expandedSection == "defaults",
                    onToggle = { toggleSection("defaults") },
                    headerTestTag = "settings_defaults_expand_row",
                    badgeText = if (hasModeSpecific) activeMode.name else null
                ) {
                    if (hasBudgetOrAlerts) {
                        SettingsInlineGroupLabel("Budget & Low Money Alerts")
                        val thresholdText = if (settings.lowBalanceThresholdPaise == 0L) "Off (₹0)"
                        else MoneyFormatter.formatInr(settings.lowBalanceThresholdPaise, trimZeroPaise = true)
                        SettingsRow(
                            icon = Icons.Rounded.WarningAmber,
                            title = "Low Money Threshold",
                            subtitle = "Alert at $thresholdText remaining or below",
                            onClick = { showLowBalanceDialog = true },
                            testTag = "settings_low_balance_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Budget Warning Threshold",
                            subtitle = "Amber warning at ${settings.budgetWarningPercent}% used",
                            onClick = { showBudgetAlertPctDialog = true },
                            testTag = "settings_budget_warning_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "Low & Over-Budget Indicators",
                            subtitle = "Show warnings on Home, widget & add screen",
                            checked = settings.warnOnInsufficientBalance,
                            onCheckedChange = onWarnInsufficientToggle,
                            testTag = "settings_warn_insufficient_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            icon = Icons.Rounded.Block,
                            title = "Block Expenses Over Budget",
                            subtitle = "Prevent saving expenses over remaining budget",
                            checked = settings.blockInsufficientBalance,
                            onCheckedChange = onBlockInsufficientToggle,
                            testTag = "settings_block_insufficient_switch"
                        )
                    }

                    if (activeMode.hasLedgerFeatures) {
                        if (hasBudgetOrAlerts) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        SettingsInlineGroupLabel("Transaction Defaults")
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
                            subtitle = "Ask before deleting records",
                            checked = settings.confirmBeforeDelete,
                            onCheckedChange = onConfirmBeforeDeleteToggle,
                            testTag = "settings_confirm_delete_switch"
                        )
                    }

                    if (activeMode.enableInvestments) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsInlineGroupLabel("Stock Market & Portfolio")
                        SettingsRow(
                            icon = Icons.Rounded.ShowChart,
                            title = "Default Exchange / Asset",
                            subtitle = modeSettings.defaultExchange.label,
                            onClick = { showStockExchangeDialog = true },
                            testTag = "settings_stock_exchange_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.Rounded.Percent,
                            title = "Default Brokerage & Charges",
                            subtitle = "${String.format(Locale.ENGLISH, "%.2f", modeSettings.defaultBrokeragePercent)}% per trade",
                            onClick = { showStockBrokerageDialog = true },
                            testTag = "settings_stock_brokerage_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.Rounded.WarningAmber,
                            title = "Stop-Loss Warning Alert",
                            subtitle = "Highlight holdings down -${modeSettings.stopLossWarningPercent.toInt()}% or more",
                            onClick = { showStockStopLossDialog = true },
                            testTag = "settings_stock_stoploss_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRow(
                            icon = Icons.Rounded.AutoGraph,
                            title = "Target Annual Return Goal",
                            subtitle = "${modeSettings.targetAnnualReturnPercent.toInt()}% annual ROI goal",
                            onClick = { showStockTargetReturnDialog = true },
                            testTag = "settings_stock_target_return_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "Include Unrealized P&L",
                            subtitle = "Combine live CMP gain/loss with realized exits",
                            checked = modeSettings.showUnrealizedInTotals,
                            onCheckedChange = onStockShowUnrealizedChange,
                            testTag = "settings_stock_unrealized_switch"
                        )
                    }

                    when (activeMode.specializedType) {
                        SpecializedModeType.LOAN_TRACKER -> {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInlineGroupLabel("Loan & EMI Defaults")
                            SettingsRow(
                                icon = Icons.Rounded.Percent,
                                title = "Default Rate & Tenure",
                                subtitle = "${String.format(Locale.ENGLISH, "%.2f", modeSettings.defaultInterestRatePercent)}% p.a. · ${modeSettings.defaultLoanTenureMonths} months",
                                onClick = { showLoanDefaultsDialog = true },
                                testTag = "settings_loan_defaults_row"
                            )
                        }
                        SpecializedModeType.BUSINESS -> {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInlineGroupLabel("Business & GST")
                            SettingsRow(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "Business / Shop Name",
                                subtitle = modeSettings.businessName.ifBlank { "Tap to set display name" },
                                onClick = { showBusinessNameDialog = true },
                                testTag = "settings_business_name_row"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsToggleRow(
                                icon = Icons.Rounded.Percent,
                                title = "Enable GST Calculations",
                                subtitle = "Show GST slab picker & tax breakdown",
                                checked = modeSettings.gstEnabled,
                                onCheckedChange = { onBusinessSettingsChange(null, it, null, null) },
                                testTag = "settings_gst_enabled_toggle"
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsToggleRow(
                                icon = Icons.Rounded.SwapVert,
                                title = "Default Inter-State (IGST)",
                                subtitle = "Use IGST instead of CGST + SGST",
                                checked = modeSettings.gstInterState,
                                onCheckedChange = { onBusinessSettingsChange(null, null, it, null) },
                                testTag = "settings_gst_interstate_toggle"
                            )
                        }
                        SpecializedModeType.SAVINGS_GOALS -> {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInlineGroupLabel("Savings Goals")
                            SettingsRow(
                                icon = Icons.Rounded.AutoGraph,
                                title = "Default Expected Return %",
                                subtitle = "${String.format(Locale.ENGLISH, "%.1f", modeSettings.defaultExpectedReturnPercent)}% p.a. for SIP projection",
                                onClick = { showSavingsReturnDialog = true },
                                testTag = "settings_savings_return_row"
                            )
                        }
                        SpecializedModeType.TRIP_TRAVEL -> {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInlineGroupLabel("Trip & FX Settings")
                            SettingsRow(
                                icon = Icons.Rounded.Payments,
                                title = "Budget, Currency & FX Rate",
                                subtitle = "${MoneyFormatter.formatInr(modeSettings.tripBudgetPaise, trimZeroPaise = true)} · 1 ${modeSettings.tripCurrencyCode} = ₹${modeSettings.tripExchangeRate}",
                                onClick = { showTripSettingsDialog = true },
                                testTag = "settings_trip_defaults_row"
                            )
                        }
                        SpecializedModeType.SPLIT_BILL -> {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInlineGroupLabel("Split Bill Group")
                            SettingsRow(
                                icon = Icons.Rounded.Tune,
                                title = "Default Group Members",
                                subtitle = modeSettings.splitDefaultMembers,
                                onClick = { showSplitMembersDialog = true },
                                testTag = "settings_split_members_row"
                            )
                        }
                        SpecializedModeType.RENTAL_PROPERTY -> {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInlineGroupLabel("Rental ROI Targets")
                            SettingsRow(
                                icon = Icons.Rounded.AutoGraph,
                                title = "Target Cap Rate & CoC ROI",
                                subtitle = "Cap ${modeSettings.targetCapRatePercent}% · CoC ${modeSettings.targetCashOnCashPercent}%",
                                onClick = { showRentalTargetsDialog = true },
                                testTag = "settings_rental_targets_row"
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Combined Calendar, Widget & Security Card
        item(key = "preferences_security_group") {
            SettingsSectionCard(title = "Calendar, Widget & Security") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsQuickTile(
                        icon = Icons.Rounded.DateRange,
                        title = "Date Format",
                        subtitle = settings.dateFormat.example,
                        onClick = { showDateFormatDialog = true },
                        testTag = "settings_date_format_row",
                        modifier = Modifier.weight(1f)
                    )
                    SettingsQuickTile(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Week Starts",
                        subtitle = settings.firstDayOfWeek.label,
                        onClick = { showFirstDayDialog = true },
                        testTag = "settings_first_day_row",
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                // Add Home Screen Widget — blurred when already placed on Home
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val currentlyPinned = SpendWiseWidgetUpdater.isWidgetPinned(context)
                            isWidgetOnHome = currentlyPinned
                            if (currentlyPinned) {
                                onShowMessage("Widget is already set on your home screen")
                            } else {
                                val pinned = SpendWiseWidgetUpdater.requestPinWidget(context)
                                if (!pinned) {
                                    onShowMessage("Long-press your home screen and select Widgets → SpendWise")
                                }
                            }
                        }
                        .testTag("settings_pin_widget_row")
                ) {
                    val blurredModifier = if (isWidgetOnHome) {
                        val base = Modifier.alpha(0.50f)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) base.blur(1.4.dp) else base
                    } else Modifier
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(blurredModifier)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = semantic.iconAccent)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Home Screen Widget", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (isWidgetOnHome) "Active on your home screen" else "Pin themed summary widget",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isWidgetOnHome) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (isWidgetOnHome) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 14.dp)
                                .testTag("settings_widget_already_set_badge")
                        ) {
                            Text(
                                text = "Already on Home",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsToggleRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "App Lock",
                    subtitle = if (canUseBiometricLock) "Fingerprint, face, or device PIN" else "Set up a screen lock in Android Settings first",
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

        // Combined Backup, Export, Maintenance & About
        item(key = "data_group") {
            val lastBackup = settings.lastBackupTimestampMillis
            val lastBackupLabel = if (lastBackup == null) {
                "Last backup: Never"
            } else {
                val days = ChronoUnit.DAYS.between(DateUtils.toLocalDate(lastBackup), LocalDate.now()).coerceAtLeast(0L)
                val age = if (days == 0L) "today" else "$days day${if (days == 1L) "" else "s"} ago"
                "Last backup: ${DateUtils.formatDate(lastBackup, settings.dateFormat)} ($age)"
            }
            SettingsSectionCard(title = "Backup, Export & Data") {
                Text(
                    text = lastBackupLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsQuickTile(
                        icon = Icons.Rounded.Backup,
                        title = "Backup JSON",
                        subtitle = if (isViewingOtherMonth) "${DateUtils.formatMonthYear(activeMonth)} only" else "All data & settings",
                        onClick = { startBackupFlow() },
                        testTag = "settings_full_backup_row",
                        modifier = Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                    SettingsQuickTile(
                        icon = Icons.Rounded.Restore,
                        title = "Restore",
                        subtitle = "Import JSON file",
                        onClick = { restoreOpenLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        testTag = "settings_restore_backup_row",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (activeMode.hasLedgerFeatures) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsQuickTile(
                            icon = Icons.Rounded.FileDownload,
                            title = "Export CSV",
                            subtitle = "Excel / Sheets",
                            onClick = { showCsvRangeDialog = true },
                            testTag = "settings_export_csv_row",
                            modifier = Modifier.weight(1f)
                        )
                        SettingsQuickTile(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "PDF Bill",
                            subtitle = "Statement report",
                            onClick = { showPdfBillDialog = true },
                            testTag = "settings_export_pdf_row",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                val retentionSummary = if (settings.dataRetentionMonths <= 0) "Keep Forever" else "Last ${settings.dataRetentionMonths} months"
                SettingsRow(
                    icon = Icons.Rounded.FolderZip,
                    title = "Monthly Archives & Retention",
                    subtitle = "$retentionSummary · $monthlyArchiveCount archive${if (monthlyArchiveCount == 1) "" else "s"}",
                    onClick = onOpenMonthlyArchives,
                    testTag = "settings_monthly_archives_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "Reset Settings to Defaults",
                    subtitle = "Keeps all transactions intact",
                    onClick = { showResetSettingsConfirm = true },
                    testTag = "settings_reset_prefs_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Delete All Data",
                    subtitle = "Permanently wipe all records",
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { deleteAllStep = 1 },
                    testTag = "settings_delete_all_row"
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = "About SpendWise",
                    subtitle = "Version, privacy & database summary",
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

    // Icon Color Picker Dialog
    if (showIconColorDialog) {
        IconColorThemeDialog(
            selected = settings.iconColorTheme,
            isDarkTheme = isDarkPreview,
            onSelect = { iconTheme ->
                onIconColorThemeChange(iconTheme)
                showIconColorDialog = false
            },
            onDismiss = { showIconColorDialog = false }
        )
    }

    // Font Style Picker Dialog
    if (showFontStyleDialog) {
        FontStylePickerDialog(
            selected = settings.fontStyle,
            onSelect = { style ->
                onFontStyleChange(style)
                showFontStyleDialog = false
            },
            onDismiss = { showFontStyleDialog = false }
        )
    }

    // Font Size Picker Dialog
    if (showFontSizeDialog) {
        FontSizePickerDialog(
            selected = settings.fontSize,
            onSelect = { size ->
                onFontSizeChange(size)
                showFontSizeDialog = false
            },
            onDismiss = { showFontSizeDialog = false }
        )
    }

    // Icon Pack Picker Dialog
    if (showIconPackDialog) {
        IconPackPickerDialog(
            selected = settings.iconPack,
            onSelect = { pack ->
                onIconPackChange(pack)
                showIconPackDialog = false
            },
            onDismiss = { showIconPackDialog = false }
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
                    val sent = DailyReminderScheduler.postReminderNotification(
                        context,
                        isTest = true,
                        soundEnabled = settings.notificationSoundEnabled,
                        customSoundUri = settings.customNotificationSoundUri
                    )
                    onShowMessage(
                        if (sent) "Test reminder notification sent"
                        else "Could not post notification — check Android notification settings"
                    )
                }
            },
            onDismiss = { showReminderScheduleDialog = false }
        )
    }

    // Custom Sound Picker Dialog (Expense / Income / Notification)
    activeSoundPickerSlot?.let { slot ->
        val currentUri = when (slot) {
            CustomSoundSlot.EXPENSE -> settings.customExpenseSoundUri
            CustomSoundSlot.INCOME -> settings.customIncomeSoundUri
            CustomSoundSlot.NOTIFICATION -> settings.customNotificationSoundUri
        }
        CustomSoundPickerDialog(
            slot = slot,
            currentUri = currentUri,
            onSelectUri = { uri ->
                when (slot) {
                    CustomSoundSlot.EXPENSE -> onCustomExpenseSoundChange(uri)
                    CustomSoundSlot.INCOME -> onCustomIncomeSoundChange(uri)
                    CustomSoundSlot.NOTIFICATION -> onCustomNotificationSoundChange(uri)
                }
            },
            onPreview = { uri ->
                soundPlayer?.playPreview(slot.effect, uri)
            },
            onDismiss = { activeSoundPickerSlot = null }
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
        val dynamicOptions = remember(paymentMethods) {
            if (paymentMethods.isEmpty()) {
                listOf(PaymentMethod.UPI, PaymentMethod.CASH)
            } else {
                paymentMethods.map { it.baseMethod }.distinct()
            }
        }
        val labelLookup = remember(paymentMethods) {
            paymentMethods.associate { it.baseMethod to it.name }
        }
        SingleChoiceSettingsDialog(
            title = "Default Payment Method",
            options = dynamicOptions,
            selected = settings.defaultPaymentMethod,
            labelOf = { labelLookup[it] ?: it.label },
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
                        text = "Show a Low Money indicator whenever your remaining monthly budget is at or below this amount. Set ₹0 to disable low-money alerts.",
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

    // Stock Default Exchange Dialog
    if (showStockExchangeDialog) {
        SingleChoiceSettingsDialog(
            title = "Default Stock Exchange",
            options = StockExchange.entries,
            selected = modeSettings.defaultExchange,
            labelOf = { it.label },
            onSelect = {
                onStockDefaultExchangeChange(it)
                showStockExchangeDialog = false
            },
            onDismiss = { showStockExchangeDialog = false }
        )
    }

    // Stock Default Brokerage % Dialog
    if (showStockBrokerageDialog) {
        val options = listOf(0.0, 0.03, 0.05, 0.10, 0.25, 0.50)
        SingleChoiceSettingsDialog(
            title = "Default Brokerage & Charges",
            options = options,
            selected = options.minByOrNull { kotlin.math.abs(it - modeSettings.defaultBrokeragePercent) } ?: 0.05,
            labelOf = { "${String.format(Locale.ENGLISH, "%.2f", it)}% per trade" },
            onSelect = {
                onStockBrokerageChange(it)
                showStockBrokerageDialog = false
            },
            onDismiss = { showStockBrokerageDialog = false }
        )
    }

    // Stock Target Annual Return % Dialog
    if (showStockTargetReturnDialog) {
        val options = listOf(8.0, 10.0, 12.0, 15.0, 18.0, 20.0, 25.0, 30.0)
        SingleChoiceSettingsDialog(
            title = "Target Annual Return Goal",
            options = options,
            selected = options.minByOrNull { kotlin.math.abs(it - modeSettings.targetAnnualReturnPercent) } ?: 12.0,
            labelOf = { "${it.toInt()}% annual ROI" },
            onSelect = {
                onStockTargetReturnChange(it)
                showStockTargetReturnDialog = false
            },
            onDismiss = { showStockTargetReturnDialog = false }
        )
    }

    // Stock Stop-Loss Warning % Dialog
    if (showStockStopLossDialog) {
        val options = listOf(5.0, 8.0, 10.0, 12.0, 15.0, 20.0, 25.0, 30.0)
        SingleChoiceSettingsDialog(
            title = "Stop-Loss Warning Threshold",
            options = options,
            selected = options.minByOrNull { kotlin.math.abs(it - modeSettings.stopLossWarningPercent) } ?: 10.0,
            labelOf = { "Alert when down -${it.toInt()}% or more" },
            onSelect = {
                onStockStopLossChange(it)
                showStockStopLossDialog = false
            },
            onDismiss = { showStockStopLossDialog = false }
        )
    }

    if (showLoanDefaultsDialog) {
        var rateText by remember { mutableStateOf(String.format(Locale.ENGLISH, "%.2f", modeSettings.defaultInterestRatePercent)) }
        var tenureText by remember { mutableStateOf(modeSettings.defaultLoanTenureMonths.toString()) }
        AlertDialog(
            onDismissRequest = { showLoanDefaultsDialog = false },
            title = { Text("Default Loan Rate & Tenure") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Annual Interest Rate (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tenureText,
                        onValueChange = { tenureText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Default Tenure (months)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val rate = rateText.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: modeSettings.defaultInterestRatePercent
                    val tenure = tenureText.toIntOrNull()?.coerceIn(1, 600) ?: modeSettings.defaultLoanTenureMonths
                    onLoanDefaultsChange(rate, tenure)
                    showLoanDefaultsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showLoanDefaultsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBusinessNameDialog) {
        var nameText by remember { mutableStateOf(modeSettings.businessName) }
        var gstText by remember { mutableStateOf(modeSettings.defaultGstRatePercent.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showBusinessNameDialog = false },
            title = { Text("Business / Shop Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it },
                        label = { Text("Business / Shop Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gstText,
                        onValueChange = { gstText = it },
                        label = { Text("Default GST Slab (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val gst = gstText.toDoubleOrNull()?.coerceIn(0.0, 28.0) ?: modeSettings.defaultGstRatePercent
                    onBusinessSettingsChange(nameText.trim(), null, null, gst)
                    showBusinessNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showBusinessNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSavingsReturnDialog) {
        var returnText by remember { mutableStateOf(String.format(Locale.ENGLISH, "%.1f", modeSettings.defaultExpectedReturnPercent)) }
        AlertDialog(
            onDismissRequest = { showSavingsReturnDialog = false },
            title = { Text("Expected Annual Return (%)") },
            text = {
                OutlinedTextField(
                    value = returnText,
                    onValueChange = { returnText = it },
                    label = { Text("Annual Return (% p.a.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val pct = returnText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: modeSettings.defaultExpectedReturnPercent
                    onSavingsReturnChange(pct)
                    showSavingsReturnDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSavingsReturnDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showTripSettingsDialog) {
        var budgetText by remember { mutableStateOf(MoneyFormatter.paiseToEditableString(modeSettings.tripBudgetPaise)) }
        var currencyText by remember { mutableStateOf(modeSettings.tripCurrencyCode) }
        var fxText by remember { mutableStateOf(modeSettings.tripExchangeRate.toString()) }
        AlertDialog(
            onDismissRequest = { showTripSettingsDialog = false },
            title = { Text("Trip Budget & FX Rate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it },
                        label = { Text("Total Trip Budget (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = currencyText,
                        onValueChange = { currencyText = it.uppercase().take(6) },
                        label = { Text("Foreign Currency Code (e.g. USD, EUR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fxText,
                        onValueChange = { fxText = it },
                        label = { Text("1 Foreign Unit in ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val budgetPaise = MoneyFormatter.parseRupeeInputToPaise(budgetText) ?: modeSettings.tripBudgetPaise
                    val fx = fxText.toDoubleOrNull()?.coerceIn(0.001, 10000.0) ?: modeSettings.tripExchangeRate
                    val code = currencyText.trim().ifBlank { "INR" }.uppercase()
                    onTripSettingsChange(code, fx, budgetPaise)
                    showTripSettingsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTripSettingsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSplitMembersDialog) {
        var membersText by remember { mutableStateOf(modeSettings.splitDefaultMembers) }
        AlertDialog(
            onDismissRequest = { showSplitMembersDialog = false },
            title = { Text("Default Group Members") },
            text = {
                OutlinedTextField(
                    value = membersText,
                    onValueChange = { membersText = it },
                    label = { Text("Names (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleaned = membersText.split(",").map { it.trim() }.filter { it.isNotBlank() }.joinToString(",")
                        .ifBlank { "You,Friend 1,Friend 2" }
                    onSplitMembersChange(cleaned)
                    showSplitMembersDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSplitMembersDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRentalTargetsDialog) {
        var capText by remember { mutableStateOf(modeSettings.targetCapRatePercent.toString()) }
        var cocText by remember { mutableStateOf(modeSettings.targetCashOnCashPercent.toString()) }
        AlertDialog(
            onDismissRequest = { showRentalTargetsDialog = false },
            title = { Text("Target Rental ROI Metrics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = capText,
                        onValueChange = { capText = it },
                        label = { Text("Target Cap Rate (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cocText,
                        onValueChange = { cocText = it },
                        label = { Text("Target Cash-on-Cash ROI (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cap = capText.toDoubleOrNull()?.coerceIn(0.5, 50.0) ?: modeSettings.targetCapRatePercent
                    val coc = cocText.toDoubleOrNull()?.coerceIn(0.5, 100.0) ?: modeSettings.targetCashOnCashPercent
                    onRentalTargetsChange(cap, coc)
                    showRentalTargetsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRentalTargetsDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Reset Settings Confirmation
    if (showResetSettingsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSettingsConfirm = false },
            title = { Text("Reset settings & restore defaults?") },
            text = { Text("Your theme, font, icon pack, alerts, and preferences will reset to defaults. Any deleted or disabled default categories, UPI/Cash payment methods, and default banks (ICICI, BoB, SBI) will also be restored. All your transactions stay completely untouched.") },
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

    if (showMonthBackupWarning) {
        val selectedLabel = DateUtils.formatMonthYear(activeMonth)
        val currentLabel = DateUtils.formatMonthYear(currentMonth)
        AlertDialog(
            onDismissRequest = { showMonthBackupWarning = false },
            title = { Text("Backup $selectedLabel Only?") },
            text = {
                Text(
                    "Your global month filter on Home is currently set to $selectedLabel, not the current month ($currentLabel).\n\n" +
                        "This backup file will include only $selectedLabel records — not other months.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMonthBackupWarning = false
                        pendingBackupTargetMonth = activeMonth
                        val mm = activeMonth.monthValue.toString().padStart(2, '0')
                        backupCreateLauncher.launch("spendwise_backup_${activeMonth.year}_$mm.json")
                    },
                    modifier = Modifier.testTag("confirm_month_backup_button")
                ) {
                    Text("Backup $selectedLabel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMonthBackupWarning = false }) { Text("Cancel") }
            }
        )
    }

    // Restore Confirmation Dialog
    pendingRestoreData?.let { data ->
        val trashCount = data.transactions.count { it.isDeleted }
        val lines = buildList {
            data.backupMonth?.let { monthKey ->
                val formatted = runCatching { DateUtils.formatMonthYear(YearMonth.parse(monthKey)) }.getOrDefault(monthKey)
                add("• Month backup: $formatted")
            }
            val txLabel = if (trashCount > 0) "${data.transactions.size} transactions ($trashCount in Trash)" else "${data.transactions.size} transactions"
            add("• $txLabel")
            add("• ${data.categories.size} categories & ${data.budgets.size} budgets")
            if (data.isFullSchemaBackup) {
                add("• ${data.banks.size} banks & ${data.paymentMethods.size} payment methods")
                add("• ${data.appModes.size} workspace mode${if (data.appModes.size == 1) "" else "s"} & all settings")
                if (data.stockEntries.isNotEmpty()) add("• ${data.stockEntries.size} investment entries")
                if (data.loans.isNotEmpty()) add("• ${data.loans.size} loans & ${data.loanPayments.size} payments")
                if (data.businessEntries.isNotEmpty()) add("• ${data.businessEntries.size} business entries")
                if (data.modeRecords.isNotEmpty()) add("• ${data.modeRecords.size} mode records")
            }
            add("• Created on ${DateUtils.formatDate(data.exportedAtMillis, settings.dateFormat)}")
        }
        val warningText = if (data.isFullSchemaBackup) {
            "Restoring this backup will permanently replace all current data, banks, payment methods, modes, and settings on this phone."
        } else {
            "This is an older format backup. Restoring will replace your transactions, categories, budgets, and settings while keeping existing banks, payment methods, and custom modes."
        }
        AlertDialog(
            onDismissRequest = { pendingRestoreData = null },
            title = { Text("Replace existing data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = warningText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Backup contains:\n${lines.joinToString("\n")}",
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
    iconTint: Color = SpendWiseThemeExtras.colors.iconAccent,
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
        Icon(imageVector = icon, contentDescription = null, tint = SpendWiseThemeExtras.colors.iconAccent)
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

@Composable
private fun ActionSoundTestPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Test $label sound",
                tint = semantic.iconAccent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
