package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.analytics.MonthlyInvestmentSummary
import com.example.domain.analytics.PortfolioGrowthPoint
import com.example.domain.analytics.SectorAllocationSummary
import com.example.domain.analytics.StockPnlBarItem
import com.example.domain.util.MoneyFormatter
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Interactive monthly investment bar chart.
 * Shows how much capital was invested in each month; tapping any month bar or pill
 * invokes [onMonthClick] to inspect exact investment dates & stocks for that month.
 */
@Composable
fun MonthlyInvestmentBarChart(
    months: List<MonthlyInvestmentSummary>,
    trimZeroPaise: Boolean,
    onMonthClick: (MonthlyInvestmentSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleMonths = remember(months) { months.takeLast(8) }
    var selectedIdx by remember(visibleMonths) { mutableIntStateOf(visibleMonths.lastIndex.coerceAtLeast(0)) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_monthly_investment_chart"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly Investment Timeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any month to see exact dates & stocks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (visibleMonths.isEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Log a stock buy entry to visualize monthly investments.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            val selected = visibleMonths.getOrNull(selectedIdx) ?: visibleMonths.last()
            Spacer(modifier = Modifier.height(12.dp))

            // Highlighted month summary chip (clickable to drill into dates)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onMonthClick(selected) }
                    .testTag("stock_selected_month_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selected.fullLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${selected.tradeCount} trade${if (selected.tradeCount == 1) "" else "s"} · Tap for dates",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                        )
                    }
                    Text(
                        text = MoneyFormatter.formatInr(selected.investedPaise, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountCard,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val maxVal = visibleMonths.maxOfOrNull { it.investedPaise }?.coerceAtLeast(1L) ?: 1L

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .pointerInput(visibleMonths) {
                        detectTapGestures { offset ->
                            if (visibleMonths.isNotEmpty() && size.width > 0) {
                                val slotWidth = size.width.toFloat() / visibleMonths.size
                                val idx = (offset.x / slotWidth).toInt().coerceIn(0, visibleMonths.lastIndex)
                                selectedIdx = idx
                                onMonthClick(visibleMonths[idx])
                            }
                        }
                    }
            ) {
                val topPad = 12.dp.toPx()
                val bottomPad = 8.dp.toPx()
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(24f)

                // Horizontal subtle guidelines
                for (i in 0..3) {
                    val y = topPad + chartHeight * (i / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val slotWidth = size.width / visibleMonths.size
                val barWidth = (slotWidth * 0.56f).coerceIn(14.dp.toPx(), 42.dp.toPx())

                visibleMonths.forEachIndexed { idx, month ->
                    val ratio = (month.investedPaise.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val barHeight = if (month.investedPaise > 0L) {
                        max(8.dp.toPx(), chartHeight * ratio)
                    } else {
                        3.dp.toPx()
                    }
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val top = topPad + chartHeight - barHeight

                    drawRoundRect(
                        color = if (idx == selectedIdx) primaryColor else secondaryBarColor,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                visibleMonths.forEachIndexed { idx, month ->
                    val isSelected = idx == selectedIdx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedIdx = idx
                                onMonthClick(month)
                            }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = month.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = MoneyFormatter.formatCompactInr(month.investedPaise),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dual-line Canvas chart comparing Cumulative Invested Capital vs Cumulative Portfolio Value over time.
 */
@Composable
fun PortfolioGrowthLineChart(
    points: List<PortfolioGrowthPoint>,
    trimZeroPaise: Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    val investedColor = MaterialTheme.colorScheme.primary
    val valueColor = semantic.income
    val lossColor = semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_portfolio_growth_chart"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Invested vs Portfolio Value",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ChartLegendItem(color = investedColor, label = "Invested")
                ChartLegendItem(color = valueColor, label = "Portfolio Value")
            }

            if (points.isEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Add trades to track cumulative portfolio growth over time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            val selected = points.getOrNull(selectedIdx) ?: points.last()
            val delta = selected.cumulativeValuePaise - selected.cumulativeInvestedPaise
            val deltaColor = if (delta >= 0L) valueColor else lossColor

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selected.fullLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Invested ${MoneyFormatter.formatInr(selected.cumulativeInvestedPaise, trimZeroPaise = trimZeroPaise)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = investedColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = MoneyFormatter.formatInr(selected.cumulativeValuePaise, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountCard,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val sign = if (delta >= 0L) "+" else "-"
                    Text(
                        text = "$sign${MoneyFormatter.formatInr(abs(delta), trimZeroPaise = trimZeroPaise)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = deltaColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val maxVal = points.maxOfOrNull { max(it.cumulativeInvestedPaise, it.cumulativeValuePaise) }
                ?.coerceAtLeast(1L) ?: 1L
            val minVal = points.minOfOrNull { minOf(it.cumulativeInvestedPaise, it.cumulativeValuePaise) }
                ?.coerceAtMost(0L) ?: 0L
            val range = (maxVal - minVal).coerceAtLeast(1L)

            val lastPoint = points.last()
            val lineValueColor = if (lastPoint.cumulativeValuePaise >= lastPoint.cumulativeInvestedPaise) {
                valueColor
            } else {
                lossColor
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.size == 1) {
                                selectedIdx = 0
                            } else if (points.size > 1 && size.width > 0) {
                                val step = size.width.toFloat() / (points.size - 1)
                                selectedIdx = (offset.x / step + 0.5f).toInt().coerceIn(0, points.lastIndex)
                            }
                        }
                    }
            ) {
                val topPad = 14.dp.toPx()
                val bottomPad = 12.dp.toPx()
                val sidePad = 8.dp.toPx()
                val chartW = (size.width - sidePad * 2f).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(24f)

                for (i in 0..3) {
                    val y = topPad + chartH * (i / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun xFor(index: Int): Float = if (points.size == 1) {
                    size.width / 2f
                } else {
                    sidePad + chartW * (index.toFloat() / (points.size - 1).toFloat())
                }

                fun yFor(paise: Long): Float {
                    val norm = ((paise - minVal).toFloat() / range.toFloat()).coerceIn(0f, 1f)
                    return topPad + chartH * (1f - norm)
                }

                if (points.size > 1) {
                    // Area fill under portfolio value curve
                    val fillPath = Path().apply {
                        moveTo(xFor(0), topPad + chartH)
                        points.forEachIndexed { idx, pt ->
                            lineTo(xFor(idx), yFor(pt.cumulativeValuePaise))
                        }
                        lineTo(xFor(points.lastIndex), topPad + chartH)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineValueColor.copy(alpha = 0.24f), Color.Transparent),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                    )

                    val investedPath = Path()
                    val valuePath = Path()
                    points.forEachIndexed { idx, pt ->
                        val x = xFor(idx)
                        val yi = yFor(pt.cumulativeInvestedPaise)
                        val yv = yFor(pt.cumulativeValuePaise)
                        if (idx == 0) {
                            investedPath.moveTo(x, yi)
                            valuePath.moveTo(x, yv)
                        } else {
                            investedPath.lineTo(x, yi)
                            valuePath.lineTo(x, yv)
                        }
                    }

                    drawPath(
                        path = investedPath,
                        color = investedColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = valuePath,
                        color = lineValueColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Draw vertical guide + dots for selected point
                val selX = xFor(selectedIdx)
                val selInvestedY = yFor(selected.cumulativeInvestedPaise)
                val selValueY = yFor(selected.cumulativeValuePaise)

                drawLine(
                    color = gridColor,
                    start = Offset(selX, topPad),
                    end = Offset(selX, topPad + chartH),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(color = investedColor, radius = 4.5.dp.toPx(), center = Offset(selX, selInvestedY))
                drawCircle(color = lineValueColor, radius = 5.5.dp.toPx(), center = Offset(selX, selValueY))
                drawCircle(color = Color.White, radius = 2.2.dp.toPx(), center = Offset(selX, selValueY))
            }

            if (points.size > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (points.size >= 3) {
                        Text(
                            text = points[points.size / 2].label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = points.last().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Horizontal Profit vs Loss diverging bar chart per stock.
 */
@Composable
fun StockPnlDivergingChart(
    items: List<StockPnlBarItem>,
    trimZeroPaise: Boolean,
    onItemClick: ((StockPnlBarItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    val maxMagnitude = remember(items) {
        items.maxOfOrNull { abs(it.netPnlPaise) }?.coerceAtLeast(1L) ?: 1L
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_pnl_diverging_chart"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Profit vs Loss by Stock",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Net P&L including unrealized gains, realized exits & dividends",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (items.isEmpty()) {
                Text(
                    text = "No stock P&L data yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEach { item ->
                    val isProfit = item.netPnlPaise >= 0L
                    val barColor = if (isProfit) semantic.income else semantic.expense
                    val fraction = (abs(item.netPnlPaise).toFloat() / maxMagnitude.toFloat()).coerceIn(0.04f, 1f)
                    val sign = if (isProfit) "+" else "-"
                    val roiLabel = String.format(Locale.ENGLISH, "%+.1f%%", item.returnPercent)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .then(if (onItemClick != null) Modifier.clickable { onItemClick(item) } else Modifier)
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.symbol,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$sign${MoneyFormatter.formatInr(abs(item.netPnlPaise), trimZeroPaise = trimZeroPaise)} ($roiLabel)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = barColor
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sector allocation donut chart with color-coded sector weights.
 */
@Composable
fun SectorAllocationDonutChart(
    sectors: List<SectorAllocationSummary>,
    totalValuePaise: Long,
    trimZeroPaise: Boolean,
    onSectorClick: ((SectorAllocationSummary) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_sector_donut_chart"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Sector Allocation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Portfolio weight distributed across sectors & asset classes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (sectors.isEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Active holdings will appear here by sector.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(132.dp)) {
                        val strokeW = 20.dp.toPx()
                        val diameter = size.minDimension - strokeW
                        val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                        var startAngle = -90f
                        sectors.forEach { sector ->
                            val sweep = (sector.percentage.toFloat() / 100f) * 360f
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = Color(sector.colorArgb),
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                            }
                            startAngle += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${sectors.size} Sector${if (sectors.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = MoneyFormatter.formatCompactInr(totalValuePaise),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sectors.take(6).forEach { sector ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .then(if (onSectorClick != null) Modifier.clickable { onSectorClick(sector) } else Modifier)
                                .padding(vertical = 3.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(sector.colorArgb))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sector.sector,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = MoneyFormatter.formatInr(sector.valuePaise, trimZeroPaise = trimZeroPaise),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = String.format(Locale.ENGLISH, "%.1f%%", sector.percentage),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
