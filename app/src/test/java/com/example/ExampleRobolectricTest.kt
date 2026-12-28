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
}
