package com.example.data.export

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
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
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class BackupSettingsDto(
    val themeMode: String,
    val dateFormat: String,
    val firstDayOfWeek: String,
    val biometricLockEnabled: Boolean = false,
    val initialBalancePaise: Long = 0L,
    val lowBalanceThresholdPaise: Long = AppSettings.DEFAULT_LOW_BALANCE_THRESHOLD_PAISE,
    val budgetWarningPercent: Int = AppSettings.DEFAULT_BUDGET_WARNING_PERCENT,
    val warnOnInsufficientBalance: Boolean = true,
    val blockInsufficientBalance: Boolean = false,
    val defaultPaymentMethod: String = PaymentMethod.UPI.name,
    val defaultTransactionType: String = TransactionType.EXPENSE.name,
    val showDecimals: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val themePalette: String = ThemePalette.EMERALD.name,
    val textColorTheme: String = TextColorTheme.DEFAULT.name,
    val iconColorTheme: String = IconColorTheme.THEME_MATCHED.name,
    val fontStyle: String = FontStyleOption.DEFAULT.name,
    val fontSize: String = FontSizeOption.NORMAL.name,
    val iconPack: String = IconPackOption.ROUNDED.name,
    val dataRetentionMonths: Int = 0,
    val autoArchiveEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderCount: Int = 1,
    val dailyReminderTimes: List<String> = AppSettings.DEFAULT_REMINDER_TIMES,
    val transactionSoundsEnabled: Boolean = true,
    val actionSoundsEnabled: Boolean = true,
    val notificationSoundEnabled: Boolean = true,
    val customExpenseSoundUri: String? = null,
    val customIncomeSoundUri: String? = null,
    val customNotificationSoundUri: String? = null
)

@JsonClass(generateAdapter = true)
data class BackupCategoryDto(
    val id: Long,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorArgb: Long,
    val isDefault: Boolean,
    val sortOrder: Int
)

@JsonClass(generateAdapter = true)
data class BackupTransactionDto(
    val id: Long,
    val type: String,
    val amountPaise: Long,
    val categoryId: Long,
    val description: String,
    val timestampMillis: Long,
    val paymentMethod: String,
    val notes: String,
    val tags: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val title: String = ""
)

@JsonClass(generateAdapter = true)
data class BackupBudgetDto(
    val id: Long,
    val year: Int,
    val month: Int,
    val categoryId: Long,
    val limitPaise: Long
)

@JsonClass(generateAdapter = true)
data class SpendWiseBackupPayload(
    val appName: String = "SpendWise",
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val settings: BackupSettingsDto,
    val categories: List<BackupCategoryDto>,
    val transactions: List<BackupTransactionDto>,
    val budgets: List<BackupBudgetDto>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class ValidatedBackupData(
    val exportedAtMillis: Long,
    val settings: AppSettings,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>
)

sealed interface BackupParseResult {
    data class Valid(val data: ValidatedBackupData) : BackupParseResult
    data class Invalid(val reason: String) : BackupParseResult
}

object BackupManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(SpendWiseBackupPayload::class.java).indent("  ")

    fun exportToJson(
        settings: AppSettings,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val payload = SpendWiseBackupPayload(
            appName = "SpendWise",
            schemaVersion = SpendWiseBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = exportedAtMillis,
            settings = BackupSettingsDto(
                themeMode = settings.themeMode.name,
                dateFormat = settings.dateFormat.name,
                firstDayOfWeek = settings.firstDayOfWeek.name,
                biometricLockEnabled = settings.biometricLockEnabled,
                initialBalancePaise = 0L,
                lowBalanceThresholdPaise = settings.lowBalanceThresholdPaise,
                budgetWarningPercent = settings.budgetWarningPercent,
                warnOnInsufficientBalance = settings.warnOnInsufficientBalance,
                blockInsufficientBalance = settings.blockInsufficientBalance,
                defaultPaymentMethod = settings.defaultPaymentMethod.name,
                defaultTransactionType = settings.defaultTransactionType.name,
                showDecimals = settings.showDecimals,
                confirmBeforeDelete = settings.confirmBeforeDelete,
                themePalette = settings.themePalette.name,
                textColorTheme = settings.textColorTheme.name,
                iconColorTheme = settings.iconColorTheme.name,
                fontStyle = settings.fontStyle.name,
                fontSize = settings.fontSize.name,
                iconPack = settings.iconPack.name,
                dataRetentionMonths = settings.dataRetentionMonths,
                autoArchiveEnabled = settings.autoArchiveEnabled,
                dailyReminderEnabled = settings.dailyReminderEnabled,
                dailyReminderCount = settings.dailyReminderCount,
                dailyReminderTimes = settings.dailyReminderTimes,
                transactionSoundsEnabled = settings.transactionSoundsEnabled,
                actionSoundsEnabled = settings.actionSoundsEnabled,
                notificationSoundEnabled = settings.notificationSoundEnabled,
                customExpenseSoundUri = settings.customExpenseSoundUri,
                customIncomeSoundUri = settings.customIncomeSoundUri,
                customNotificationSoundUri = settings.customNotificationSoundUri
            ),
            categories = categories.map {
                BackupCategoryDto(
                    id = it.id,
                    name = it.name,
                    type = it.type.name,
                    iconKey = it.iconKey,
                    colorArgb = it.colorArgb,
                    isDefault = it.isDefault,
                    sortOrder = it.sortOrder
                )
            },
            transactions = transactions.map {
                BackupTransactionDto(
                    id = it.id,
                    type = it.type.name,
                    amountPaise = it.amountPaise,
                    categoryId = it.categoryId,
                    description = it.description,
                    timestampMillis = it.timestampMillis,
                    paymentMethod = it.paymentMethod.name,
                    notes = it.notes,
                    tags = it.tags,
                    createdAtMillis = it.createdAtMillis,
                    updatedAtMillis = it.updatedAtMillis,
                    title = it.title
                )
            },
            budgets = budgets.map {
                BackupBudgetDto(
                    id = it.id,
                    year = it.year,
                    month = it.month,
                    categoryId = it.categoryId,
                    limitPaise = it.limitPaise
                )
            }
        )
        return adapter.toJson(payload)
    }

    fun parseAndValidate(json: String): BackupParseResult {
        if (json.isBlank()) {
            return BackupParseResult.Invalid("Backup file is empty.")
        }

        val payload = try {
            adapter.fromJson(json)
        } catch (e: Exception) {
            return BackupParseResult.Invalid("Invalid backup file format. Please select a valid SpendWise JSON backup.")
        } ?: return BackupParseResult.Invalid("Could not read backup file.")

        if (payload.appName != "SpendWise") {
            return BackupParseResult.Invalid("This file is not a SpendWise backup.")
        }
        if (payload.schemaVersion != SpendWiseBackupPayload.CURRENT_SCHEMA_VERSION) {
            return BackupParseResult.Invalid("Unsupported backup version (${payload.schemaVersion}).")
        }
        if (payload.categories.isEmpty()) {
            return BackupParseResult.Invalid("Backup contains no categories and cannot be restored.")
        }

        val themeMode = runCatching { ThemeMode.valueOf(payload.settings.themeMode) }.getOrNull()
            ?: return BackupParseResult.Invalid("Invalid theme setting in backup.")
        val dateFormat = runCatching { DateFormatOption.valueOf(payload.settings.dateFormat) }.getOrNull()
            ?: return BackupParseResult.Invalid("Invalid date format setting in backup.")
        val firstDayOfWeek = runCatching { FirstDayOfWeekOption.valueOf(payload.settings.firstDayOfWeek) }.getOrNull()
            ?: return BackupParseResult.Invalid("Invalid first day of week setting in backup.")

        val categoryIds = mutableSetOf<Long>()
        val categories = mutableListOf<CategoryEntity>()
        for (cat in payload.categories) {
            if (cat.id <= 0L) {
                return BackupParseResult.Invalid("Backup contains a category with an invalid ID.")
            }
            if (!categoryIds.add(cat.id)) {
                return BackupParseResult.Invalid("Backup contains duplicate category IDs.")
            }
            if (cat.name.isBlank() || cat.name.length > ValidationUtils.MAX_CATEGORY_NAME_LENGTH) {
                return BackupParseResult.Invalid("Backup contains an invalid category name.")
            }
            val type = runCatching { TransactionType.valueOf(cat.type) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid category type.")
            categories.add(
                CategoryEntity(
                    id = cat.id,
                    name = cat.name.trim(),
                    type = type,
                    iconKey = cat.iconKey.ifBlank { "category" },
                    colorArgb = cat.colorArgb,
                    isDefault = cat.isDefault,
                    sortOrder = cat.sortOrder
                )
            )
        }

        val transactions = mutableListOf<TransactionEntity>()
        val txIds = mutableSetOf<Long>()
        for (tx in payload.transactions) {
            if (tx.id <= 0L || !txIds.add(tx.id)) {
                return BackupParseResult.Invalid("Backup contains duplicate or invalid transaction IDs.")
            }
            val type = runCatching { TransactionType.valueOf(tx.type) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid transaction type.")
            val method = runCatching { PaymentMethod.valueOf(tx.paymentMethod) }.getOrNull()
                ?: return BackupParseResult.Invalid("Backup contains an invalid payment method.")
            if (tx.amountPaise <= 0L || tx.amountPaise > MoneyFormatter.MAX_AMOUNT_PAISE) {
                return BackupParseResult.Invalid("Backup contains a transaction with an out-of-range amount.")
            }
            if (tx.categoryId !in categoryIds) {
                return BackupParseResult.Invalid("Backup contains a transaction referencing a missing category.")
            }
            if (tx.title.length > ValidationUtils.MAX_TITLE_LENGTH) {
                return BackupParseResult.Invalid("Backup contains a transaction title exceeding ${ValidationUtils.MAX_TITLE_LENGTH} characters.")
            }
            if (tx.description.length > ValidationUtils.MAX_DESCRIPTION_LENGTH) {
                return BackupParseResult.Invalid("Backup contains a transaction description exceeding 200 characters.")
            }
            if (tx.notes.length > ValidationUtils.MAX_NOTES_LENGTH) {
                return BackupParseResult.Invalid("Backup contains transaction notes exceeding 1000 characters.")
            }
            transactions.add(
                TransactionEntity(
                    id = tx.id,
                    type = type,
                    amountPaise = tx.amountPaise,
                    categoryId = tx.categoryId,
                    description = tx.description,
                    timestampMillis = tx.timestampMillis,
                    paymentMethod = method,
                    notes = tx.notes,
                    tags = tx.tags,
                    createdAtMillis = tx.createdAtMillis,
                    updatedAtMillis = tx.updatedAtMillis,
                    title = tx.title
                )
            )
        }

        val budgets = mutableListOf<BudgetEntity>()
        val budgetKeys = mutableSetOf<Triple<Int, Int, Long>>()
        for (b in payload.budgets) {
            if (b.year !in 2000..2100 || b.month !in 1..12) {
                return BackupParseResult.Invalid("Backup contains a budget with an invalid month/year.")
            }
            if (b.limitPaise <= 0L || b.limitPaise > MoneyFormatter.MAX_AMOUNT_PAISE) {
                return BackupParseResult.Invalid("Backup contains a budget with an invalid limit.")
            }
            if (b.categoryId != BudgetEntity.OVERALL_CATEGORY_ID && b.categoryId !in categoryIds) {
                return BackupParseResult.Invalid("Backup contains a budget referencing a missing category.")
            }
            if (!budgetKeys.add(Triple(b.year, b.month, b.categoryId))) {
                return BackupParseResult.Invalid("Backup contains duplicate budgets for the same month and category.")
            }
            budgets.add(
                BudgetEntity(
                    id = b.id,
                    year = b.year,
                    month = b.month,
                    categoryId = b.categoryId,
                    limitPaise = b.limitPaise
                )
            )
        }

        val defaultMethod = runCatching { PaymentMethod.valueOf(payload.settings.defaultPaymentMethod) }
            .getOrDefault(PaymentMethod.UPI)
        val defaultType = runCatching { TransactionType.valueOf(payload.settings.defaultTransactionType) }
            .getOrDefault(TransactionType.EXPENSE)
        val palette = runCatching { ThemePalette.valueOf(payload.settings.themePalette) }
            .getOrDefault(ThemePalette.EMERALD)
        val textTheme = runCatching { TextColorTheme.valueOf(payload.settings.textColorTheme) }
            .getOrDefault(TextColorTheme.DEFAULT)
        val iconTheme = runCatching { IconColorTheme.valueOf(payload.settings.iconColorTheme) }
            .getOrDefault(IconColorTheme.THEME_MATCHED)
        val fontStyle = runCatching { FontStyleOption.valueOf(payload.settings.fontStyle) }
            .getOrDefault(FontStyleOption.DEFAULT)
        val fontSize = runCatching { FontSizeOption.valueOf(payload.settings.fontSize) }
            .getOrDefault(FontSizeOption.NORMAL)
        val iconPack = runCatching { IconPackOption.valueOf(payload.settings.iconPack) }
            .getOrDefault(IconPackOption.ROUNDED)
        val safeTimes = payload.settings.dailyReminderTimes
            .filter { it.matches(Regex("^\\d{2}:\\d{2}$")) }
            .takeIf { it.isNotEmpty() }
            ?: AppSettings.DEFAULT_REMINDER_TIMES

        return BackupParseResult.Valid(
            ValidatedBackupData(
                exportedAtMillis = payload.exportedAtMillis,
                settings = AppSettings(
                    themeMode = themeMode,
                    themePalette = palette,
                    textColorTheme = textTheme,
                    iconColorTheme = iconTheme,
                    fontStyle = fontStyle,
                    fontSize = fontSize,
                    iconPack = iconPack,
                    dateFormat = dateFormat,
                    firstDayOfWeek = firstDayOfWeek,
                    biometricLockEnabled = payload.settings.biometricLockEnabled,
                    lastBackupTimestampMillis = payload.exportedAtMillis,
                    lowBalanceThresholdPaise = payload.settings.lowBalanceThresholdPaise.coerceIn(0L, MoneyFormatter.MAX_AMOUNT_PAISE),
                    budgetWarningPercent = payload.settings.budgetWarningPercent.coerceIn(50, 95),
                    warnOnInsufficientBalance = payload.settings.warnOnInsufficientBalance,
                    blockInsufficientBalance = payload.settings.blockInsufficientBalance,
                    defaultPaymentMethod = defaultMethod,
                    defaultTransactionType = defaultType,
                    showDecimals = payload.settings.showDecimals,
                    confirmBeforeDelete = payload.settings.confirmBeforeDelete,
                    dataRetentionMonths = payload.settings.dataRetentionMonths.coerceIn(0, 120),
                    autoArchiveEnabled = payload.settings.autoArchiveEnabled,
                    dailyReminderEnabled = payload.settings.dailyReminderEnabled,
                    dailyReminderCount = payload.settings.dailyReminderCount.coerceIn(1, 4),
                    dailyReminderTimes = safeTimes,
                    transactionSoundsEnabled = payload.settings.transactionSoundsEnabled,
                    actionSoundsEnabled = payload.settings.actionSoundsEnabled,
                    notificationSoundEnabled = payload.settings.notificationSoundEnabled,
                    customExpenseSoundUri = payload.settings.customExpenseSoundUri?.takeIf { it.isNotBlank() },
                    customIncomeSoundUri = payload.settings.customIncomeSoundUri?.takeIf { it.isNotBlank() },
                    customNotificationSoundUri = payload.settings.customNotificationSoundUri?.takeIf { it.isNotBlank() }
                ),
                categories = categories,
                transactions = transactions,
                budgets = budgets
            )
        )
    }
}
