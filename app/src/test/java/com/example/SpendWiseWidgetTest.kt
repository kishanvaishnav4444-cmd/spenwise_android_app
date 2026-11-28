package com.example

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.model.PaymentMethod
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.widget.BudgetWidgetCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SpendWiseWidgetTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 11, 28)

    private fun tx(
        id: Long,
        type: TransactionType,
        paise: Long,
        date: LocalDate
    ) = TransactionEntity(
        id = id,
        type = type,
        amountPaise = paise,
        categoryId = 1L,
        description = "Tx $id",
        timestampMillis = DateUtils.toEpochMillis(date, LocalTime.of(10, 0), istZone),
        paymentMethod = PaymentMethod.UPI
    )

    @Test
    fun `widget state without overall budget shows current month spent and setup prompt`() {
        val txs = listOf(
            tx(1, TransactionType.EXPENSE, 450_050L, LocalDate.of(2026, 11, 10)), // ₹4,500.50
            tx(2, TransactionType.INCOME, 5_000_000L, LocalDate.of(2026, 11, 1)), // ignored
            tx(3, TransactionType.EXPENSE, 900_000L, LocalDate.of(2026, 10, 28))  // prev month ignored
        )

        val state = BudgetWidgetCalculator.compute(
            monthBudgets = emptyList(),
            monthTransactions = txs,
            today = today,
            zoneId = istZone
        )

        assertFalse(state.hasBudget)
        assertEquals("November 2026", state.monthLabel)
        assertEquals("Spent This Month", state.statusLabel)
        assertEquals("₹4,500.50", state.primaryAmountText)
        assertTrue(state.footerSummary.contains("Tap to set limit"))
    }

    @Test
    fun `widget state calculates normal, warning at 80pct, and exceeded budget accurately`() {
        val budget = BudgetEntity(
            id = 1L,
            year = 2026,
            month = 11,
            categoryId = BudgetEntity.OVERALL_CATEGORY_ID,
            limitPaise = 2_000_000L // ₹20,000
        )

        // Normal: ₹5,000 spent -> ₹15,000 remaining (25%)
        val normalState = BudgetWidgetCalculator.compute(
            monthBudgets = listOf(budget),
            monthTransactions = listOf(tx(1, TransactionType.EXPENSE, 500_000L, LocalDate.of(2026, 11, 5))),
            today = today,
            zoneId = istZone
        )
        assertTrue(normalState.hasBudget)
        assertEquals(BudgetAlertState.NORMAL, normalState.alertState)
        assertEquals("₹15,000.00", normalState.primaryAmountText)
        assertEquals(25, normalState.progressPercent)
        assertEquals("Spent ₹5,000 of ₹20,000", normalState.footerSummary)

        // Warning: ₹16,500 spent -> ₹3,500 remaining (82.5% -> 83)
        val warningState = BudgetWidgetCalculator.compute(
            monthBudgets = listOf(budget),
            monthTransactions = listOf(tx(2, TransactionType.EXPENSE, 1_650_000L, LocalDate.of(2026, 11, 15))),
            today = today,
            zoneId = istZone
        )
        assertEquals(BudgetAlertState.WARNING, warningState.alertState)
        assertEquals("₹3,500.00", warningState.primaryAmountText)
        assertEquals(83, warningState.progressPercent)

        // Exceeded: ₹23,000 spent -> -₹3,000 remaining (clamped to 100%)
        val exceededState = BudgetWidgetCalculator.compute(
            monthBudgets = listOf(budget),
            monthTransactions = listOf(tx(3, TransactionType.EXPENSE, 2_300_000L, LocalDate.of(2026, 11, 20))),
            today = today,
            zoneId = istZone
        )
        assertEquals(BudgetAlertState.EXCEEDED, exceededState.alertState)
        assertEquals("-₹3,000.00", exceededState.primaryAmountText)
        assertEquals(100, exceededState.progressPercent)
        assertTrue(exceededState.footerSummary.contains("Exceeded by ₹3,000"))
    }
}
