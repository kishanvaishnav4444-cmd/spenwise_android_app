package com.example.data.export

import com.example.data.local.entity.AppModeEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.BusinessEntryEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomPaymentMethodEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanPaymentEntity
import com.example.data.local.entity.ModeRecordEntity
import com.example.data.local.entity.StockEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserBankEntity
import com.example.domain.model.AppModeIds
import com.example.domain.model.AppSettings
import com.example.domain.model.FontSizeOption
import com.example.domain.model.FontStyleOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.IconPackOption
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.squareup.moshi.JsonClass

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
    val customNotificationSoundUri: String? = null,
    val activeModeId: Long = AppModeIds.PERSONAL,
    val handledCarryoverMonths: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupCategoryDto(
    val id: Long,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorArgb: Long,
    val isDefault: Boolean,
    val sortOrder: Int,
    val modeId: Long = 0L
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
    val title: String = "",
    val modeId: Long = AppModeIds.PERSONAL,
    val paymentMethodName: String = "",
    val bankName: String = "",
    val bankKey: String = "",
    val isDeleted: Boolean = false,
    val deletedAtMillis: Long? = null
)

@JsonClass(generateAdapter = true)
data class BackupBudgetDto(
    val id: Long,
    val year: Int,
    val month: Int,
    val categoryId: Long,
    val limitPaise: Long,
    val modeId: Long = AppModeIds.PERSONAL
)

@JsonClass(generateAdapter = true)
data class BackupAppModeDto(
    val id: Long,
    val name: String,
    val kind: String,
    val iconKey: String,
    val colorArgb: Long,
    val enableExpenses: Boolean = true,
    val enableIncome: Boolean = true,
    val enableBudgets: Boolean = true,
    val enableAnalytics: Boolean = true,
    val enableInvestments: Boolean = false,
    val enablePaymentMethods: Boolean = true,
    val enableNoSpendPlanner: Boolean = true,
    val enableLowMoneyAlerts: Boolean = true,
    val settingsJson: String = "",
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = 0L,
    val modeType: String = SpecializedModeType.PERSONAL.name
)

@JsonClass(generateAdapter = true)
data class BackupCustomPaymentMethodDto(
    val id: Long,
    val name: String,
    val iconKey: String = "payments",
    val isBankLinked: Boolean = false,
    val isDefault: Boolean = false,
    val baseMethod: String = PaymentMethod.OTHER.name,
    val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class BackupUserBankDto(
    val id: Long,
    val bankKey: String,
    val name: String,
    val shortCode: String,
    val primaryColorArgb: Long,
    val secondaryColorArgb: Long,
    val sector: String = "Custom",
    val iconKey: String = "monogram",
    val isCustom: Boolean = false,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class BackupStockEntryDto(
    val id: Long,
    val modeId: Long = AppModeIds.PERSONAL,
    val symbol: String,
    val companyName: String = "",
    val sector: String = "Other",
    val exchange: String = "NSE",
    val action: String,
    val quantity: Double = 1.0,
    val buyPricePaise: Long = 0L,
    val currentPricePaise: Long = 0L,
    val investedAmountPaise: Long = 0L,
    val chargesPaise: Long = 0L,
    val realizedPnlPaise: Long = 0L,
    val tradeDateMillis: Long = 0L,
    val notes: String = "",
    val createdAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class BackupLoanDto(
    val id: Long,
    val modeId: Long,
    val name: String,
    val lenderOrBorrower: String = "",
    val direction: String,
    val category: String,
    val principalPaise: Long,
    val annualInterestRatePercent: Double,
    val tenureMonths: Int,
    val startDateMillis: Long,
    val emiDayOfMonth: Int = 5,
    val notes: String = "",
    val createdAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class BackupLoanPaymentDto(
    val id: Long,
    val modeId: Long,
    val loanId: Long,
    val amountPaise: Long,
    val isPrepayment: Boolean = false,
    val paymentDateMillis: Long,
    val notes: String = "",
    val createdAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class BackupBusinessEntryDto(
    val id: Long,
    val modeId: Long,
    val kind: String,
    val title: String,
    val partyName: String = "",
    val category: String = "General",
    val invoiceNumber: String = "",
    val totalAmountPaise: Long,
    val baseAmountPaise: Long,
    val gstAmountPaise: Long = 0L,
    val gstRatePercent: Double = 0.0,
    val gstInclusive: Boolean = false,
    val isInterState: Boolean = false,
    val status: String,
    val paidAmountPaise: Long = 0L,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val dateMillis: Long,
    val dueDateMillis: Long = 0L,
    val notes: String = "",
    val createdAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class BackupModeRecordDto(
    val id: Long,
    val modeId: Long,
    val recordType: String,
    val title: String,
    val category: String = "General",
    val partyName: String = "",
    val parentId: Long = 0L,
    val amountPaise: Long = 0L,
    val secondaryAmountPaise: Long = 0L,
    val tertiaryAmountPaise: Long = 0L,
    val ratePercent: Double = 0.0,
    val flag: Boolean = false,
    val status: String = "",
    val dateMillis: Long = 0L,
    val targetDateMillis: Long = 0L,
    val metaText: String = "",
    val notes: String = "",
    val createdAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class SpendWiseBackupPayload(
    val appName: String = "SpendWise",
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val settings: BackupSettingsDto,
    val categories: List<BackupCategoryDto>,
    val transactions: List<BackupTransactionDto>,
    val budgets: List<BackupBudgetDto>,
    val appModes: List<BackupAppModeDto> = emptyList(),
    val paymentMethods: List<BackupCustomPaymentMethodDto> = emptyList(),
    val banks: List<BackupUserBankDto> = emptyList(),
    val stockEntries: List<BackupStockEntryDto> = emptyList(),
    val loans: List<BackupLoanDto> = emptyList(),
    val loanPayments: List<BackupLoanPaymentDto> = emptyList(),
    val businessEntries: List<BackupBusinessEntryDto> = emptyList(),
    val modeRecords: List<BackupModeRecordDto> = emptyList(),
    val backupMonth: String? = null
) {
    companion object {
        const val MIN_SUPPORTED_SCHEMA_VERSION = 1
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

data class ValidatedBackupData(
    val schemaVersion: Int = SpendWiseBackupPayload.CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long,
    val settings: AppSettings,
    val activeModeId: Long = AppModeIds.PERSONAL,
    val handledCarryoverMonths: Set<String> = emptySet(),
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val appModes: List<AppModeEntity> = emptyList(),
    val paymentMethods: List<CustomPaymentMethodEntity> = emptyList(),
    val banks: List<UserBankEntity> = emptyList(),
    val stockEntries: List<StockEntryEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val loanPayments: List<LoanPaymentEntity> = emptyList(),
    val businessEntries: List<BusinessEntryEntity> = emptyList(),
    val modeRecords: List<ModeRecordEntity> = emptyList(),
    val backupMonth: String? = null
) {
    val isFullSchemaBackup: Boolean get() = schemaVersion >= 2
}

sealed interface BackupParseResult {
    data class Valid(val data: ValidatedBackupData) : BackupParseResult
    data class Invalid(val reason: String) : BackupParseResult
}
