package dev.tomislavmiksik.peak.ui.base.components

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Page 0 of the calendar: far enough back that nobody meets it. */
private val FIRST_MONTH = YearMonth.of(1, 1)

/** The calendar's page for this month. Counted from a fixed month, so it stays the same when the date changes. */
internal fun YearMonth.toCalendarPage(): Int = ChronoUnit.MONTHS.between(FIRST_MONTH, this).toInt()

internal fun calendarMonth(page: Int): YearMonth = FIRST_MONTH.plusMonths(page.toLong())

/**
 * The month's days in weeks starting on [firstDay], with null around them. Always six weeks, the most a month needs,
 * so every month is as high as the next.
 */
internal fun monthWeeks(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
    return List(WEEKS_SHOWN) { week ->
        List(DAYS_IN_WEEK) { day ->
            (week * DAYS_IN_WEEK + day - lead + 1).takeIf { it in 1..month.lengthOfMonth() }?.let(month::atDay)
        }
    }
}

internal const val DAYS_IN_WEEK = 7
private const val WEEKS_SHOWN = 6
