package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.BarChartPoint
import com.example.domain.analytics.CategorySpendSummary
import com.example.domain.analytics.CumulativeBudgetPoint
import com.example.domain.analytics.DayOfWeekSpendPoint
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

@OptIn(ExperimentalLayoutApi::class)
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
    var showAverageLine by remember { mutableStateOf(true) }
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing))
    }

    val peakIndex = remember(points) {
        points.indices.maxByOrNull { points[it].amountPaise } ?: -1
    }
    val avgPaise = remember(points) {
        val active = points.filter { it.amountPaise > 0L }
        if (active.isNotEmpty()) active.sumOf { it.amountPaise } / active.size else 0L
    }
    val maxVal = maxOf(
        points.maxOfOrNull { it.amountPaise } ?: 0L,
        if (showAverageLine) avgPaise else 0L
    ).coerceAtLeast(100L)

    val semantic = SpendWiseThemeExtras.colors
    val primary = MaterialTheme.colorScheme.primary
    val primaryMuted = primary.copy(alpha = 0.42f)
    val peakColor = semantic.expense
    val avgColor = semantic.warning
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        // Clickable legend pills that highlight / toggle values directly on the graph
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChartLegendPill(
                color = primary,
                label = "Spending",
                selected = selectedIndex in points.indices && selectedIndex != peakIndex,
                onClick = {
                    val idx = points.indexOfLast { it.amountPaise > 0L }
                    if (idx >= 0) selectedIndex = idx
                },
                testTag = "spending_legend_bar"
            )
            if (peakIndex >= 0 && points[peakIndex].amountPaise > 0L) {
                ChartLegendPill(
                    color = peakColor,
                    label = "Peak",
                    selected = selectedIndex == peakIndex,
                    onClick = { selectedIndex = peakIndex },
                    testTag = "spending_legend_peak"
                )
            }
            if (avgPaise > 0L) {
                ChartLegendPill(
                    color = avgColor,
                    label = "Active Avg (${MoneyFormatter.formatCompactInr(avgPaise)})",
                    selected = showAverageLine,
                    onClick = { showAverageLine = !showAverageLine },
                    testTag = "spending_legend_avg"
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val activePoint = selectedIndex.takeIf { it in points.indices }?.let { points[it] }
        if (activePoint != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (selectedIndex == peakIndex && activePoint.amountPaise > 0L) peakColor.copy(alpha = 0.45f)
                    else primary.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = activePoint.fullLabel + if (selectedIndex == peakIndex && activePoint.amountPaise > 0L) " · Peak" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (avgPaise > 0L) {
                            val diff = activePoint.amountPaise - avgPaise
                            val diffText = when {
                                activePoint.amountPaise == 0L -> "No spend recorded"
                                diff > 0L -> "${MoneyFormatter.formatCompactInr(diff)} above active avg"
                                diff < 0L -> "${MoneyFormatter.formatCompactInr(-diff)} below active avg"
                                else -> "Matches active avg"
                            }
                            Text(
                                text = diffText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (diff > 0L) peakColor else semantic.income
                            )
                        }
                    }
                    Text(
                        text = MoneyFormatter.formatInr(activePoint.amountPaise, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountRow,
                        color = if (selectedIndex == peakIndex && activePoint.amountPaise > 0L) peakColor else primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .height(164.dp),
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
                        .height(164.dp)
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
                    val topPad = 14.dp.toPx()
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
                        val barH = ratio * usableH * anim
                        val left = i * slotW + (slotW - barW) / 2f
                        val top = bottomY - barH
                        val barColor = when {
                            i == selectedIndex && i == peakIndex -> peakColor
                            i == selectedIndex -> primary
                            i == peakIndex -> peakColor.copy(alpha = 0.55f)
                            selectedIndex == -1 -> primary
                            else -> primaryMuted
                        }
                        if (barH > 0.5f) {
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2.5f, barW / 2.5f)
                            )
                        }
                        if (i == selectedIndex) {
                            val cx = left + barW / 2f
                            drawCircle(
                                color = if (i == peakIndex && pt.amountPaise > 0L) peakColor else primary,
                                radius = 3.5.dp.toPx(),
                                center = Offset(cx, (top - 6.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                            )
                        }
                    }

                    if (showAverageLine && avgPaise > 0L) {
                        val avgRatio = (avgPaise.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                        val avgY = bottomY - avgRatio * usableH
                        drawLine(
                            color = avgColor,
                            start = Offset(0f, avgY),
                            end = Offset(chartW, avgY),
                            strokeWidth = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                        )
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

    var showIncome by remember { mutableStateOf(true) }
    var showExpense by remember { mutableStateOf(true) }

    val semantic = SpendWiseThemeExtras.colors
    val incomeColor = semantic.income
    val expenseColor = semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxVal = points.maxOfOrNull {
        maxOf(if (showIncome) it.incomePaise else 0L, if (showExpense) it.expensePaise else 0L)
    }?.coerceAtLeast(100L) ?: 100L

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendPill(
                    color = incomeColor,
                    label = "Income",
                    selected = showIncome,
                    onClick = {
                        if (showIncome && !showExpense) {
                            showExpense = true
                        } else {
                            showIncome = !showIncome
                        }
                    },
                    testTag = "ie_legend_income"
                )
                ChartLegendPill(
                    color = expenseColor,
                    label = "Expenses",
                    selected = showExpense,
                    onClick = {
                        if (showExpense && !showIncome) {
                            showIncome = true
                        } else {
                            showExpense = !showExpense
                        }
                    },
                    testTag = "ie_legend_expense"
                )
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
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showIncome) {
                        Text(
                            text = "+${MoneyFormatter.formatInr(active.incomePaise, trimZeroPaise = trimZeroPaise)}",
                            style = SpendWiseTextStyles.AmountSmall,
                            color = incomeColor
                        )
                    }
                    if (showExpense) {
                        Text(
                            text = "-${MoneyFormatter.formatInr(active.expensePaise, trimZeroPaise = trimZeroPaise)}",
                            style = SpendWiseTextStyles.AmountSmall,
                            color = expenseColor
                        )
                    }
                    val net = active.incomePaise - active.expensePaise
                    if (showIncome && showExpense) {
                        Text(
                            text = "Net ${MoneyFormatter.formatInr(net, showPlusSign = net > 0L, trimZeroPaise = trimZeroPaise)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (net >= 0L) incomeColor else expenseColor
                        )
                    }
                }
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

                    if (showIncome) {
                        drawPath(
                            path = incomeFill,
                            brush = Brush.verticalGradient(
                                colors = listOf(incomeColor.copy(alpha = 0.16f), Color.Transparent)
                            )
                        )
                    }
                    if (showExpense) {
                        drawPath(
                            path = expenseFill,
                            brush = Brush.verticalGradient(
                                colors = listOf(expenseColor.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                    }
                    if (showIncome) {
                        drawPath(
                            path = incomePath,
                            color = incomeColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    if (showExpense) {
                        drawPath(
                            path = expensePath,
                            color = expenseColor,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    if (selectedIndex in points.indices) {
                        val sx = if (points.size == 1) w / 2f else selectedIndex * stepX
                        drawLine(
                            color = gridColor,
                            start = Offset(sx, topPad),
                            end = Offset(sx, bottomY),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        val sel = points[selectedIndex]
                        if (showIncome) drawCircle(color = incomeColor, radius = 4.5.dp.toPx(), center = Offset(sx, yFor(sel.incomePaise)))
                        if (showExpense) drawCircle(color = expenseColor, radius = 4.5.dp.toPx(), center = Offset(sx, yFor(sel.expensePaise)))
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

@Composable
private fun ChartLegendPill(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) color.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ColorDot(color = if (selected) color else color.copy(alpha = 0.4f), size = 8.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Ranked Category Spending Bar Chart (distinct from Home's donut).
 * Clicking any bar OR any color legend pill reveals the exact rupee value, % share, and tx count on the graph.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySpendingBarChart(
    categories: List<CategorySpendSummary>,
    trimZeroPaise: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (categories.isEmpty()) return

    val items = remember(categories) { categories.take(8) }
    var selectedIndex by remember(items) { mutableIntStateOf(0) }
    val progress = remember(items) { Animatable(0f) }
    LaunchedEffect(items) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    val maxVal = (items.maxOfOrNull { it.totalPaise } ?: 0L).coerceAtLeast(100L)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val activeItem = items.getOrNull(selectedIndex) ?: items.first()
    val activeColor = Color(activeItem.category.colorArgb.toInt())

    Column(modifier = modifier.fillMaxWidth()) {
        // Prominent selected bar value readout directly above the graph
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = activeColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, activeColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ColorDot(color = activeColor, size = 9.dp)
                        Text(
                            text = activeItem.category.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${AnalyticsCalculator.roundPercentOneDecimal(activeItem.percentage)} of spend · ${activeItem.transactionCount} expense${if (activeItem.transactionCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = MoneyFormatter.formatInr(activeItem.totalPaise, trimZeroPaise = trimZeroPaise),
                    style = SpendWiseTextStyles.AmountRow,
                    color = activeColor
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .height(158.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(MoneyFormatter.formatCompactInr(maxVal), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(MoneyFormatter.formatCompactInr(maxVal / 2L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("₹0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(158.dp)
                        .pointerInput(items) {
                            detectTapGestures { offset ->
                                val slotWidth = size.width.toFloat() / items.size.coerceAtLeast(1)
                                selectedIndex = (offset.x / slotWidth).toInt().coerceIn(0, items.lastIndex)
                            }
                        }
                        .testTag("category_bar_canvas")
                ) {
                    val h = size.height
                    val w = size.width
                    val topPad = 14.dp.toPx()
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

                    val slotW = w / items.size.coerceAtLeast(1)
                    val barW = (slotW * 0.58f).coerceIn(10.dp.toPx(), 32.dp.toPx())
                    val anim = progress.value

                    items.forEachIndexed { idx, item ->
                        val ratio = (item.totalPaise.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                        val barH = ratio * usableH * anim
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = bottomY - barH
                        val catColor = Color(item.category.colorArgb.toInt())
                        val isSelected = idx == selectedIndex
                        if (barH > 0.5f) {
                            drawRoundRect(
                                color = if (isSelected) catColor else catColor.copy(alpha = 0.42f),
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                        if (isSelected) {
                            drawCircle(
                                color = catColor,
                                radius = 4.dp.toPx(),
                                center = Offset(left + barW / 2f, (top - 7.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    items.forEachIndexed { idx, item ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.category.name.take(4),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx == selectedIndex) Color(item.category.colorArgb.toInt()) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Clickable legend pills for every category bar
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { idx, item ->
                ChartLegendPill(
                    color = Color(item.category.colorArgb.toInt()),
                    label = "${item.category.name} (${AnalyticsCalculator.roundPercentOneDecimal(item.percentage)})",
                    selected = idx == selectedIndex,
                    onClick = { selectedIndex = idx },
                    testTag = "category_bar_legend_${item.category.id}"
                )
            }
        }
    }
}

/**
 * Day-of-Week Spending Pattern (Mon–Sun) with clickable Weekday vs Weekend legend pills
 * and on-graph exact total/average/occurrence values when clicking any bar or legend.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayOfWeekBarChart(
    points: List<DayOfWeekSpendPoint>,
    trimZeroPaise: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val initialIdx = remember(points) {
        points.indices.maxByOrNull { points[it].totalPaise } ?: 0
    }
    var selectedIndex by remember(points) { mutableIntStateOf(initialIdx) }
    var highlightFilter by remember { mutableStateOf<Boolean?>(null) } // null = all, false = weekday, true = weekend
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
    }

    val semantic = SpendWiseThemeExtras.colors
    val weekdayColor = MaterialTheme.colorScheme.primary
    val weekendColor = semantic.warning
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxVal = (points.maxOfOrNull { it.totalPaise } ?: 0L).coerceAtLeast(100L)
    val weekdayTotal = remember(points) { points.filter { !it.isWeekend }.sumOf { it.totalPaise } }
    val weekendTotal = remember(points) { points.filter { it.isWeekend }.sumOf { it.totalPaise } }
    val activePoint = points.getOrNull(selectedIndex) ?: points.first()
    val activeColor = if (activePoint.isWeekend) weekendColor else weekdayColor

    Column(modifier = modifier.fillMaxWidth()) {
        // Clickable Weekday vs Weekend legend
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChartLegendPill(
                color = weekdayColor,
                label = "Weekdays (${MoneyFormatter.formatCompactInr(weekdayTotal)})",
                selected = highlightFilter == false,
                onClick = {
                    highlightFilter = if (highlightFilter == false) null else false
                    val topWeekday = points.withIndex().filter { !it.value.isWeekend }.maxByOrNull { it.value.totalPaise }?.index
                    if (topWeekday != null) selectedIndex = topWeekday
                },
                testTag = "dow_legend_weekday"
            )
            ChartLegendPill(
                color = weekendColor,
                label = "Weekend (${MoneyFormatter.formatCompactInr(weekendTotal)})",
                selected = highlightFilter == true,
                onClick = {
                    highlightFilter = if (highlightFilter == true) null else true
                    val topWeekend = points.withIndex().filter { it.value.isWeekend }.maxByOrNull { it.value.totalPaise }?.index
                    if (topWeekend != null) selectedIndex = topWeekend
                },
                testTag = "dow_legend_weekend"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = activeColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, activeColor.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${activePoint.fullLabel} (${AnalyticsCalculator.roundPercentOneDecimal(activePoint.percentage)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Avg ${MoneyFormatter.formatInr(activePoint.averagePaise, trimZeroPaise = trimZeroPaise)} across ${activePoint.occurrences} ${activePoint.label}${if (activePoint.occurrences == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = MoneyFormatter.formatInr(activePoint.totalPaise, trimZeroPaise = trimZeroPaise),
                    style = SpendWiseTextStyles.AmountRow,
                    color = activeColor
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .width(48.dp)
                    .height(152.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(MoneyFormatter.formatCompactInr(maxVal), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(MoneyFormatter.formatCompactInr(maxVal / 2L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("₹0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val slotW = size.width.toFloat() / points.size.coerceAtLeast(1)
                                selectedIndex = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                            }
                        }
                        .testTag("dow_bar_canvas")
                ) {
                    val h = size.height
                    val w = size.width
                    val topPad = 14.dp.toPx()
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

                    val slotW = w / points.size.coerceAtLeast(1)
                    val barW = (slotW * 0.56f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                    val anim = progress.value

                    points.forEachIndexed { idx, pt ->
                        val ratio = (pt.totalPaise.toDouble() / maxVal.toDouble()).toFloat().coerceIn(0f, 1f)
                        val barH = ratio * usableH * anim
                        val left = idx * slotW + (slotW - barW) / 2f
                        val top = bottomY - barH
                        val baseColor = if (pt.isWeekend) weekendColor else weekdayColor
                        val isHighlighted = when {
                            idx == selectedIndex -> true
                            highlightFilter != null -> pt.isWeekend == highlightFilter
                            else -> false
                        }
                        if (barH > 0.5f) {
                            drawRoundRect(
                                color = if (isHighlighted) baseColor else baseColor.copy(alpha = 0.35f),
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                        if (idx == selectedIndex) {
                            drawCircle(
                                color = baseColor,
                                radius = 4.dp.toPx(),
                                center = Offset(left + barW / 2f, (top - 7.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    points.forEachIndexed { idx, pt ->
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx == selectedIndex) {
                                    if (pt.isWeekend) weekendColor else weekdayColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cumulative Spending vs Budget Pace line/area chart with clickable legend pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CumulativeSpendVsBudgetChart(
    points: List<CumulativeBudgetPoint>,
    trimZeroPaise: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) {
        mutableIntStateOf(points.indexOfLast { it.cumulativeSpentPaise > 0L }.coerceAtLeast(points.lastIndex))
    }
    val hasBudgetPace = remember(points) { points.any { it.targetPacePaise != null } }
    var showActual by remember { mutableStateOf(true) }
    var showPace by remember { mutableStateOf(hasBudgetPace) }

    val semantic = SpendWiseThemeExtras.colors
    val actualColor = MaterialTheme.colorScheme.primary
    val paceColor = semantic.warning
    val overColor = semantic.expense
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxVal = points.maxOfOrNull {
        maxOf(
            if (showActual) it.cumulativeSpentPaise else 0L,
            if (showPace) it.targetPacePaise ?: 0L else 0L
        )
    }?.coerceAtLeast(100L) ?: 100L

    val active = points.getOrNull(selectedIndex) ?: points.last()
    val paceVariance = active.targetPacePaise?.let { active.cumulativeSpentPaise - it }

    Column(modifier = modifier.fillMaxWidth()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChartLegendPill(
                color = actualColor,
                label = "Cumulative Spend",
                selected = showActual,
                onClick = {
                    if (showActual && (!hasBudgetPace || !showPace)) return@ChartLegendPill
                    showActual = !showActual
                },
                testTag = "pace_legend_actual"
            )
            if (hasBudgetPace) {
                ChartLegendPill(
                    color = paceColor,
                    label = "Budget Pace Target",
                    selected = showPace,
                    onClick = {
                        if (showPace && !showActual) return@ChartLegendPill
                        showPace = !showPace
                    },
                    testTag = "pace_legend_target"
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = active.fullLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (paceVariance != null) {
                        Text(
                            text = when {
                                paceVariance > 0L -> "${MoneyFormatter.formatInr(paceVariance, trimZeroPaise = trimZeroPaise)} ahead of pace"
                                paceVariance < 0L -> "${MoneyFormatter.formatInr(-paceVariance, trimZeroPaise = trimZeroPaise)} under pace"
                                else -> "Right on target pace"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (paceVariance > 0L) overColor else semantic.income,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (showActual) {
                        Text(
                            text = "Spent ${MoneyFormatter.formatInr(active.cumulativeSpentPaise, trimZeroPaise = trimZeroPaise)}",
                            style = SpendWiseTextStyles.AmountSmall,
                            color = if (paceVariance != null && paceVariance > 0L) overColor else actualColor
                        )
                    }
                    if (showPace && active.targetPacePaise != null) {
                        Text(
                            text = "Target ${MoneyFormatter.formatInr(active.targetPacePaise, trimZeroPaise = trimZeroPaise)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = paceColor
                        )
                    }
                }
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
                    .height(158.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(MoneyFormatter.formatCompactInr(maxVal), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(MoneyFormatter.formatCompactInr(maxVal / 2L), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("₹0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(158.dp)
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
                        .testTag("pace_line_canvas")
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

                    if (showPace && hasBudgetPace) {
                        val pacePath = Path()
                        var started = false
                        points.forEachIndexed { idx, pt ->
                            val target = pt.targetPacePaise ?: return@forEachIndexed
                            val x = if (points.size == 1) w / 2f else idx * stepX
                            val y = yFor(target)
                            if (!started) {
                                pacePath.moveTo(x, y)
                                started = true
                            } else {
                                pacePath.lineTo(x, y)
                            }
                        }
                        if (started) {
                            drawPath(
                                path = pacePath,
                                color = paceColor,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                )
                            )
                        }
                    }

                    if (showActual) {
                        val actualPath = Path()
                        val actualFill = Path()
                        points.forEachIndexed { idx, pt ->
                            val x = if (points.size == 1) w / 2f else idx * stepX
                            val y = yFor(pt.cumulativeSpentPaise)
                            if (idx == 0) {
                                actualPath.moveTo(x, y)
                                actualFill.moveTo(x, bottomY)
                                actualFill.lineTo(x, y)
                            } else {
                                actualPath.lineTo(x, y)
                                actualFill.lineTo(x, y)
                            }
                            if (idx == points.lastIndex) {
                                actualFill.lineTo(x, bottomY)
                                actualFill.close()
                            }
                        }
                        drawPath(
                            path = actualFill,
                            brush = Brush.verticalGradient(
                                colors = listOf(actualColor.copy(alpha = 0.22f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = actualPath,
                            color = actualColor,
                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    if (selectedIndex in points.indices) {
                        val sx = if (points.size == 1) w / 2f else selectedIndex * stepX
                        drawLine(
                            color = gridColor,
                            start = Offset(sx, topPad),
                            end = Offset(sx, bottomY),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        val sel = points[selectedIndex]
                        if (showPace && sel.targetPacePaise != null) {
                            drawCircle(color = paceColor, radius = 4.dp.toPx(), center = Offset(sx, yFor(sel.targetPacePaise)))
                        }
                        if (showActual) {
                            val dotColor = if (sel.targetPacePaise != null && sel.cumulativeSpentPaise > sel.targetPacePaise) overColor else actualColor
                            drawCircle(color = dotColor, radius = 5.dp.toPx(), center = Offset(sx, yFor(sel.cumulativeSpentPaise)))
                        }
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
