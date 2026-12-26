package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CutCornerShape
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
import com.example.domain.model.IconPackOption
import com.example.domain.model.PeriodType
import com.example.domain.model.TransactionType
import com.example.domain.util.CategoryIcons
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyFormatter
import com.example.domain.util.ValidationUtils
import com.example.ui.theme.LocalIconPack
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
    borderColor: Color = Color.White.copy(alpha = 0.28f),
    borderWidth: Dp = 1.5.dp,
    shadowElevation: Dp = 4.dp
) {
    val semantic = SpendWiseThemeExtras.colors
    val badgeGradient = Brush.linearGradient(
        colors = listOf(
            semantic.heroGradientStart,
            semantic.heroGradientMid,
            semantic.heroGradientEnd
        )
    )
    val emblemLight = Color(0xFFFFFFFF)
    val emblemGold = Color(0xFFF6DCA0)

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = shadowElevation,
        color = semantic.heroGradientStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(badgeGradient),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val emblemBrush = Brush.linearGradient(
                    colors = listOf(emblemLight, emblemGold),
                    start = Offset(w * 0.2f, h * 0.2f),
                    end = Offset(w * 0.8f, h * 0.85f)
                )

                // Soft top-left specular highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.13f),
                    radius = w * 0.46f,
                    center = Offset(w * 0.24f, h * 0.18f)
                )

                // Subtle inner coin ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.24f),
                    radius = w * 0.365f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = Stroke(width = (w * 0.036f).coerceAtLeast(1.5f))
                )

                // Bold, geometrically balanced Indian Rupee (₹) monogram
                val strokeW = (w * 0.082f).coerceAtLeast(2.2f)
                val strokeStyle = Stroke(
                    width = strokeW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                // Top horizontal bar
                drawLine(
                    brush = emblemBrush,
                    start = Offset(w * 0.34f, h * 0.30f),
                    end = Offset(w * 0.66f, h * 0.30f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // Middle horizontal bar
                drawLine(
                    brush = emblemBrush,
                    start = Offset(w * 0.34f, h * 0.43f),
                    end = Offset(w * 0.64f, h * 0.43f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // Smooth rupee curve + crisp diagonal leg
                val rupeeBody = Path().apply {
                    moveTo(w * 0.44f, h * 0.30f)
                    cubicTo(
                        w * 0.60f, h * 0.30f,
                        w * 0.60f, h * 0.54f,
                        w * 0.35f, h * 0.54f
                    )
                    lineTo(w * 0.61f, h * 0.73f)
                }
                drawPath(
                    path = rupeeBody,
                    brush = emblemBrush,
                    style = strokeStyle
                )
            }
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
    val categoryColor = Color(colorArgb.toInt())
    val themeAccent = SpendWiseThemeExtras.colors.iconAccent
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val iconPack = LocalIconPack.current
    val glyph = CategoryIcons.iconFor(iconKey, iconPack)

    when (iconPack) {
        IconPackOption.ROUNDED -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = glyph,
                    contentDescription = null,
                    tint = categoryColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        IconPackOption.OUTLINED -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(11.dp))
                    .border(BorderStroke(1.6.dp, categoryColor.copy(alpha = 0.85f)), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = glyph,
                    contentDescription = null,
                    tint = categoryColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        IconPackOption.SHARP -> {
            val shape = CutCornerShape(8.dp)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(categoryColor.copy(alpha = 0.12f))
                    .border(BorderStroke(1.2.dp, categoryColor.copy(alpha = 0.55f)), shape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = glyph,
                    contentDescription = null,
                    tint = categoryColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        IconPackOption.FILLED -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(12.dp))
                    .background(categoryColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = glyph,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        IconPackOption.MINIMAL -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = glyph,
                    contentDescription = null,
                    tint = themeAccent,
                    modifier = Modifier.size(iconSize + 3.dp)
                )
            }
        }
        IconPackOption.DUOTONE -> {
            val outerShape = RoundedCornerShape(14.dp)
            Box(
                modifier = modifier
                    .size(size)
                    .clip(outerShape)
                    .background(primaryContainer.copy(alpha = 0.72f))
                    .border(BorderStroke(1.4.dp, primary.copy(alpha = 0.45f)), outerShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(size * 0.74f)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = glyph,
                        contentDescription = null,
                        tint = themeAccent,
                        modifier = Modifier.size(iconSize * 0.92f)
                    )
                }
            }
        }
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
    knownBanks: List<com.example.data.local.entity.UserBankEntity> = emptyList(),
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

    val title = transaction.displayTitle.ifBlank { category?.name ?: transaction.type.label }
    val subtitleParts = buildList {
        add(category?.name ?: "Uncategorized")
        add(transaction.displayPaymentWithBank)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (transaction.bankKey.isNotBlank()) {
                    BankEmblemForKey(
                        bankKey = transaction.bankKey,
                        bankNameFallback = transaction.bankName,
                        knownBanks = knownBanks,
                        size = 18.dp
                    )
                }
                Text(
                    text = subtitleParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
