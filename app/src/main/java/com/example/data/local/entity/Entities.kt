package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AppModeIds
import com.example.domain.model.AppModeKind
import com.example.domain.model.BusinessEntryKind
import com.example.domain.model.BusinessPaymentStatus
import com.example.domain.model.LoanCategory
import com.example.domain.model.LoanDirection
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SpecializedModeType
import com.example.domain.model.StockAction
import com.example.domain.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorArgb: Long,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
    /** 0L = shared default category available across ledger modes; > 0L = custom category for a specific mode. */
    val modeId: Long = 0L
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["timestampMillis"]),
        Index(value = ["categoryId"]),
        Index(value = ["type"]),
        Index(value = ["modeId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: TransactionType,
    val amountPaise: Long,
    val categoryId: Long,
    val description: String,
    val timestampMillis: Long,
    val paymentMethod: PaymentMethod,
    val notes: String = "",
    val tags: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val modeId: Long = AppModeIds.PERSONAL,
    val paymentMethodName: String = "",
    val bankName: String = "",
    val bankKey: String = "",
    val isDeleted: Boolean = false,
    val deletedAtMillis: Long? = null,
    val title: String = ""
) {
    val displayTitle: String
        get() = title.ifBlank { description }

    val displayPaymentMethodLabel: String
        get() = paymentMethodName.ifBlank { paymentMethod.label }

    val displayPaymentWithBank: String
        get() = if (bankName.isNotBlank()) "$displayPaymentMethodLabel ($bankName)" else displayPaymentMethodLabel
}

@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["modeId", "year", "month", "categoryId"], unique = true)
    ]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val year: Int,
    val month: Int, // 1..12
    /** 0L represents the overall monthly budget; > 0L represents a specific expense categoryId. */
    val categoryId: Long = OVERALL_CATEGORY_ID,
    val limitPaise: Long,
    val modeId: Long = AppModeIds.PERSONAL
) {
    companion object {
        const val OVERALL_CATEGORY_ID: Long = 0L
    }
}

@Entity(tableName = "app_modes")
data class AppModeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val kind: AppModeKind,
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
    val createdAtMillis: Long = System.currentTimeMillis(),
    val modeType: String = SpecializedModeType.PERSONAL.name
) {
    val specializedType: SpecializedModeType
        get() = runCatching { SpecializedModeType.valueOf(modeType) }.getOrElse {
            when {
                kind == AppModeKind.STOCK_MARKET || (enableInvestments && !enableExpenses && !enableIncome) ->
                    SpecializedModeType.STOCK_MARKET
                enableInvestments -> SpecializedModeType.HYBRID
                else -> SpecializedModeType.PERSONAL
            }
        }

    val isStockFocused: Boolean
        get() = specializedType == SpecializedModeType.STOCK_MARKET

    val isSpecializedNonLedger: Boolean
        get() = specializedType in setOf(
            SpecializedModeType.LOAN_TRACKER,
            SpecializedModeType.BUSINESS,
            SpecializedModeType.STOCK_MARKET,
            SpecializedModeType.SAVINGS_GOALS,
            SpecializedModeType.TRIP_TRAVEL,
            SpecializedModeType.SPLIT_BILL,
            SpecializedModeType.RENTAL_PROPERTY
        )

    val hasLedgerFeatures: Boolean
        get() = (enableExpenses || enableIncome) && !isSpecializedNonLedger

    fun parsedSettings(fallback: ModeSpecificSettings = ModeSpecificSettings.defaultForType(specializedType)): ModeSpecificSettings =
        ModeSpecificSettings.fromJson(settingsJson, fallback)

    companion object {
        fun defaultPersonal(settingsJson: String = ""): AppModeEntity = AppModeEntity(
            id = AppModeIds.PERSONAL,
            name = "Personal",
            kind = AppModeKind.PERSONAL,
            iconKey = "account_balance_wallet",
            colorArgb = 0xFF0B5D46,
            enableExpenses = true,
            enableIncome = true,
            enableBudgets = true,
            enableAnalytics = true,
            enableInvestments = false,
            enablePaymentMethods = true,
            enableNoSpendPlanner = true,
            enableLowMoneyAlerts = true,
            settingsJson = settingsJson,
            isDefault = true,
            sortOrder = 0,
            modeType = SpecializedModeType.PERSONAL.name
        )
    }
}

@Entity(
    tableName = "stock_entries",
    indices = [
        Index(value = ["modeId"]),
        Index(value = ["tradeDateMillis"]),
        Index(value = ["symbol"])
    ]
)
data class StockEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeId: Long = AppModeIds.PERSONAL,
    val symbol: String,
    val companyName: String = "",
    val sector: String = "Other",
    val exchange: String = "NSE",
    val action: StockAction = StockAction.BUY,
    val quantity: Double = 1.0,
    val buyPricePaise: Long = 0L,
    val currentPricePaise: Long = 0L,
    val investedAmountPaise: Long = 0L,
    val chargesPaise: Long = 0L,
    val realizedPnlPaise: Long = 0L,
    val tradeDateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loans",
    indices = [
        Index(value = ["modeId"]),
        Index(value = ["startDateMillis"])
    ]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeId: Long,
    val name: String,
    val lenderOrBorrower: String = "",
    val direction: LoanDirection = LoanDirection.TAKEN,
    val category: LoanCategory = LoanCategory.PERSONAL,
    val principalPaise: Long,
    val annualInterestRatePercent: Double,
    val tenureMonths: Int,
    val startDateMillis: Long,
    val emiDayOfMonth: Int = 5,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "loan_payments",
    indices = [
        Index(value = ["modeId"]),
        Index(value = ["loanId"]),
        Index(value = ["paymentDateMillis"])
    ]
)
data class LoanPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeId: Long,
    val loanId: Long,
    val amountPaise: Long,
    val isPrepayment: Boolean = false,
    val paymentDateMillis: Long,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "business_entries",
    indices = [
        Index(value = ["modeId"]),
        Index(value = ["dateMillis"]),
        Index(value = ["kind"])
    ]
)
data class BusinessEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeId: Long,
    val kind: BusinessEntryKind = BusinessEntryKind.SALE,
    val title: String,
    val partyName: String = "",
    val category: String = "General",
    val invoiceNumber: String = "",
    /** Gross total amount (including GST if GST is applied) in paise. */
    val totalAmountPaise: Long,
    /** Taxable base value before GST in paise. */
    val baseAmountPaise: Long,
    /** Total GST amount in paise (split equally into CGST+SGST for intra-state, or full IGST for inter-state). */
    val gstAmountPaise: Long = 0L,
    val gstRatePercent: Double = 0.0,
    val gstInclusive: Boolean = false,
    val isInterState: Boolean = false,
    val status: BusinessPaymentStatus = BusinessPaymentStatus.PAID,
    val paidAmountPaise: Long = 0L,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val dateMillis: Long,
    val dueDateMillis: Long = 0L,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Cleanly stores domain records for Savings Goals, Trip & Travel, Split Bill, and Rental Property modes.
 * recordType values:
 *  - "GOAL" / "GOAL_CONTRIB"
 *  - "TRIP_EXPENSE"
 *  - "SPLIT_EXPENSE"
 *  - "RENTAL_PROPERTY" / "RENTAL_ENTRY"
 */
@Entity(
    tableName = "mode_records",
    indices = [
        Index(value = ["modeId"]),
        Index(value = ["recordType"]),
        Index(value = ["dateMillis"])
    ]
)
data class ModeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
    val dateMillis: Long = System.currentTimeMillis(),
    val targetDateMillis: Long = 0L,
    val metaText: String = "",
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_payment_methods",
    indices = [Index(value = ["name"], unique = true)]
)
data class CustomPaymentMethodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String = "payments",
    val isBankLinked: Boolean = false,
    val isDefault: Boolean = false,
    val baseMethod: PaymentMethod = PaymentMethod.OTHER,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "user_banks",
    indices = [Index(value = ["bankKey"], unique = true)]
)
data class UserBankEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
