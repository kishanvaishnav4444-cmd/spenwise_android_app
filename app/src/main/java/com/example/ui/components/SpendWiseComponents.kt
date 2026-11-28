package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.domain.model.DateFormatOption
import com.example.domain.model.PeriodType
import com.example.domain.model.TransactionType
import com.example.domain.util.CategoryIcons
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.example.ui.theme.SpendWiseTextStyles
import com.example.ui.theme.SpendWiseThemeExtras
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Branded SpendWise logo with crisp rounded borders & dynamic palette-reactive gradient background.
 */
@Composable
fun SpendWiseLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    cornerRadius: Dp = 24.dp,
    borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
    borderWidth: Dp = 2.dp,
    shadowElevation: Dp = 6.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val badgeGradient = Brush.linearGradient(
        colors = listOf(
            semantic.heroGradientStart,
            semantic.heroGradientMid,
            semantic.heroGradientEnd
        )
    )
    val emblemLight = Color(0xFFFFF6DE)
    val emblemGold = Color(0xFFF3D08A)

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = shadowElevation,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(badgeGradient),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val strokeW = w * 0.068f
                val emblemBrush = Brush.linearGradient(
                    colors = listOf(emblemLight, emblemGold),
                    start = Offset(w * 0.15f, h * 0.15f),
                    end = Offset(w * 0.85f, h * 0.85f)
                )

                // Subtle soft radial highlight in top-left
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = w * 0.48f,
                    center = Offset(w * 0.25f, h * 0.22f)
                )

                // Rounded wallet silhouette
                val walletLeft = w * 0.18f
                val walletTop = h * 0.30f
                val walletW = w * 0.60f
                val walletH = h * 0.50f
                drawRoundRect(
                    brush = emblemBrush,
                    topLeft = Offset(walletLeft, walletTop),
                    size = Size(walletW, walletH),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Wallet clasp pill on right side
                val claspLeft = walletLeft + walletW * 0.64f
                val claspTop = walletTop + walletH * 0.36f
                drawRoundRect(
                    color = semantic.heroGradientMid,
                    topLeft = Offset(claspLeft, claspTop),
                    size = Size(w * 0.24f, walletH * 0.30f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawRoundRect(
                    brush = emblemBrush,
                    topLeft = Offset(claspLeft, claspTop),
                    size = Size(w * 0.24f, walletH * 0.30f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Rising financial trend arrow cutting cleanly up-right
                val arrowPath = Path().apply {
                    moveTo(w * 0.26f, h * 0.72f)
                    lineTo(w * 0.45f, h * 0.52f)
                    lineTo(w * 0.54f, h * 0.60f)
                    lineTo(w * 0.79f, h * 0.24f)
                }
                drawPath(
                    path = arrowPath,
                    brush = emblemBrush,
                    style = Stroke(width = strokeW * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Arrow head
                val headPath = Path().apply {
                    moveTo(w * 0.66f, h * 0.23f)
                    lineTo(w * 0.80f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.37f)
                }
                drawPath(
                    path = headPath,
                    brush = emblemBrush,
                    style = Stroke(width = strokeW * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Crisp INR rupee accent at top-left inside the badge
            Text(
                text = "₹",
                color = emblemLight,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.24f).sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = size * 0.21f, top = size * 0.13f)
            )
        }
    }
}

@Composable
fun CategoryBadge(
    iconKey: String,
    colorArgb: Long,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp
) {
    val tint = Color(colorArgb.toInt())
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = CategoryIcons.iconFor(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PeriodSwitcherBar(
    selectedType: PeriodType,
    periodLabel: String,
    onTypeSelected: (PeriodType) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onResetToday: () -> Unit,
    onOpenCustomRange: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val types = if (onOpenCustomRange != null) {
        PeriodType.entries
    } else {
        listOf(PeriodType.WEEK, PeriodType.MONTH, PeriodType.YEAR)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("period_type_switcher")
        ) {
            types.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = selectedType == type,
                    onClick = {
                        if (type == PeriodType.CUSTOM && onOpenCustomRange != null) {
                            onOpenCustomRange()
                        } else {
                            onTypeSelected(type)
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = types.size),
                    modifier = Modifier.testTag("period_tab_${type.name.lowercase()}")
                ) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.testTag("period_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous period",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (selectedType == PeriodType.CUSTOM && onOpenCustomRange != null) {
                                onOpenCustomRange()
                            } else {
                                onResetToday()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("period_label_text"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectedType == PeriodType.CUSTOM) {
                        Icon(
                            imageVector = Icons.Rounded.EditCalendar,
                            contentDescription = "Edit custom range",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("period_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next period",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomDateRangeDialog(
    initialStartDate: LocalDate,
    initialEndDate: LocalDate,
    dateFormat: DateFormatOption,
    onDismiss: () -> Unit,
    onApply: (LocalDate, LocalDate) -> Unit
) {
    val today = remember { LocalDate.now() }
    var startDate by remember { mutableStateOf(initialStartDate) }
    var endDate by remember { mutableStateOf(initialEndDate) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    val rangeError = ValidationUtils.validateDateRange(startDate, endDate)

    // Indian Financial Year: April 1 to March 31
    val fyStartYear = if (today.monthValue >= 4) today.year else today.year - 1
    val fyStart = LocalDate.of(fyStartYear, 4, 1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Date Range") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Quick presets",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(
                        "Last 7 days" to (today.minusDays(6) to today),
                        "Last 30 days" to (today.minusDays(29) to today),
                        "Last 90 days" to (today.minusDays(89) to today),
                        "This FY" to (fyStart to today)
                    )
                    presets.forEach { (label, pair) ->
                        val isSelected = startDate == pair.first && endDate == pair.second
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                startDate = pair.first
                                endDate = pair.second
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Custom dates",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingStart = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_range_from_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("From", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateUtils.formatLocalDate(startDate, dateFormat), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = { pickingEnd = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_range_to_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("To", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateUtils.formatLocalDate(endDate, dateFormat), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (rangeError != null) {
                    Text(
                        text = rangeError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = rangeError == null,
                onClick = { onApply(startDate, endDate) },
                modifier = Modifier.testTag("custom_range_apply_button")
            ) {
                Text("Apply Range")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (pickingStart) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        startDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingStart = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingStart = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickingEnd) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        endDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingEnd = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun TransactionRowItem(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    dateFormat: DateFormatOption,
    showDate: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = SpendWiseThemeExtras.colors
    val isIncome = transaction.type == TransactionType.INCOME
    val amountColor = if (isIncome) semantic.income else MaterialTheme.colorScheme.onSurface
    val amountText = if (isIncome) {
        MoneyFormatter.formatInr(transaction.amountPaise, showPlusSign = true)
    } else {
        "-${MoneyFormatter.formatInr(transaction.amountPaise)}"
    }

    val title = transaction.description.ifBlank { category?.name ?: transaction.type.label }
    val subtitleParts = buildList {
        add(category?.name ?: "Uncategorized")
        add(transaction.paymentMethod.label)
        if (showDate) {
            add(DateUtils.formatDate(transaction.timestampMillis, dateFormat))
        } else {
            add(DateUtils.formatTime(transaction.timestampMillis))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(
            iconKey = category?.iconKey ?: "category",
            colorArgb = category?.colorArgb ?: 0xFF64748B
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleParts.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = amountText,
            style = SpendWiseTextStyles.AmountRow,
            color = amountColor,
            maxLines = 1
        )
    }
}

@Composable
fun EmptyLedgerCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showIllustration: Boolean = true,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_ledger_1795851536145),
                    contentDescription = "Empty ledger illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 180.dp, height = 132.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_state_cta_button")
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ColorDot(color: Color, size: Dp = 10.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}
