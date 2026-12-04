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
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.StockEntryDao
import com.example.data.local.dao.TransactionDao
import com.example.data.local.entity.AppModeEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.StockEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.ModeSpecificSettings

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        AppModeEntity::class,
        StockEntryEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(SpendWiseConverters::class)
abstract class SpendWiseDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun appModeDao(): AppModeDao
    abstract fun stockEntryDao(): StockEntryDao

    companion object {
        private const val DATABASE_NAME = "spendwise_ledger.db"

        @Volatile
        private var instance: SpendWiseDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add modeId to categories (0 = shared across ledger modes)
                db.execSQL("ALTER TABLE categories ADD COLUMN modeId INTEGER NOT NULL DEFAULT 0")

                // 2. Add modeId to transactions (existing rows belong to Personal Mode = 1)
                db.execSQL("ALTER TABLE transactions ADD COLUMN modeId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_modeId ON transactions(modeId)")

                // 3. Migrate budgets table so unique index includes modeId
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

                // 4. Create app_modes table and seed Personal (1) & Stock Market (2)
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
                val stockJson = ModeSpecificSettings.defaultForStockMarket().toJson().replace("'", "''")
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO app_modes (
                        id, name, kind, iconKey, colorArgb,
                        enableExpenses, enableIncome, enableBudgets, enableAnalytics,
                        enableInvestments, enablePaymentMethods, enableNoSpendPlanner, enableLowMoneyAlerts,
                        settingsJson, isDefault, sortOrder, createdAtMillis
                    ) VALUES
                    (1, 'Personal', 'PERSONAL', 'account_balance_wallet', 4278934854, 1, 1, 1, 1, 0, 1, 1, 1, '', 1, 0, $now),
                    (2, 'Stock Market', 'STOCK_MARKET', 'trending_up', 4281155231, 0, 0, 0, 1, 1, 0, 0, 0, '$stockJson', 1, 1, $now)
                    """.trimIndent()
                )

                // 5. Create stock_entries table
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

        fun getInstance(context: Context): SpendWiseDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SpendWiseDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
