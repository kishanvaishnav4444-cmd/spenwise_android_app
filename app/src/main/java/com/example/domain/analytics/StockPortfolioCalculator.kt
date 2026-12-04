package com.example.domain.analytics

import com.example.data.local.entity.StockEntryEntity
import com.example.domain.model.StockAction
import com.example.domain.util.DateUtils
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToLong

enum class StockPeriodFilter(val label: String) {
    THIS_MONTH("Month"),
    THIS_YEAR("Year"),
    ALL_TIME("All Time")
}

data class StockHoldingSummary(
    val symbol: String,
    val companyName: String,
    val sector: String,
    val exchange: String,
    val openQuantity: Double,
    val avgBuyPricePaise: Long,
    val currentPricePaise: Long,
    val openInvestedPaise: Long,
    val currentValuePaise: Long,
    val unrealizedPnlPaise: Long,
    val realizedPnlPaise: Long,
    val dividendPaise: Long,
    val totalChargesPaise: Long,
    val netPnlPaise: Long,
    val returnPercent: Double,
    val isStopLossBreached: Boolean,
    val tradeCount: Int,
    val lastTradeDateMillis: Long,
    val entries: List<StockEntryEntity>
)

data class MonthlyInvestmentSummary(
    val yearMonth: YearMonth,
    val label: String,
    val fullLabel: String,
    val investedPaise: Long,
    val soldValuePaise: Long,
    val realizedPnlPaise: Long,
    val dividendPaise: Long,
    val tradeCount: Int,
    val entries: List<StockEntryEntity>
)

data class StockDayGroup(
    val date: LocalDate,
    val headerLabel: String,
    val dayInvestedPaise: Long,
    val dayPnlPaise: Long,
    val entries: List<StockEntryEntity>
)

data class SectorAllocationSummary(
    val sector: String,
    val valuePaise: Long,
    val investedPaise: Long,
    val percentage: Double,
    val colorArgb: Long,
    val holdingCount: Int
)

data class PortfolioGrowthPoint(
    val label: String,
    val fullLabel: String,
    val cumulativeInvestedPaise: Long,
    val cumulativeValuePaise: Long
)

data class StockPnlBarItem(
    val symbol: String,
    val netPnlPaise: Long,
    val returnPercent: Double
)

data class StockPortfolioSnapshot(
    val totalInvestedAllTimePaise: Long = 0L,
    val openInvestedPaise: Long = 0L,
    val currentPortfolioValuePaise: Long = 0L,
    val totalProfitPaise: Long = 0L,
    val totalLossPaise: Long = 0L, // Positive magnitude of losses for clear display
    val unrealizedPnlPaise: Long = 0L,
    val realizedPnlPaise: Long = 0L,
    val totalDividendPaise: Long = 0L,
    val totalChargesPaise: Long = 0L,
    val netPnlPaise: Long = 0L,
    val overallReturnPercent: Double = 0.0,
    val winCount: Int = 0,
    val lossCount: Int = 0,
    val winRatePercent: Double? = null,
    val holdings: List<StockHoldingSummary> = emptyList(),
    val stopLossAlerts: List<StockHoldingSummary> = emptyList(),
    val bestPerformer: StockHoldingSummary? = null,
    val worstPerformer: StockHoldingSummary? = null,
    val monthlyInvestments: List<MonthlyInvestmentSummary> = emptyList(),
    val dayGroups: List<StockDayGroup> = emptyList(),
    val sectorAllocations: List<SectorAllocationSummary> = emptyList(),
    val growthCurve: List<PortfolioGrowthPoint> = emptyList(),
    val pnlByStock: List<StockPnlBarItem> = emptyList(),
    val avgMonthlyInvestedPaise: Long = 0L,
    val highestInvestmentMonth: MonthlyInvestmentSummary? = null,
    val totalTradeCount: Int = 0
)

object StockPortfolioCalculator {

    private val SECTOR_COLORS = listOf(
        0xFF2563EB, // Blue
        0xFF0D9488, // Teal
        0xFFD97706, // Amber
        0xFF7C3AED, // Violet
        0xFFDB2777, // Rose
        0xFF059669, // Emerald
        0xFFDC2626, // Crimson
        0xFF4F46E5, // Indigo
        0xFF0284C7, // Sky
        0xFF65A30D, // Lime
        0xFFEA580C, // Orange
        0xFF64748B  // Slate
    )

    fun colorForSector(sector: String): Long {
        val idx = abs(sector.lowercase().hashCode()) % SECTOR_COLORS.size
        return SECTOR_COLORS[idx]
    }

    fun compute(
        entries: List<StockEntryEntity>,
        stopLossWarningPercent: Double = 10.0,
        includeUnrealizedInTotals: Boolean = true,
        periodFilter: StockPeriodFilter = StockPeriodFilter.ALL_TIME,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId)
    ): StockPortfolioSnapshot {
        val scopedEntries = filterByPeriod(entries, periodFilter, zoneId, today)
        if (scopedEntries.isEmpty()) {
            return StockPortfolioSnapshot()
        }

        val sortedChronological = scopedEntries.sortedWith(
            compareBy<StockEntryEntity> { it.tradeDateMillis }.thenBy { it.id }
        )

        var totalInvestedAllTime = 0L
        var totalRealizedPnl = 0L
        var totalDividends = 0L
        var totalCharges = 0L

        // Group by normalized ticker symbol (case-insensitive)
        val entriesBySymbol = sortedChronological.groupBy { it.symbol.trim().uppercase() }
        val holdings = mutableListOf<StockHoldingSummary>()

        for ((symbolKey, symbolEntries) in entriesBySymbol) {
            if (symbolKey.isBlank()) continue
            var openQty = 0.0
            var openCostBasisPaise = 0.0
            var latestCmpPaise = 0L
            var symbolRealized = 0L
            var symbolDividends = 0L
            var symbolCharges = 0L
            var latestCompany = ""
            var latestSector = "Other"
            var latestExchange = "NSE"
            var latestTradeDate = 0L

            for (entry in symbolEntries) {
                if (entry.companyName.isNotBlank()) latestCompany = entry.companyName
                if (entry.sector.isNotBlank()) latestSector = entry.sector
                if (entry.exchange.isNotBlank()) latestExchange = entry.exchange
                if (entry.tradeDateMillis > latestTradeDate) latestTradeDate = entry.tradeDateMillis
                symbolCharges += entry.chargesPaise
                totalCharges += entry.chargesPaise

                when (entry.action) {
                    StockAction.BUY -> {
                        val qty = entry.quantity.coerceAtLeast(0.0)
                        val invested = if (entry.investedAmountPaise > 0L) {
                            entry.investedAmountPaise
                        } else {
                            (qty * entry.buyPricePaise.toDouble()).roundToLong()
                        }
                        openQty += qty
                        openCostBasisPaise += invested.toDouble()
                        totalInvestedAllTime += invested
                        val effectiveCmp = if (entry.currentPricePaise > 0L) entry.currentPricePaise else entry.buyPricePaise
                        if (effectiveCmp > 0L) latestCmpPaise = effectiveCmp
                    }
                    StockAction.SELL -> {
                        val sellQty = entry.quantity.coerceAtLeast(0.0)
                        val avgCost = if (openQty > 0.0) openCostBasisPaise / openQty else 0.0
                        val reducedQty = sellQty.coerceAtMost(openQty)
                        openQty = (openQty - reducedQty).coerceAtLeast(0.0)
                        openCostBasisPaise = (openCostBasisPaise - avgCost * reducedQty).coerceAtLeast(0.0)

                        val realized = if (entry.realizedPnlPaise != 0L) {
                            entry.realizedPnlPaise
                        } else {
                            val saleProceeds = if (entry.investedAmountPaise > 0L) {
                                entry.investedAmountPaise.toDouble()
                            } else {
                                sellQty * entry.buyPricePaise.toDouble()
                            }
                            if (avgCost > 0.0) (saleProceeds - avgCost * sellQty).roundToLong() else 0L
                        }
                        symbolRealized += realized
                        totalRealizedPnl += realized
                        if (entry.currentPricePaise > 0L) latestCmpPaise = entry.currentPricePaise
                    }
                    StockAction.DIVIDEND -> {
                        val divAmt = if (entry.realizedPnlPaise > 0L) entry.realizedPnlPaise else entry.investedAmountPaise
                        symbolDividends += divAmt
                        totalDividends += divAmt
                    }
                }
            }

            val openInvestedLong = openCostBasisPaise.roundToLong().coerceAtLeast(0L)
            val avgBuyPaise = if (openQty > 0.00001) {
                (openCostBasisPaise / openQty).roundToLong()
            } else {
                symbolEntries.lastOrNull { it.action == StockAction.BUY }?.buyPricePaise ?: 0L
            }
            val effectiveCmp = if (latestCmpPaise > 0L) latestCmpPaise else avgBuyPaise
            val currentValLong = if (openQty > 0.00001) {
                (openQty * effectiveCmp.toDouble()).roundToLong()
            } else {
                0L
            }
            val unrealized = if (openQty > 0.00001) currentValLong - openInvestedLong else 0L
            val netPnl = (if (includeUnrealizedInTotals) unrealized else 0L) + symbolRealized + symbolDividends - symbolCharges

            val symbolTotalDeployed = symbolEntries
                .filter { it.action == StockAction.BUY }
                .sumOf { e ->
                    if (e.investedAmountPaise > 0L) e.investedAmountPaise
                    else (e.quantity * e.buyPricePaise.toDouble()).roundToLong()
                }
            val denominator = if (openInvestedLong > 0L) openInvestedLong else symbolTotalDeployed
            val returnPct = if (denominator > 0L) {
                (netPnl.toDouble() / denominator.toDouble()) * 100.0
            } else {
                0.0
            }
            val unrealizedPct = if (openInvestedLong > 0L) {
                (unrealized.toDouble() / openInvestedLong.toDouble()) * 100.0
            } else {
                0.0
            }
            val breachedStopLoss = openQty > 0.00001 &&
                unrealized < 0L &&
                abs(unrealizedPct) >= stopLossWarningPercent

            holdings.add(
                StockHoldingSummary(
                    symbol = symbolKey,
                    companyName = latestCompany.ifBlank { symbolKey },
                    sector = latestSector,
                    exchange = latestExchange,
                    openQuantity = openQty,
                    avgBuyPricePaise = avgBuyPaise,
                    currentPricePaise = effectiveCmp,
                    openInvestedPaise = openInvestedLong,
                    currentValuePaise = currentValLong,
                    unrealizedPnlPaise = unrealized,
                    realizedPnlPaise = symbolRealized,
                    dividendPaise = symbolDividends,
                    totalChargesPaise = symbolCharges,
                    netPnlPaise = netPnl,
                    returnPercent = returnPct,
                    isStopLossBreached = breachedStopLoss,
                    tradeCount = symbolEntries.size,
                    lastTradeDateMillis = latestTradeDate,
                    entries = symbolEntries.sortedByDescending { it.tradeDateMillis }
                )
            )
        }

        val sortedHoldings = holdings.sortedWith(
            compareByDescending<StockHoldingSummary> { it.openQuantity > 0.00001 }
                .thenByDescending { it.currentValuePaise }
                .thenByDescending { it.openInvestedPaise }
        )

        val openInvestedTotal = sortedHoldings.sumOf { it.openInvestedPaise }
        val currentValueTotal = sortedHoldings.sumOf { it.currentValuePaise }
        val unrealizedTotal = sortedHoldings.sumOf { it.unrealizedPnlPaise }

        var grossProfit = 0L
        var grossLoss = 0L
        var wins = 0
        var losses = 0
        for (h in sortedHoldings) {
            if (h.netPnlPaise > 0L) {
                grossProfit += h.netPnlPaise
                wins++
            } else if (h.netPnlPaise < 0L) {
                grossLoss += abs(h.netPnlPaise)
                losses++
            }
        }

        val netPnlTotal = (if (includeUnrealizedInTotals) unrealizedTotal else 0L) +
            totalRealizedPnl + totalDividends - totalCharges
        val roiBase = if (totalInvestedAllTime > 0L) totalInvestedAllTime else openInvestedTotal
        val overallReturnPct = if (roiBase > 0L) {
            (netPnlTotal.toDouble() / roiBase.toDouble()) * 100.0
        } else {
            0.0
        }
        val winRatePct = if (wins + losses > 0) {
            (wins.toDouble() / (wins + losses).toDouble()) * 100.0
        } else {
            null
        }

        // Monthly investment breakdown (shows exact month + invested amount + date entries)
        val byMonth = sortedChronological.groupBy {
            YearMonth.from(DateUtils.toLocalDate(it.tradeDateMillis, zoneId))
        }
        val monthlySummaries = byMonth.entries
            .sortedBy { it.key }
            .map { (ym, list) ->
                val monthInvested = list.filter { it.action == StockAction.BUY }.sumOf { e ->
                    if (e.investedAmountPaise > 0L) e.investedAmountPaise
                    else (e.quantity * e.buyPricePaise.toDouble()).roundToLong()
                }
                val monthSold = list.filter { it.action == StockAction.SELL }.sumOf { e ->
                    if (e.investedAmountPaise > 0L) e.investedAmountPaise
                    else (e.quantity * e.buyPricePaise.toDouble()).roundToLong()
                }
                val monthRealized = list.filter { it.action == StockAction.SELL }.sumOf { it.realizedPnlPaise }
                val monthDiv = list.filter { it.action == StockAction.DIVIDEND }.sumOf {
                    if (it.realizedPnlPaise > 0L) it.realizedPnlPaise else it.investedAmountPaise
                }
                MonthlyInvestmentSummary(
                    yearMonth = ym,
                    label = DateUtils.formatShortMonth(ym.monthValue),
                    fullLabel = DateUtils.formatMonthYear(ym),
                    investedPaise = monthInvested,
                    soldValuePaise = monthSold,
                    realizedPnlPaise = monthRealized,
                    dividendPaise = monthDiv,
                    tradeCount = list.size,
                    entries = list.sortedByDescending { it.tradeDateMillis }
                )
            }

        // Cumulative Invested vs Portfolio Value curve across months
        val growthCurve = buildGrowthCurve(monthlySummaries, currentValueTotal, openInvestedTotal)

        // Date-grouped trade log
        val dayGroups = scopedEntries
            .sortedWith(compareByDescending<StockEntryEntity> { it.tradeDateMillis }.thenByDescending { it.id })
            .groupBy { DateUtils.toLocalDate(it.tradeDateMillis, zoneId) }
            .map { (date, list) ->
                val dayInvested = list.filter { it.action == StockAction.BUY }.sumOf { e ->
                    if (e.investedAmountPaise > 0L) e.investedAmountPaise
                    else (e.quantity * e.buyPricePaise.toDouble()).roundToLong()
                }
                val dayPnl = list.sumOf { e ->
                    when (e.action) {
                        StockAction.SELL -> e.realizedPnlPaise
                        StockAction.DIVIDEND -> if (e.realizedPnlPaise > 0L) e.realizedPnlPaise else e.investedAmountPaise
                        StockAction.BUY -> 0L
                    }
                }
                StockDayGroup(
                    date = date,
                    headerLabel = DateUtils.formatDayGroupHeader(date, today),
                    dayInvestedPaise = dayInvested,
                    dayPnlPaise = dayPnl,
                    entries = list
                )
            }

        // Sector allocation across active open holdings (falls back to all-time invested if all closed)
        val openHoldings = sortedHoldings.filter { it.openQuantity > 0.00001 && it.currentValuePaise > 0L }
        val allocSource = openHoldings.ifEmpty { sortedHoldings }
        val totalAllocValue = allocSource.sumOf { if (it.currentValuePaise > 0L) it.currentValuePaise else it.openInvestedPaise }
        val sectorAllocations = allocSource
            .groupBy { it.sector.ifBlank { "Other" } }
            .map { (sector, list) ->
                val valueSum = list.sumOf { if (it.currentValuePaise > 0L) it.currentValuePaise else it.openInvestedPaise }
                val invSum = list.sumOf { it.openInvestedPaise }
                val pct = if (totalAllocValue > 0L) (valueSum.toDouble() / totalAllocValue.toDouble()) * 100.0 else 0.0
                SectorAllocationSummary(
                    sector = sector,
                    valuePaise = valueSum,
                    investedPaise = invSum,
                    percentage = pct,
                    colorArgb = colorForSector(sector),
                    holdingCount = list.size
                )
            }
            .sortedByDescending { it.valuePaise }

        val pnlByStock = sortedHoldings
            .filter { it.netPnlPaise != 0L }
            .sortedByDescending { abs(it.netPnlPaise) }
            .take(8)
            .map { StockPnlBarItem(symbol = it.symbol, netPnlPaise = it.netPnlPaise, returnPercent = it.returnPercent) }

        val activeInvestMonths = monthlySummaries.filter { it.investedPaise > 0L }
        val avgMonthlyInv = if (activeInvestMonths.isNotEmpty()) {
            (activeInvestMonths.sumOf { it.investedPaise }.toDouble() / activeInvestMonths.size.toDouble()).roundToLong()
        } else {
            0L
        }

        return StockPortfolioSnapshot(
            totalInvestedAllTimePaise = totalInvestedAllTime,
            openInvestedPaise = openInvestedTotal,
            currentPortfolioValuePaise = currentValueTotal,
            totalProfitPaise = grossProfit,
            totalLossPaise = grossLoss,
            unrealizedPnlPaise = unrealizedTotal,
            realizedPnlPaise = totalRealizedPnl,
            totalDividendPaise = totalDividends,
            totalChargesPaise = totalCharges,
            netPnlPaise = netPnlTotal,
            overallReturnPercent = overallReturnPct,
            winCount = wins,
            lossCount = losses,
            winRatePercent = winRatePct,
            holdings = sortedHoldings,
            stopLossAlerts = sortedHoldings.filter { it.isStopLossBreached }.sortedBy { it.returnPercent },
            bestPerformer = sortedHoldings.filter { it.netPnlPaise > 0L }.maxByOrNull { it.netPnlPaise },
            worstPerformer = sortedHoldings.filter { it.netPnlPaise < 0L }.minByOrNull { it.netPnlPaise },
            monthlyInvestments = monthlySummaries,
            dayGroups = dayGroups,
            sectorAllocations = sectorAllocations,
            growthCurve = growthCurve,
            pnlByStock = pnlByStock,
            avgMonthlyInvestedPaise = avgMonthlyInv,
            highestInvestmentMonth = activeInvestMonths.maxByOrNull { it.investedPaise },
            totalTradeCount = scopedEntries.size
        )
    }

    private fun filterByPeriod(
        entries: List<StockEntryEntity>,
        periodFilter: StockPeriodFilter,
        zoneId: ZoneId,
        today: LocalDate
    ): List<StockEntryEntity> = when (periodFilter) {
        StockPeriodFilter.ALL_TIME -> entries
        StockPeriodFilter.THIS_YEAR -> {
            val start = DateUtils.startOfDayMillis(LocalDate.of(today.year, 1, 1), zoneId)
            val end = DateUtils.endOfDayExclusiveMillis(LocalDate.of(today.year, 12, 31), zoneId)
            entries.filter { it.tradeDateMillis >= start && it.tradeDateMillis < end }
        }
        StockPeriodFilter.THIS_MONTH -> {
            val ym = YearMonth.from(today)
            val start = DateUtils.startOfDayMillis(ym.atDay(1), zoneId)
            val end = DateUtils.endOfDayExclusiveMillis(ym.atEndOfMonth(), zoneId)
            entries.filter { it.tradeDateMillis >= start && it.tradeDateMillis < end }
        }
    }

    private fun buildGrowthCurve(
        monthlySummaries: List<MonthlyInvestmentSummary>,
        finalPortfolioValuePaise: Long,
        finalOpenInvestedPaise: Long
    ): List<PortfolioGrowthPoint> {
        if (monthlySummaries.isEmpty()) return emptyList()
        var runningInvested = 0L
        var runningRealizedAndDiv = 0L
        val totalMonthlyInvested = monthlySummaries.sumOf { it.investedPaise }.coerceAtLeast(1L)
        val unrealizedDelta = finalPortfolioValuePaise - finalOpenInvestedPaise

        return monthlySummaries.mapIndexed { idx, ms ->
            runningInvested += ms.investedPaise
            runningRealizedAndDiv += ms.realizedPnlPaise + ms.dividendPaise
            val progressFraction = if (idx == monthlySummaries.lastIndex) {
                1.0
            } else {
                (runningInvested.toDouble() / totalMonthlyInvested.toDouble()).coerceIn(0.0, 1.0)
            }
            val estimatedValue = (runningInvested + runningRealizedAndDiv + (unrealizedDelta * progressFraction).roundToLong())
                .coerceAtLeast(0L)
            PortfolioGrowthPoint(
                label = ms.label,
                fullLabel = ms.fullLabel,
                cumulativeInvestedPaise = runningInvested,
                cumulativeValuePaise = estimatedValue
            )
        }
    }
}
