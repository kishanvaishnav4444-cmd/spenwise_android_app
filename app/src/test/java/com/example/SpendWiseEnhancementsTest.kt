package com.example

import com.example.data.export.PdfBillExporter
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
import com.example.notifications.DailyReminderScheduler
import com.example.widget.BudgetWidgetCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class SpendWiseEnhancementsTest {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    @Test
    fun `custom period range normalizes swapped dates and computes equal-length previous range`() {
        val start = LocalDate.of(2026, 11, 10)
        val end = LocalDate.of(2026, 11, 16) // 7 days inclusive

        val range = DateUtils.getCustomPeriodRange(end, start, istZone) // intentionally swapped
        assertEquals(start, range.startDate)
        assertEquals(end, range.endDateInclusive)

        val prev = DateUtils.getPreviousPeriodRange(range, FirstDayOfWeekOption.MONDAY, istZone)
        assertEquals(LocalDate.of(2026, 11, 3), prev.startDate)
        assertEquals(LocalDate.of(2026, 11, 9), prev.endDateInclusive)
    }

    @Test
    fun `analytics handles custom date ranges with daily bucketing for short ranges and monthly for long ranges`() {
        val food = CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0)
        val salary = CategoryEntity(2L, "Salary", TransactionType.INCOME, "account_balance_wallet", 0xFF0F7B53, true, 0)
        val cats = mapOf(1L to food, 2L to salary)

        val txs = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.INCOME,
                amountPaise = 5_000_000L, // ₹50,000
                categoryId = 2L,
                description = "Salary",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 2), LocalTime.of(10, 0), istZone),
                paymentMethod = PaymentMethod.BANK_TRANSFER
            ),
            TransactionEntity(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountPaise = 250_000L, // ₹2,500
                categoryId = 1L,
                description = "Groceries",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 5), LocalTime.of(19, 0), istZone),
                paymentMethod = PaymentMethod.UPI
            ),
            TransactionEntity(
                id = 3L,
                type = TransactionType.EXPENSE,
                amountPaise = 100_000L, // ₹1,000 outside short range
                categoryId = 1L,
                description = "October lunch",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 10, 15), LocalTime.of(13, 0), istZone),
                paymentMethod = PaymentMethod.CASH
            )
        )

        // Short 10-day range -> daily buckets
        val shortSummary = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = cats,
            periodType = PeriodType.CUSTOM,
            anchorDate = LocalDate.of(2026, 11, 10),
            firstDayOfWeek = FirstDayOfWeekOption.MONDAY,
            zoneId = istZone,
            customStartDate = LocalDate.of(2026, 11, 1),
            customEndDate = LocalDate.of(2026, 11, 10)
        )
        assertEquals(5_000_000L, shortSummary.totals.incomePaise)
        assertEquals(250_000L, shortSummary.totals.expensePaise)
        assertEquals(4_750_000L, shortSummary.totals.savingsPaise)
        assertEquals(10, shortSummary.spendingBars.size)

        // Long 60-day range -> monthly buckets (Oct & Nov = 2 buckets)
        val longSummary = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = cats,
            periodType = PeriodType.CUSTOM,
            anchorDate = LocalDate.of(2026, 11, 30),
            firstDayOfWeek = FirstDayOfWeekOption.MONDAY,
            zoneId = istZone,
            customStartDate = LocalDate.of(2026, 10, 1),
            customEndDate = LocalDate.of(2026, 11, 30)
        )
        assertEquals(350_000L, longSummary.totals.expensePaise)
        assertEquals(2, longSummary.spendingBars.size)
    }

    @Test
    fun `pdf bill builder computes totals, net balance, bill number, and top expense categories`() {
        val food = CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0)
        val rent = CategoryEntity(2L, "Rent", TransactionType.EXPENSE, "home", 0xFF2B6CB0, true, 1)
        val salary = CategoryEntity(3L, "Salary", TransactionType.INCOME, "account_balance_wallet", 0xFF0F7B53, true, 2)
        val cats = mapOf(1L to food, 2L to rent, 3L to salary)

        val txs = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.INCOME,
                amountPaise = 8_000_000L,
                categoryId = 3L,
                description = "Monthly salary",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 1), LocalTime.of(9, 0), istZone),
                paymentMethod = PaymentMethod.BANK_TRANSFER
            ),
            TransactionEntity(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountPaise = 1_800_000L,
                categoryId = 2L,
                description = "Flat rent",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 3), LocalTime.of(11, 0), istZone),
                paymentMethod = PaymentMethod.UPI
            ),
            TransactionEntity(
                id = 3L,
                type = TransactionType.EXPENSE,
                amountPaise = 120_000L,
                categoryId = 1L,
                description = "Team lunch",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 5), LocalTime.of(13, 30), istZone),
                paymentMethod = PaymentMethod.UPI
            )
        )

        val bill = PdfBillExporter.buildBillData(
            transactions = txs,
            categoriesById = cats,
            periodLabel = "01/11/2026 – 30/11/2026",
            dateFormat = DateFormatOption.DD_MM_YYYY,
            zoneId = istZone,
            generatedAtMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 28), LocalTime.of(15, 0), istZone)
        )

        assertTrue(bill.billNumber.startsWith("SW-20261128-"))
        assertEquals(3, bill.rows.size)
        assertEquals(8_000_000L, bill.totalIncomePaise)
        assertEquals(1_920_000L, bill.totalExpensePaise)
        assertEquals(6_080_000L, bill.netSavingsPaise)
        assertEquals("Rent", bill.topExpenseCategories.first().categoryName)
        assertEquals(1_800_000L, bill.topExpenseCategories.first().totalPaise)
        assertEquals("TOTAL INCOME", bill.primaryFundsLabel)
        assertEquals(8_000_000L, bill.primaryFundsPaise)
        assertEquals(6_080_000L, bill.remainingAmountPaise)
    }

    @Test
    fun `pdf bill uses monthly budget plus income minus expenses for totals and remaining balance`() {
        val food = CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0)
        val salary = CategoryEntity(2L, "Bonus", TransactionType.INCOME, "account_balance_wallet", 0xFF0F7B53, true, 1)
        val cats = mapOf(1L to food, 2L to salary)
        val expenseTx = TransactionEntity(
            id = 1L,
            type = TransactionType.EXPENSE,
            amountPaise = 4_000L, // ₹40.00
            categoryId = 1L,
            description = "Tea and snacks",
            timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 28), LocalTime.of(10, 0), istZone),
            paymentMethod = PaymentMethod.UPI
        )

        val billNoIncome = PdfBillExporter.buildBillData(
            transactions = listOf(expenseTx),
            categoriesById = cats,
            periodLabel = "01/11/2026 – 28/11/2026",
            overallBudgetPaise = 200_000L, // ₹2,000.00
            budgetPeriodLabel = "Nov 2026",
            budgetIncomePaise = 0L,
            budgetSpentPaise = 4_000L,
            zoneId = istZone
        )

        assertEquals("MONTHLY BUDGET", billNoIncome.primaryFundsLabel)
        assertEquals(200_000L, billNoIncome.primaryFundsPaise)
        assertEquals(4_000L, billNoIncome.totalExpensePaise)
        assertEquals("REMAINING BALANCE", billNoIncome.remainingLabel)
        assertEquals(196_000L, billNoIncome.remainingAmountPaise) // ₹1,960.00
        assertEquals(196_000L, billNoIncome.budgetRemainingPaise)

        val incomeTx = TransactionEntity(
            id = 2L,
            type = TransactionType.INCOME,
            amountPaise = 50_000L, // ₹500.00 added to budget
            categoryId = 2L,
            description = "Cashback",
            timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 28), LocalTime.of(12, 0), istZone),
            paymentMethod = PaymentMethod.UPI
        )
        val billWithIncome = PdfBillExporter.buildBillData(
            transactions = listOf(expenseTx, incomeTx),
            categoriesById = cats,
            periodLabel = "01/11/2026 – 28/11/2026",
            overallBudgetPaise = 200_000L, // ₹2,000.00
            budgetPeriodLabel = "Nov 2026",
            budgetIncomePaise = 50_000L,
            budgetSpentPaise = 4_000L,
            zoneId = istZone
        )

        assertEquals("BUDGET + INCOME", billWithIncome.primaryFundsLabel)
        assertEquals(250_000L, billWithIncome.primaryFundsPaise) // ₹2,500.00
        assertEquals(4_000L, billWithIncome.totalExpensePaise)
        assertEquals(246_000L, billWithIncome.remainingAmountPaise) // ₹2,460.00
        assertEquals(246_000L, billWithIncome.budgetRemainingPaise)
    }

    @Test
    fun `unified monthly balance sums monthly budget plus month income minus month expenses`() {
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.INCOME,
                amountPaise = 500_000L, // ₹5,000
                categoryId = 2L,
                description = "Freelance",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 2), LocalTime.of(10, 0), istZone),
                paymentMethod = PaymentMethod.UPI
            ),
            TransactionEntity(
                id = 2L,
                type = TransactionType.EXPENSE,
                amountPaise = 120_000L, // ₹1,200
                categoryId = 1L,
                description = "Groceries",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 4), LocalTime.of(18, 0), istZone),
                paymentMethod = PaymentMethod.UPI
            )
        )

        val health = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = txs,
            lowBalanceThresholdPaise = 200_000L,
            overallMonthlyBudgetPaise = 1_000_000L // ₹10,000 monthly budget
        )

        assertTrue(health.hasMonthlyBudget)
        assertEquals(1_000_000L, health.monthlyBudgetPaise)
        assertEquals(500_000L, health.totalIncomePaise)
        assertEquals(120_000L, health.totalExpensePaise)
        assertEquals(1_380_000L, health.availableBalancePaise) // ₹10,000 + ₹5,000 - ₹1,200 = ₹13,800
        assertEquals(com.example.domain.model.BalanceStatus.HEALTHY, health.status)

        val lowHealth = AnalyticsCalculator.calculateBalanceHealth(
            monthTransactions = listOf(
                TransactionEntity(
                    id = 3L,
                    type = TransactionType.EXPENSE,
                    amountPaise = 850_000L, // ₹8,500
                    categoryId = 1L,
                    description = "Rent",
                    timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 5), LocalTime.of(9, 0), istZone),
                    paymentMethod = PaymentMethod.BANK_TRANSFER
                )
            ),
            lowBalanceThresholdPaise = 200_000L, // ₹2,000 threshold
            overallMonthlyBudgetPaise = 1_000_000L // ₹10,000 budget -> ₹1,500 left (LOW)
        )
        assertEquals(150_000L, lowHealth.availableBalancePaise)
        assertEquals(com.example.domain.model.BalanceStatus.LOW, lowHealth.status)
    }

    @Test
    fun `daily reminder scheduler adjusts times cleanly and rolls past times to next day`() {
        val adjusted = DailyReminderScheduler.adjustTimesForCount(listOf("08:30"), 3)
        assertEquals(3, adjusted.size)
        assertTrue(adjusted.contains("08:30"))

        val trimmed = DailyReminderScheduler.adjustTimesForCount(listOf("09:00", "13:00", "18:00", "21:00"), 2)
        assertEquals(listOf("09:00", "13:00"), trimmed)

        val now = ZonedDateTime.of(2026, 11, 28, 15, 0, 0, 0, istZone)
        val sameDayFuture = DailyReminderScheduler.computeNextTriggerMillis(20, 30, now)
        val expectedSameDay = ZonedDateTime.of(2026, 11, 28, 20, 30, 0, 0, istZone).toInstant().toEpochMilli()
        assertEquals(expectedSameDay, sameDayFuture)

        val nextDayRollover = DailyReminderScheduler.computeNextTriggerMillis(9, 0, now)
        val expectedNextDay = ZonedDateTime.of(2026, 11, 29, 9, 0, 0, 0, istZone).toInstant().toEpochMilli()
        assertEquals(expectedNextDay, nextDayRollover)
    }

    @Test
    fun `widget calculator surfaces low and exceeded category budgets even when overall budget is healthy`() {
        val food = CategoryEntity(1L, "Food", TransactionType.EXPENSE, "restaurant", 0xFFE06D3B, true, 0)
        val budgets = listOf(
            BudgetEntity(1L, 2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 5_000_000L), // ₹50,000 overall
            BudgetEntity(2L, 2026, 11, 1L, 500_000L) // ₹5,000 Food budget
        )
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                type = TransactionType.EXPENSE,
                amountPaise = 450_000L, // ₹4,500 -> 90% of Food budget!
                categoryId = 1L,
                description = "Groceries & dining",
                timestampMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 11, 12), LocalTime.of(19, 0), istZone),
                paymentMethod = PaymentMethod.UPI
            )
        )

        val widgetState = BudgetWidgetCalculator.compute(
            monthBudgets = budgets,
            monthTransactions = txs,
            categoriesById = mapOf(1L to food),
            today = LocalDate.of(2026, 11, 20),
            zoneId = istZone,
            warningThresholdPercent = 80
        )

        assertEquals(1, widgetState.lowBudgetCount)
        assertEquals(BudgetAlertState.WARNING, widgetState.alertState)
        assertNotNull(widgetState.lowBudgetAlertText)
        assertTrue(widgetState.lowBudgetAlertText!!.contains("Food"))
    }
}
