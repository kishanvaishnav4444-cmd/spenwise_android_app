package com.example

import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.ui.viewmodel.MonthCarryoverPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class MonthCarryoverAndAnalyticsTest {

    @Test
    fun categoryBreakdown_usesTotalExpenseDenominatorWhenCategoryMissing() {
        val food = CategoryEntity(
            id = 1L,
            name = "Food",
            type = TransactionType.EXPENSE,
            iconKey = "food",
            colorArgb = 0xFFEF4444L
        )
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.EXPENSE,
                amountPaise = 50_000L,
                categoryId = 1L,
                description = "Lunch",
                timestampMillis = 1000L,
                paymentMethod = PaymentMethod.UPI,
                createdAtMillis = 1000L,
                updatedAtMillis = 1000L
            ),
            TransactionEntity(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountPaise = 50_000L,
                categoryId = 999L, // Missing category
                description = "Uncategorized",
                timestampMillis = 2000L,
                paymentMethod = PaymentMethod.CASH,
                createdAtMillis = 2000L,
                updatedAtMillis = 2000L
            )
        )

        val breakdown = AnalyticsCalculator.calculateCategoryBreakdown(
            transactions = txs,
            categoriesById = mapOf(1L to food),
            type = TransactionType.EXPENSE
        )
        assertEquals(1, breakdown.size)
        assertEquals(50.0, breakdown[0].percentage, 0.001)
    }

    @Test
    fun carryoverPrompt_identifiesSurplusAndDeficit() {
        val prev = YearMonth.of(2026, 11)
        val current = YearMonth.of(2026, 12)

        val surplus = MonthCarryoverPrompt(
            previousMonth = prev,
            targetMonth = current,
            balancePaise = 150_000L,
            targetMonthOverallBudgetPaise = 500_000L
        )
        assertTrue(surplus.isSurplus)
        assertFalse(surplus.isDeficit)

        val deficit = MonthCarryoverPrompt(
            previousMonth = prev,
            targetMonth = current,
            balancePaise = -75_000L,
            targetMonthOverallBudgetPaise = 500_000L
        )
        assertFalse(deficit.isSurplus)
        assertTrue(deficit.isDeficit)
    }

    @Test
    fun balanceHealth_computesClosingBalanceAccurately() {
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.INCOME,
                amountPaise = 200_000L,
                categoryId = 10L,
                description = "Freelance",
                timestampMillis = 1000L,
                paymentMethod = PaymentMethod.UPI,
                createdAtMillis = 1000L,
                updatedAtMillis = 1000L
            ),
            TransactionEntity(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountPaise = 850_000L,
                categoryId = 1L,
                description = "Rent",
                timestampMillis = 2000L,
                paymentMethod = PaymentMethod.BANK_TRANSFER,
                createdAtMillis = 2000L,
                updatedAtMillis = 2000L
            )
        )
        val health = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = txs,
            lowBalanceThresholdPaise = 100_000L,
            overallMonthlyBudgetPaise = 500_000L
        )
        // 500,000 + 200,000 - 850,000 = -150,000 paise deficit
        assertEquals(-150_000L, health.availableBalancePaise)
    }
}
