package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BarChartPoint
import com.example.domain.analytics.CategorySpendSummary
import com.example.domain.analytics.IncomeExpensePoint
import com.example.domain.util.MoneyFormatter
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun CategoryDonutChart(
    categories: List<CategorySpendSummary>,
    totalExpensePaise: Long,
    maxLegendItems: Int = categories.size,
    chartSize: Dp = 176.dp,
    trimZeroPaise: Boolean = true,
    onCategoryClick: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progress = remember(categories) { Animatable(0f) }
    LaunchedEffect(categories) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing))
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sliceAngles = remember(categories, totalExpensePaise) {
        if (totalExpensePaise <= 0L) emptyList()
        else {
            var current = -90f
            categories.map { item ->
                val sweep = (item.totalPaise.toDouble() / totalExpensePaise.toDouble() * 360.0).toFloat()
                val start = current
                current += sweep
                Triple(item.category.id, start, sweep)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(chartSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(chartSize)
                    .pointerInput(sliceAngles, onCategoryClick) {
                        if (onCategoryClick == null || sliceAngles.isEmpty()) return@pointerInput
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val radius = hypot(dx, dy)
                            val outerR = minOf(cx, cy)
                            val innerR = outerR * 0.45f
                            if (radius in innerR..outerR) {
                                var angle = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                                if (angle < -90f) angle += 360f
                                val hit = sliceAngles.firstOrNull { (_, start, sweep) ->
                                    angle >= start && angle <= start + sweep
                                }
                                if (hit != null) onCategoryClick(hit.first)
                            }
                        }
                    }
                    .testTag("category_donut_canvas")
            ) {
                val strokeWidth = size.minDimension * 0.16f
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                val anim = progress.value
                val gap = if (categories.size > 1) 2.2f else 0f
                for (item in categories) {
                    val fullSweep = (item.totalPaise.toDouble() / totalExpensePaise.coerceAtLeast(1L).toDouble() * 360.0).toFloat()
                    val drawnSweep = (fullSweep * anim - gap).coerceAtLeast(0.5f)
                    if (fullSweep > 0f) {
                        drawArc(
                            color = Color(item.category.colorArgb.toInt()),
                            startAngle = startAngle + gap / 2f,
                            sweepAngle = drawnSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                    startAngle += fullSweep
                }
            }

            val centerTotalText = if (abs(totalExpensePaise) >= 10_000_000L) {
                MoneyFormatter.formatCompactInr(totalExpensePaise)
            } else {
                MoneyFormatter.formatInr(totalExpensePaise, trimZeroPaise = trimZeroPaise)
            }
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Total Spent",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = centerTotalText,
                    style = SpendWiseTextStyles.AmountCard,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val visibleLegend = categories.take(maxLegendItems)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleLegend.forEach { item ->
                val catColor = Color(item.category.colorArgb.toInt())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (onCategoryClick != null) {
                                Modifier.clickable { onCategoryClick(item.category.id) }
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("donut_legend_${item.category.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ColorDot(color = catColor, size = 10.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = item.category.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = AnalyticsCalculator.roundPercentOneDecimal(item.percentage),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = MoneyFormatter.formatInr(item.totalPaise, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun SpendingBarChart(
    points: List<BarChartPoint>,
    trimZeroPaise: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) {
        mutableIntStateOf(points.indexOfLast { it.amountPaise > 0L }.coerceAtLeast(-1))
    }
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing))
    }

    val maxVal = (points.maxOfOrNull { it.amountPaise } ?: 0L).coerceAtLeast(100L)
    val primary = MaterialTheme.colorScheme.primary
    val primaryMuted = primary.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        val activePoint = selectedIndex.takeIf { it in points.indices }?.let { points[it] }
        if (activePoint != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = activePoint.fullLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MoneyFormatter.formatInr(activePoint.amountPaise, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Compact Y-axis labels aligned with top/mid/bottom gridlines
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .height(156.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = MoneyFormatter.formatCompactInr(maxVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = MoneyFormatter.formatCompactInr(maxVal / 2L),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "₹0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val slotWidth = size.width.toFloat() / points.size.coerceAtLeast(1)
                                val idx = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                                selectedIndex = idx
                            }
                        }
                        .testTag("spending_bar_canvas")
                ) {
                    val chartH = size.height
                    val chartW = size.width
                    val topPad = 6.dp.toPx()
                    val bottomY = chartH - 1.dp.toPx()
                    val usableH = (bottomY - topPad).coerceAtLeast(1f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))

                    listOf(topPad, topPad + usableH / 2f, bottomY).forEach { y ->
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(chartW, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (y < bottomY - 1f) dash else null
                        )
                    }

                    val slotW = chartW / points.size.coerceAtLeast(1)
                    val barW = (slotW * 0.62f).coerceIn(4.dp.toPx(), 24.dp.toPx())
                    val anim = progress.value

                    points.forEachIndexed { i, pt ->
                        val ratio = (pt.amountPaise.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                        val barH = (ratio * usableH * anim)
                        val left = i * slotW + (slotW - barW) / 2f
                        val top = bottomY - barH
                        if (barH > 0.5f) {
                            drawRoundRect(
                                color = if (selectedIndex == i || selectedIndex == -1) primary else primaryMuted,
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2.5f, barW / 2.5f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val tickIndices = remember(points.size) { pickAxisTickIndices(points.size) }
                AxisTickRow(
                    tickIndices = tickIndices,
                    fractionForIndex = { idx -> (idx + 0.5f) / points.size.coerceAtLeast(1).toFloat() },
                    labelForIndex = { idx -> points[idx].label },
                    selectedIndex = selectedIndex
                )
            }
        }
    }
}

@Composable
fun IncomeExpenseLineChart(
    points: List<IncomeExpensePoint>,
    trimZeroPaise: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) {
        mutableIntStateOf(
            points.indexOfLast { it.incomePaise > 0L || it.expensePaise > 0L }.coerceAtLeast(0)
        )
    }

    val semantic = SpendWiseThemeExtras.colors
    val incomeColor = semantic.income
    val expenseColor = semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxVal = points.maxOfOrNull { maxOf(it.incomePaise, it.expensePaise) }
        ?.coerceAtLeast(100L) ?: 100L

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorDot(color = incomeColor, size = 8.dp)
                    Text("Income", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorDot(color = expenseColor, size = 8.dp)
                    Text("Expenses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val pt = points.getOrNull(selectedIndex)
            if (pt != null) {
                Text(
                    text = pt.fullLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val active = points.getOrNull(selectedIndex)
        if (active != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "+${MoneyFormatter.formatInr(active.incomePaise, trimZeroPaise = trimZeroPaise)}",
                    style = SpendWiseTextStyles.AmountSmall,
                    color = incomeColor
                )
                Text(
                    text = "-${MoneyFormatter.formatInr(active.expensePaise, trimZeroPaise = trimZeroPaise)}",
                    style = SpendWiseTextStyles.AmountSmall,
                    color = expenseColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .height(160.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = MoneyFormatter.formatCompactInr(maxVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = MoneyFormatter.formatCompactInr(maxVal / 2L),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "₹0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.size <= 1) {
                                    selectedIndex = 0
                                } else {
                                    val stepX = size.width.toFloat() / (points.size - 1)
                                    selectedIndex = ((offset.x / stepX) + 0.5f).toInt().coerceIn(0, points.lastIndex)
                                }
                            }
                        }
                        .testTag("income_expense_line_canvas")
                ) {
                    val h = size.height
                    val w = size.width
                    val topPad = 8.dp.toPx()
                    val bottomY = h - 1.dp.toPx()
                    val usableH = (bottomY - topPad).coerceAtLeast(1f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))

                    listOf(topPad, topPad + usableH / 2f, bottomY).forEach { y ->
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (y < bottomY - 1f) dash else null
                        )
                    }

                    val stepX = if (points.size > 1) w / (points.size - 1) else w / 2f
                    fun yFor(paise: Long): Float {
                        val ratio = (paise.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                        return topPad + usableH * (1f - ratio)
                    }

                    val incomePath = Path()
                    val incomeFill = Path()
                    val expensePath = Path()
                    val expenseFill = Path()

                    points.forEachIndexed { idx, pt ->
                        val x = if (points.size == 1) w / 2f else idx * stepX
                        val incY = yFor(pt.incomePaise)
                        val expY = yFor(pt.expensePaise)

                        if (idx == 0) {
                            incomePath.moveTo(x, incY)
                            incomeFill.moveTo(x, bottomY)
                            incomeFill.lineTo(x, incY)
                            expensePath.moveTo(x, expY)
                            expenseFill.moveTo(x, bottomY)
                            expenseFill.lineTo(x, expY)
                        } else {
                            incomePath.lineTo(x, incY)
                            incomeFill.lineTo(x, incY)
                            expensePath.lineTo(x, expY)
                            expenseFill.lineTo(x, expY)
                        }
                        if (idx == points.lastIndex) {
                            incomeFill.lineTo(x, bottomY)
                            incomeFill.close()
                            expenseFill.lineTo(x, bottomY)
                            expenseFill.close()
                        }
                    }

                    drawPath(
                        path = incomeFill,
                        brush = Brush.verticalGradient(
                            colors = listOf(incomeColor.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = expenseFill,
                        brush = Brush.verticalGradient(
                            colors = listOf(expenseColor.copy(alpha = 0.14f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = incomePath,
                        color = incomeColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = expensePath,
                        color = expenseColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    if (selectedIndex in points.indices) {
                        val sx = if (points.size == 1) w / 2f else selectedIndex * stepX
                        drawLine(
                            color = gridColor,
                            start = Offset(sx, topPad),
                            end = Offset(sx, bottomY),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        val sel = points[selectedIndex]
                        drawCircle(color = incomeColor, radius = 4.5.dp.toPx(), center = Offset(sx, yFor(sel.incomePaise)))
                        drawCircle(color = expenseColor, radius = 4.5.dp.toPx(), center = Offset(sx, yFor(sel.expensePaise)))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val tickIndices = remember(points.size) { pickAxisTickIndices(points.size) }
                AxisTickRow(
                    tickIndices = tickIndices,
                    fractionForIndex = { idx ->
                        if (points.size <= 1) 0.5f else idx.toFloat() / (points.size - 1).toFloat()
                    },
                    labelForIndex = { idx -> points[idx].label },
                    selectedIndex = selectedIndex
                )
            }
        }
    }
}

private fun pickAxisTickIndices(count: Int): List<Int> {
    if (count <= 0) return emptyList()
    if (count <= 7) return (0 until count).toList()
    if (count == 12) return listOf(0, 3, 6, 9, 11) // Jan, Apr, Jul, Oct, Dec
    val last = count - 1
    val segments = 4
    return (0..segments)
        .map { step -> ((step.toDouble() * last.toDouble()) / segments.toDouble()).roundToInt() }
        .distinct()
}

@Composable
private fun AxisTickRow(
    tickIndices: List<Int>,
    fractionForIndex: (Int) -> Float,
    labelForIndex: (Int) -> String,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    if (tickIndices.isEmpty()) return

    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            tickIndices.forEach { idx ->
                Text(
                    text = labelForIndex(idx),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == selectedIndex) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val totalWidth = constraints.maxWidth
        val height = placeables.maxOfOrNull { it.height } ?: 0
        val minGapPx = 6

        layout(totalWidth, height) {
            val planned = placeables.mapIndexed { i, p ->
                val idx = tickIndices[i]
                val fraction = fractionForIndex(idx).coerceIn(0f, 1f)
                val centerX = (fraction * totalWidth).roundToInt()
                val x = (centerX - p.width / 2).coerceIn(0, (totalWidth - p.width).coerceAtLeast(0))
                Triple(p, x, i == placeables.lastIndex)
            }

            var lastPlacedRight = Int.MIN_VALUE
            val lastStart = planned.lastOrNull()?.second ?: Int.MAX_VALUE
            planned.forEachIndexed { i, (placeable, x, isLast) ->
                val overlapsPrev = x < lastPlacedRight + minGapPx
                val overlapsLast = !isLast && i > 0 && (x + placeable.width + minGapPx > lastStart)
                if (isLast || (!overlapsPrev && !overlapsLast)) {
                    placeable.placeRelative(x = x, y = 0)
                    lastPlacedRight = x + placeable.width
                }
            }
        }
    }
}
