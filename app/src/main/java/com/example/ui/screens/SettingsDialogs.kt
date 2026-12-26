package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DateFormatOption
import com.example.domain.model.IconColorTheme
import com.example.domain.model.TextColorTheme
import com.example.domain.model.ThemePalette
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.ValidationUtils
import com.example.notifications.DailyReminderScheduler
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class PdfExportRequest(
    val startMillis: Long,
    val endExclusiveMillis: Long,
    val periodLabel: String,
    val typeFilter: TransactionType?,
    val includeCategorySummary: Boolean
)

@Composable
fun ThemePaletteDialog(
    selected: ThemePalette,
    onSelect: (ThemePalette) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Color Theme") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Works seamlessly with both Light and Dark modes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val groups = listOf(
                    "Classic Palettes" to ThemePalette.entries.filter { !it.isMetallic && !it.isAmoled },
                    "Metallic Finishes" to ThemePalette.entries.filter { it.isMetallic },
                    "True AMOLED (Pure Black)" to ThemePalette.entries.filter { it.isAmoled }
                )
                groups.forEach { (heading, palettes) ->
                    if (palettes.isNotEmpty()) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                        palettes.forEach { palette ->
                            val isSelected = palette == selected
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(palette) }
                                    .testTag("palette_option_${palette.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        PaletteSwatchDot(Color(palette.previewPrimaryArgb))
                                        PaletteSwatchDot(Color(palette.previewSecondaryArgb))
                                        PaletteSwatchDot(Color(palette.previewAccentArgb))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = palette.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (palette.isAmoled || palette.isMetallic) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer
                                                ) {
                                                    Text(
                                                        text = if (palette.isAmoled) "OLED" else "Metal",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = palette.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun PaletteSwatchDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
    )
}

@Composable
fun TextColorThemeDialog(
    selected: TextColorTheme,
    isDarkTheme: Boolean,
    onSelect: (TextColorTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Text Color") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Customize reading ink across cards, headings, and totals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextColorTheme.entries.forEach { option ->
                    val isSelected = option == selected
                    val sampleTextColor = Color(
                        if (isDarkTheme) option.previewDarkArgb else option.previewLightArgb
                    )
                    val sampleBg = if (isDarkTheme) Color(0xFF18201C) else Color(0xFFF6F8F7)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .testTag("text_color_option_${option.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = sampleBg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "Aa ₹",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = sampleTextColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun IconColorThemeDialog(
    selected: IconColorTheme,
    isDarkTheme: Boolean,
    onSelect: (IconColorTheme) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Icon Color") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Customize accent icon colors across navigation, insights, and settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconColorTheme.entries.forEach { option ->
                    val isSelected = option == selected
                    val iconTint = when (option) {
                        IconColorTheme.THEME_MATCHED -> MaterialTheme.colorScheme.primary
                        IconColorTheme.MONOCHROME -> MaterialTheme.colorScheme.onSurface
                        else -> Color(if (isDarkTheme) option.previewDarkArgb else option.previewLightArgb)
                    }
                    val previewBg = if (isDarkTheme) Color(0xFF18201C) else Color(0xFFF6F8F7)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .testTag("icon_color_option_${option.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewBg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Analytics,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReminderScheduleDialog(
    initialCount: Int,
    initialTimes: List<String>,
    onSave: (count: Int, times: List<String>) -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    var count by remember { mutableIntStateOf(initialCount.coerceIn(1, DailyReminderScheduler.MAX_REMINDERS_PER_DAY)) }
    var times by remember {
        mutableStateOf(DailyReminderScheduler.adjustTimesForCount(initialTimes, initialCount))
    }
    var editingSlotIndex by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Reminder Schedule") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose how many times a day SpendWise should remind you to log your expenses or income, and tap any time to adjust it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Reminders per day",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..DailyReminderScheduler.MAX_REMINDERS_PER_DAY).forEach { option ->
                        FilterChip(
                            selected = count == option,
                            onClick = {
                                count = option
                                times = DailyReminderScheduler.adjustTimesForCount(times, option)
                            },
                            label = { Text("${option}x") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reminder_count_chip_$option")
                        )
                    }
                }

                Text(
                    text = "Reminder Times",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    times.forEachIndexed { idx, timeStr ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingSlotIndex = idx }
                                .testTag("reminder_time_slot_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessTime,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Reminder ${idx + 1}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = DailyReminderScheduler.formatTime12Hour(timeStr),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                OutlinedButton(
                    onClick = onSendTestNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_send_test_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send Test Notification")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(count, times.sorted()) },
                modifier = Modifier.testTag("reminder_save_button")
            ) {
                Text("Save Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    editingSlotIndex?.let { slotIdx ->
        val current = times.getOrNull(slotIdx) ?: "21:00"
        val (initHour, initMinute) = DailyReminderScheduler.parseHourMinute(current) ?: (21 to 0)
        val timePickerState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { editingSlotIndex = null },
            title = { Text("Set Reminder ${slotIdx + 1} Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updatedTime = DailyReminderScheduler.formatHourMinute24(
                            timePickerState.hour,
                            timePickerState.minute
                        )
                        times = times.toMutableList().apply { set(slotIdx, updatedTime) }
                        editingSlotIndex = null
                    }
                ) {
                    Text("Set Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSlotIndex = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfBillExportDialog(
    dateFormat: DateFormatOption,
    onCountMatches: suspend (startMillis: Long, endExclusiveMillis: Long, typeFilter: TransactionType?) -> Int,
    onDismiss: () -> Unit,
    onExport: (request: PdfExportRequest, fileTag: String) -> Unit
) {
    val today = remember { LocalDate.now() }
    var startDate by remember { mutableStateOf(YearMonth.from(today).atDay(1)) }
    var endDate by remember { mutableStateOf(today) }
    var allTime by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var includeCategories by remember { mutableStateOf(true) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var matchCount by remember { mutableIntStateOf(-1) }

    val dateError = if (allTime) null else ValidationUtils.validateDateRange(startDate, endDate)

    LaunchedEffect(startDate, endDate, allTime, typeFilter, dateError) {
        if (dateError != null) {
            matchCount = 0
        } else {
            val s = if (allTime) 0L else DateUtils.startOfDayMillis(startDate)
            val e = if (allTime) Long.MAX_VALUE else DateUtils.endOfDayExclusiveMillis(endDate)
            matchCount = onCountMatches(s, e, typeFilter)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Bill / Statement PDF") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Creates a formatted SpendWise A4 statement bill with branded header, totals summary, and itemized transaction table.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Statement Period", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !allTime && startDate == YearMonth.from(today).atDay(1) && endDate == today,
                        onClick = {
                            allTime = false
                            startDate = YearMonth.from(today).atDay(1)
                            endDate = today
                        },
                        label = { Text("This Month") }
                    )
                    FilterChip(
                        selected = !allTime && startDate == YearMonth.from(today).minusMonths(1).atDay(1) &&
                            endDate == YearMonth.from(today).minusMonths(1).atEndOfMonth(),
                        onClick = {
                            allTime = false
                            val prev = YearMonth.from(today).minusMonths(1)
                            startDate = prev.atDay(1)
                            endDate = prev.atEndOfMonth()
                        },
                        label = { Text("Last Month") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !allTime && startDate == LocalDate.of(today.year, 1, 1) && endDate == today,
                        onClick = {
                            allTime = false
                            startDate = LocalDate.of(today.year, 1, 1)
                            endDate = today
                        },
                        label = { Text("This Year") }
                    )
                    FilterChip(
                        selected = allTime,
                        onClick = { allTime = true },
                        label = { Text("All Time") }
                    )
                }

                if (!allTime) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pickingStart = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                DateUtils.formatLocalDate(startDate, dateFormat),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = { pickingEnd = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                DateUtils.formatLocalDate(endDate, dateFormat),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    if (dateError != null) {
                        Text(dateError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                Text("Include Type", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                    FilterChip(selected = typeFilter == TransactionType.EXPENSE, onClick = { typeFilter = TransactionType.EXPENSE }, label = { Text("Expenses") })
                    FilterChip(selected = typeFilter == TransactionType.INCOME, onClick = { typeFilter = TransactionType.INCOME }, label = { Text("Income") })
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includeCategories = !includeCategories },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = includeCategories, onCheckedChange = { includeCategories = it })
                    Text(
                        text = "Include Top Expense Categories breakdown",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (matchCount >= 0 && dateError == null) {
                    Text(
                        text = if (matchCount == 0) {
                            "No transactions found for the selected period."
                        } else {
                            "$matchCount transaction${if (matchCount == 1) "" else "s"} ready for PDF bill."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (matchCount == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = dateError == null && matchCount > 0,
                onClick = {
                    val periodLabel = if (allTime) {
                        "All Time"
                    } else {
                        "${DateUtils.formatLocalDate(startDate, dateFormat)} – ${DateUtils.formatLocalDate(endDate, dateFormat)}"
                    }
                    val req = if (allTime) {
                        PdfExportRequest(0L, Long.MAX_VALUE, periodLabel, typeFilter, includeCategories)
                    } else {
                        PdfExportRequest(
                            startMillis = DateUtils.startOfDayMillis(startDate),
                            endExclusiveMillis = DateUtils.endOfDayExclusiveMillis(endDate),
                            periodLabel = periodLabel,
                            typeFilter = typeFilter,
                            includeCategorySummary = includeCategories
                        )
                    }
                    val tag = if (allTime) {
                        "all_${today.format(DateTimeFormatter.BASIC_ISO_DATE)}"
                    } else {
                        "${startDate.format(DateTimeFormatter.BASIC_ISO_DATE)}_to_${endDate.format(DateTimeFormatter.BASIC_ISO_DATE)}"
                    }
                    onExport(req, tag)
                },
                modifier = Modifier.testTag("confirm_export_pdf_button")
            ) { Text("Export PDF") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (pickingStart) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        startDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingStart = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingStart = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (pickingEnd) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        endDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingEnd = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingEnd = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}
