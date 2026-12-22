package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AppModeDao
import com.example.data.local.dao.BudgetDao
import com.example.data.local.dao.BusinessEntryDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.CustomPaymentMethodDao
import com.example.data.local.dao.LoanDao
import com.example.data.local.dao.LoanPaymentDao
import com.example.data.local.dao.ModeRecordDao
import com.example.data.local.dao.StockEntryDao
import com.example.data.local.dao.TransactionDao
import com.example.data.local.dao.UserBankDao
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

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        AppModeEntity::class,
        StockEntryEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        BusinessEntryEntity::class,
        ModeRecordEntity::class,
        CustomPaymentMethodEntity::class,
        UserBankEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(SpendWiseConverters::class)
abstract class SpendWiseDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun appModeDao(): AppModeDao
    abstract fun stockEntryDao(): StockEntryDao
    abstract fun loanDao(): LoanDao
    abstract fun loanPaymentDao(): LoanPaymentDao
    abstract fun businessEntryDao(): BusinessEntryDao
    abstract fun modeRecordDao(): ModeRecordDao
    abstract fun customPaymentMethodDao(): CustomPaymentMethodDao
    abstract fun userBankDao(): UserBankDao

    companion object {
        private const val DATABASE_NAME = "spendwise_ledger.db"

        @Volatile
        private var instance: SpendWiseDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN modeId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN modeId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_modeId ON transactions(modeId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS budgets_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        year INTEGER NOT NULL,
                        month INTEGER NOT NULL,
                        categoryId INTEGER NOT NULL,
                        limitPaise INTEGER NOT NULL,
                        modeId INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO budgets_new (id, year, month, categoryId, limitPaise, modeId)
                    SELECT id, year, month, categoryId, limitPaise, 1 FROM budgets
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE budgets")
                db.execSQL("ALTER TABLE budgets_new RENAME TO budgets")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_budgets_modeId_year_month_categoryId " +
                        "ON budgets(modeId, year, month, categoryId)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_modes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        colorArgb INTEGER NOT NULL,
                        enableExpenses INTEGER NOT NULL,
                        enableIncome INTEGER NOT NULL,
                        enableBudgets INTEGER NOT NULL,
                        enableAnalytics INTEGER NOT NULL,
                        enableInvestments INTEGER NOT NULL,
                        enablePaymentMethods INTEGER NOT NULL,
                        enableNoSpendPlanner INTEGER NOT NULL,
                        enableLowMoneyAlerts INTEGER NOT NULL,
                        settingsJson TEXT NOT NULL,
                        isDefault INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                val now = System.currentTimeMillis()
                // Only seed Personal Mode (id = 1). Stock Market is no longer auto-created.
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO app_modes (
                        id, name, kind, iconKey, colorArgb,
                        enableExpenses, enableIncome, enableBudgets, enableAnalytics,
                        enableInvestments, enablePaymentMethods, enableNoSpendPlanner, enableLowMoneyAlerts,
                        settingsJson, isDefault, sortOrder, createdAtMillis
                    ) VALUES
                    (1, 'Personal', 'PERSONAL', 'account_balance_wallet', 4278934854, 1, 1, 1, 1, 0, 1, 1, 1, '', 1, 0, $now)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stock_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        modeId INTEGER NOT NULL,
                        symbol TEXT NOT NULL,
                        companyName TEXT NOT NULL,
                        sector TEXT NOT NULL,
                        exchange TEXT NOT NULL,
                        action TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        buyPricePaise INTEGER NOT NULL,
                        currentPricePaise INTEGER NOT NULL,
                        investedAmountPaise INTEGER NOT NULL,
                        chargesPaise INTEGER NOT NULL,
                        realizedPnlPaise INTEGER NOT NULL,
                        tradeDateMillis INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_entries_modeId ON stock_entries(modeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_entries_tradeDateMillis ON stock_entries(tradeDateMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_stock_entries_symbol ON stock_entries(symbol)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add modeType column to app_modes with exact NOT NULL default matching Room schema
                db.execSQL("ALTER TABLE app_modes ADD COLUMN modeType TEXT NOT NULL DEFAULT 'PERSONAL'")

                // 2. Infer modeType for existing non-personal modes
                db.execSQL(
                    """
                    UPDATE app_modes SET modeType = CASE
                        WHEN kind = 'STOCK_MARKET' OR (enableInvestments = 1 AND enableExpenses = 0 AND enableIncome = 0) THEN 'STOCK_MARKET'
                        WHEN enableInvestments = 1 THEN 'HYBRID'
                        ELSE 'PERSONAL'
                    END
                    WHERE id != 1
                    """.trimIndent()
                )

                // 3. Remove legacy default Stock Market mode (id = 2) ONLY if it has zero entries.
                // If user already recorded stocks in id = 2, preserve all data by converting it to a regular custom mode.
                var legacyStockCount = 0L
                db.query("SELECT COUNT(*) FROM stock_entries WHERE modeId = 2").use { cursor ->
                    if (cursor.moveToFirst()) legacyStockCount = cursor.getLong(0)
                }
                if (legacyStockCount == 0L) {
                    db.execSQL("DELETE FROM app_modes WHERE id = 2 AND isDefault = 1 AND kind = 'STOCK_MARKET'")
                } else {
                    db.execSQL(
                        "UPDATE app_modes SET kind = 'CUSTOM', modeType = 'STOCK_MARKET', isDefault = 0 " +
                            "WHERE id = 2 AND kind = 'STOCK_MARKET'"
                    )
                }

                // 4. Create loans table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS loans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        modeId INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        lenderOrBorrower TEXT NOT NULL,
                        direction TEXT NOT NULL,
                        category TEXT NOT NULL,
                        principalPaise INTEGER NOT NULL,
                        annualInterestRatePercent REAL NOT NULL,
                        tenureMonths INTEGER NOT NULL,
                        startDateMillis INTEGER NOT NULL,
                        emiDayOfMonth INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loans_modeId ON loans(modeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loans_startDateMillis ON loans(startDateMillis)")

                // 5. Create loan_payments table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS loan_payments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        modeId INTEGER NOT NULL,
                        loanId INTEGER NOT NULL,
                        amountPaise INTEGER NOT NULL,
                        isPrepayment INTEGER NOT NULL,
                        paymentDateMillis INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_payments_modeId ON loan_payments(modeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_payments_loanId ON loan_payments(loanId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_loan_payments_paymentDateMillis ON loan_payments(paymentDateMillis)")

                // 6. Create business_entries table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS business_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        modeId INTEGER NOT NULL,
                        kind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        partyName TEXT NOT NULL,
                        category TEXT NOT NULL,
                        invoiceNumber TEXT NOT NULL,
                        totalAmountPaise INTEGER NOT NULL,
                        baseAmountPaise INTEGER NOT NULL,
                        gstAmountPaise INTEGER NOT NULL,
                        gstRatePercent REAL NOT NULL,
                        gstInclusive INTEGER NOT NULL,
                        isInterState INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        paidAmountPaise INTEGER NOT NULL,
                        paymentMethod TEXT NOT NULL,
                        dateMillis INTEGER NOT NULL,
                        dueDateMillis INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_business_entries_modeId ON business_entries(modeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_business_entries_dateMillis ON business_entries(dateMillis)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_business_entries_kind ON business_entries(kind)")

                // 7. Create mode_records table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS mode_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        modeId INTEGER NOT NULL,
                        recordType TEXT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        partyName TEXT NOT NULL,
                        parentId INTEGER NOT NULL,
                        amountPaise INTEGER NOT NULL,
                        secondaryAmountPaise INTEGER NOT NULL,
                        tertiaryAmountPaise INTEGER NOT NULL,
                        ratePercent REAL NOT NULL,
                        flag INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        dateMillis INTEGER NOT NULL,
                        targetDateMillis INTEGER NOT NULL,
                        metaText TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mode_records_modeId ON mode_records(modeId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mode_records_recordType ON mode_records(recordType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mode_records_dateMillis ON mode_records(dateMillis)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN paymentMethodName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN bankName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN bankKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN deletedAtMillis INTEGER DEFAULT NULL")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_payment_methods (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        isBankLinked INTEGER NOT NULL,
                        isDefault INTEGER NOT NULL,
                        baseMethod TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_custom_payment_methods_name ON custom_payment_methods(name)"
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO custom_payment_methods (name, iconKey, isBankLinked, isDefault, baseMethod, sortOrder)
                    VALUES
                        ('UPI', 'upi', 1, 1, 'UPI', 0),
                        ('Cash', 'cash', 0, 1, 'CASH', 1)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_banks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        bankKey TEXT NOT NULL,
                        name TEXT NOT NULL,
                        shortCode TEXT NOT NULL,
                        primaryColorArgb INTEGER NOT NULL,
                        secondaryColorArgb INTEGER NOT NULL,
                        sector TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        isCustom INTEGER NOT NULL,
                        isEnabled INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_user_banks_bankKey ON user_banks(bankKey)"
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO user_banks (
                        bankKey, name, shortCode, primaryColorArgb, secondaryColorArgb, sector, iconKey, isCustom, isEnabled, sortOrder
                    ) VALUES
                        ('icici', 'ICICI Bank', 'ICICI', 4294147616, 4287307037, 'Private', 'monogram', 0, 1, 0),
                        ('bob', 'Bank of Baroda', 'BoB', 4294075682, 4279908979, 'Public', 'monogram', 0, 1, 1),
                        ('sbi', 'State Bank of India', 'SBI', 4280179368, 4278236642, 'Public', 'monogram', 0, 1, 2)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN title TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): SpendWiseDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpendWiseDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
