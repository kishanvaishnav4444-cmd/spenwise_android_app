package com.example.domain.analytics

import com.example.data.local.entity.LoanEntity
import com.example.data.local.entity.LoanPaymentEntity
import com.example.domain.model.LoanDirection
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToLong

data class AmortizationRow(
    val installmentNumber: Int,
    val dueDate: LocalDate,
    val openingBalancePaise: Long,
    val emiPaidPaise: Long,
    val principalPaidPaise: Long,
    val interestPaidPaise: Long,
    val prepaymentPaise: Long,
    val closingBalancePaise: Long
)

data class LoanSummary(
    val loan: LoanEntity,
    val monthlyEmiPaise: Long,
    val totalScheduledInterestPaise: Long,
    val totalScheduledPayablePaise: Long,
    val totalActualInterestWithPrepaymentsPaise: Long,
    val interestSavedPaise: Long,
    val monthsSaved: Int,
    val totalPaidPaise: Long,
    val totalPrepaidPaise: Long,
    val principalPaidPaise: Long,
    val interestPaidPaise: Long,
    val remainingPrincipalPaise: Long,
    val remainingMonths: Int,
    val paidPercent: Double,
    val scheduledPayoffDate: LocalDate,
    val projectedPayoffDate: LocalDate,
    val nextDueDate: LocalDate?,
    val isCompleted: Boolean,
    val isDueSoon: Boolean,
    val isOverdue: Boolean,
    val schedule: List<AmortizationRow>,
    val payments: List<LoanPaymentEntity>
)

data class LoanPortfolioSnapshot(
    val loans: List<LoanSummary> = emptyList(),
    val activeLoanCount: Int = 0,
    val completedLoanCount: Int = 0,
    val totalBorrowedPrincipalPaise: Long = 0L,
    val totalBorrowedRemainingPaise: Long = 0L,
    val totalLentPrincipalPaise: Long = 0L,
    val totalLentRemainingPaise: Long = 0L,
    val totalMonthlyEmiOutflowPaise: Long = 0L,
    val totalMonthlyEmiInflowPaise: Long = 0L,
    val totalInterestPayablePaise: Long = 0L,
    val totalInterestSavedPaise: Long = 0L,
    val totalPrincipalPaidPaise: Long = 0L,
    val totalPaidAllTimePaise: Long = 0L,
    val dueSoonCount: Int = 0,
    val overdueCount: Int = 0
)

object LoanCalculator {

    /**
     * Standard reducing-balance EMI formula:
     *   EMI = P * r * (1+r)^n / ((1+r)^n - 1)
     * Handles 0% interest loans exactly as P / n.
     */
    fun calculateMonthlyEmiPaise(
        principalPaise: Long,
        annualInterestRatePercent: Double,
        tenureMonths: Int
    ): Long {
        if (principalPaise <= 0L || tenureMonths <= 0) return 0L
        val safeRate = annualInterestRatePercent.coerceAtLeast(0.0)
        if (safeRate == 0.0) {
            return (principalPaise.toDouble() / tenureMonths.toDouble()).roundToLong()
        }
        val monthlyRate = safeRate / 12.0 / 100.0
        val factor = (1.0 + monthlyRate).pow(tenureMonths.toDouble())
        val emi = principalPaise.toDouble() * monthlyRate * factor / (factor - 1.0)
        return if (emi.isFinite() && emi > 0.0) emi.roundToLong() else 0L
    }

    /**
     * Builds full month-by-month amortization schedule accounting for optional prepayments
     * mapped by month offset from loan start (1-based installment index).
     */
    fun buildAmortizationSchedule(
        principalPaise: Long,
        annualInterestRatePercent: Double,
        tenureMonths: Int,
        startDate: LocalDate,
        emiDayOfMonth: Int,
        prepaymentsByInstallment: Map<Int, Long> = emptyMap()
    ): List<AmortizationRow> {
        if (principalPaise <= 0L || tenureMonths <= 0) return emptyList()
        val monthlyRate = annualInterestRatePercent.coerceAtLeast(0.0) / 12.0 / 100.0
        val baseEmi = calculateMonthlyEmiPaise(principalPaise, annualInterestRatePercent, tenureMonths)
        val rows = mutableListOf<AmortizationRow>()
        var balance = principalPaise
        val maxIterations = tenureMonths + 12

        for (index in 1..maxIterations) {
            if (balance <= 0L) break
            val dueBase = startDate.plusMonths(index.toLong())
            val safeDay = emiDayOfMonth.coerceIn(1, dueBase.lengthOfMonth())
            val dueDate = dueBase.withDayOfMonth(safeDay)

            val opening = balance
            val interest = (opening.toDouble() * monthlyRate).roundToLong().coerceAtLeast(0L)
            val isLastScheduled = index == tenureMonths && prepaymentsByInstallment.isEmpty()

            val principalComponent: Long
            val emiActual: Long
            if (isLastScheduled || opening + interest <= baseEmi) {
                principalComponent = opening
                emiActual = opening + interest
            } else {
                principalComponent = (baseEmi - interest).coerceIn(0L, opening)
                emiActual = principalComponent + interest
            }

            val remainingAfterEmi = (opening - principalComponent).coerceAtLeast(0L)
            val rawPrepay = (prepaymentsByInstallment[index] ?: 0L).coerceAtLeast(0L)
            val appliedPrepay = rawPrepay.coerceAtMost(remainingAfterEmi)
            val closing = (remainingAfterEmi - appliedPrepay).coerceAtLeast(0L)

            rows.add(
                AmortizationRow(
                    installmentNumber = index,
                    dueDate = dueDate,
                    openingBalancePaise = opening,
                    emiPaidPaise = emiActual,
                    principalPaidPaise = principalComponent,
                    interestPaidPaise = interest,
                    prepaymentPaise = appliedPrepay,
                    closingBalancePaise = closing
                )
            )
            balance = closing
        }
        return rows
    }

    fun summarizeLoan(
        loan: LoanEntity,
        allPayments: List<LoanPaymentEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LoanSummary {
        val loanPayments = allPayments
            .filter { it.loanId == loan.id }
            .sortedBy { it.paymentDateMillis }

        val startDate = Instant.ofEpochMilli(loan.startDateMillis).atZone(zoneId).toLocalDate()
        val emi = calculateMonthlyEmiPaise(
            principalPaise = loan.principalPaise,
            annualInterestRatePercent = loan.annualInterestRatePercent,
            tenureMonths = loan.tenureMonths
        )

        val baselineSchedule = buildAmortizationSchedule(
            principalPaise = loan.principalPaise,
            annualInterestRatePercent = loan.annualInterestRatePercent,
            tenureMonths = loan.tenureMonths,
            startDate = startDate,
            emiDayOfMonth = loan.emiDayOfMonth
        )
        val totalScheduledInterest = baselineSchedule.sumOf { it.interestPaidPaise }
        val totalScheduledPayable = loan.principalPaise + totalScheduledInterest
        val scheduledPayoff = baselineSchedule.lastOrNull()?.dueDate ?: startDate.plusMonths(loan.tenureMonths.toLong())

        // Map recorded prepayments to the closest installment month number (1..tenureMonths)
        val prepaymentsByMonth = mutableMapOf<Int, Long>()
        var totalPrepaid = 0L
        var totalPaid = 0L
        var regularEmiPaymentsCount = 0

        for (p in loanPayments) {
            totalPaid += p.amountPaise
            if (p.isPrepayment) {
                totalPrepaid += p.amountPaise
                val payDate = Instant.ofEpochMilli(p.paymentDateMillis).atZone(zoneId).toLocalDate()
                val monthsElapsed = ((payDate.year - startDate.year) * 12 + (payDate.monthValue - startDate.monthValue))
                    .coerceIn(1, loan.tenureMonths.coerceAtLeast(1))
                prepaymentsByMonth[monthsElapsed] = (prepaymentsByMonth[monthsElapsed] ?: 0L) + p.amountPaise
            } else {
                regularEmiPaymentsCount += 1
            }
        }

        val actualSchedule = buildAmortizationSchedule(
            principalPaise = loan.principalPaise,
            annualInterestRatePercent = loan.annualInterestRatePercent,
            tenureMonths = loan.tenureMonths,
            startDate = startDate,
            emiDayOfMonth = loan.emiDayOfMonth,
            prepaymentsByInstallment = prepaymentsByMonth
        )
        val actualTotalInterest = actualSchedule.sumOf { it.interestPaidPaise }
        val interestSaved = (totalScheduledInterest - actualTotalInterest).coerceAtLeast(0L)
        val monthsSaved = (baselineSchedule.size - actualSchedule.size).coerceAtLeast(0)
        val projectedPayoff = actualSchedule.lastOrNull()?.dueDate ?: scheduledPayoff

        // Exact reducing-balance replay of recorded payments to compute exact Principal vs Interest paid
        val monthlyRate = loan.annualInterestRatePercent.coerceAtLeast(0.0) / 12.0 / 100.0
        var replayBalance = loan.principalPaise
        var principalPaidExact = 0L
        var interestPaidExact = 0L

        for (p in loanPayments) {
            if (replayBalance <= 0L) break
            if (p.isPrepayment) {
                val applied = p.amountPaise.coerceAtMost(replayBalance)
                principalPaidExact += applied
                replayBalance -= applied
            } else {
                val interestDue = (replayBalance.toDouble() * monthlyRate).roundToLong().coerceAtLeast(0L)
                val interestPortion = p.amountPaise.coerceAtMost(interestDue)
                val principalPortion = (p.amountPaise - interestPortion).coerceIn(0L, replayBalance)
                interestPaidExact += interestPortion
                principalPaidExact += principalPortion
                replayBalance -= principalPortion
            }
        }

        val remainingPrincipal = replayBalance.coerceAtLeast(0L)
        val isCompleted = remainingPrincipal == 0L && loan.principalPaise > 0L
        val paidPercent = if (loan.principalPaise > 0L) {
            (principalPaidExact.toDouble() / loan.principalPaise.toDouble() * 100.0).coerceIn(0.0, 100.0)
        } else {
            0.0
        }

        val nextDueIndex = regularEmiPaymentsCount + 1
        val nextDueDate = if (isCompleted) {
            null
        } else {
            actualSchedule.getOrNull(nextDueIndex - 1)?.dueDate
                ?: startDate.plusMonths(nextDueIndex.toLong()).let { d ->
                    d.withDayOfMonth(loan.emiDayOfMonth.coerceIn(1, d.lengthOfMonth()))
                }
        }

        val remainingMonths = if (isCompleted) {
            0
        } else {
            max(0, actualSchedule.size - regularEmiPaymentsCount)
        }

        val isOverdue = !isCompleted && nextDueDate != null && nextDueDate.isBefore(today)
        val isDueSoon = !isCompleted && nextDueDate != null && !nextDueDate.isBefore(today) &&
            !nextDueDate.isAfter(today.plusDays(7))

        return LoanSummary(
            loan = loan,
            monthlyEmiPaise = emi,
            totalScheduledInterestPaise = totalScheduledInterest,
            totalScheduledPayablePaise = totalScheduledPayable,
            totalActualInterestWithPrepaymentsPaise = actualTotalInterest,
            interestSavedPaise = interestSaved,
            monthsSaved = monthsSaved,
            totalPaidPaise = totalPaid,
            totalPrepaidPaise = totalPrepaid,
            principalPaidPaise = principalPaidExact,
            interestPaidPaise = interestPaidExact,
            remainingPrincipalPaise = remainingPrincipal,
            remainingMonths = remainingMonths,
            paidPercent = paidPercent,
            scheduledPayoffDate = scheduledPayoff,
            projectedPayoffDate = projectedPayoff,
            nextDueDate = nextDueDate,
            isCompleted = isCompleted,
            isDueSoon = isDueSoon,
            isOverdue = isOverdue,
            schedule = actualSchedule,
            payments = loanPayments.reversed()
        )
    }

    fun computePortfolio(
        loans: List<LoanEntity>,
        payments: List<LoanPaymentEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LoanPortfolioSnapshot {
        if (loans.isEmpty()) return LoanPortfolioSnapshot()
        val summaries = loans.map { summarizeLoan(it, payments, today, zoneId) }
        val active = summaries.filter { !it.isCompleted }
        val taken = summaries.filter { it.loan.direction == LoanDirection.TAKEN }
        val given = summaries.filter { it.loan.direction == LoanDirection.GIVEN }

        return LoanPortfolioSnapshot(
            loans = summaries,
            activeLoanCount = active.size,
            completedLoanCount = summaries.count { it.isCompleted },
            totalBorrowedPrincipalPaise = taken.sumOf { it.loan.principalPaise },
            totalBorrowedRemainingPaise = taken.sumOf { it.remainingPrincipalPaise },
            totalLentPrincipalPaise = given.sumOf { it.loan.principalPaise },
            totalLentRemainingPaise = given.sumOf { it.remainingPrincipalPaise },
            totalMonthlyEmiOutflowPaise = taken.filter { !it.isCompleted }.sumOf { it.monthlyEmiPaise },
            totalMonthlyEmiInflowPaise = given.filter { !it.isCompleted }.sumOf { it.monthlyEmiPaise },
            totalInterestPayablePaise = taken.sumOf { it.totalActualInterestWithPrepaymentsPaise },
            totalInterestSavedPaise = summaries.sumOf { it.interestSavedPaise },
            totalPrincipalPaidPaise = summaries.sumOf { it.principalPaidPaise },
            totalPaidAllTimePaise = summaries.sumOf { it.totalPaidPaise },
            dueSoonCount = summaries.count { it.isDueSoon },
            overdueCount = summaries.count { it.isOverdue }
        )
    }
}
