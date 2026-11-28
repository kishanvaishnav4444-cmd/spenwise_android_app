package com.example.domain.util

import com.example.domain.model.DateFormatOption
import com.example.domain.model.FirstDayOfWeekOption
import com.example.domain.model.PeriodType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class PeriodRange(
    val type: PeriodType,
    val startDate: LocalDate,
    val endDateInclusive: LocalDate,
    val startMillis: Long,
    val endExclusiveMillis: Long,
    val label: String
)

object DateUtils {

    private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val shortMonthFormatter = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val dayMonthYearFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val dayOfWeekShortFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
    private val fullGroupHeaderFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

    fun toLocalDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun toLocalDateTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDateTime()

    fun toEpochMillis(
        date: LocalDate,
        time: LocalTime,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long = date.atTime(time).atZone(zoneId).toInstant().toEpochMilli()

    fun startOfDayMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun endOfDayExclusiveMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun formatDate(
        millis: Long,
        formatOption: DateFormatOption,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String = formatLocalDate(toLocalDate(millis, zoneId), formatOption)

    fun formatLocalDate(date: LocalDate, formatOption: DateFormatOption): String {
        val pattern = when (formatOption) {
            DateFormatOption.DD_MM_YYYY -> "dd/MM/yyyy"
            DateFormatOption.DD_MMM_YYYY -> "dd MMM yyyy"
            DateFormatOption.MM_DD_YYYY -> "MM/dd/yyyy"
            DateFormatOption.YYYY_MM_DD -> "yyyy-MM-dd"
        }
        return date.format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
    }

    fun formatTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        toLocalDateTime(millis, zoneId).format(timeFormatter)

    fun formatTime24(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        toLocalDateTime(millis, zoneId).format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH))

    fun formatMonthYear(yearMonth: YearMonth): String =
        yearMonth.format(monthYearFormatter)

    fun formatShortMonth(month: Int): String =
        LocalDate.of(2024, month.coerceIn(1, 12), 1).format(shortMonthFormatter)

    fun formatShortWeekday(date: LocalDate): String =
        date.format(dayOfWeekShortFormatter)

    fun formatDayGroupHeader(
        date: LocalDate,
        today: LocalDate = LocalDate.now()
    ): String = when (date) {
        today -> "Today · ${date.format(dayMonthFormatter)}"
        today.minusDays(1) -> "Yesterday · ${date.format(dayMonthFormatter)}"
        else -> date.format(fullGroupHeaderFormatter)
    }

    fun getCustomPeriodRange(
        startDate: LocalDate,
        endDate: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeriodRange {
        val orderedStart = if (startDate.isAfter(endDate)) endDate else startDate
        val orderedEnd = if (startDate.isAfter(endDate)) startDate else endDate
        val label = when {
            orderedStart == orderedEnd -> orderedStart.format(dayMonthYearFormatter)
            orderedStart.year == orderedEnd.year ->
                "${orderedStart.format(dayMonthFormatter)} – ${orderedEnd.format(dayMonthYearFormatter)}"
            else ->
                "${orderedStart.format(dayMonthYearFormatter)} – ${orderedEnd.format(dayMonthYearFormatter)}"
        }
        return PeriodRange(
            type = PeriodType.CUSTOM,
            startDate = orderedStart,
            endDateInclusive = orderedEnd,
            startMillis = startOfDayMillis(orderedStart, zoneId),
            endExclusiveMillis = endOfDayExclusiveMillis(orderedEnd, zoneId),
            label = label
        )
    }

    /**
     * Computes exact PeriodRange for WEEK, MONTH, YEAR, or CUSTOM containing [anchorDate],
     * respecting [firstDayOfWeek] and local [zoneId] (handles leap years and DST safely).
     */
    fun getPeriodRange(
        type: PeriodType,
        anchorDate: LocalDate,
        firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.MONDAY,
        zoneId: ZoneId = ZoneId.systemDefault(),
        customStartDate: LocalDate? = null,
        customEndDate: LocalDate? = null
    ): PeriodRange {
        if (type == PeriodType.CUSTOM) {
            val start = customStartDate ?: anchorDate.minusDays(29)
            val end = customEndDate ?: anchorDate
            return getCustomPeriodRange(start, end, zoneId)
        }

        val startDate: LocalDate
        val endDate: LocalDate
        val label: String

        when (type) {
            PeriodType.WEEK -> {
                val dow = if (firstDayOfWeek == FirstDayOfWeekOption.MONDAY) {
                    DayOfWeek.MONDAY
                } else {
                    DayOfWeek.SUNDAY
                }
                startDate = anchorDate.with(TemporalAdjusters.previousOrSame(dow))
                endDate = startDate.plusDays(6)
                label = if (startDate.year == endDate.year) {
                    "${startDate.format(dayMonthFormatter)} – ${endDate.format(dayMonthYearFormatter)}"
                } else {
                    "${startDate.format(dayMonthYearFormatter)} – ${endDate.format(dayMonthYearFormatter)}"
                }
            }
            PeriodType.MONTH -> {
                val ym = YearMonth.from(anchorDate)
                startDate = ym.atDay(1)
                endDate = ym.atEndOfMonth()
                label = ym.format(monthYearFormatter)
            }
            PeriodType.YEAR -> {
                startDate = LocalDate.of(anchorDate.year, 1, 1)
                endDate = LocalDate.of(anchorDate.year, 12, 31)
                label = anchorDate.year.toString()
            }
            PeriodType.CUSTOM -> {
                startDate = anchorDate.minusDays(29)
                endDate = anchorDate
                label = "${startDate.format(dayMonthFormatter)} – ${endDate.format(dayMonthYearFormatter)}"
            }
        }

        return PeriodRange(
            type = type,
            startDate = startDate,
            endDateInclusive = endDate,
            startMillis = startOfDayMillis(startDate, zoneId),
            endExclusiveMillis = endOfDayExclusiveMillis(endDate, zoneId),
            label = label
        )
    }

    fun shiftAnchorDate(anchorDate: LocalDate, type: PeriodType, delta: Long): LocalDate =
        when (type) {
            PeriodType.WEEK -> anchorDate.plusWeeks(delta)
            PeriodType.MONTH -> anchorDate.plusMonths(delta)
            PeriodType.YEAR -> anchorDate.plusYears(delta)
            PeriodType.CUSTOM -> anchorDate.plusDays(delta)
        }

    fun getPreviousPeriodRange(
        current: PeriodRange,
        firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.MONDAY,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PeriodRange {
        if (current.type == PeriodType.CUSTOM) {
            val spanDays = ChronoUnit.DAYS.between(current.startDate, current.endDateInclusive) + 1L
            val prevEnd = current.startDate.minusDays(1)
            val prevStart = prevEnd.minusDays(spanDays - 1L)
            return getCustomPeriodRange(prevStart, prevEnd, zoneId)
        }
        val prevAnchor = shiftAnchorDate(current.startDate, current.type, -1L)
        return getPeriodRange(current.type, prevAnchor, firstDayOfWeek, zoneId)
    }
}
