package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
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
import com.example.domain.analytics.BudgetForecast
import com.example.domain.analytics.PaymentMethodSpendSummary
import com.example.domain.model.PaymentMethod
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import kotlin.math.abs

@Composable
fun MonthlyBudgetPlannerCard(
    forecast: BudgetForecast,
    trimZeroPaise: Boolean,
    onApplyMonthlyBudget: (year: Int, month: Int, limitPaise: Long) -> Unit,
    onOpenBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    val monthLabel = DateUtils.formatMonthYear(forecast.referenceMonth)
    val shortMonth = DateUtils.formatShortMonth(forecast.referenceMonth.monthValue)

    val initialInput = remember(forecast.referenceMonth, forecast.dailyUsagePaise) {
        if (forecast.dailyUsagePaise > 0L) {
            MoneyFormatter.paiseToPlainDecimal(forecast.dailyUsagePaise).removeSuffix(".00")
        } else {
            ""
        }
    }
    var dailyInput by remember(forecast.referenceMonth, forecast.dailyUsagePaise) {
        mutableStateOf(initialInput)
    }

    val activeDailyPaise = remember(dailyInput) {
        MoneyFormatter.parseRupeeInputToPaise(dailyInput) ?: 0L
    }
    val estimate = remember(activeDailyPaise, forecast.referenceMonth) {
        AnalyticsCalculator.estimateBudgetFromDailyUsage(activeDailyPaise, forecast.referenceMonth)
    }
    val isMatchingActual = forecast.dailyUsagePaise > 0L && activeDailyPaise == forecast.dailyUsagePaise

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
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = "Monthly budget planner",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Monthly Budget Planner",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Estimate monthly budget from daily usage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "$shortMonth · ${forecast.daysInMonth}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Daily usage input
            OutlinedTextField(
                value = dailyInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1 && filtered.length <= 12) {
                        dailyInput = filtered
                    }
                },
                label = { Text("Expected Daily Usage (₹ / day)") },
                placeholder = { Text("e.g. 250") },
                prefix = { Text("₹ ") },
                suffix = { Text("/day") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = {
                    val hint = when {
                        isMatchingActual ->
                            "Pre-filled from your actual daily average (${MoneyFormatter.formatInr(forecast.dailyUsagePaise, trimZeroPaise = trimZeroPaise)}/day)"
                        forecast.dailyUsagePaise > 0L ->
                            "Custom estimate · Your actual daily average is ${MoneyFormatter.formatInr(forecast.dailyUsagePaise, trimZeroPaise = trimZeroPaise)}/day"
                        else ->
                            "Enter any daily spend to calculate how much monthly budget you need"
                    }
                    Text(hint, style = MaterialTheme.typography.bodySmall)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_usage_input")
            )

            // Quick preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (forecast.dailyUsagePaise > 0L) {
                    val actualPlain = MoneyFormatter.paiseToPlainDecimal(forecast.dailyUsagePaise).removeSuffix(".00")
                    FilterChip(
                        selected = isMatchingActual,
                        onClick = { dailyInput = actualPlain },
                        label = {
                            Text(
                                "Actual (${MoneyFormatter.formatInr(forecast.dailyUsagePaise, trimZeroPaise = true)})",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("planner_chip_actual")
                    )
                }
                listOf(100L, 250L, 500L, 1000L).forEach { rupees ->
                    val paise = rupees * 100L
                    FilterChip(
                        selected = activeDailyPaise == paise && !isMatchingActual,
                        onClick = { dailyInput = rupees.toString() },
                        label = {
                            Text(
                                "${MoneyFormatter.formatInr(paise, trimZeroPaise = true)}/d",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.testTag("planner_chip_$rupees")
                    )
                }
            }

            // Primary calculated result banner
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
                        text = "Monthly Budget Needed ($monthLabel)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = MoneyFormatter.formatInr(estimate.monthlyBudgetNeededPaise, trimZeroPaise = trimZeroPaise),
                        style = SpendWiseTextStyles.AmountHero.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("planner_monthly_need_value")
                    )
                    Text(
                        text = "${MoneyFormatter.formatInr(activeDailyPaise, trimZeroPaise = trimZeroPaise)}/day × ${estimate.daysInMonth} days",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            // Secondary forecasts: +15% buffer, Weekly, Yearly
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlannerMiniStat(
                    label = "+15% Buffer",
                    value = MoneyFormatter.formatInr(estimate.recommendedBudgetPaise, trimZeroPaise = true),
                    modifier = Modifier.weight(1f)
                )
                PlannerMiniStat(
                    label = "Weekly Need",
                    value = MoneyFormatter.formatInr(estimate.weeklyNeedPaise, trimZeroPaise = true),
                    modifier = Modifier.weight(1f)
                )
                PlannerMiniStat(
                    label = "Yearly Need",
                    value = MoneyFormatter.formatCompactInr(estimate.yearlyNeedPaise),
                    modifier = Modifier.weight(1f)
                )
            }

            // Comparison against currently set Monthly Budget
            if (forecast.currentMonthlyBudgetPaise != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val liveGapPaise = forecast.currentMonthEffectiveBudgetPaise - estimate.monthlyBudgetNeededPaise
                val liveRunwayDays = when {
                    forecast.currentMonthRemainingPaise <= 0L -> 0
                    activeDailyPaise > 0L -> (forecast.currentMonthRemainingPaise / activeDailyPaise).toInt()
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
                                text = "Vs Current Budget",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val (gapHeadline, gapColor, gapSub) = when {
                                activeDailyPaise <= 0L -> Triple(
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

                if (forecast.isCurrentMonth && liveRunwayDays != null) {
                    val coversMonth = liveRunwayDays >= forecast.daysRemainingInMonth
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = if (coversMonth) {
                            semantic.income.copy(alpha = 0.10f)
                        } else {
                            semantic.warning.copy(alpha = 0.14f)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (coversMonth) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = if (coversMonth) semantic.income else semantic.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (coversMonth) {
                                    "Remaining budget lasts ~$liveRunwayDays day${if (liveRunwayDays == 1) "" else "s"} at this pace (covers the remaining ${forecast.daysRemainingInMonth} days)."
                                } else {
                                    "Remaining budget lasts ~$liveRunwayDays day${if (liveRunwayDays == 1) "" else "s"} at this pace, with ${forecast.daysRemainingInMonth} days left in $shortMonth."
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
                            "Set ${MoneyFormatter.formatInr(estimate.monthlyBudgetNeededPaise, trimZeroPaise = true)}"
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
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "Spending by Payment Method",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Share of expenses across UPI, Cash, Cards, and Bank",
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = item.paymentMethod.label,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.paymentMethod.label,
                                style = MaterialTheme.typography.bodyMedium,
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
