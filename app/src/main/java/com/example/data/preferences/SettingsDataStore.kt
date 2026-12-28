package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppModeIds
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.spendWiseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "spendwise_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val TEXT_COLOR_THEME = stringPreferencesKey("text_color_theme")
        val ICON_COLOR_THEME = stringPreferencesKey("icon_color_theme")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val ICON_PACK = stringPreferencesKey("icon_pack")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_enabled")
        val LAST_BACKUP_MILLIS = longPreferencesKey("last_backup_timestamp_millis")
        val LOW_BALANCE_THRESHOLD_PAISE = longPreferencesKey("low_balance_threshold_paise")
        val BUDGET_WARNING_PERCENT = intPreferencesKey("budget_warning_percent")
        val WARN_INSUFFICIENT_BALANCE = booleanPreferencesKey("warn_on_insufficient_balance")
        val BLOCK_INSUFFICIENT_BALANCE = booleanPreferencesKey("block_insufficient_balance")
        val DEFAULT_PAYMENT_METHOD = stringPreferencesKey("default_payment_method")
        val DEFAULT_TRANSACTION_TYPE = stringPreferencesKey("default_transaction_type")
        val SHOW_DECIMALS = booleanPreferencesKey("show_decimals")
        val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
        val DATA_RETENTION_MONTHS = intPreferencesKey("data_retention_months")
        val AUTO_ARCHIVE_ENABLED = booleanPreferencesKey("auto_archive_enabled")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_COUNT = intPreferencesKey("daily_reminder_count")
        val DAILY_REMINDER_TIMES = stringPreferencesKey("daily_reminder_times")
        val ACTIVE_MODE_ID = longPreferencesKey("active_mode_id")
        val STORAGE_TREE_URI = stringPreferencesKey("storage_tree_uri")
        val TRANSACTION_SOUNDS_ENABLED = booleanPreferencesKey("transaction_sounds_enabled")
        val ACTION_SOUNDS_ENABLED = booleanPreferencesKey("action_sounds_enabled")
        val NOTIFICATION_SOUND_ENABLED = booleanPreferencesKey("notification_sound_enabled")
        val CUSTOM_EXPENSE_SOUND_URI = stringPreferencesKey("custom_expense_sound_uri")
        val CUSTOM_INCOME_SOUND_URI = stringPreferencesKey("custom_income_sound_uri")
        val CUSTOM_NOTIFICATION_SOUND_URI = stringPreferencesKey("custom_notification_sound_uri")
        val HANDLED_CARRYOVER_MONTHS = stringSetPreferencesKey("handled_carryover_months")
    }

    val handledCarryoverMonthsFlow: Flow<Set<String>> = context.spendWiseDataStore.data.map { prefs ->
        prefs[Keys.HANDLED_CARRYOVER_MONTHS] ?: emptySet()
    }

    suspend fun getHandledCarryoverMonthsSnapshot(): Set<String> = handledCarryoverMonthsFlow.first()

    suspend fun setHandledCarryoverMonths(keys: Set<String>) {
        context.spendWiseDataStore.edit { prefs ->
            if (keys.isEmpty()) {
                prefs.remove(Keys.HANDLED_CARRYOVER_MONTHS)
            } else {
                prefs[Keys.HANDLED_CARRYOVER_MONTHS] = keys
            }
        }
    }

    suspend fun markCarryoverMonthHandled(modeScopedKey: String) {
        context.spendWiseDataStore.edit { prefs ->
            val current = prefs[Keys.HANDLED_CARRYOVER_MONTHS] ?: emptySet()
            prefs[Keys.HANDLED_CARRYOVER_MONTHS] = current + modeScopedKey
        }
    }

    val storageTreeUriFlow: Flow<String?> = context.spendWiseDataStore.data.map { prefs ->
        prefs[Keys.STORAGE_TREE_URI]?.takeIf { it.isNotBlank() }
    }

    suspend fun getStorageTreeUriSnapshot(): String? = storageTreeUriFlow.first()

    suspend fun setStorageTreeUri(uri: String?) {
        context.spendWiseDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(Keys.STORAGE_TREE_URI)
            } else {
                prefs[Keys.STORAGE_TREE_URI] = uri
            }
        }
    }

    val activeModeIdFlow: Flow<Long> = context.spendWiseDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_MODE_ID] ?: AppModeIds.PERSONAL
    }

    suspend fun getActiveModeIdSnapshot(): Long = activeModeIdFlow.first()

    suspend fun setActiveModeId(modeId: Long) {
        context.spendWiseDataStore.edit { it[Keys.ACTIVE_MODE_ID] = modeId }
    }

    val settingsFlow: Flow<AppSettings> = context.spendWiseDataStore.data.map { prefs ->
        val reminderCount = (prefs[Keys.DAILY_REMINDER_COUNT] ?: 1).coerceIn(1, 4)
        val parsedTimes = prefs[Keys.DAILY_REMINDER_TIMES]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.matches(Regex("^\\d{2}:\\d{2}$")) }
            ?.takeIf { it.isNotEmpty() }
            ?: AppSettings.DEFAULT_REMINDER_TIMES

        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            themePalette = prefs[Keys.THEME_PALETTE]
                ?.let { runCatching { ThemePalette.valueOf(it) }.getOrNull() }
                ?: ThemePalette.EMERALD,
            textColorTheme = prefs[Keys.TEXT_COLOR_THEME]
                ?.let { runCatching { TextColorTheme.valueOf(it) }.getOrNull() }
                ?: TextColorTheme.DEFAULT,
            iconColorTheme = prefs[Keys.ICON_COLOR_THEME]
                ?.let { runCatching { IconColorTheme.valueOf(it) }.getOrNull() }
                ?: IconColorTheme.THEME_MATCHED,
            fontStyle = prefs[Keys.FONT_STYLE]
                ?.let { runCatching { FontStyleOption.valueOf(it) }.getOrNull() }
                ?: FontStyleOption.DEFAULT,
            fontSize = prefs[Keys.FONT_SIZE]
                ?.let { runCatching { FontSizeOption.valueOf(it) }.getOrNull() }
                ?: FontSizeOption.NORMAL,
            iconPack = prefs[Keys.ICON_PACK]
                ?.let { runCatching { IconPackOption.valueOf(it) }.getOrNull() }
                ?: IconPackOption.ROUNDED,
            dateFormat = prefs[Keys.DATE_FORMAT]
                ?.let { runCatching { DateFormatOption.valueOf(it) }.getOrNull() }
                ?: DateFormatOption.DD_MM_YYYY,
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                ?.let { runCatching { FirstDayOfWeekOption.valueOf(it) }.getOrNull() }
                ?: FirstDayOfWeekOption.MONDAY,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            lastBackupTimestampMillis = prefs[Keys.LAST_BACKUP_MILLIS],
            lowBalanceThresholdPaise = prefs[Keys.LOW_BALANCE_THRESHOLD_PAISE]
                ?: AppSettings.DEFAULT_LOW_BALANCE_THRESHOLD_PAISE,
            budgetWarningPercent = (prefs[Keys.BUDGET_WARNING_PERCENT]
                ?: AppSettings.DEFAULT_BUDGET_WARNING_PERCENT).coerceIn(50, 95),
            warnOnInsufficientBalance = prefs[Keys.WARN_INSUFFICIENT_BALANCE] ?: true,
            blockInsufficientBalance = prefs[Keys.BLOCK_INSUFFICIENT_BALANCE] ?: false,
            defaultPaymentMethod = prefs[Keys.DEFAULT_PAYMENT_METHOD]
                ?.let { runCatching { PaymentMethod.valueOf(it) }.getOrNull() }
                ?: PaymentMethod.UPI,
            defaultTransactionType = prefs[Keys.DEFAULT_TRANSACTION_TYPE]
                ?.let { runCatching { TransactionType.valueOf(it) }.getOrNull() }
                ?: TransactionType.EXPENSE,
            showDecimals = prefs[Keys.SHOW_DECIMALS] ?: true,
            confirmBeforeDelete = prefs[Keys.CONFIRM_BEFORE_DELETE] ?: true,
            dataRetentionMonths = (prefs[Keys.DATA_RETENTION_MONTHS] ?: 0).coerceIn(0, 120),
            autoArchiveEnabled = prefs[Keys.AUTO_ARCHIVE_ENABLED] ?: true,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
            dailyReminderCount = reminderCount,
            dailyReminderTimes = parsedTimes,
            transactionSoundsEnabled = prefs[Keys.TRANSACTION_SOUNDS_ENABLED] ?: true,
            actionSoundsEnabled = prefs[Keys.ACTION_SOUNDS_ENABLED] ?: true,
            notificationSoundEnabled = prefs[Keys.NOTIFICATION_SOUND_ENABLED] ?: true,
            customExpenseSoundUri = prefs[Keys.CUSTOM_EXPENSE_SOUND_URI]?.takeIf { it.isNotBlank() },
            customIncomeSoundUri = prefs[Keys.CUSTOM_INCOME_SOUND_URI]?.takeIf { it.isNotBlank() },
            customNotificationSoundUri = prefs[Keys.CUSTOM_NOTIFICATION_SOUND_URI]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.spendWiseDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        context.spendWiseDataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun setTextColorTheme(theme: TextColorTheme) {
        context.spendWiseDataStore.edit { it[Keys.TEXT_COLOR_THEME] = theme.name }
    }

    suspend fun setIconColorTheme(theme: IconColorTheme) {
        context.spendWiseDataStore.edit { it[Keys.ICON_COLOR_THEME] = theme.name }
    }

    suspend fun setFontStyle(style: FontStyleOption) {
        context.spendWiseDataStore.edit { it[Keys.FONT_STYLE] = style.name }
    }

    suspend fun setFontSize(size: FontSizeOption) {
        context.spendWiseDataStore.edit { it[Keys.FONT_SIZE] = size.name }
    }

    suspend fun setIconPack(pack: IconPackOption) {
        context.spendWiseDataStore.edit { it[Keys.ICON_PACK] = pack.name }
    }

    suspend fun setDateFormat(format: DateFormatOption) {
        context.spendWiseDataStore.edit { it[Keys.DATE_FORMAT] = format.name }
    }

    suspend fun setFirstDayOfWeek(option: FirstDayOfWeekOption) {
        context.spendWiseDataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = option.name }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setLastBackupTimestamp(millis: Long) {
        context.spendWiseDataStore.edit { it[Keys.LAST_BACKUP_MILLIS] = millis }
    }

    suspend fun setLowBalanceThresholdPaise(paise: Long) {
        context.spendWiseDataStore.edit { it[Keys.LOW_BALANCE_THRESHOLD_PAISE] = paise.coerceAtLeast(0L) }
    }

    suspend fun setBudgetWarningPercent(percent: Int) {
        context.spendWiseDataStore.edit { it[Keys.BUDGET_WARNING_PERCENT] = percent.coerceIn(50, 95) }
    }

    suspend fun setWarnOnInsufficientBalance(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.WARN_INSUFFICIENT_BALANCE] = enabled }
    }

    suspend fun setBlockInsufficientBalance(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.BLOCK_INSUFFICIENT_BALANCE] = enabled }
    }

    suspend fun setDefaultPaymentMethod(method: PaymentMethod) {
        context.spendWiseDataStore.edit { it[Keys.DEFAULT_PAYMENT_METHOD] = method.name }
    }

    suspend fun setDefaultTransactionType(type: TransactionType) {
        context.spendWiseDataStore.edit { it[Keys.DEFAULT_TRANSACTION_TYPE] = type.name }
    }

    suspend fun setShowDecimals(show: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.SHOW_DECIMALS] = show }
    }

    suspend fun setConfirmBeforeDelete(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.CONFIRM_BEFORE_DELETE] = enabled }
    }

    suspend fun setDataRetentionMonths(months: Int) {
        context.spendWiseDataStore.edit { it[Keys.DATA_RETENTION_MONTHS] = months.coerceIn(0, 120) }
    }

    suspend fun setAutoArchiveEnabled(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.AUTO_ARCHIVE_ENABLED] = enabled }
    }

    suspend fun setDailyReminderConfig(enabled: Boolean, count: Int, times: List<String>) {
        val safeCount = count.coerceIn(1, 4)
        val cleanTimes = times.filter { it.matches(Regex("^\\d{2}:\\d{2}$")) }.take(safeCount)
        context.spendWiseDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_ENABLED] = enabled
            prefs[Keys.DAILY_REMINDER_COUNT] = safeCount
            prefs[Keys.DAILY_REMINDER_TIMES] = cleanTimes.joinToString(",")
        }
    }

    suspend fun setTransactionSoundsEnabled(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.TRANSACTION_SOUNDS_ENABLED] = enabled }
    }

    suspend fun setActionSoundsEnabled(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.ACTION_SOUNDS_ENABLED] = enabled }
    }

    suspend fun setNotificationSoundEnabled(enabled: Boolean) {
        context.spendWiseDataStore.edit { it[Keys.NOTIFICATION_SOUND_ENABLED] = enabled }
    }

    suspend fun setCustomExpenseSoundUri(uri: String?) {
        context.spendWiseDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_EXPENSE_SOUND_URI)
            else prefs[Keys.CUSTOM_EXPENSE_SOUND_URI] = uri
        }
    }

    suspend fun setCustomIncomeSoundUri(uri: String?) {
        context.spendWiseDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_INCOME_SOUND_URI)
            else prefs[Keys.CUSTOM_INCOME_SOUND_URI] = uri
        }
    }

    suspend fun setCustomNotificationSoundUri(uri: String?) {
        context.spendWiseDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_NOTIFICATION_SOUND_URI)
            else prefs[Keys.CUSTOM_NOTIFICATION_SOUND_URI] = uri
        }
    }

    suspend fun applyRestoredSettings(settings: AppSettings) {
        context.spendWiseDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.THEME_PALETTE] = settings.themePalette.name
            prefs[Keys.TEXT_COLOR_THEME] = settings.textColorTheme.name
            prefs[Keys.ICON_COLOR_THEME] = settings.iconColorTheme.name
            prefs[Keys.FONT_STYLE] = settings.fontStyle.name
            prefs[Keys.FONT_SIZE] = settings.fontSize.name
            prefs[Keys.ICON_PACK] = settings.iconPack.name
            prefs[Keys.DATE_FORMAT] = settings.dateFormat.name
            prefs[Keys.FIRST_DAY_OF_WEEK] = settings.firstDayOfWeek.name
            prefs[Keys.BIOMETRIC_LOCK] = settings.biometricLockEnabled
            prefs[Keys.LOW_BALANCE_THRESHOLD_PAISE] = settings.lowBalanceThresholdPaise
            prefs[Keys.BUDGET_WARNING_PERCENT] = settings.budgetWarningPercent
            prefs[Keys.WARN_INSUFFICIENT_BALANCE] = settings.warnOnInsufficientBalance
            prefs[Keys.BLOCK_INSUFFICIENT_BALANCE] = settings.blockInsufficientBalance
            prefs[Keys.DEFAULT_PAYMENT_METHOD] = settings.defaultPaymentMethod.name
            prefs[Keys.DEFAULT_TRANSACTION_TYPE] = settings.defaultTransactionType.name
            prefs[Keys.SHOW_DECIMALS] = settings.showDecimals
            prefs[Keys.CONFIRM_BEFORE_DELETE] = settings.confirmBeforeDelete
            prefs[Keys.DATA_RETENTION_MONTHS] = settings.dataRetentionMonths.coerceIn(0, 120)
            prefs[Keys.AUTO_ARCHIVE_ENABLED] = settings.autoArchiveEnabled
            prefs[Keys.DAILY_REMINDER_ENABLED] = settings.dailyReminderEnabled
            prefs[Keys.DAILY_REMINDER_COUNT] = settings.dailyReminderCount.coerceIn(1, 4)
            prefs[Keys.DAILY_REMINDER_TIMES] = settings.dailyReminderTimes.joinToString(",")
            prefs[Keys.TRANSACTION_SOUNDS_ENABLED] = settings.transactionSoundsEnabled
            prefs[Keys.ACTION_SOUNDS_ENABLED] = settings.actionSoundsEnabled
            prefs[Keys.NOTIFICATION_SOUND_ENABLED] = settings.notificationSoundEnabled
            if (settings.customExpenseSoundUri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_EXPENSE_SOUND_URI)
            else prefs[Keys.CUSTOM_EXPENSE_SOUND_URI] = settings.customExpenseSoundUri
            if (settings.customIncomeSoundUri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_INCOME_SOUND_URI)
            else prefs[Keys.CUSTOM_INCOME_SOUND_URI] = settings.customIncomeSoundUri
            if (settings.customNotificationSoundUri.isNullOrBlank()) prefs.remove(Keys.CUSTOM_NOTIFICATION_SOUND_URI)
            else prefs[Keys.CUSTOM_NOTIFICATION_SOUND_URI] = settings.customNotificationSoundUri
            if (settings.lastBackupTimestampMillis != null) {
                prefs[Keys.LAST_BACKUP_MILLIS] = settings.lastBackupTimestampMillis
            }
        }
    }

    suspend fun resetPreferencesPreserveBackupTimestamp() {
        context.spendWiseDataStore.edit { prefs ->
            val lastBackup = prefs[Keys.LAST_BACKUP_MILLIS]
            val storageUri = prefs[Keys.STORAGE_TREE_URI]
            val handledCarryover = prefs[Keys.HANDLED_CARRYOVER_MONTHS]
            prefs.clear()
            if (lastBackup != null) {
                prefs[Keys.LAST_BACKUP_MILLIS] = lastBackup
            }
            if (storageUri != null) {
                prefs[Keys.STORAGE_TREE_URI] = storageUri
            }
            if (!handledCarryover.isNullOrEmpty()) {
                prefs[Keys.HANDLED_CARRYOVER_MONTHS] = handledCarryover
            }
        }
    }

    suspend fun resetAll() {
        context.spendWiseDataStore.edit { it.clear() }
    }
}
