package com.example

import com.example.data.local.entity.BusinessEntryEntity
import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanPaymentEntity
import com.example.data.local.entity.ModeRecordEntity
import com.example.domain.analytics.BusinessFinanceCalculator
import com.example.domain.analytics.LoanCalculator
import com.example.domain.analytics.RentalPropertyCalculator
import com.example.domain.analytics.SavingsGoalCalculator
import com.example.domain.analytics.SplitBillCalculator
import com.example.domain.analytics.TravelBudgetCalculator
import com.example.domain.model.BusinessEntryKind
import com.example.domain.model.BusinessPaymentStatus
import com.example.domain.model.LoanCategory
import com.example.domain.model.LoanDirection
import com.example.domain.model.ModeSpecificSettings
import com.example.domain.model.PaymentMethod
import com.example.domain.model.SplitType
import com.example.domain.model.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

class SpecializedModeCalculatorsTest {

    private val zone: ZoneId = ZoneId.of("UTC")

    private fun millisOf(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()

    // ------------------------------------------------------------------
    // 1. LOAN & EMI CALCULATOR
    // ------------------------------------------------------------------

    @Test
    fun loanEmi_standardReducingBalance_isAccurate() {
        // ₹10,00,000 at 10% p.a. for 12 months => EMI ≈ ₹87,915.89 (8_791_589 paise)
        val emi = LoanCalculator.calculateMonthlyEmiPaise(
            principalPaise = 100_000_000L,
            annualInterestRatePercent = 10.0,
            tenureMonths = 12
        )
        assertTrue("Expected EMI near 8791589 paise, got $emi", abs(emi - 8_791_589L) <= 5L)
    }

    @Test
    fun loanEmi_zeroPercentInterest_dividesEvenly() {
        val emi = LoanCalculator.calculateMonthlyEmiPaise(
            principalPaise = 12_000_000L,
            annualInterestRatePercent = 0.0,
            tenureMonths = 12
        )
        assertEquals(1_000_000L, emi)
    }

    @Test
    fun loanAmortization_closesAtZero_andPrepaymentSavesInterestAndMonths() {
        val start = LocalDate.of(2025, 1, 1)
        val baseline = LoanCalculator.buildAmortizationSchedule(
            principalPaise = 50_000_000L,
            annualInterestRatePercent = 12.0,
            tenureMonths = 24,
            startDate = start,
            emiDayOfMonth = 5
        )
        assertEquals(24, baseline.size)
        assertEquals(0L, baseline.last().closingBalancePaise)

        val withPrepay = LoanCalculator.buildAmortizationSchedule(
            principalPaise = 50_000_000L,
            annualInterestRatePercent = 12.0,
            tenureMonths = 24,
            startDate = start,
            emiDayOfMonth = 5,
            prepaymentsByInstallment = mapOf(3 to 15_000_000L)
        )
        assertEquals(0L, withPrepay.last().closingBalancePaise)
        assertTrue("Prepayment should shorten tenure", withPrepay.size < baseline.size)
        val baseInterest = baseline.sumOf { it.interestPaidPaise }
        val prepayInterest = withPrepay.sumOf { it.interestPaidPaise }
        assertTrue("Prepayment should reduce total interest", prepayInterest < baseInterest)
    }

    @Test
    fun loanSummary_detectsOverdueAndDueSoon_andTracksPrepaymentSavings() {
        val loan = LoanEntity(
            id = 1L,
            modeId = 10L,
            name = "Car Loan",
            direction = LoanDirection.TAKEN,
            category = LoanCategory.CAR,
            principalPaise = 50_000_000L,
            annualInterestRatePercent = 10.0,
            tenureMonths = 24,
            startDateMillis = millisOf(2025, 1, 5),
            emiDayOfMonth = 5
        )
        val payments = listOf(
            LoanPaymentEntity(id = 1L, modeId = 10L, loanId = 1L, amountPaise = 10_000_000L, isPrepayment = true, paymentDateMillis = millisOf(2025, 3, 1))
        )
        val overdueSummary = LoanCalculator.summarizeLoan(loan, payments, today = LocalDate.of(2025, 2, 10), zoneId = zone)
        assertTrue(overdueSummary.isOverdue)
        assertFalse(overdueSummary.isDueSoon)
        assertTrue(overdueSummary.interestSavedPaise > 0L)
        assertTrue(overdueSummary.monthsSaved > 0)

        val dueSoonSummary = LoanCalculator.summarizeLoan(loan, emptyList(), today = LocalDate.of(2025, 2, 1), zoneId = zone)
        assertFalse(dueSoonSummary.isOverdue)
        assertTrue(dueSoonSummary.isDueSoon)
    }

    // ------------------------------------------------------------------
    // 2. BUSINESS & GST CALCULATOR
    // ------------------------------------------------------------------

    @Test
    fun businessGst_exclusiveAndInclusive_intraAndInterState_areExact() {
        // Exclusive 18% on ₹1,000 (100000 paise) intra-state -> base=100000, gst=18000, cgst=9000, sgst=9000, total=118000
        val excl = BusinessFinanceCalculator.calculateGst(100_000L, 18.0, isInclusive = false, isInterState = false)
        assertEquals(100_000L, excl.baseAmountPaise)
        assertEquals(18_000L, excl.gstAmountPaise)
        assertEquals(118_000L, excl.totalAmountPaise)
        assertEquals(9_000L, excl.cgstPaise)
        assertEquals(9_000L, excl.sgstPaise)
        assertEquals(0L, excl.igstPaise)

        // Odd paisa split: 5% on 101 paise = 5 paise -> cgst=2, sgst=3
        val odd = BusinessFinanceCalculator.calculateGst(101L, 5.0, isInclusive = false, isInterState = false)
        assertEquals(odd.gstAmountPaise, odd.cgstPaise + odd.sgstPaise)

        // Inclusive 18% on ₹1,180 (118000 paise) inter-state -> base=100000, gst=18000, igst=18000
        val incl = BusinessFinanceCalculator.calculateGst(118_000L, 18.0, isInclusive = true, isInterState = true)
        assertEquals(100_000L, incl.baseAmountPaise)
        assertEquals(18_000L, incl.gstAmountPaise)
        assertEquals(118_000L, incl.totalAmountPaise)
        assertEquals(0L, incl.cgstPaise)
        assertEquals(0L, incl.sgstPaise)
        assertEquals(18_000L, incl.igstPaise)
    }

    @Test
    fun businessSnapshot_computesPnlMarginsGstAndReceivables() {
        val entries = listOf(
            // Sale: base ₹10,000, GST ₹1,800 (intra), pending overdue
            BusinessEntryEntity(
                id = 1L, modeId = 2L, kind = BusinessEntryKind.SALE, title = "Inv #1",
                totalAmountPaise = 1_180_000L, baseAmountPaise = 1_000_000L, gstAmountPaise = 180_000L,
                gstRatePercent = 18.0, isInterState = false, status = BusinessPaymentStatus.PARTIAL,
                paidAmountPaise = 500_000L, paymentMethod = PaymentMethod.BANK_TRANSFER,
                dateMillis = millisOf(2025, 1, 10), dueDateMillis = millisOf(2025, 1, 20)
            ),
            // COGS: base ₹4,000, GST ₹720, unpaid
            BusinessEntryEntity(
                id = 2L, modeId = 2L, kind = BusinessEntryKind.COGS, title = "Stock purchase",
                totalAmountPaise = 472_000L, baseAmountPaise = 400_000L, gstAmountPaise = 72_000L,
                gstRatePercent = 18.0, isInterState = false, status = BusinessPaymentStatus.PENDING,
                paymentMethod = PaymentMethod.UPI, dateMillis = millisOf(2025, 1, 12)
            ),
            // OpEx: base ₹1,000, GST ₹180, paid
            BusinessEntryEntity(
                id = 3L, modeId = 2L, kind = BusinessEntryKind.EXPENSE, title = "Rent",
                totalAmountPaise = 118_000L, baseAmountPaise = 100_000L, gstAmountPaise = 18_000L,
                gstRatePercent = 18.0, isInterState = false, status = BusinessPaymentStatus.PAID,
                paymentMethod = PaymentMethod.UPI, dateMillis = millisOf(2025, 1, 15)
            )
        )
        val snap = BusinessFinanceCalculator.compute(entries, today = LocalDate.of(2025, 2, 1), zoneId = zone)
        assertEquals(1_000_000L, snap.totalRevenuePaise)
        assertEquals(400_000L, snap.totalCogsPaise)
        assertEquals(100_000L, snap.totalOperatingExpensesPaise)
        assertEquals(600_000L, snap.grossProfitPaise)
        assertEquals(500_000L, snap.netProfitPaise)
        assertEquals(50.0, snap.profitMarginPercent, 0.01)
        assertEquals(150.0, snap.markupPercent, 0.01)
        assertEquals(180_000L, snap.outputGstPaise)
        assertEquals(90_000L, snap.inputGstPaise)
        assertEquals(90_000L, snap.netGstPayablePaise)
        assertEquals(680_000L, snap.totalReceivablesPaise)
        assertEquals(1, snap.overdueReceivablesCount)
        assertEquals(472_000L, snap.totalPayablesPaise)
    }

    // ------------------------------------------------------------------
    // 3. SAVINGS GOALS & SIP CALCULATOR
    // ------------------------------------------------------------------

    @Test
    fun savingsGoal_pmtZeroAndPositiveReturn_andAchievedGoal() {
        val zeroReturn = SavingsGoalCalculator.calculateRequiredMonthlySipPaise(
            targetPaise = 1_200_000L,
            currentSavedPaise = 0L,
            monthsRemaining = 12,
            annualReturnPercent = 0.0
        )
        assertEquals(100_000L, zeroReturn)

        val positiveReturn = SavingsGoalCalculator.calculateRequiredMonthlySipPaise(
            targetPaise = 1_200_000L,
            currentSavedPaise = 0L,
            monthsRemaining = 12,
            annualReturnPercent = 12.0
        )
        assertTrue("With compounding, required SIP must be lower than 0% SIP", positiveReturn < zeroReturn)

        val alreadyAchieved = SavingsGoalCalculator.calculateRequiredMonthlySipPaise(
            targetPaise = 1_000_000L,
            currentSavedPaise = 1_200_000L,
            monthsRemaining = 12,
            annualReturnPercent = 10.0
        )
        assertEquals(0L, alreadyAchieved)
    }

    // ------------------------------------------------------------------
    // 4. TRIP & TRAVEL CALCULATOR
    // ------------------------------------------------------------------

    @Test
    fun travelBudget_fxConversion_burnRate_andProjection() {
        val fxInr = TravelBudgetCalculator.convertForeignToInrPaise(foreignAmount = 100.0, exchangeRate = 83.5)
        assertEquals(835_000L, fxInr)

        val records = listOf(
            ModeRecordEntity(
                id = 1L, modeId = 3L, recordType = TravelBudgetCalculator.RECORD_TRIP_EXPENSE,
                title = "Flights", category = "Flights", amountPaise = 1_000_000L,
                dateMillis = millisOf(2025, 4, 1)
            ),
            ModeRecordEntity(
                id = 2L, modeId = 3L, recordType = TravelBudgetCalculator.RECORD_TRIP_EXPENSE,
                title = "Dinner", category = "Food & Dining", amountPaise = 200_000L,
                dateMillis = millisOf(2025, 4, 3)
            )
        )
        val snap = TravelBudgetCalculator.compute(
            records = records,
            budgetPaise = 3_000_000L,
            currencyCode = "USD",
            exchangeRate = 83.5,
            today = LocalDate.of(2025, 4, 3),
            zoneId = zone
        )
        assertEquals(1_200_000L, snap.totalSpentPaise)
        assertEquals(1_800_000L, snap.remainingBudgetPaise)
        assertEquals(3, snap.elapsedDays)
        assertEquals(4, snap.remainingDays)
        assertEquals(400_000L, snap.dailyBurnRatePaise)
        assertEquals(450_000L, snap.safeDailyRemainingPaise)
        assertEquals(2_800_000L, snap.projectedTotalPaise)
        assertEquals(2, snap.categoryBreakdown.size)
        assertEquals("Flights", snap.categoryBreakdown.first().category)
    }

    // ------------------------------------------------------------------
    // 5. SPLIT BILL & DEBT SIMPLIFICATION
    // ------------------------------------------------------------------

    @Test
    fun splitBill_equalExactPercent_andDebtSimplificationConservesTotals() {
        val equalShares = SplitBillCalculator.computeShares(1000L, SplitType.EQUAL, listOf("A", "B", "C"))
        assertEquals(1000L, equalShares.values.sum())
        assertEquals(334L, equalShares["A"])
        assertEquals(333L, equalShares["B"])
        assertEquals(333L, equalShares["C"])

        val percentShares = SplitBillCalculator.computeShares(
            10_000L, SplitType.PERCENT, listOf("A", "B"), mapOf("A" to 60.0, "B" to 40.0)
        )
        assertEquals(6_000L, percentShares["A"])
        assertEquals(4_000L, percentShares["B"])

        val exactShares = SplitBillCalculator.computeShares(
            10_000L, SplitType.EXACT, listOf("A", "B"), mapOf("A" to 7_500.0, "B" to 2_500.0)
        )
        assertEquals(7_500L, exactShares["A"])
        assertEquals(2_500L, exactShares["B"])

        val expenses = listOf(
            ModeRecordEntity(
                id = 1L, modeId = 4L, recordType = SplitBillCalculator.RECORD_SPLIT_EXPENSE,
                title = "Hotel", partyName = "Alice", amountPaise = 900_000L,
                metaText = "EQUAL|Alice,Bob,Charlie", dateMillis = millisOf(2025, 5, 1)
            ),
            ModeRecordEntity(
                id = 2L, modeId = 4L, recordType = SplitBillCalculator.RECORD_SPLIT_EXPENSE,
                title = "Cab", partyName = "Bob", amountPaise = 300_000L,
                metaText = "EQUAL|Alice,Bob,Charlie", dateMillis = millisOf(2025, 5, 2)
            )
        )
        val snap = SplitBillCalculator.compute(expenses, defaultMembers = listOf("Alice", "Bob", "Charlie"))
        assertEquals(1_200_000L, snap.totalGroupSpendPaise)
        assertEquals(0L, snap.memberBalances.sumOf { it.netBalancePaise })
        // Alice paid 9k, owes 4k => +5k; Bob paid 3k, owes 4k => -1k; Charlie paid 0, owes 4k => -4k
        val settledSum = snap.settlements.sumOf { it.amountPaise }
        assertEquals(500_000L, settledSum)
        assertEquals(2, snap.settlements.size)
    }

    // ------------------------------------------------------------------
    // 6. RENTAL PROPERTY CALCULATOR
    // ------------------------------------------------------------------

    @Test
    fun rentalProperty_emptyEntriesAreZero_andPopulatedMetricsAccurate() {
        val prop = ModeRecordEntity(
            id = 10L, modeId = 5L, recordType = RentalPropertyCalculator.RECORD_PROPERTY,
            title = "2BHK Flat", amountPaise = 500_000_000L, // ₹50,00,000 value
            secondaryAmountPaise = 100_000_000L, // ₹10,00,000 cash invested
            tertiaryAmountPaise = 1_500_000L // ₹15,000/mo mortgage
        )
        val emptySnap = RentalPropertyCalculator.compute(listOf(prop))
        assertEquals(0L, emptySnap.properties.first().annualizedNoiPaise)
        assertEquals(0L, emptySnap.properties.first().annualizedCashFlowPaise)
        assertEquals(0.0, emptySnap.portfolioCapRatePercent, 0.001)

        val entries = listOf(
            ModeRecordEntity(
                id = 11L, modeId = 5L, recordType = RentalPropertyCalculator.RECORD_ENTRY,
                parentId = 10L, title = "Jan Rent", status = RentalPropertyCalculator.STATUS_RENT,
                amountPaise = 3_000_000L, dateMillis = millisOf(2025, 1, 5)
            ),
            ModeRecordEntity(
                id = 12L, modeId = 5L, recordType = RentalPropertyCalculator.RECORD_ENTRY,
                parentId = 10L, title = "Maintenance", status = RentalPropertyCalculator.STATUS_OPEX,
                amountPaise = 500_000L, dateMillis = millisOf(2025, 1, 10)
            ),
            ModeRecordEntity(
                id = 13L, modeId = 5L, recordType = RentalPropertyCalculator.RECORD_ENTRY,
                parentId = 10L, title = "EMI", status = RentalPropertyCalculator.STATUS_MORTGAGE,
                amountPaise = 1_500_000L, dateMillis = millisOf(2025, 1, 15)
            )
        )
        val snap = RentalPropertyCalculator.compute(listOf(prop) + entries)
        val summary = snap.properties.first()
        // NOI = 30k - 5k = 25k/mo => 300k/yr; Cap Rate = 300k / 50L = 6.0%
        assertEquals(2_500_000L, summary.noiPaise)
        assertEquals(1_000_000L, summary.cashFlowPaise)
        assertEquals(30_000_000L, summary.annualizedNoiPaise)
        assertEquals(12_000_000L, summary.annualizedCashFlowPaise)
        assertEquals(6.0, summary.capRatePercent, 0.01)
        assertEquals(12.0, summary.cashOnCashRoiPercent, 0.01)
        assertEquals(16.67, summary.expenseRatioPercent, 0.05)
    }

    // ------------------------------------------------------------------
    // 7. MODE SPECIFIC SETTINGS ROUND-TRIP
    // ------------------------------------------------------------------

    @Test
    fun modeSpecificSettings_jsonRoundTrip_preservesAllSpecializedFields() {
        val original = ModeSpecificSettings(
            themePalette = ThemePalette.AMETHYST,
            defaultInterestRatePercent = 8.75,
            defaultLoanTenureMonths = 180,
            businessName = "Acme Traders",
            gstEnabled = false,
            gstInterState = true,
            defaultGstRatePercent = 12.0,
            defaultExpectedReturnPercent = 11.5,
            tripCurrencyCode = "USD",
            tripExchangeRate = 84.25,
            tripBudgetPaise = 15_000_000L,
            splitDefaultMembers = "Alice,Bob,Carol",
            targetCapRatePercent = 7.5,
            targetCashOnCashPercent = 10.5
        )
        val decoded = ModeSpecificSettings.fromJson(original.toJson())
        assertEquals(original.themePalette, decoded.themePalette)
        assertEquals(original.defaultInterestRatePercent, decoded.defaultInterestRatePercent, 0.001)
        assertEquals(original.defaultLoanTenureMonths, decoded.defaultLoanTenureMonths)
        assertEquals(original.businessName, decoded.businessName)
        assertEquals(original.gstEnabled, decoded.gstEnabled)
        assertEquals(original.gstInterState, decoded.gstInterState)
        assertEquals(original.defaultGstRatePercent, decoded.defaultGstRatePercent, 0.001)
        assertEquals(original.defaultExpectedReturnPercent, decoded.defaultExpectedReturnPercent, 0.001)
        assertEquals(original.tripCurrencyCode, decoded.tripCurrencyCode)
        assertEquals(original.tripExchangeRate, decoded.tripExchangeRate, 0.001)
        assertEquals(original.tripBudgetPaise, decoded.tripBudgetPaise)
        assertEquals(original.splitDefaultMembers, decoded.splitDefaultMembers)
        assertEquals(original.targetCapRatePercent, decoded.targetCapRatePercent, 0.001)
        assertEquals(original.targetCashOnCashPercent, decoded.targetCashOnCashPercent, 0.001)
    }
}
