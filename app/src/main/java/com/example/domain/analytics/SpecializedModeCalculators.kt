package com.example.domain.analytics

import com.example.data.local.entity.ModeRecordEntity
import com.example.domain.model.SplitType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong

// ---------------------------------------------------------------------------
// 1. SAVINGS GOALS & SIP CALCULATOR
// ---------------------------------------------------------------------------

data class SavingsGoalSummary(
    val goal: ModeRecordEntity,
    val targetAmountPaise: Long,
    val currentSavedPaise: Long,
    val remainingPaise: Long,
    val progressPercent: Double,
    val monthsRemaining: Int,
    val requiredMonthlySipPaise: Long,
    val requiredWeeklyPaise: Long,
    val expectedAnnualReturnPercent: Double,
    val deadlineDate: LocalDate?,
    val estimatedCompletionDate: LocalDate?,
    val contributions: List<ModeRecordEntity>,
    val isAchieved: Boolean
)

data class SavingsGoalsSnapshot(
    val goals: List<SavingsGoalSummary> = emptyList(),
    val totalTargetPaise: Long = 0L,
    val totalSavedPaise: Long = 0L,
    val totalRemainingPaise: Long = 0L,
    val overallProgressPercent: Double = 0.0,
    val totalMonthlySipNeededPaise: Long = 0L,
    val achievedCount: Int = 0
)

object SavingsGoalCalculator {
    /**
     * Future-value-adjusted monthly PMT formula:
     *   PMT = (FV - PV * (1 + r)^n) * r / ((1 + r)^n - 1)
     * Falls back to (FV - PV) / n when expected annual return r == 0%.
     */
    fun calculateRequiredMonthlySipPaise(
        targetPaise: Long,
        currentSavedPaise: Long,
        monthsRemaining: Int,
        annualReturnPercent: Double
    ): Long {
        if (targetPaise <= currentSavedPaise) return 0L
        val n = monthsRemaining.coerceAtLeast(1)
        val r = annualReturnPercent.coerceAtLeast(0.0) / 12.0 / 100.0
        if (r == 0.0) {
            return ((targetPaise - currentSavedPaise).toDouble() / n.toDouble()).roundToLong()
        }
        val factor = (1.0 + r).pow(n.toDouble())
        val fvOfExisting = currentSavedPaise.toDouble() * factor
        val shortfall = targetPaise.toDouble() - fvOfExisting
        if (shortfall <= 0.0) return 0L
        val pmt = shortfall * r / (factor - 1.0)
        return if (pmt.isFinite() && pmt > 0.0) pmt.roundToLong() else 0L
    }

    fun compute(
        records: List<ModeRecordEntity>,
        defaultReturnPercent: Double = 8.0,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SavingsGoalsSnapshot {
        val goals = records.filter { it.recordType == RECORD_GOAL }
        val contribsByGoal = records.filter { it.recordType == RECORD_GOAL_CONTRIB }.groupBy { it.parentId }

        val summaries = goals.map { goal ->
            val contribs = contribsByGoal[goal.id].orEmpty().sortedByDescending { it.dateMillis }
            val saved = (goal.secondaryAmountPaise + contribs.sumOf { it.amountPaise }).coerceAtLeast(0L)
            val target = goal.amountPaise.coerceAtLeast(0L)
            val remaining = (target - saved).coerceAtLeast(0L)
            val progress = if (target > 0L) (saved.toDouble() / target.toDouble() * 100.0).coerceIn(0.0, 100.0) else 0.0
            val deadline = if (goal.targetDateMillis > 0L) {
                Instant.ofEpochMilli(goal.targetDateMillis).atZone(zoneId).toLocalDate()
            } else null
            val daysLeft = deadline?.let { ChronoUnit.DAYS.between(today, it).coerceAtLeast(0L) } ?: 365L
            val monthsLeft = maxOf(1, ceil(daysLeft / 30.4375).toInt())
            val rate = if (goal.ratePercent > 0.0) goal.ratePercent else defaultReturnPercent
            val monthlySip = calculateRequiredMonthlySipPaise(target, saved, monthsLeft, rate)
            val weeklyNeed = (monthlySip.toDouble() * 12.0 / 52.0).roundToLong()

            val estCompletion = when {
                saved >= target && target > 0L -> today
                monthlySip > 0L -> {
                    val r = rate.coerceAtLeast(0.0) / 12.0 / 100.0
                    val estMonths = if (r == 0.0) {
                        ceil(remaining.toDouble() / monthlySip.toDouble()).toLong()
                    } else {
                        val num = target * r + monthlySip
                        val den = saved * r + monthlySip
                        if (den > 0.0 && num > den) ceil(ln(num / den) / ln(1.0 + r)).toLong() else monthsLeft.toLong()
                    }
                    today.plusMonths(estMonths.coerceIn(1L, 600L))
                }
                else -> deadline
            }

            SavingsGoalSummary(
                goal = goal,
                targetAmountPaise = target,
                currentSavedPaise = saved,
                remainingPaise = remaining,
                progressPercent = progress,
                monthsRemaining = monthsLeft,
                requiredMonthlySipPaise = monthlySip,
                requiredWeeklyPaise = weeklyNeed,
                expectedAnnualReturnPercent = rate,
                deadlineDate = deadline,
                estimatedCompletionDate = estCompletion,
                contributions = contribs,
                isAchieved = target > 0L && saved >= target
            )
        }

        val totalTarget = summaries.sumOf { it.targetAmountPaise }
        val totalSaved = summaries.sumOf { it.currentSavedPaise }
        val overallPct = if (totalTarget > 0L) (totalSaved.toDouble() / totalTarget.toDouble() * 100.0).coerceIn(0.0, 100.0) else 0.0

        return SavingsGoalsSnapshot(
            goals = summaries,
            totalTargetPaise = totalTarget,
            totalSavedPaise = totalSaved,
            totalRemainingPaise = (totalTarget - totalSaved).coerceAtLeast(0L),
            overallProgressPercent = overallPct,
            totalMonthlySipNeededPaise = summaries.filter { !it.isAchieved }.sumOf { it.requiredMonthlySipPaise },
            achievedCount = summaries.count { it.isAchieved }
        )
    }

    const val RECORD_GOAL = "GOAL"
    const val RECORD_GOAL_CONTRIB = "GOAL_CONTRIB"
}

// ---------------------------------------------------------------------------
// 2. TRIP & TRAVEL BUDGET CALCULATOR
// ---------------------------------------------------------------------------

data class TravelCategorySpend(
    val category: String,
    val amountPaise: Long,
    val percentage: Double,
    val count: Int
)

data class TravelBudgetSnapshot(
    val expenses: List<ModeRecordEntity> = emptyList(),
    val budgetPaise: Long = 0L,
    val totalSpentPaise: Long = 0L,
    val remainingBudgetPaise: Long = 0L,
    val progressPercent: Double = 0.0,
    val elapsedDays: Int = 1,
    val totalTripDays: Int = 7,
    val remainingDays: Int = 0,
    val dailyBurnRatePaise: Long = 0L,
    val safeDailyRemainingPaise: Long = 0L,
    val projectedTotalPaise: Long = 0L,
    val currencyCode: String = "INR",
    val exchangeRate: Double = 1.0,
    val categoryBreakdown: List<TravelCategorySpend> = emptyList()
)

object TravelBudgetCalculator {
    const val RECORD_TRIP_EXPENSE = "TRIP_EXPENSE"

    fun convertForeignToInrPaise(foreignAmount: Double, exchangeRate: Double): Long {
        if (!foreignAmount.isFinite() || foreignAmount <= 0.0) return 0L
        val rate = exchangeRate.coerceAtLeast(0.001)
        return (foreignAmount * rate * 100.0).roundToLong()
    }

    fun compute(
        records: List<ModeRecordEntity>,
        budgetPaise: Long,
        currencyCode: String = "INR",
        exchangeRate: Double = 1.0,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TravelBudgetSnapshot {
        val expenses = records.filter { it.recordType == RECORD_TRIP_EXPENSE }.sortedByDescending { it.dateMillis }
        val totalSpent = expenses.sumOf { it.amountPaise }
        val remaining = budgetPaise - totalSpent
        val progress = if (budgetPaise > 0L) (totalSpent.toDouble() / budgetPaise.toDouble() * 100.0).coerceAtLeast(0.0) else 0.0

        val dates = expenses.map { Instant.ofEpochMilli(it.dateMillis).atZone(zoneId).toLocalDate() }
        val minDate = dates.minOrNull() ?: today
        val maxDate = dates.maxOrNull() ?: today
        val elapsedDays = (ChronoUnit.DAYS.between(minDate, maxOf(maxDate, today)) + 1L).toInt().coerceAtLeast(1)
        val totalTripDays = maxOf(elapsedDays, 7)
        val remainingDays = (totalTripDays - elapsedDays).coerceAtLeast(0)

        val dailyBurn = (totalSpent.toDouble() / elapsedDays.toDouble()).roundToLong()
        val safeDaily = if (remainingDays > 0 && remaining > 0L) {
            (remaining.toDouble() / remainingDays.toDouble()).roundToLong()
        } else {
            remaining.coerceAtLeast(0L)
        }
        val projected = totalSpent + dailyBurn * remainingDays

        val catMap = expenses.groupBy { it.category.ifBlank { "Other" } }
        val breakdown = catMap.map { (cat, list) ->
            val sum = list.sumOf { it.amountPaise }
            TravelCategorySpend(
                category = cat,
                amountPaise = sum,
                percentage = if (totalSpent > 0L) sum.toDouble() / totalSpent.toDouble() * 100.0 else 0.0,
                count = list.size
            )
        }.sortedByDescending { it.amountPaise }

        return TravelBudgetSnapshot(
            expenses = expenses,
            budgetPaise = budgetPaise,
            totalSpentPaise = totalSpent,
            remainingBudgetPaise = remaining,
            progressPercent = progress,
            elapsedDays = elapsedDays,
            totalTripDays = totalTripDays,
            remainingDays = remainingDays,
            dailyBurnRatePaise = dailyBurn,
            safeDailyRemainingPaise = safeDaily,
            projectedTotalPaise = projected,
            currencyCode = currencyCode,
            exchangeRate = exchangeRate,
            categoryBreakdown = breakdown
        )
    }
}

// ---------------------------------------------------------------------------
// 3. SPLIT BILL & DEBT SIMPLIFICATION CALCULATOR
// ---------------------------------------------------------------------------

data class MemberBalance(
    val member: String,
    val totalPaidPaise: Long,
    val totalOwedPaise: Long,
    val netBalancePaise: Long // positive = owed money (creditor), negative = owes money (debtor)
)

data class SettlementTransfer(
    val fromMember: String,
    val toMember: String,
    val amountPaise: Long
)

data class SplitBillSnapshot(
    val expenses: List<ModeRecordEntity> = emptyList(),
    val members: List<String> = emptyList(),
    val totalGroupSpendPaise: Long = 0L,
    val memberBalances: List<MemberBalance> = emptyList(),
    val settlements: List<SettlementTransfer> = emptyList()
)

object SplitBillCalculator {
    const val RECORD_SPLIT_EXPENSE = "SPLIT_EXPENSE"

    /**
     * Parses metaText stored as "EQUAL|Alice,Bob,Charlie" or "EXACT|Alice:50000,Bob:30000"
     * or "PERCENT|Alice:60,Bob:40".
     */
    fun computeShares(
        totalPaise: Long,
        splitType: SplitType,
        participants: List<String>,
        customValuesByMember: Map<String, Double> = emptyMap()
    ): Map<String, Long> {
        val clean = participants.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (clean.isEmpty() || totalPaise <= 0L) return emptyMap()

        return when (splitType) {
            SplitType.EQUAL -> {
                val base = totalPaise / clean.size
                var remainder = totalPaise - (base * clean.size)
                clean.associateWith {
                    val extra = if (remainder > 0L) {
                        remainder -= 1L
                        1L
                    } else 0L
                    base + extra
                }
            }
            SplitType.EXACT -> {
                clean.associateWith { m -> (customValuesByMember[m] ?: 0.0).roundToLong().coerceAtLeast(0L) }
            }
            SplitType.PERCENT -> {
                val sumPct = clean.sumOf { (customValuesByMember[it] ?: 0.0).coerceAtLeast(0.0) }
                if (sumPct <= 0.0) {
                    computeShares(totalPaise, SplitType.EQUAL, clean)
                } else {
                    var assigned = 0L
                    clean.mapIndexed { idx, m ->
                        val share = if (idx == clean.lastIndex) {
                            (totalPaise - assigned).coerceAtLeast(0L)
                        } else {
                            val pct = (customValuesByMember[m] ?: 0.0).coerceAtLeast(0.0)
                            (totalPaise.toDouble() * (pct / sumPct)).roundToLong()
                        }
                        assigned += share
                        m to share
                    }.toMap()
                }
            }
        }
    }

    /**
     * Greedy debt simplification algorithm: minimizes the number of settlement transfers
     * so everyone's net balance becomes zero.
     */
    fun simplifyDebts(balances: List<MemberBalance>): List<SettlementTransfer> {
        val creditors = balances.filter { it.netBalancePaise > 0L }
            .map { it.member to it.netBalancePaise }
            .toMutableList()
        val debtors = balances.filter { it.netBalancePaise < 0L }
            .map { it.member to abs(it.netBalancePaise) }
            .toMutableList()

        val transfers = mutableListOf<SettlementTransfer>()
        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            creditors.sortByDescending { it.second }
            debtors.sortByDescending { it.second }

            val (credName, credAmt) = creditors.removeAt(0)
            val (debtName, debtAmt) = debtors.removeAt(0)
            val settled = minOf(credAmt, debtAmt)

            if (settled > 0L) {
                transfers.add(SettlementTransfer(fromMember = debtName, toMember = credName, amountPaise = settled))
            }
            if (credAmt > settled) creditors.add(credName to (credAmt - settled))
            if (debtAmt > settled) debtors.add(debtName to (debtAmt - settled))
        }
        return transfers
    }

    fun compute(
        records: List<ModeRecordEntity>,
        defaultMembers: List<String> = emptyList()
    ): SplitBillSnapshot {
        val expenses = records.filter { it.recordType == RECORD_SPLIT_EXPENSE }.sortedByDescending { it.dateMillis }
        val paidMap = mutableMapOf<String, Long>()
        val owedMap = mutableMapOf<String, Long>()
        val memberSet = LinkedHashSet<String>()
        defaultMembers.map { it.trim() }.filter { it.isNotEmpty() }.forEach { memberSet.add(it) }

        for (e in expenses) {
            val payer = e.partyName.trim().ifBlank { defaultMembers.firstOrNull() ?: "You" }
            memberSet.add(payer)
            paidMap[payer] = (paidMap[payer] ?: 0L) + e.amountPaise

            val parts = e.metaText.split("|", limit = 2)
            val splitType = runCatching { SplitType.valueOf(parts.firstOrNull().orEmpty()) }.getOrDefault(SplitType.EQUAL)
            val spec = parts.getOrNull(1).orEmpty()

            val shares = if (splitType == SplitType.EQUAL || !spec.contains(":")) {
                val names = spec.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    .ifEmpty { memberSet.toList() }
                names.forEach { memberSet.add(it) }
                computeShares(e.amountPaise, SplitType.EQUAL, names)
            } else {
                val custom = linkedMapOf<String, Double>()
                spec.split(",").forEach { token ->
                    val kv = token.split(":", limit = 2)
                    if (kv.size == 2) {
                        val name = kv[0].trim()
                        val num = kv[1].trim().toDoubleOrNull() ?: 0.0
                        if (name.isNotEmpty()) {
                            custom[name] = num
                            memberSet.add(name)
                        }
                    }
                }
                computeShares(e.amountPaise, splitType, custom.keys.toList(), custom)
            }

            shares.forEach { (member, sharePaise) ->
                owedMap[member] = (owedMap[member] ?: 0L) + sharePaise
            }
        }

        val balances = memberSet.map { member ->
            val paid = paidMap[member] ?: 0L
            val owed = owedMap[member] ?: 0L
            MemberBalance(member = member, totalPaidPaise = paid, totalOwedPaise = owed, netBalancePaise = paid - owed)
        }.sortedByDescending { it.netBalancePaise }

        return SplitBillSnapshot(
            expenses = expenses,
            members = memberSet.toList(),
            totalGroupSpendPaise = expenses.sumOf { it.amountPaise },
            memberBalances = balances,
            settlements = simplifyDebts(balances)
        )
    }
}

// ---------------------------------------------------------------------------
// 4. RENTAL PROPERTY CALCULATOR (NOI, Cash Flow, Cap Rate, Cash-on-Cash ROI)
// ---------------------------------------------------------------------------

data class RentalPropertySummary(
    val property: ModeRecordEntity,
    val propertyValuePaise: Long,
    val cashInvestedPaise: Long,
    val monthlyMortgagePaise: Long,
    val grossRentIncomePaise: Long,
    val operatingExpensesPaise: Long,
    val debtServicePaidPaise: Long,
    val noiPaise: Long,
    val cashFlowPaise: Long,
    val annualizedNoiPaise: Long,
    val annualizedCashFlowPaise: Long,
    val capRatePercent: Double,
    val cashOnCashRoiPercent: Double,
    val expenseRatioPercent: Double,
    val entries: List<ModeRecordEntity>
)

data class RentalPortfolioSnapshot(
    val properties: List<RentalPropertySummary> = emptyList(),
    val totalPropertyValuePaise: Long = 0L,
    val totalCashInvestedPaise: Long = 0L,
    val totalRentIncomePaise: Long = 0L,
    val totalOperatingExpensesPaise: Long = 0L,
    val totalDebtServicePaise: Long = 0L,
    val totalNoiPaise: Long = 0L,
    val totalCashFlowPaise: Long = 0L,
    val portfolioCapRatePercent: Double = 0.0,
    val portfolioCashOnCashPercent: Double = 0.0
)

object RentalPropertyCalculator {
    const val RECORD_PROPERTY = "RENTAL_PROPERTY"
    const val RECORD_ENTRY = "RENTAL_ENTRY"
    const val STATUS_RENT = "RENT"
    const val STATUS_OPEX = "OPEX"
    const val STATUS_MORTGAGE = "MORTGAGE"

    fun compute(records: List<ModeRecordEntity>): RentalPortfolioSnapshot {
        val properties = records.filter { it.recordType == RECORD_PROPERTY }
        val entriesByProp = records.filter { it.recordType == RECORD_ENTRY }.groupBy { it.parentId }

        val summaries = properties.map { prop ->
            val propEntries = entriesByProp[prop.id].orEmpty().sortedByDescending { it.dateMillis }
            val rent = propEntries.filter { it.status == STATUS_RENT }.sumOf { it.amountPaise }
            val opex = propEntries.filter { it.status == STATUS_OPEX }.sumOf { it.amountPaise }
            val debt = propEntries.filter { it.status == STATUS_MORTGAGE }.sumOf { it.amountPaise }

            val noi = rent - opex
            val cashFlow = noi - debt

            // Determine annualization factor from month span of recorded entries
            val monthSpan = if (propEntries.isNotEmpty()) {
                val months = propEntries.map {
                    Instant.ofEpochMilli(it.dateMillis).atZone(ZoneId.systemDefault()).toLocalDate().let { d -> d.year * 12 + d.monthValue }
                }
                ((months.maxOrNull() ?: 0) - (months.minOrNull() ?: 0) + 1).coerceAtLeast(1)
            } else 12

            val annualNoi = if (propEntries.isEmpty()) 0L else (noi.toDouble() * 12.0 / monthSpan.toDouble()).roundToLong()
            val annualCashFlow = if (propEntries.isEmpty()) 0L else (cashFlow.toDouble() * 12.0 / monthSpan.toDouble()).roundToLong()

            val propValue = prop.amountPaise.coerceAtLeast(0L)
            val cashInvested = prop.secondaryAmountPaise.coerceAtLeast(0L)

            val capRate = if (propValue > 0L) (annualNoi.toDouble() / propValue.toDouble()) * 100.0 else 0.0
            val cocRoi = if (cashInvested > 0L) (annualCashFlow.toDouble() / cashInvested.toDouble()) * 100.0 else 0.0
            val expenseRatio = if (rent > 0L) (opex.toDouble() / rent.toDouble()) * 100.0 else 0.0

            RentalPropertySummary(
                property = prop,
                propertyValuePaise = propValue,
                cashInvestedPaise = cashInvested,
                monthlyMortgagePaise = prop.tertiaryAmountPaise,
                grossRentIncomePaise = rent,
                operatingExpensesPaise = opex,
                debtServicePaidPaise = debt,
                noiPaise = noi,
                cashFlowPaise = cashFlow,
                annualizedNoiPaise = annualNoi,
                annualizedCashFlowPaise = annualCashFlow,
                capRatePercent = capRate,
                cashOnCashRoiPercent = cocRoi,
                expenseRatioPercent = expenseRatio,
                entries = propEntries
            )
        }

        val totalValue = summaries.sumOf { it.propertyValuePaise }
        val totalCash = summaries.sumOf { it.cashInvestedPaise }
        val totalAnnualNoi = summaries.sumOf { it.annualizedNoiPaise }
        val totalAnnualCf = summaries.sumOf { it.annualizedCashFlowPaise }

        return RentalPortfolioSnapshot(
            properties = summaries,
            totalPropertyValuePaise = totalValue,
            totalCashInvestedPaise = totalCash,
            totalRentIncomePaise = summaries.sumOf { it.grossRentIncomePaise },
            totalOperatingExpensesPaise = summaries.sumOf { it.operatingExpensesPaise },
            totalDebtServicePaise = summaries.sumOf { it.debtServicePaidPaise },
            totalNoiPaise = summaries.sumOf { it.noiPaise },
            totalCashFlowPaise = summaries.sumOf { it.cashFlowPaise },
            portfolioCapRatePercent = if (totalValue > 0L) (totalAnnualNoi.toDouble() / totalValue.toDouble()) * 100.0 else 0.0,
            portfolioCashOnCashPercent = if (totalCash > 0L) (totalAnnualCf.toDouble() / totalCash.toDouble()) * 100.0 else 0.0
        )
    }
}
