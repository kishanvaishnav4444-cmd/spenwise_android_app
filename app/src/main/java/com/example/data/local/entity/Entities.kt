package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AppModeIds
import com.example.domain.model.AppModeKind
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PaymentMethod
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
    val modeId: Long = AppModeIds.PERSONAL
)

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
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val isStockFocused: Boolean
        get() = kind == AppModeKind.STOCK_MARKET || (enableInvestments && !enableExpenses && !enableIncome)

    val hasLedgerFeatures: Boolean
        get() = enableExpenses || enableIncome

    fun parsedSettings(fallback: ModeSpecificSettings = ModeSpecificSettings()): ModeSpecificSettings =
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
            sortOrder = 0
        )

        fun defaultStockMarket(): AppModeEntity = AppModeEntity(
            id = AppModeIds.STOCK_MARKET,
            name = "Stock Market",
            kind = AppModeKind.STOCK_MARKET,
            iconKey = "trending_up",
            colorArgb = 0xFF2D3E9F,
            enableExpenses = false,
            enableIncome = false,
            enableBudgets = false,
            enableAnalytics = true,
            enableInvestments = true,
            enablePaymentMethods = false,
            enableNoSpendPlanner = false,
            enableLowMoneyAlerts = false,
            settingsJson = ModeSpecificSettings.defaultForStockMarket().toJson(),
            isDefault = true,
            sortOrder = 1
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
    val modeId: Long = AppModeIds.STOCK_MARKET,
    val symbol: String,
    val companyName: String = "",
    val sector: String = "Other",
    val exchange: String = "NSE",
    val action: StockAction = StockAction.BUY,
    val quantity: Double = 1.0,
    /** Unit execution price in paise (buy price for BUY, sell price for SELL, dividend per share or total for DIVIDEND). */
    val buyPricePaise: Long = 0L,
    /** Latest manually updated market price per share in paise (CMP) for unrealized P&L tracking. */
    val currentPricePaise: Long = 0L,
    /** Total capital deployed (BUY) or gross sale value (SELL) or dividend received (DIVIDEND) in paise. */
    val investedAmountPaise: Long = 0L,
    /** Brokerage, STT, and statutory charges in paise. */
    val chargesPaise: Long = 0L,
    /** Exact realized P&L in paise for SELL trades (positive = profit, negative = loss) or dividend payout for DIVIDEND. */
    val realizedPnlPaise: Long = 0L,
    val tradeDateMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
