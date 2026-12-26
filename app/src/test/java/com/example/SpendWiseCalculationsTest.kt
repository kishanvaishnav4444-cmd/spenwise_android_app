package com.example

import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.StockEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BudgetAlertState
import com.example.domain.analytics.StockPortfolioCalculator
import com.example.domain.model.AppSettings
import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.model.StockAction
import com.example.domain.model.StockExchange
import com.example.domain.model.ThemeMode
import com.example.domain.model.ThemePalette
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

    @Test
    fun `daily usage estimator computes exact monthly, buffered, weekly, and yearly budgets`() {
        // ₹250/day in December 2026 (31 days)
        val decEstimate = AnalyticsCalculator.estimateBudgetFromDailyUsage(
            dailyUsagePaise = 25_000L,
            referenceMonth = java.time.YearMonth.of(2026, 12)
        )
        assertEquals(31, decEstimate.daysInMonth)
        assertEquals(775_000L, decEstimate.monthlyBudgetNeededPaise)   // ₹7,750
        assertEquals(891_250L, decEstimate.recommendedBudgetPaise)     // ₹8,912.50 (+15%)
        assertEquals(175_000L, decEstimate.weeklyNeedPaise)            // ₹1,750
        assertEquals(9_125_000L, decEstimate.yearlyNeedPaise)          // ₹91,250

        // Leap year February 2024 (29 days)
        val febLeapEstimate = AnalyticsCalculator.estimateBudgetFromDailyUsage(
            dailyUsagePaise = 25_000L,
            referenceMonth = java.time.YearMonth.of(2024, 2)
        )
        assertEquals(29, febLeapEstimate.daysInMonth)
        assertEquals(725_000L, febLeapEstimate.monthlyBudgetNeededPaise) // ₹7,250
    }

    @Test
    fun `ongoing month analytics projects full month spend and computes accurate budget forecast`() {
        val dec2026Budget = BudgetEntity(10L, 2026, 12, BudgetEntity.OVERALL_CATEGORY_ID, 500_000L) // ₹5,000
        val txs = listOf(
            // ₹600 spent across 2 active days in the first 3 elapsed days of Dec 2026 (Dec 1..Dec 3)
            tx(1, TransactionType.EXPENSE, 40_000L, 1L, LocalDate.of(2026, 12, 1)), // ₹400
            tx(2, TransactionType.EXPENSE, 20_000L, 1L, LocalDate.of(2026, 12, 3)), // ₹200
            tx(3, TransactionType.INCOME, 100_000L, 3L, LocalDate.of(2026, 12, 2))  // ₹1,000 extra income
        )

        val snapshot = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = categoriesById,
            periodType = PeriodType.MONTH,
            anchorDate = LocalDate.of(2026, 12, 3),
            zoneId = istZone,
            today = LocalDate.of(2026, 12, 3),
            budgets = listOf(dec2026Budget)
        )

        assertFalse(snapshot.isPeriodCompleted)
        assertEquals(3, snapshot.elapsedDays)
        assertEquals(31, snapshot.totalPeriodDays)
        assertEquals(2, snapshot.activeSpendingDays)
        assertEquals(2, snapshot.expenseTransactionCount)

        // Calendar daily average: ₹600 / 3 elapsed days = ₹200/day
        assertEquals(20_000L, snapshot.averageDailySpendPaise)
        // Active spend-day average: ₹600 / 2 active days = ₹300/day
        assertEquals(30_000L, snapshot.activeDayAverageSpendPaise)
        // Average per expense transaction: ₹600 / 2 = ₹300
        assertEquals(30_000L, snapshot.averageTransactionPaise)
        // Projected month spend: ₹200/day * 31 days = ₹6,200
        assertEquals(620_000L, snapshot.averageMonthlySpendPaise)
        assertEquals(500_000L, snapshot.periodMonthlyBudgetPaise)

        val forecast = snapshot.budgetForecast
        assertNotNull(forecast)
        forecast!!
        assertEquals(20_000L, forecast.dailyUsagePaise)
        assertEquals(620_000L, forecast.estimatedMonthlyNeedPaise)
        // Effective budget = ₹5,000 budget + ₹1,000 income = ₹6,000; spent ₹600 -> remaining ₹5,400
        assertEquals(600_000L, forecast.currentMonthEffectiveBudgetPaise)
        assertEquals(540_000L, forecast.currentMonthRemainingPaise)
        // Gap = ₹6,000 effective budget - ₹6,200 projected need = -₹200 shortfall
        assertEquals(-20_000L, forecast.projectedBudgetGapPaise)
        // Remaining days in Dec after Dec 3 = 28 days; safe daily limit = ₹5,400 / 28 = ₹192.86 (19286 paise)
        assertEquals(28, forecast.daysRemainingInMonth)
        assertEquals(19_286L, forecast.safeDailyLimitPaise)
        // Runway = ₹5,400 / ₹200/day = 27 days
        assertEquals(27, forecast.estimatedRunwayDays)
    }

    @Test
    fun `payment method breakdown sums to 100 percent and percent formatter guards non-finite values`() {
        val txs = listOf(
            tx(1, TransactionType.EXPENSE, 30_000L, 1L, LocalDate.of(2026, 6, 1)).copy(paymentMethod = PaymentMethod.UPI),
            tx(2, TransactionType.EXPENSE, 10_000L, 1L, LocalDate.of(2026, 6, 2)).copy(paymentMethod = PaymentMethod.CASH),
            tx(3, TransactionType.INCOME, 50_000L, 3L, LocalDate.of(2026, 6, 2)).copy(paymentMethod = PaymentMethod.BANK_TRANSFER)
        )

        val pmBreakdown = AnalyticsCalculator.calculatePaymentMethodBreakdown(txs)
        assertEquals(2, pmBreakdown.size)
        assertEquals(PaymentMethod.UPI, pmBreakdown[0].paymentMethod)
        assertEquals(75.0, pmBreakdown[0].percentage, 0.001)
        assertEquals(PaymentMethod.CASH, pmBreakdown[1].paymentMethod)
        assertEquals(25.0, pmBreakdown[1].percentage, 0.001)

        assertEquals("0%", AnalyticsCalculator.roundPercentOneDecimal(Double.NaN))
        assertEquals("0%", AnalyticsCalculator.roundPercentOneDecimal(Double.POSITIVE_INFINITY))
        assertEquals("12.5%", AnalyticsCalculator.roundPercentOneDecimal(12.5))
        assertEquals("100%", AnalyticsCalculator.roundPercentOneDecimal(100.0))

        // PaymentMethodSpendSummary includes exact matching expense transactions sorted newest-first
        val multiUpi = listOf(
            tx(10, TransactionType.EXPENSE, 15_000L, 1L, LocalDate.of(2026, 6, 1)).copy(paymentMethod = PaymentMethod.UPI),
            tx(11, TransactionType.EXPENSE, 25_000L, 1L, LocalDate.of(2026, 6, 5)).copy(paymentMethod = PaymentMethod.UPI),
            tx(12, TransactionType.EXPENSE, 10_000L, 1L, LocalDate.of(2026, 6, 3)).copy(paymentMethod = PaymentMethod.CASH)
        )
        val drilldown = AnalyticsCalculator.calculatePaymentMethodBreakdown(multiUpi)
        assertEquals(listOf(11L, 10L), drilldown[0].transactions.map { it.id })
        assertEquals(listOf(12L), drilldown[1].transactions.map { it.id })
    }

    @Test
    fun `no-spend days calculation handles on-track, partial shortfall, exhausted budget, and zero days`() {
        // ₹2,000 left, 15 days left, ₹200/day -> can afford 10 spend days -> 5 no-spend days needed
        val shortfall = AnalyticsCalculator.calculateNoSpendDaysNeeded(
            remainingBudgetPaise = 200_000L,
            dailySpendPaise = 20_000L,
            remainingDaysInMonth = 15
        )
        assertFalse(shortfall.isBudgetExhausted)
        assertEquals(10, shortfall.affordableSpendDays)
        assertEquals(5, shortfall.noSpendDaysNeeded)
        assertEquals(13_333L, shortfall.safeDailyLimitPaise)

        // ₹4,000 left, 15 days left, ₹200/day -> covers all 15 days -> 0 no-spend days needed
        val healthy = AnalyticsCalculator.calculateNoSpendDaysNeeded(
            remainingBudgetPaise = 400_000L,
            dailySpendPaise = 20_000L,
            remainingDaysInMonth = 15
        )
        assertFalse(healthy.isBudgetExhausted)
        assertEquals(15, healthy.affordableSpendDays)
        assertEquals(0, healthy.noSpendDaysNeeded)

        // Exhausted (₹0 or negative remaining) -> all remaining days must be no-spend days
        val exhausted = AnalyticsCalculator.calculateNoSpendDaysNeeded(
            remainingBudgetPaise = -50_000L,
            dailySpendPaise = 20_000L,
            remainingDaysInMonth = 12
        )
        assertTrue(exhausted.isBudgetExhausted)
        assertEquals(0, exhausted.affordableSpendDays)
        assertEquals(12, exhausted.noSpendDaysNeeded)
        assertEquals(0L, exhausted.safeDailyLimitPaise)

        // Month complete (0 remaining days)
        val completed = AnalyticsCalculator.calculateNoSpendDaysNeeded(
            remainingBudgetPaise = 100_000L,
            dailySpendPaise = 20_000L,
            remainingDaysInMonth = 0
        )
        assertEquals(0, completed.noSpendDaysNeeded)
        assertEquals(0, completed.affordableSpendDays)
    }

    @Test
    fun `weekly and monthly budget estimators use actual month and year calendar days`() {
        // 28-day Feb 2026 (365-day year) at ₹700/week -> ₹100/day -> ₹2,800/month, ₹36,500/year
        val feb2026 = AnalyticsCalculator.estimateBudgetFromWeeklyUsage(
            weeklyUsagePaise = 70_000L,
            referenceMonth = java.time.YearMonth.of(2026, 2)
        )
        assertEquals(28, feb2026.daysInMonth)
        assertEquals(365, feb2026.daysInYear)
        assertEquals(10_000L, feb2026.dailyUsagePaise)
        assertEquals(280_000L, feb2026.monthlyBudgetNeededPaise)
        assertEquals(3_650_000L, feb2026.yearlyNeedPaise)

        // 29-day leap Feb 2024 (366-day year) at ₹700/week -> ₹100/day -> ₹2,900/month, ₹36,600/year
        val feb2024 = AnalyticsCalculator.estimateBudgetFromWeeklyUsage(
            weeklyUsagePaise = 70_000L,
            referenceMonth = java.time.YearMonth.of(2024, 2)
        )
        assertEquals(29, feb2024.daysInMonth)
        assertEquals(366, feb2024.daysInYear)
        assertEquals(290_000L, feb2024.monthlyBudgetNeededPaise)
        assertEquals(3_660_000L, feb2024.yearlyNeedPaise)

        // 30-day Nov 2026 monthly estimator at ₹30,000/month -> ₹1,000/day, ₹3,60,000/year
        val nov2026 = AnalyticsCalculator.estimateBudgetFromMonthlyUsage(
            monthlyUsagePaise = 3_000_000L,
            referenceMonth = java.time.YearMonth.of(2026, 11)
        )
        assertEquals(30, nov2026.daysInMonth)
        assertEquals(100_000L, nov2026.dailyUsagePaise)
        assertEquals(3_000_000L, nov2026.monthlyBudgetNeededPaise)
        assertEquals(36_000_000L, nov2026.yearlyNeedPaise)
    }

    @Test
    fun `yearly analytics computes highest month, active month avg, annual budget, and avoids current-month dilution`() {
        val budgets = listOf(
            BudgetEntity(1L, 2026, 11, BudgetEntity.OVERALL_CATEGORY_ID, 500_000L), // ₹5,000 Nov
            BudgetEntity(2L, 2026, 12, BudgetEntity.OVERALL_CATEGORY_ID, 600_000L)  // ₹6,000 Dec
        )
        val txs = listOf(
            // Started tracking in Nov 2026: ₹3,000 in Nov, ₹1,000 in first 5 days of Dec (₹200/day)
            tx(1, TransactionType.EXPENSE, 300_000L, 1L, LocalDate.of(2026, 11, 10)),
            tx(2, TransactionType.EXPENSE, 100_000L, 1L, LocalDate.of(2026, 12, 2))
        )

        val snapshot = AnalyticsCalculator.computeAnalytics(
            allTransactions = txs,
            categoriesById = categoriesById,
            periodType = PeriodType.YEAR,
            anchorDate = LocalDate.of(2026, 12, 5),
            zoneId = istZone,
            today = LocalDate.of(2026, 12, 5),
            budgets = budgets
        )

        assertEquals(365, snapshot.daysInReferenceYear)
        assertEquals(2, snapshot.activeMonthsInYear)
        assertEquals(200_000L, snapshot.activeMonthAverageSpendPaise) // ₹4,000 / 2 active months
        assertEquals(java.time.YearMonth.of(2026, 11), snapshot.highestMonth?.yearMonth)
        assertEquals(300_000L, snapshot.highestMonth?.totalPaise)
        assertEquals(1_100_000L, snapshot.periodAnnualBudgetPaise) // ₹5,000 + ₹6,000
        assertEquals(2, snapshot.budgetedMonthsInYear)

        // Budget forecast for Dec 2026 must use Dec's own pace (₹1,000 / 5 elapsed days = ₹200/day),
        // NOT ₹4,000 / 339 elapsed days in the year!
        val forecast = snapshot.budgetForecast
        assertNotNull(forecast)
        forecast!!
        assertEquals(java.time.YearMonth.of(2026, 12), forecast.referenceMonth)
        assertEquals(20_000L, forecast.dailyUsagePaise)
        assertEquals(620_000L, forecast.estimatedMonthlyNeedPaise) // ₹200 * 31 days
        assertNotNull(forecast.noSpendPlan)
        // Remaining in Dec = ₹6,000 - ₹1,000 = ₹5,000; 26 remaining days; ₹200/day -> 25 affordable -> 1 no-spend day!
        assertEquals(26, forecast.noSpendPlan!!.remainingDaysInMonth)
        assertEquals(25, forecast.noSpendPlan!!.affordableSpendDays)
        assertEquals(1, forecast.noSpendPlan!!.noSpendDaysNeeded)
    }

    @Test
    fun `stock portfolio calculator computes total invested, profit, loss, stop-loss alerts, and monthly breakdown`() {
        val empty = StockPortfolioCalculator.compute(emptyList(), zoneId = istZone)
        assertEquals(0L, empty.totalInvestedAllTimePaise)
        assertEquals(0L, empty.currentPortfolioValuePaise)
        assertEquals(0.0, empty.overallReturnPercent, 0.001)
        assertNull(empty.winRatePercent)

        val entries = listOf(
            // Jan 2026: Buy 10 TCS @ ₹3,000 (₹30,000 invested), CMP ₹3,600 -> +₹6,000 profit (+20%)
            StockEntryEntity(
                id = 1L,
                symbol = "TCS",
                companyName = "Tata Consultancy Services",
                sector = "IT & Tech",
                exchange = "NSE",
                action = StockAction.BUY,
                quantity = 10.0,
                buyPricePaise = 300_000L,
                currentPricePaise = 360_000L,
                investedAmountPaise = 3_000_000L,
                chargesPaise = 1_500L,
                tradeDateMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 1, 12), LocalTime.of(10, 0), istZone)
            ),
            // Feb 2026: Buy 20 HDFCBANK @ ₹1,500 (₹30,000 invested), CMP ₹1,200 -> -₹6,000 loss (-20%, breaches -10% stop-loss)
            StockEntryEntity(
                id = 2L,
                symbol = "HDFCBANK",
                companyName = "HDFC Bank",
                sector = "Banking & Finance",
                exchange = "NSE",
                action = StockAction.BUY,
                quantity = 20.0,
                buyPricePaise = 150_000L,
                currentPricePaise = 120_000L,
                investedAmountPaise = 3_000_000L,
                chargesPaise = 1_500L,
                tradeDateMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 2, 8), LocalTime.of(11, 0), istZone)
            ),
            // Mar 2026: Dividend from TCS ₹2,000
            StockEntryEntity(
                id = 3L,
                symbol = "TCS",
                companyName = "Tata Consultancy Services",
                sector = "IT & Tech",
                exchange = "NSE",
                action = StockAction.DIVIDEND,
                quantity = 10.0,
                buyPricePaise = 20_000L,
                currentPricePaise = 360_000L,
                investedAmountPaise = 200_000L,
                realizedPnlPaise = 200_000L,
                tradeDateMillis = DateUtils.toEpochMillis(LocalDate.of(2026, 3, 20), LocalTime.of(14, 0), istZone)
            )
        )

        val snap = StockPortfolioCalculator.compute(
            entries = entries,
            stopLossWarningPercent = 10.0,
            includeUnrealizedInTotals = true,
            zoneId = istZone
        )

        assertEquals(6_000_000L, snap.totalInvestedAllTimePaise)
        assertEquals(6_000_000L, snap.openInvestedPaise)
        assertEquals(6_000_000L, snap.currentPortfolioValuePaise) // ₹36,000 + ₹24,000
        assertEquals(200_000L, snap.totalDividendPaise)
        assertEquals(3_000L, snap.totalChargesPaise)
        // TCS net = +600,000 + 200,000 - 1,500 = +798,500; HDFC net = -600,000 - 1,500 = -601,500
        assertEquals(798_500L, snap.totalProfitPaise)
        assertEquals(601_500L, snap.totalLossPaise)
        assertEquals(197_000L, snap.netPnlPaise)
        assertEquals(1, snap.winCount)
        assertEquals(1, snap.lossCount)
        assertEquals(50.0, snap.winRatePercent!!, 0.01)
        assertEquals(1, snap.stopLossAlerts.size)
        assertEquals("HDFCBANK", snap.stopLossAlerts.first().symbol)
        assertEquals("TCS", snap.bestPerformer?.symbol)
        assertEquals("HDFCBANK", snap.worstPerformer?.symbol)
        assertEquals(3, snap.monthlyInvestments.size)
        assertEquals(3_000_000L, snap.monthlyInvestments[0].investedPaise)
        assertEquals(3_000_000L, snap.monthlyInvestments[1].investedPaise)
        assertEquals(2, snap.sectorAllocations.size)
    }

    @Test
    fun `mode specific settings round trip json and override app settings cleanly`() {
        val custom = ModeSpecificSettings(
            themeMode = ThemeMode.DARK,
            themePalette = ThemePalette.AMOLED_BLACK,
            fontStyle = com.example.domain.model.FontStyleOption.OUTFIT,
            fontSize = com.example.domain.model.FontSizeOption.LARGE,
            iconPack = com.example.domain.model.IconPackOption.OUTLINED,
            showDecimals = false,
            lowBalanceThresholdPaise = 250_000L,
            budgetWarningPercent = 85,
            defaultExchange = StockExchange.ETF,
            defaultBrokeragePercent = 0.10,
            targetAnnualReturnPercent = 18.0,
            stopLossWarningPercent = 12.0,
            showUnrealizedInTotals = false
        )

        val restored = ModeSpecificSettings.fromJson(custom.toJson())
        assertEquals(custom, restored)

        val merged = restored.applyToAppSettings(AppSettings())
        assertEquals(ThemeMode.DARK, merged.themeMode)
        assertEquals(ThemePalette.AMOLED_BLACK, merged.themePalette)
        assertEquals(com.example.domain.model.FontStyleOption.OUTFIT, merged.fontStyle)
        assertEquals(com.example.domain.model.FontSizeOption.LARGE, merged.fontSize)
        assertEquals(com.example.domain.model.IconPackOption.OUTLINED, merged.iconPack)
        assertFalse(merged.showDecimals)
        assertEquals(250_000L, merged.lowBalanceThresholdPaise)
        assertEquals(85, merged.budgetWarningPercent)
    }
}
