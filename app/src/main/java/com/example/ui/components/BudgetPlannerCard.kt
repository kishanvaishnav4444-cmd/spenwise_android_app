package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.analytics.AnalyticsCalculator
import com.example.domain.analytics.AnalyticsSnapshot
import com.example.domain.analytics.BudgetForecast
import com.example.domain.analytics.PaymentMethodSpendSummary
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PeriodType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import kotlin.math.abs

private enum class PlannerInputMode(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

@Composable
fun MonthlyBudgetPlannerCard(
    periodType: PeriodType,
    snapshot: AnalyticsSnapshot,
    forecast: BudgetForecast,
    trimZeroPaise: Boolean,
    onApplyMonthlyBudget: (year: Int, month: Int, limitPaise: Long) -> Unit,
    onOpenBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    val monthLabel = DateUtils.formatMonthYear(forecast.referenceMonth)
    val shortMonth = DateUtils.formatShortMonth(forecast.referenceMonth.monthValue)

    var inputMode by remember(periodType) {
        mutableStateOf(
            when (periodType) {
                PeriodType.WEEK -> PlannerInputMode.WEEKLY
                PeriodType.YEAR -> PlannerInputMode.MONTHLY
                PeriodType.MONTH, PeriodType.CUSTOM -> PlannerInputMode.DAILY
            }
        )
    }

    val baselinePaise = remember(inputMode, periodType, snapshot, forecast) {
        when (inputMode) {
            PlannerInputMode.DAILY -> forecast.dailyUsagePaise
            PlannerInputMode.WEEKLY -> if (periodType == PeriodType.WEEK && snapshot.projectedWeekSpendPaise > 0L) {
                snapshot.projectedWeekSpendPaise
            } else {
                forecast.estimatedWeeklyNeedPaise
            }
            PlannerInputMode.MONTHLY -> if (periodType == PeriodType.YEAR && snapshot.activeMonthAverageSpendPaise > 0L) {
                snapshot.activeMonthAverageSpendPaise
            } else {
                forecast.estimatedMonthlyNeedPaise
            }
        }
    }

    val initialInput = remember(inputMode, forecast.referenceMonth, baselinePaise) {
        if (baselinePaise > 0L) {
            MoneyFormatter.paiseToPlainDecimal(baselinePaise).removeSuffix(".00")
        } else {
            ""
        }
    }
    var usageInput by remember(inputMode, forecast.referenceMonth, baselinePaise) {
        mutableStateOf(initialInput)
    }

    val activeInputPaise = remember(usageInput) {
        MoneyFormatter.parseRupeeInputToPaise(usageInput) ?: 0L
    }
    val estimate = remember(inputMode, activeInputPaise, forecast.referenceMonth) {
        when (inputMode) {
            PlannerInputMode.DAILY ->
                AnalyticsCalculator.estimateBudgetFromDailyUsage(activeInputPaise, forecast.referenceMonth)
            PlannerInputMode.WEEKLY ->
                AnalyticsCalculator.estimateBudgetFromWeeklyUsage(activeInputPaise, forecast.referenceMonth)
            PlannerInputMode.MONTHLY ->
                AnalyticsCalculator.estimateBudgetFromMonthlyUsage(activeInputPaise, forecast.referenceMonth)
        }
    }
    val isMatchingActual = baselinePaise > 0L && activeInputPaise == baselinePaise

    val cardTitle = when (inputMode) {
        PlannerInputMode.DAILY -> "Monthly Budget Planner"
        PlannerInputMode.WEEKLY -> "Weekly Budget Planner"
        PlannerInputMode.MONTHLY -> "Yearly & Monthly Planner"
    }
    val cardSubtitle = when (inputMode) {
        PlannerInputMode.DAILY -> "Estimate budget for $monthLabel (${forecast.daysInMonth} days)"
        PlannerInputMode.WEEKLY -> "Estimate weekly & monthly needs (${forecast.daysInMonth}-day $shortMonth)"
        PlannerInputMode.MONTHLY -> "Estimate annual (${forecast.daysInYear}d) & monthly budget"
    }
    val badgeText = when (inputMode) {
        PlannerInputMode.MONTHLY -> "${forecast.referenceMonth.year} · ${forecast.daysInYear}d"
        else -> "$shortMonth · ${forecast.daysInMonth}d"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_budget_planner_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.iconAccent.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = cardTitle,
                            tint = semantic.iconAccent,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = cardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = cardSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Mode selector synced to Analytics tab (user can also override anytime)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlannerInputMode.entries.forEach { mode ->
                    FilterChip(
                        selected = inputMode == mode,
                        onClick = { inputMode = mode },
                        label = {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("planner_mode_${mode.name.lowercase()}")
                    )
                }
            }

            // Dynamic usage input
            val (fieldLabel, fieldPlaceholder, fieldSuffix, unitLabel) = when (inputMode) {
                PlannerInputMode.DAILY -> listOf("Expected Daily Usage (₹ / day)", "e.g. 250", "/day", "/day")
                PlannerInputMode.WEEKLY -> listOf("Expected Weekly Usage (₹ / week)", "e.g. 2500", "/week", "/week")
                PlannerInputMode.MONTHLY -> listOf("Expected Monthly Usage (₹ / month)", "e.g. 15000", "/month", "/month")
            }

            OutlinedTextField(
                value = usageInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1 && filtered.length <= 12) {
                        usageInput = filtered
                    }
                },
                label = { Text(fieldLabel) },
                placeholder = { Text(fieldPlaceholder) },
                prefix = { Text("₹ ") },
                suffix = { Text(fieldSuffix) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = {
                    val hint = when {
                        isMatchingActual ->
                            "Pre-filled from your actual ${inputMode.label.lowercase()} pace (${MoneyFormatter.formatInr(baselinePaise, trimZeroPaise = trimZeroPaise)}$unitLabel)"
                        baselinePaise > 0L ->
                            "Custom estimate · Your actual ${inputMode.label.lowercase()} pace is ${MoneyFormatter.formatInr(baselinePaise, trimZeroPaise = trimZeroPaise)}$unitLabel"
                        else ->
                            "Enter any ${inputMode.label.lowercase()} spend to calculate the budget you need"
                    }
                    Text(hint, style = MaterialTheme.typography.bodySmall)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_usage_input")
            )

            // Quick preset chips adapted to mode
            val presets = when (inputMode) {
                PlannerInputMode.DAILY -> listOf(100L, 250L, 500L, 1000L)
                PlannerInputMode.WEEKLY -> listOf(1000L, 2500L, 5000L, 10000L)
                PlannerInputMode.MONTHLY -> listOf(5000L, 10000L, 20000L, 50000L)
            }
            val presetSuffix = when (inputMode) {
                PlannerInputMode.DAILY -> "/d"
                PlannerInputMode.WEEKLY -> "/wk"
                PlannerInputMode.MONTHLY -> "/mo"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (baselinePaise > 0L) {
                    val actualPlain = MoneyFormatter.paiseToPlainDecimal(baselinePaise).removeSuffix(".00")
                    FilterChip(
                        selected = isMatchingActual,
                        onClick = { usageInput = actualPlain },
                        label = {
                            Text(
                                "Actual (${MoneyFormatter.formatInr(baselinePaise, trimZeroPaise = true)})",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("planner_chip_actual")
                    )
                }
                presets.forEach { rupees ->
                    val paise = rupees * 100L
                    FilterChip(
                        selected = activeInputPaise == paise && !isMatchingActual,
                        onClick = { usageInput = rupees.toString() },
                        label = {
                            Text(
                                "${MoneyFormatter.formatInr(paise, trimZeroPaise = true)}$presetSuffix",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("planner_chip_$rupees")
                    )
                }
            }

            // Primary calculated result banner adapted to selected planner mode
            val (bannerTitle, bannerValue, bannerFormula) = when (inputMode) {
                PlannerInputMode.DAILY -> Triple(
                    "Monthly Budget Needed ($monthLabel)",
                    MoneyFormatter.formatInr(estimate.monthlyBudgetNeededPaise, trimZeroPaise = trimZeroPaise),
                    "${MoneyFormatter.formatInr(estimate.dailyUsagePaise, trimZeroPaise = trimZeroPaise)}/day × ${estimate.daysInMonth} days"
                )
                PlannerInputMode.WEEKLY -> Triple(
                    "Monthly Need for $monthLabel (${estimate.daysInMonth} days)",
                    MoneyFormatter.formatInr(estimate.monthlyBudgetNeededPaise, trimZeroPaise = trimZeroPaise),
                    "${MoneyFormatter.formatInr(estimate.weeklyNeedPaise, trimZeroPaise = trimZeroPaise)}/week (~${MoneyFormatter.formatInr(estimate.dailyUsagePaise, trimZeroPaise = true)}/day × ${estimate.daysInMonth}d)"
                )
                PlannerInputMode.MONTHLY -> Triple(
                    "Yearly Budget Needed (${forecast.referenceMonth.year} · ${estimate.daysInYear}d)",
                    MoneyFormatter.formatInr(estimate.yearlyNeedPaise, trimZeroPaise = trimZeroPaise),
                    "${MoneyFormatter.formatInr(estimate.monthlyBudgetNeededPaise, trimZeroPaise = trimZeroPaise)}/month × 12 months"
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = bannerTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = bannerValue,
                        style = SpendWiseTextStyles.AmountHero.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("planner_monthly_need_value")
                    )
                    Text(
                        text = bannerFormula,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            // Secondary forecasts adapted to mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (inputMode) {
                    PlannerInputMode.DAILY -> {
                        PlannerMiniStat(
                            label = "+15% Buffer",
                            value = MoneyFormatter.formatInr(estimate.recommendedBudgetPaise, trimZeroPaise = true),
                            modifier = Modifier.weight(1f)
                        )
                        PlannerMiniStat(
                            label = "Weekly (7d)",
                            value = MoneyFormatter.formatInr(estimate.weeklyNeedPaise, trimZeroPaise = true),
                            modifier = Modifier.weight(1f)
                        )
                        PlannerMiniStat(
                            label = "Yearly (${estimate.daysInYear}d)",
                            value = MoneyFormatter.formatCompactInr(estimate.yearlyNeedPaise),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PlannerInputMode.WEEKLY -> {
                        PlannerMiniStat(
                            label = "Daily Equiv",
                            value = MoneyFormatter.formatInr(estimate.dailyUsagePaise, trimZeroPaise = true),
                            modifier = Modifier.weight(1f)
                        )
                        PlannerMiniStat(
                            label = "+15% Monthly",
                            value = MoneyFormatter.formatInr(estimate.recommendedBudgetPaise, trimZeroPaise = true),
                            modifier = Modifier.weight(1f)
                        )
                        PlannerMiniStat(
                            label = "Yearly (${estimate.daysInYear}d)",
                            value = MoneyFormatter.formatCompactInr(estimate.yearlyNeedPaise),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    PlannerInputMode.MONTHLY -> {
                        PlannerMiniStat(
                            label = "Monthly Base",
                            value = MoneyFormatter.formatInr(estimate.monthlyBudgetNeededPaise, trimZeroPaise = true),
                            modifier = Modifier.weight(1f)
                        )
                        PlannerMiniStat(
                            label = "+15% Monthly",
                            value = MoneyFormatter.formatInr(estimate.recommendedBudgetPaise, trimZeroPaise = true),
                            modifier = Modifier.weight(1f)
                        )
                        PlannerMiniStat(
                            label = "Daily (${estimate.daysInMonth}d)",
                            value = MoneyFormatter.formatInr(estimate.dailyUsagePaise, trimZeroPaise = true),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Comparison against currently set Monthly Budget + No-Spend Days Note
            if (forecast.currentMonthlyBudgetPaise != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val liveDailyPaise = estimate.dailyUsagePaise
                val liveGapPaise = forecast.currentMonthEffectiveBudgetPaise - estimate.monthlyBudgetNeededPaise
                val liveRunwayDays = when {
                    forecast.currentMonthRemainingPaise <= 0L -> 0
                    liveDailyPaise > 0L -> (forecast.currentMonthRemainingPaise / liveDailyPaise).toInt()
                    else -> null
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Safe Daily Limit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = forecast.safeDailyLimitPaise?.let {
                                    "${MoneyFormatter.formatInr(it, trimZeroPaise = true)}/day"
                                } ?: "—",
                                style = SpendWiseTextStyles.AmountRow,
                                color = if ((forecast.safeDailyLimitPaise ?: 0L) > 0L) {
                                    semantic.income
                                } else {
                                    semantic.expense
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (forecast.daysRemainingInMonth > 0) {
                                    "For ${forecast.daysRemainingInMonth} remaining day${if (forecast.daysRemainingInMonth == 1) "" else "s"}"
                                } else {
                                    "Month completed"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Vs $shortMonth Budget",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val (gapHeadline, gapColor, gapSub) = when {
                                liveDailyPaise <= 0L -> Triple(
                                    MoneyFormatter.formatInr(forecast.currentMonthRemainingPaise, trimZeroPaise = true),
                                    MaterialTheme.colorScheme.onSurface,
                                    "Remaining in $shortMonth"
                                )
                                liveGapPaise >= 0L -> Triple(
                                    "+${MoneyFormatter.formatInr(liveGapPaise, trimZeroPaise = true)} buffer",
                                    semantic.income,
                                    "Fits ${MoneyFormatter.formatInr(forecast.currentMonthEffectiveBudgetPaise, trimZeroPaise = true)}"
                                )
                                else -> Triple(
                                    "Short ${MoneyFormatter.formatInr(abs(liveGapPaise), trimZeroPaise = true)}",
                                    semantic.expense,
                                    "Over ${MoneyFormatter.formatInr(forecast.currentMonthEffectiveBudgetPaise, trimZeroPaise = true)}"
                                )
                            }
                            Text(
                                text = gapHeadline,
                                style = SpendWiseTextStyles.AmountRow,
                                color = gapColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = gapSub,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Dedicated No-Spend Days Note (computed live from remaining budget, daily pace & actual remaining days in month)
                if (forecast.daysRemainingInMonth > 0) {
                    val liveNoSpendPlan = remember(
                        forecast.currentMonthRemainingPaise,
                        liveDailyPaise,
                        forecast.daysRemainingInMonth
                    ) {
                        AnalyticsCalculator.calculateNoSpendDaysNeeded(
                            remainingBudgetPaise = forecast.currentMonthRemainingPaise,
                            dailySpendPaise = liveDailyPaise,
                            remainingDaysInMonth = forecast.daysRemainingInMonth
                        )
                    }
                    val dailyStr = MoneyFormatter.formatInr(liveDailyPaise, trimZeroPaise = true)
                    val safeDailyStr = MoneyFormatter.formatInr(liveNoSpendPlan.safeDailyLimitPaise, trimZeroPaise = true)
                    val budgetStr = MoneyFormatter.formatInr(forecast.currentMonthEffectiveBudgetPaise, trimZeroPaise = true)
                    val remStr = MoneyFormatter.formatInr(forecast.currentMonthRemainingPaise.coerceAtLeast(0L), trimZeroPaise = true)

                    val (noteToneColor, noteBgColor, noteIcon, noteHeadline, noteBody) = when {
                        liveNoSpendPlan.isBudgetExhausted -> NoSpendNoteStyle(
                            accent = semantic.expense,
                            bg = semantic.expense.copy(alpha = 0.11f),
                            icon = Icons.Rounded.EventBusy,
                            headline = "No-Spend Days Needed: All ${liveNoSpendPlan.remainingDaysInMonth} remaining day${if (liveNoSpendPlan.remainingDaysInMonth == 1) "" else "s"}",
                            body = "Your $shortMonth budget ($budgetStr) is exhausted. Avoid any new spending for the rest of $shortMonth or increase your monthly budget."
                        )
                        liveNoSpendPlan.noSpendDaysNeeded > 0 -> NoSpendNoteStyle(
                            accent = semantic.warning,
                            bg = semantic.warning.copy(alpha = 0.13f),
                            icon = Icons.Rounded.EventBusy,
                            headline = "No-Spend Days Needed: ${liveNoSpendPlan.noSpendDaysNeeded} of ${liveNoSpendPlan.remainingDaysInMonth} remaining day${if (liveNoSpendPlan.remainingDaysInMonth == 1) "" else "s"}",
                            body = "At $dailyStr/day, you can afford ${liveNoSpendPlan.affordableSpendDays} spending day${if (liveNoSpendPlan.affordableSpendDays == 1) "" else "s"}. Take ${liveNoSpendPlan.noSpendDaysNeeded} no-spend day${if (liveNoSpendPlan.noSpendDaysNeeded == 1) "" else "s"} (₹0 expense) or keep daily spend ≤ $safeDailyStr/day to stay within your $budgetStr $shortMonth budget."
                        )
                        else -> NoSpendNoteStyle(
                            accent = semantic.income,
                            bg = semantic.income.copy(alpha = 0.10f),
                            icon = Icons.Rounded.CheckCircle,
                            headline = "No-Spend Days Needed: 0 days",
                            body = if (liveDailyPaise > 0L) {
                                "At $dailyStr/day, your remaining $remStr covers all ${liveNoSpendPlan.remainingDaysInMonth} remaining days in $shortMonth (safe limit $safeDailyStr/day)."
                            } else {
                                "Your remaining $remStr gives you a safe limit of $safeDailyStr/day across the ${liveNoSpendPlan.remainingDaysInMonth} remaining days in $shortMonth."
                            }
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("planner_no_spend_days_note"),
                        shape = RoundedCornerShape(14.dp),
                        color = noteBgColor,
                        border = BorderStroke(1.dp, noteToneColor.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = noteIcon,
                                contentDescription = "No-spend days note",
                                tint = noteToneColor,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = noteHeadline,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = noteBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }

                if (forecast.isCurrentMonth && liveRunwayDays != null) {
                    val coversMonth = liveRunwayDays >= forecast.daysRemainingInMonth
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (coversMonth) {
                            semantic.income.copy(alpha = 0.08f)
                        } else {
                            semantic.warning.copy(alpha = 0.10f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (coversMonth) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (coversMonth) semantic.income else semantic.warning,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (coversMonth) {
                                    "Budget runway: ~$liveRunwayDays day${if (liveRunwayDays == 1) "" else "s"} at this pace (covers ${forecast.daysRemainingInMonth} remaining days)."
                                } else {
                                    "Budget runway: ~$liveRunwayDays day${if (liveRunwayDays == 1) "" else "s"} at this pace, with ${forecast.daysRemainingInMonth} days left in $shortMonth."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Action buttons to directly apply calculated Monthly Budget
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (estimate.monthlyBudgetNeededPaise > 0L) {
                            onApplyMonthlyBudget(
                                forecast.referenceMonth.year,
                                forecast.referenceMonth.monthValue,
                                estimate.monthlyBudgetNeededPaise
                            )
                        }
                    },
                    enabled = estimate.monthlyBudgetNeededPaise > 0L,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("planner_apply_exact_button")
                ) {
                    Text(
                        text = if (estimate.monthlyBudgetNeededPaise > 0L) {
                            "Set $shortMonth ${MoneyFormatter.formatInr(estimate.monthlyBudgetNeededPaise, trimZeroPaise = true)}"
                        } else {
                            "Set Monthly Budget"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (estimate.recommendedBudgetPaise > 0L && estimate.recommendedBudgetPaise != estimate.monthlyBudgetNeededPaise) {
                    OutlinedButton(
                        onClick = {
                            onApplyMonthlyBudget(
                                forecast.referenceMonth.year,
                                forecast.referenceMonth.monthValue,
                                estimate.recommendedBudgetPaise
                            )
                        },
                        modifier = Modifier.testTag("planner_apply_buffer_button")
                    ) {
                        Text(
                            text = "Use +15%",
                            maxLines = 1
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenBudgets,
                        modifier = Modifier.testTag("planner_open_budgets_button")
                    ) {
                        Text("Budgets")
                    }
                }
            }
        }
    }
}

private data class NoSpendNoteStyle(
    val accent: androidx.compose.ui.graphics.Color,
    val bg: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val headline: String,
    val body: String
)

@Composable
private fun PlannerMiniStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = SpendWiseTextStyles.AmountSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PaymentMethodBreakdownCard(
    items: List<PaymentMethodSpendSummary>,
    trimZeroPaise: Boolean,
    onMethodClick: (PaymentMethodSpendSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val semantic = SpendWiseThemeExtras.colors

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("payment_method_breakdown_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "Spending by Payment Method",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tap any payment method to view its transactions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items.forEach { item ->
                val icon = when (item.paymentMethod) {
                    PaymentMethod.CASH -> Icons.Rounded.Payments
                    PaymentMethod.CREDIT_CARD, PaymentMethod.DEBIT_CARD -> Icons.Rounded.CreditCard
                    else -> Icons.Rounded.AccountBalanceWallet
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onMethodClick(item) }
                        .testTag("payment_method_row_${item.paymentMethod.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(semantic.iconAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = item.paymentMethod.label,
                                    tint = semantic.iconAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.paymentMethod.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.transactionCount} expense${if (item.transactionCount == 1) "" else "s"} · ${AnalyticsCalculator.roundPercentOneDecimal(item.percentage)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = MoneyFormatter.formatInr(item.totalPaise, trimZeroPaise = trimZeroPaise),
                                style = SpendWiseTextStyles.AmountSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "View ${item.paymentMethod.label} transactions",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (item.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
