package com.example

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SpendWiseCalculationsTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    private val foodCat = CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0)
    private val rentCat = CategoryEntity(2L, "Rent", TransactionType.EXPENSE, "home", 0xFF5D6D7E, true, 1)
    private val salaryCat = CategoryEntity(3L, "Salary", TransactionType.INCOME, "account_balance_wallet", 0xFF0F7B53, true, 0)
    private val categoriesById = mapOf(1L to foodCat, 2L to rentCat, 3L to salaryCat)

    private fun tx(
        id: Long,
        type: TransactionType,
        paise: Long,
        categoryId: Long,
        date: LocalDate,
        time: LocalTime = LocalTime.of(12, 0),
        desc: String = "Entry $id"
    ) = TransactionEntity(
        id = id,
        type = type,
        amountPaise = paise,
        categoryId = categoryId,
        description = desc,
        timestampMillis = DateUtils.toEpochMillis(date, time, istZone),
        paymentMethod = PaymentMethod.UPI
    )

    @Test
    fun `indian rupee formatting and exact paise parsing`() {
        assertEquals("₹1,25,000.50", MoneyFormatter.formatInr(12_500_050L))
        assertEquals("-₹45,200.00", MoneyFormatter.formatInr(-4_520_000L))
        assertEquals("₹99,99,99,999.00", MoneyFormatter.formatInr(99_999_999_900L))
        assertEquals("₹0.05", MoneyFormatter.formatInr(5L))
        assertEquals("125000.50", MoneyFormatter.paiseToPlainDecimal(12_500_050L))

        assertEquals(12_500_050L, MoneyFormatter.parseRupeeInputToPaise("1,25,000.50"))
        assertEquals(10_050L, MoneyFormatter.parseRupeeInputToPaise("100.5"))
        assertEquals(99_999_999_900L, MoneyFormatter.parseRupeeInputToPaise("999999999"))
        assertNull(MoneyFormatter.parseRupeeInputToPaise("100.123"))
        assertNull(MoneyFormatter.parseRupeeInputToPaise("-50"))
    }

    @Test
    fun `validation enforces amount range, category, description, and notes limits`() {
        val valid = ValidationUtils.validateTransaction(
            amountPaise = MoneyFormatter.MAX_AMOUNT_PAISE,
            categoryId = 1L,
            description = "a".repeat(200),
            notes = "n".repeat(1000)
        )
        assertTrue(valid.isValid)

        val tooLarge = ValidationUtils.validateTransaction(
            amountPaise = MoneyFormatter.MAX_AMOUNT_PAISE + 1L,
            categoryId = 1L,
            description = "ok",
            notes = ""
        )
        assertFalse(tooLarge.isValid)
        assertNotNull(tooLarge.amountError)

        val zeroAmount = ValidationUtils.validateTransaction(0L, null, "a".repeat(201), "n".repeat(1001))
        assertFalse(zeroAmount.isValid)
        assertNotNull(zeroAmount.amountError)
        assertNotNull(zeroAmount.categoryError)
        assertNotNull(zeroAmount.descriptionError)
        assertNotNull(zeroAmount.notesError)
    }

    @Test
    fun `totals and savings percentage calculation`() {
        val txs = listOf(
            tx(1, TransactionType.INCOME, 10_000_000L, 3L, LocalDate.of(2026, 3, 1)),   // ₹1,00,000
            tx(2, TransactionType.EXPENSE, 2_500_000L, 2L, LocalDate.of(2026, 3, 2)),   // ₹25,000
            tx(3, TransactionType.EXPENSE, 500_050L, 1L, LocalDate.of(2026, 3, 5))      // ₹5,000.50
        )

        val totals = AnalyticsCalculator.calculateTotals(txs)
        assertEquals(10_000_000L, totals.incomePaise)
        assertEquals(3_000_050L, totals.expensePaise)
        assertEquals(6_999_950L, totals.savingsPaise)
        assertEquals(69.9995, totals.savingsPercentage!!, 0.001)
    }

    @Test
    fun `weekly monthly and yearly calculations handle leap years and boundaries`() {
        // Leap year February 2024 (29 days) + year boundary Dec 31 2023 / Jan 1 2024
        val txs = listOf(
            tx(1, TransactionType.EXPENSE, 100_000L, 1L, LocalDate.of(2023, 12, 31), LocalTime.of(23, 59)),
            tx(2, TransactionType.EXPENSE, 200_000L, 1L, LocalDate.of(2024, 1, 15)),
            tx(3, TransactionType.EXPENSE, 300_000L, 1L, LocalDate.of(2024, 2, 29)), // Leap day!
            tx(4, TransactionType.EXPENSE, 400_000L, 2L, LocalDate.of(2024, 2, 26)), // Monday of leap week
            tx(5, TransactionType.EXPENSE, 500_000L, 2L, LocalDate.of(2024, 3, 1))   // Next month
        )

        // Monthly view for Feb 2024 should have 29 daily bars and sum only Feb transactions (300k + 400k = 700k)
        val febMonth = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = categoriesById,
            periodType = PeriodType.MONTH,
            anchorDate = LocalDate.of(2024, 2, 14),
            firstDayOfWeek = FirstDayOfWeekOption.MONDAY,
            dateFormat = DateFormatOption.DD_MM_YYYY,
            zoneId = istZone,
            today = LocalDate.of(2024, 2, 29)
        )
        assertEquals(29, febMonth.spendingBars.size)
        assertEquals(700_000L, febMonth.totals.expensePaise)
        assertEquals(200_000L, febMonth.comparison.previousExpensePaise) // Jan 2024
        assertEquals(500_000L, febMonth.comparison.deltaPaise)
        assertEquals(250.0, febMonth.comparison.percentageChange!!, 0.01)

        // Weekly view containing Feb 29 2024 (Mon Feb 26 .. Sun Mar 3) includes Feb 26, Feb 29, Mar 1
        val leapWeek = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = categoriesById,
            periodType = PeriodType.WEEK,
            anchorDate = LocalDate.of(2024, 2, 29),
            firstDayOfWeek = FirstDayOfWeekOption.MONDAY,
            zoneId = istZone,
            today = LocalDate.of(2024, 3, 3)
        )
        assertEquals(7, leapWeek.spendingBars.size)
        assertEquals(LocalDate.of(2024, 2, 26), leapWeek.periodRange.startDate)
        assertEquals(LocalDate.of(2024, 3, 3), leapWeek.periodRange.endDateInclusive)
        assertEquals(1_200_000L, leapWeek.totals.expensePaise)

        // Yearly view for 2024 excludes Dec 31 2023 and includes all 2024 transactions across 12 bars
        val year2024 = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = categoriesById,
            periodType = PeriodType.YEAR,
            anchorDate = LocalDate.of(2024, 6, 1),
            zoneId = istZone,
            today = LocalDate.of(2024, 12, 31)
        )
        assertEquals(12, year2024.spendingBars.size)
        assertEquals(1_400_000L, year2024.totals.expensePaise)
        assertEquals(100_000L, year2024.comparison.previousExpensePaise) // 2023
    }

    @Test
    fun `category totals are accurately ranked with exact percentages`() {
        val txs = listOf(
            tx(1, TransactionType.EXPENSE, 150_000L, 1L, LocalDate.of(2026, 5, 1)),
            tx(2, TransactionType.EXPENSE, 50_000L, 1L, LocalDate.of(2026, 5, 2)),
            tx(3, TransactionType.EXPENSE, 600_000L, 2L, LocalDate.of(2026, 5, 3)),
            tx(4, TransactionType.INCOME, 900_000L, 3L, LocalDate.of(2026, 5, 1)) // Excluded from expense breakdown
        )

        val breakdown = AnalyticsCalculator.calculateCategoryBreakdown(txs, categoriesById, TransactionType.EXPENSE)
        assertEquals(2, breakdown.size)
        assertEquals("Rent", breakdown[0].category.name)
        assertEquals(600_000L, breakdown[0].totalPaise)
        assertEquals(75.0, breakdown[0].percentage, 0.001)
        assertEquals(1, breakdown[0].transactionCount)

        assertEquals("Food", breakdown[1].category.name)
        assertEquals(200_000L, breakdown[1].totalPaise)
        assertEquals(25.0, breakdown[1].percentage, 0.001)
        assertEquals(2, breakdown[1].transactionCount)
    }

    @Test
    fun `budget percentage calculations trigger normal, warning at 80pct, and exceeded over 100pct`() {
        val overallBudget = BudgetEntity(1L, 2026, 5, BudgetEntity.OVERALL_CATEGORY_ID, 1_000_000L) // ₹10,000
        val foodBudget = BudgetEntity(2L, 2026, 5, 1L, 500_000L) // ₹5,000

        // Normal: 79.9% spent
        val normalTxs = listOf(tx(1, TransactionType.EXPENSE, 799_000L, 2L, LocalDate.of(2026, 5, 5)))
        val normalProg = AnalyticsCalculator.calculateBudgetProgress(overallBudget, null, normalTxs)
        assertEquals(799_000L, normalProg.spentPaise)
        assertEquals(201_000L, normalProg.remainingPaise)
        assertEquals(79.9, normalProg.percentageUsed, 0.01)
        assertEquals(BudgetAlertState.NORMAL, normalProg.alertState)

        // Warning: exactly 80% spent
        val warningTxs = listOf(tx(2, TransactionType.EXPENSE, 400_000L, 1L, LocalDate.of(2026, 5, 6)))
        val warningProg = AnalyticsCalculator.calculateBudgetProgress(foodBudget, foodCat, warningTxs)
        assertEquals(80.0, warningProg.percentageUsed, 0.01)
        assertEquals(100_000L, warningProg.remainingPaise)
        assertEquals(BudgetAlertState.WARNING, warningProg.alertState)

        // Exceeded: 120% spent
        val exceededTxs = listOf(
            tx(3, TransactionType.EXPENSE, 400_000L, 1L, LocalDate.of(2026, 5, 7)),
            tx(4, TransactionType.EXPENSE, 200_000L, 1L, LocalDate.of(2026, 5, 8))
        )
        val exceededProg = AnalyticsCalculator.calculateBudgetProgress(foodBudget, foodCat, exceededTxs)
        assertEquals(600_000L, exceededProg.spentPaise)
        assertEquals(-100_000L, exceededProg.remainingPaise)
        assertEquals(120.0, exceededProg.percentageUsed, 0.01)
        assertEquals(BudgetAlertState.EXCEEDED, exceededProg.alertState)
    }
}
