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
}
