package com.example

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.model.BalanceStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.domain.util.ValidationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpendWiseBalanceAndValidationTest {

    private fun tx(id: Long, type: TransactionType, paise: Long): TransactionEntity =
        TransactionEntity(
            id = id,
            type = type,
            amountPaise = paise,
            categoryId = 1L,
            description = "Test",
            timestampMillis = 1795800000000L,
            paymentMethod = PaymentMethod.UPI
        )

    @Test
    fun `balance health classifies no data, healthy, low, and insufficient accurately`() {
        val threshold = 200_000L // ₹2,000

        val empty = AnalyticsCalculator.calculateBalanceHealth(emptyList(), threshold)
        assertEquals(BalanceStatus.NO_DATA, empty.status)

        // Monthly budget ₹2,000 with threshold ₹2,000 and ₹0 spent -> LOW
        val budgetAtThreshold = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = emptyList(),
            lowBalanceThresholdPaise = threshold,
            overallMonthlyBudgetPaise = 200_000L
        )
        assertTrue(budgetAtThreshold.hasMonthlyBudget)
        assertEquals(200_000L, budgetAtThreshold.monthlyBudgetPaise)
        assertEquals(200_000L, budgetAtThreshold.availableBalancePaise)
        assertEquals(BalanceStatus.LOW, budgetAtThreshold.status)

        // Monthly budget ₹10,000 + ₹2,000 income - ₹3,000 expense = ₹9,000 -> HEALTHY
        val healthy = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = listOf(
                tx(1, TransactionType.INCOME, 200_000L),
                tx(2, TransactionType.EXPENSE, 300_000L)
            ),
            lowBalanceThresholdPaise = threshold,
            overallMonthlyBudgetPaise = 1_000_000L
        )
        assertEquals(BalanceStatus.HEALTHY, healthy.status)
        assertEquals(900_000L, healthy.availableBalancePaise)

        val low = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = listOf(tx(1, TransactionType.EXPENSE, 350_000L)),
            lowBalanceThresholdPaise = threshold,
            overallMonthlyBudgetPaise = 500_000L
        )
        assertEquals(BalanceStatus.LOW, low.status)
        assertEquals(150_000L, low.availableBalancePaise)

        val zero = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = listOf(tx(1, TransactionType.EXPENSE, 500_000L)),
            lowBalanceThresholdPaise = threshold,
            overallMonthlyBudgetPaise = 500_000L
        )
        assertEquals(BalanceStatus.INSUFFICIENT, zero.status)
        assertEquals(0L, zero.availableBalancePaise)

        val negative = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = listOf(
                tx(1, TransactionType.INCOME, 100_000L),
                tx(2, TransactionType.EXPENSE, 250_000L)
            ),
            lowBalanceThresholdPaise = threshold,
            overallMonthlyBudgetPaise = null
        )
        assertEquals(BalanceStatus.INSUFFICIENT, negative.status)
        assertEquals(-150_000L, negative.availableBalancePaise)
    }

    @Test
    fun `transaction validation blocks insufficient balance in strict mode and warns in warning mode`() {
        val strictResult = ValidationUtils.validateTransaction(
            amountPaise = 500_000L,
            categoryId = 1L,
            description = "Rent",
            notes = "",
            type = TransactionType.EXPENSE,
            availableBalanceBeforeTxPaise = 300_000L,
            lowBalanceThresholdPaise = 100_000L,
            warnOnInsufficientBalance = true,
            blockInsufficientBalance = true
        )
        assertFalse(strictResult.isValid)
        assertNotNull(strictResult.balanceError)
        assertNull(strictResult.balanceWarning)

        val warnResult = ValidationUtils.validateTransaction(
            amountPaise = 500_000L,
            categoryId = 1L,
            description = "Rent",
            notes = "",
            type = TransactionType.EXPENSE,
            availableBalanceBeforeTxPaise = 300_000L,
            lowBalanceThresholdPaise = 100_000L,
            warnOnInsufficientBalance = true,
            blockInsufficientBalance = false
        )
        assertTrue(warnResult.isValid)
        assertNull(warnResult.balanceError)
        assertNotNull(warnResult.balanceWarning)
        assertTrue(warnResult.balanceWarning!!.contains("Insufficient money"))

        val lowWarnResult = ValidationUtils.validateTransaction(
            amountPaise = 250_000L,
            categoryId = 1L,
            description = "Groceries",
            notes = "",
            type = TransactionType.EXPENSE,
            availableBalanceBeforeTxPaise = 300_000L,
            lowBalanceThresholdPaise = 100_000L,
            warnOnInsufficientBalance = true,
            blockInsufficientBalance = true
        )
        assertTrue(lowWarnResult.isValid)
        assertNull(lowWarnResult.balanceError)
        assertNotNull(lowWarnResult.balanceWarning)
        assertTrue(lowWarnResult.balanceWarning!!.contains("Low money"))

        // Income must never trigger insufficient balance error or warning
        val incomeResult = ValidationUtils.validateTransaction(
            amountPaise = 500_000L,
            categoryId = 2L,
            description = "Salary",
            notes = "",
            type = TransactionType.INCOME,
            availableBalanceBeforeTxPaise = -200_000L,
            lowBalanceThresholdPaise = 100_000L,
            warnOnInsufficientBalance = true,
            blockInsufficientBalance = true
        )
        assertTrue(incomeResult.isValid)
        assertNull(incomeResult.balanceError)
        assertNull(incomeResult.balanceWarning)
    }

    @Test
    fun `range, threshold, tag, and custom budget warning percentage validations work properly`() {
        assertNull(ValidationUtils.validateLowBalanceThreshold(0L))
        assertNull(ValidationUtils.validateLowBalanceThreshold(200_000L))
        assertNotNull(ValidationUtils.validateLowBalanceThreshold(-1L))
        assertNotNull(ValidationUtils.validateLowBalanceThreshold(ValidationUtils.MAX_AMOUNT_PAISE + 1L))

        assertNull(ValidationUtils.validateAmountRange(100L, 500L))
        assertNotNull(ValidationUtils.validateAmountRange(600L, 500L))

        val d1 = LocalDate.of(2026, 11, 1)
        val d2 = LocalDate.of(2026, 11, 30)
        assertNull(ValidationUtils.validateDateRange(d1, d2))
        assertNotNull(ValidationUtils.validateDateRange(d2, d1))

        assertNotNull(ValidationUtils.validateTag("  ", emptyList()))
        assertNotNull(ValidationUtils.validateTag("Food", listOf("food")))
        assertNotNull(ValidationUtils.validateTag("a".repeat(26), emptyList()))
        assertNotNull(ValidationUtils.validateTag("extra", List(10) { "tag$it" }))
        assertNull(ValidationUtils.validateTag("groceries", listOf("dinner")))

        val budget = BudgetEntity(1L, 2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 1_000_000L)
        val txs = listOf(tx(1, TransactionType.EXPENSE, 720_000L)) // 72%
        val defaultThreshold = AnalyticsCalculator.calculateBudgetProgress(budget, null, txs, warningThresholdPercent = 80)
        val customThreshold = AnalyticsCalculator.calculateBudgetProgress(budget, null, txs, warningThresholdPercent = 70)
        assertEquals(BudgetAlertState.NORMAL, defaultThreshold.alertState)
        assertEquals(BudgetAlertState.WARNING, customThreshold.alertState)
    }

    @Test
    fun `over-budget check runs only on new expenses, income-to-expense edits, or increased expense amounts`() {
        // Creating a new expense -> always check
        assertTrue(ValidationUtils.shouldCheckExpenseBudget(TransactionType.EXPENSE, 50_000L))
        // Creating a new income -> never check
        assertFalse(ValidationUtils.shouldCheckExpenseBudget(TransactionType.INCOME, 50_000L))
        // Invalid/zero amount -> never check
        assertFalse(ValidationUtils.shouldCheckExpenseBudget(TransactionType.EXPENSE, 0L))
        assertFalse(ValidationUtils.shouldCheckExpenseBudget(TransactionType.EXPENSE, null))

        // Editing an existing expense with the SAME amount -> do NOT alert
        assertFalse(
            ValidationUtils.shouldCheckExpenseBudget(
                newType = TransactionType.EXPENSE,
                newAmountPaise = 50_000L,
                existingType = TransactionType.EXPENSE,
                existingAmountPaise = 50_000L
            )
        )
        // Editing an existing expense with a LOWER amount -> do NOT alert
        assertFalse(
            ValidationUtils.shouldCheckExpenseBudget(
                newType = TransactionType.EXPENSE,
                newAmountPaise = 30_000L,
                existingType = TransactionType.EXPENSE,
                existingAmountPaise = 50_000L
            )
        )
        // Editing an existing expense with a HIGHER amount -> DO alert
        assertTrue(
            ValidationUtils.shouldCheckExpenseBudget(
                newType = TransactionType.EXPENSE,
                newAmountPaise = 60_000L,
                existingType = TransactionType.EXPENSE,
                existingAmountPaise = 50_000L
            )
        )
        // Editing an existing income changed to expense -> DO alert
        assertTrue(
            ValidationUtils.shouldCheckExpenseBudget(
                newType = TransactionType.EXPENSE,
                newAmountPaise = 10_000L,
                existingType = TransactionType.INCOME,
                existingAmountPaise = 10_000L
            )
        )
        // Editing an existing expense changed to income -> do NOT alert
        assertFalse(
            ValidationUtils.shouldCheckExpenseBudget(
                newType = TransactionType.INCOME,
                newAmountPaise = 100_000L,
                existingType = TransactionType.EXPENSE,
                existingAmountPaise = 50_000L
            )
        )
    }
}
