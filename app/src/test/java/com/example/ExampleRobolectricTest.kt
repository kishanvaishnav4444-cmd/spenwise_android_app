package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.BackupManager
import com.example.data.export.BackupParseResult
import com.example.data.local.SpendWiseDatabase
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.preferences.SettingsDataStore
import com.example.data.repository.SpendWiseRepository
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: SpendWiseDatabase
    private lateinit var repository: SpendWiseRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SpendWiseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SpendWiseRepository(database, SettingsDataStore(context))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app name string resource matches SpendWise`() {
        assertEquals("SpendWise", context.getString(R.string.app_name))
    }

    @Test
    fun `room repository seeds 20 default categories and performs full backup restore round trip`() = runTest {
        repository.ensureDefaultCategoriesSeeded()
        val categories = repository.categories.first()
        assertEquals(20, categories.size) // 13 expense + 7 income
        assertEquals(13, categories.count { it.type == TransactionType.EXPENSE })
        assertEquals(7, categories.count { it.type == TransactionType.INCOME })

        val foodId = categories.first { it.name == "Food" }.id
        val groceriesId = categories.first { it.name == "Groceries" }.id

        repository.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaise = 45_025L,
                categoryId = foodId,
                description = "Masala Dosa",
                timestampMillis = 1795850000000L,
                paymentMethod = PaymentMethod.UPI
            )
        )
        repository.upsertBudget(2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 2_500_000L)
        repository.upsertBudget(2026, 11, foodId, 500_000L)

        // Copy budgets to next month
        val copied = repository.copyPreviousMonthBudgets(2026, 12)
        assertEquals(2, copied)

        // Export full JSON backup
        val json = repository.createFullBackupJson()

        // Wipe database completely
        repository.deleteAllData()
        assertEquals(0, repository.transactions.first().size)
        assertEquals(0, repository.budgets.first().size)

        // Restore from JSON backup
        val parseResult = BackupManager.parseAndValidate(json)
        assertTrue(parseResult is BackupParseResult.Valid)
        repository.restoreFromBackup((parseResult as BackupParseResult.Valid).data)

        val restoredTxs = repository.transactions.first()
        val restoredBudgets = repository.budgets.first()
        assertEquals(1, restoredTxs.size)
        assertEquals(45_025L, restoredTxs.first().amountPaise)
        assertEquals("Masala Dosa", restoredTxs.first().description)
        assertEquals(4, restoredBudgets.size) // 2 in Nov + 2 copied in Dec

        // Verify category reassignment before delete
        assertEquals(false, repository.deleteUnusedCategory(foodId))
        repository.reassignAndDeleteCategory(foodId, groceriesId)
        val afterReassign = repository.transactions.first()
        assertEquals(groceriesId, afterReassign.first().categoryId)
    }

    @Test
    fun `full backup restore persists custom banks, payment methods, biometric lock, trash, and carryover months`() = runTest {
        val settingsStore = SettingsDataStore(context)
        val repo = SpendWiseRepository(database, settingsStore)
        repo.ensureDefaultCategoriesSeeded()
        val foodId = repo.categories.first().first { it.name == "Food" }.id

        // Create custom bank, custom payment method, soft-deleted transaction, biometric lock, and carryover key
        database.userBankDao().insertAll(
            listOf(
                com.example.data.local.entity.UserBankEntity(
                    bankKey = "custom_axis_neo",
                    name = "Axis Neo Savings",
                    shortCode = "AXN",
                    primaryColorArgb = 0xFF861F41,
                    secondaryColorArgb = 0xFFEB1165,
                    isCustom = true,
                    isEnabled = true,
                    sortOrder = 99
                )
            )
        )
        database.customPaymentMethodDao().insertAll(
            listOf(
                com.example.data.local.entity.CustomPaymentMethodEntity(
                    name = "Meal Wallet",
                    iconKey = "wallet",
                    isBankLinked = false,
                    isDefault = false,
                    baseMethod = PaymentMethod.OTHER,
                    sortOrder = 10
                )
            )
        )
        repo.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaise = 12_500L,
                categoryId = foodId,
                description = "Deleted Cafe",
                timestampMillis = 1795850000000L,
                paymentMethod = PaymentMethod.OTHER,
                paymentMethodName = "Meal Wallet",
                bankName = "Axis Neo Savings",
                bankKey = "custom_axis_neo",
                isDeleted = true,
                deletedAtMillis = 1795850500000L,
                title = "Cafe Coffee"
            )
        )
        settingsStore.setBiometricLockEnabled(true)
        settingsStore.setHandledCarryoverMonths(setOf("1:2026-10"))

        val json = repo.createFullBackupJson()

        // Wipe everything including banks & payment methods
        repo.deleteAllData()
        database.userBankDao().deleteAll()
        database.customPaymentMethodDao().deleteAll()
        assertEquals(0, database.userBankDao().getAllSnapshot().size)
        assertEquals(0, database.customPaymentMethodDao().getAllSnapshot().size)
        assertEquals(false, settingsStore.getSnapshot().biometricLockEnabled)
        assertTrue(settingsStore.getHandledCarryoverMonthsSnapshot().isEmpty())

        // Restore
        val parsed = BackupManager.parseAndValidate(json)
        assertTrue(parsed is BackupParseResult.Valid)
        repo.restoreFromBackup((parsed as BackupParseResult.Valid).data)

        assertTrue(database.userBankDao().getAllSnapshot().any { it.bankKey == "custom_axis_neo" })
        assertTrue(database.customPaymentMethodDao().getAllSnapshot().any { it.name == "Meal Wallet" })
        val restoredAllTxs = database.transactionDao().getAllIncludingDeletedSnapshot()
        assertEquals(1, restoredAllTxs.size)
        assertTrue(restoredAllTxs.first().isDeleted)
        assertEquals("Meal Wallet", restoredAllTxs.first().paymentMethodName)
        assertEquals("Axis Neo Savings", restoredAllTxs.first().bankName)
        assertEquals("Cafe Coffee", restoredAllTxs.first().title)
        assertTrue(settingsStore.getSnapshot().biometricLockEnabled)
        assertEquals(setOf("1:2026-10"), settingsStore.getHandledCarryoverMonthsSnapshot())
    }

    @Test
    fun `applySurplusCarryover is idempotent and creates income transaction once`() = runTest {
        val settingsStore = SettingsDataStore(context)
        val repo = SpendWiseRepository(database, settingsStore)
        repo.ensureDefaultCategoriesSeeded()

        val prev = java.time.YearMonth.of(2026, 11)
        val target = java.time.YearMonth.of(2026, 12)

        val first = repo.applySurplusCarryover(previousMonth = prev, targetMonth = target, amountPaise = 250_000L)
        val second = repo.applySurplusCarryover(previousMonth = prev, targetMonth = target, amountPaise = 250_000L)

        assertTrue(first)
        org.junit.Assert.assertFalse(second)

        val txs = repo.transactions.first()
        assertEquals(1, txs.size)
        assertEquals(TransactionType.INCOME, txs.first().type)
        assertEquals(250_000L, txs.first().amountPaise)
        assertEquals("Previous Month Saving", txs.first().title)
        assertTrue(txs.first().description.startsWith("Carryover saving from"))
    }

    @Test
    fun `applyDeficitCarryover creates expense transaction without requiring a monthly budget and is idempotent`() = runTest {
        val settingsStore = SettingsDataStore(context)
        val repo = SpendWiseRepository(database, settingsStore)
        repo.ensureDefaultCategoriesSeeded()

        val prev = java.time.YearMonth.of(2026, 11)
        val target = java.time.YearMonth.of(2026, 12)

        // Confirm no budgets exist for target month
        assertTrue(repo.budgets.first().isEmpty())

        val first = repo.applyDeficitCarryover(previousMonth = prev, targetMonth = target, deficitPaise = 75_000L)
        val second = repo.applyDeficitCarryover(previousMonth = prev, targetMonth = target, deficitPaise = 75_000L)

        assertTrue(first)
        org.junit.Assert.assertFalse(second)

        val txs = repo.transactions.first()
        assertEquals(1, txs.size)
        assertEquals(TransactionType.EXPENSE, txs.first().type)
        assertEquals(75_000L, txs.first().amountPaise)
        assertEquals("Previous Month Deficit", txs.first().title)
        assertTrue(txs.first().description.startsWith("Carryover deficit from"))
        assertEquals("Carryover", txs.first().paymentMethodName)
        assertTrue(repo.budgets.first().isEmpty())
    }

    @Test
    fun `createFullBackupJson with targetMonth exports only that month and preserves lastBackupTimestamp`() = runTest {
        val settingsStore = SettingsDataStore(context)
        val repo = SpendWiseRepository(database, settingsStore)
        repo.ensureDefaultCategoriesSeeded()
        val foodId = repo.categories.first().first { it.name == "Food" }.id

        val novMillis = com.example.domain.util.DateUtils.startOfDayMillis(java.time.LocalDate.of(2026, 11, 15))
        val decMillis = com.example.domain.util.DateUtils.startOfDayMillis(java.time.LocalDate.of(2026, 12, 10))

        repo.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaise = 10_000L,
                categoryId = foodId,
                description = "November Lunch",
                timestampMillis = novMillis,
                paymentMethod = PaymentMethod.UPI
            )
        )
        repo.insertTransaction(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountPaise = 20_000L,
                categoryId = foodId,
                description = "December Dinner",
                timestampMillis = decMillis,
                paymentMethod = PaymentMethod.UPI
            )
        )
        repo.upsertBudget(2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 500_000L)
        repo.upsertBudget(2026, 12, BudgetEntity.OVERALL_CATEGORY_ID, 600_000L)

        // Ensure lastBackupTimestampMillis starts null
        assertEquals(null, settingsStore.getSnapshot().lastBackupTimestampMillis)

        val novJson = repo.createFullBackupJson(targetMonth = java.time.YearMonth.of(2026, 11))
        val parsed = BackupManager.parseAndValidate(novJson)
        assertTrue(parsed is BackupParseResult.Valid)
        val data = (parsed as BackupParseResult.Valid).data

        assertEquals("2026-11", data.backupMonth)
        assertEquals(1, data.transactions.size)
        assertEquals("November Lunch", data.transactions.first().description)
        assertEquals(1, data.budgets.size)
        assertEquals(11, data.budgets.first().month)
        assertEquals(2026, data.budgets.first().year)
        // Partial month backup must not mark full backup timestamp as updated
        assertEquals(null, settingsStore.getSnapshot().lastBackupTimestampMillis)
    }
}
