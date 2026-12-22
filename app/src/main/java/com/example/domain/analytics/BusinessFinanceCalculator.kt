package com.example.domain.analytics

import com.example.data.local.entity.BusinessEntryEntity
import com.example.domain.model.BusinessEntryKind
import com.example.domain.model.BusinessPaymentStatus
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToLong

data class GstBreakdown(
    val baseAmountPaise: Long,
    val gstAmountPaise: Long,
    val totalAmountPaise: Long,
    val cgstPaise: Long,
    val sgstPaise: Long,
    val igstPaise: Long
)

data class BusinessMonthlyBar(
    val yearMonth: YearMonth,
    val label: String,
    val revenuePaise: Long,
    val outflowPaise: Long,
    val netProfitPaise: Long
)

data class BusinessGstSlabSummary(
    val ratePercent: Double,
    val outputGstPaise: Long,
    val inputGstPaise: Long,
    val netGstPaise: Long,
    val entryCount: Int
)

data class BusinessFinanceSnapshot(
    val entries: List<BusinessEntryEntity> = emptyList(),
    val totalRevenuePaise: Long = 0L,
    val totalCogsPaise: Long = 0L,
    val totalOperatingExpensesPaise: Long = 0L,
    val grossProfitPaise: Long = 0L,
    val netProfitPaise: Long = 0L,
    val profitMarginPercent: Double = 0.0,
    val markupPercent: Double = 0.0,
    val outputGstPaise: Long = 0L,
    val inputGstPaise: Long = 0L,
    val netGstPayablePaise: Long = 0L,
    val outputCgstPaise: Long = 0L,
    val outputSgstPaise: Long = 0L,
    val outputIgstPaise: Long = 0L,
    val totalReceivablesPaise: Long = 0L,
    val totalPayablesPaise: Long = 0L,
    val overdueReceivablesCount: Int = 0,
    val overdueReceivablesPaise: Long = 0L,
    val paidSalesPaise: Long = 0L,
    val gstSlabSummaries: List<BusinessGstSlabSummary> = emptyList(),
    val monthlyBars: List<BusinessMonthlyBar> = emptyList(),
    val categoryExpenseBreakdown: List<Pair<String, Long>> = emptyList()
)

object BusinessFinanceCalculator {

    /**
     * Exact GST calculation for both GST-exclusive and GST-inclusive modes.
     * Intra-state splits GST equally into CGST + SGST (rounding odd paisa safely into SGST).
     * Inter-state puts full GST into IGST.
     */
    fun calculateGst(
        inputAmountPaise: Long,
        gstRatePercent: Double,
        isInclusive: Boolean,
        isInterState: Boolean
    ): GstBreakdown {
        val safeAmount = inputAmountPaise.coerceAtLeast(0L)
        val safeRate = gstRatePercent.coerceIn(0.0, 28.0)

        if (safeRate == 0.0 || safeAmount == 0L) {
            return GstBreakdown(
                baseAmountPaise = safeAmount,
                gstAmountPaise = 0L,
                totalAmountPaise = safeAmount,
                cgstPaise = 0L,
                sgstPaise = 0L,
                igstPaise = 0L
            )
        }

        val base: Long
        val gst: Long
        val total: Long
        if (isInclusive) {
            total = safeAmount
            base = (safeAmount.toDouble() / (1.0 + safeRate / 100.0)).roundToLong()
            gst = (total - base).coerceAtLeast(0L)
        } else {
            base = safeAmount
            gst = (safeAmount.toDouble() * safeRate / 100.0).roundToLong()
            total = base + gst
        }

        val cgst: Long
        val sgst: Long
        val igst: Long
        if (isInterState) {
            cgst = 0L
            sgst = 0L
            igst = gst
        } else {
            cgst = gst / 2L
            sgst = gst - cgst
            igst = 0L
        }

        return GstBreakdown(
            baseAmountPaise = base,
            gstAmountPaise = gst,
            totalAmountPaise = total,
            cgstPaise = cgst,
            sgstPaise = sgst,
            igstPaise = igst
        )
    }

    fun outstandingAmountPaise(entry: BusinessEntryEntity): Long = when (entry.status) {
        BusinessPaymentStatus.PAID -> 0L
        BusinessPaymentStatus.PENDING -> entry.totalAmountPaise.coerceAtLeast(0L)
        BusinessPaymentStatus.PARTIAL -> (entry.totalAmountPaise - entry.paidAmountPaise).coerceAtLeast(0L)
    }

    fun compute(
        entries: List<BusinessEntryEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BusinessFinanceSnapshot {
        if (entries.isEmpty()) return BusinessFinanceSnapshot()

        var revenueBase = 0L
        var cogsBase = 0L
        var opExBase = 0L
        var outputGst = 0L
        var inputGst = 0L
        var outputCgst = 0L
        var outputSgst = 0L
        var outputIgst = 0L
        var receivables = 0L
        var payables = 0L
        var overdueCount = 0
        var overdueAmount = 0L
        var paidSales = 0L

        val slabOutput = mutableMapOf<Double, Long>()
        val slabInput = mutableMapOf<Double, Long>()
        val slabCounts = mutableMapOf<Double, Int>()
        val monthlyRev = mutableMapOf<YearMonth, Long>()
        val monthlyOut = mutableMapOf<YearMonth, Long>()
        val categoryExp = mutableMapOf<String, Long>()

        for (e in entries) {
            val ym = YearMonth.from(Instant.ofEpochMilli(e.dateMillis).atZone(zoneId).toLocalDate())
            val effectiveBase = if (e.baseAmountPaise > 0L) e.baseAmountPaise else (e.totalAmountPaise - e.gstAmountPaise).coerceAtLeast(0L)
            val outstanding = outstandingAmountPaise(e)

            if (e.gstAmountPaise > 0L) {
                slabCounts[e.gstRatePercent] = (slabCounts[e.gstRatePercent] ?: 0) + 1
            }

            when (e.kind) {
                BusinessEntryKind.SALE -> {
                    revenueBase += effectiveBase
                    outputGst += e.gstAmountPaise
                    if (e.isInterState) {
                        outputIgst += e.gstAmountPaise
                    } else {
                        val half = e.gstAmountPaise / 2L
                        outputCgst += half
                        outputSgst += e.gstAmountPaise - half
                    }
                    if (e.gstAmountPaise > 0L) {
                        slabOutput[e.gstRatePercent] = (slabOutput[e.gstRatePercent] ?: 0L) + e.gstAmountPaise
                    }
                    receivables += outstanding
                    paidSales += (e.totalAmountPaise - outstanding).coerceAtLeast(0L)
                    if (outstanding > 0L && e.dueDateMillis > 0L) {
                        val dueDate = Instant.ofEpochMilli(e.dueDateMillis).atZone(zoneId).toLocalDate()
                        if (dueDate.isBefore(today)) {
                            overdueCount += 1
                            overdueAmount += outstanding
                        }
                    }
                    monthlyRev[ym] = (monthlyRev[ym] ?: 0L) + effectiveBase
                }
                BusinessEntryKind.COGS -> {
                    cogsBase += effectiveBase
                    inputGst += e.gstAmountPaise
                    if (e.gstAmountPaise > 0L) {
                        slabInput[e.gstRatePercent] = (slabInput[e.gstRatePercent] ?: 0L) + e.gstAmountPaise
                    }
                    payables += outstanding
                    monthlyOut[ym] = (monthlyOut[ym] ?: 0L) + effectiveBase
                    val cat = e.category.ifBlank { "COGS" }
                    categoryExp[cat] = (categoryExp[cat] ?: 0L) + effectiveBase
                }
                BusinessEntryKind.EXPENSE -> {
                    opExBase += effectiveBase
                    inputGst += e.gstAmountPaise
                    if (e.gstAmountPaise > 0L) {
                        slabInput[e.gstRatePercent] = (slabInput[e.gstRatePercent] ?: 0L) + e.gstAmountPaise
                    }
                    payables += outstanding
                    monthlyOut[ym] = (monthlyOut[ym] ?: 0L) + effectiveBase
                    val cat = e.category.ifBlank { "Operating Expense" }
                    categoryExp[cat] = (categoryExp[cat] ?: 0L) + effectiveBase
                }
            }
        }

        val grossProfit = revenueBase - cogsBase
        val netProfit = grossProfit - opExBase
        val marginPercent = if (revenueBase > 0L) (netProfit.toDouble() / revenueBase.toDouble()) * 100.0 else 0.0
        val markupPercent = if (cogsBase > 0L) (grossProfit.toDouble() / cogsBase.toDouble()) * 100.0 else 0.0

        val allRates = (slabOutput.keys + slabInput.keys).sorted()
        val slabSummaries = allRates.map { rate ->
            val outVal = slabOutput[rate] ?: 0L
            val inVal = slabInput[rate] ?: 0L
            BusinessGstSlabSummary(
                ratePercent = rate,
                outputGstPaise = outVal,
                inputGstPaise = inVal,
                netGstPaise = outVal - inVal,
                entryCount = slabCounts[rate] ?: 0
            )
        }

        val allMonths = (monthlyRev.keys + monthlyOut.keys).sorted()
        val monthlyBars = allMonths.takeLast(6).map { ym ->
            val rev = monthlyRev[ym] ?: 0L
            val out = monthlyOut[ym] ?: 0L
            BusinessMonthlyBar(
                yearMonth = ym,
                label = "${ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }} '${ym.year % 100}",
                revenuePaise = rev,
                outflowPaise = out,
                netProfitPaise = rev - out
            )
        }

        return BusinessFinanceSnapshot(
            entries = entries,
            totalRevenuePaise = revenueBase,
            totalCogsPaise = cogsBase,
            totalOperatingExpensesPaise = opExBase,
            grossProfitPaise = grossProfit,
            netProfitPaise = netProfit,
            profitMarginPercent = marginPercent,
            markupPercent = markupPercent,
            outputGstPaise = outputGst,
            inputGstPaise = inputGst,
            netGstPayablePaise = outputGst - inputGst,
            outputCgstPaise = outputCgst,
            outputSgstPaise = outputSgst,
            outputIgstPaise = outputIgst,
            totalReceivablesPaise = receivables,
            totalPayablesPaise = payables,
            overdueReceivablesCount = overdueCount,
            overdueReceivablesPaise = overdueAmount,
            paidSalesPaise = paidSales,
            gstSlabSummaries = slabSummaries,
            monthlyBars = monthlyBars,
            categoryExpenseBreakdown = categoryExp.entries.sortedByDescending { it.value }.map { it.key to it.value }
        )
    }
}
