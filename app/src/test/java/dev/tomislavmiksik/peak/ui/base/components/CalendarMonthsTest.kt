package dev.tomislavmiksik.peak.ui.base.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.YearMonth

class CalendarMonthsTest {

    @Test
    fun `a page and its month go both ways, also over a new year`() {
        val december = YearMonth.of(2026, 12)
        assertEquals(december, calendarMonth(december.toCalendarPage()))
        assertEquals(YearMonth.of(2027, 1), calendarMonth(december.toCalendarPage() + 1))
        assertEquals(YearMonth.of(2025, 12), calendarMonth(december.toCalendarPage() - 12))
    }

    @Test
    fun `months of four, five and six weeks all take six rows and keep every day`() {
        // From Monday: February 2027 fills four weeks, December 2026 five, August 2026 six.
        val months = listOf(YearMonth.of(2027, 2), YearMonth.of(2026, 12), YearMonth.of(2026, 8))
        assertEquals(listOf(4, 5, 6), months.map { month -> weeks(month).count { week -> week.any { it != null } } })
        months.forEach { month ->
            assertEquals(6, weeks(month).size)
            assertEquals((1..month.lengthOfMonth()).map(month::atDay), weeks(month).flatten().filterNotNull())
        }
    }

    @Test
    fun `a day is under its weekday whichever day the week starts on`() {
        DayOfWeek.entries.forEach { first ->
            monthWeeks(YearMonth.of(2026, 12), first).forEach { week ->
                week.forEachIndexed { column, day ->
                    if (day != null) assertEquals(first.plus(column.toLong()), day.dayOfWeek)
                }
            }
        }
    }

    private fun weeks(month: YearMonth) = monthWeeks(month, DayOfWeek.MONDAY)
}
