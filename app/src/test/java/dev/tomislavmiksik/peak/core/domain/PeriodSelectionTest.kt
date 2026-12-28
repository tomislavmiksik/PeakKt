package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** What the date bar shows and where its arrows go (TOM-165). */
class PeriodSelectionTest {
    private val today = day("2026-12-24")

    private fun day(text: String) = LocalDate.parse(text)
    private fun range(start: String, end: String) = DayRange(day(start), day(end))

    @Test
    fun `a week runs Monday to Sunday, over a year's end too`() {
        val week = range("2026-12-28", "2027-01-03")
        assertEquals(week, PeriodSelection(Period.Week, day("2026-12-28")).range())
        assertEquals(week, PeriodSelection(Period.Week, day("2027-01-03")).range())
        assertEquals(7, week.days.size)
    }

    @Test
    fun `a month has all its days`() {
        assertEquals(28, PeriodSelection(Period.Month, day("2026-02-10")).range().days.size)
        assertEquals(31, PeriodSelection(Period.Month, day("2026-12-31")).range().days.size)
    }

    @Test
    fun `an earlier month from the 31st is the month before, not the same one`() {
        val earlier = PeriodSelection(Period.Month, day("2026-12-31")).earlier()!!
        assertEquals(range("2026-11-01", "2026-11-30"), earlier.range())
    }

    @Test
    fun `months and a year count back from the last day`() {
        fun daysOf(period: Period) = PeriodSelection(period, today).range()
        assertEquals(range("2026-11-24", "2026-12-24"), daysOf(Period.LastMonth))
        assertEquals(range("2026-09-24", "2026-12-24"), daysOf(Period.LastQuarter))
        assertEquals(range("2026-06-24", "2026-12-24"), daysOf(Period.LastHalf))
        assertEquals(range("2025-12-24", "2026-12-24"), daysOf(Period.LastYear))
    }

    @Test
    fun `the arrows move by the whole period, and forward stops at today`() {
        val ends = mapOf(
            Period.Day to "2026-12-23",
            Period.Week to "2026-12-17",
            Period.Month to "2026-11-24",
            Period.LastMonth to "2026-11-24",
            Period.LastQuarter to "2026-09-24",
            Period.LastHalf to "2026-06-24",
            Period.LastYear to "2025-12-24",
        )
        ends.forEach { (period, end) ->
            val now = PeriodSelection(period, today)
            assertNull("$period", now.later(today))
            assertEquals("$period", day(end), now.earlier()!!.day)
            assertEquals("$period", now, now.earlier()!!.later(today))
        }
        // Three months after November 1 is past today.
        assertEquals(today, PeriodSelection(Period.LastQuarter, day("2026-11-01")).later(today)!!.day)
    }

    @Test
    fun `all starts on the first day with anything and has no earlier or later one`() {
        val all = PeriodSelection(Period.All, day("2026-12-10"))
        assertEquals(range("2025-01-05", "2026-12-10"), all.range(day("2025-01-05")))
        assertEquals("nothing up to that day", range("2026-12-10", "2026-12-10"), all.range(today))
        assertNull(all.earlier())
        assertNull(all.later(today))
    }

    @Test
    fun `a picked range keeps its length when it moves`() {
        val picked = PeriodSelection(Period.Custom, today, customStart = day("2026-12-20"))
        val earlier = picked.earlier()!!
        assertEquals(range("2026-12-15", "2026-12-19"), earlier.range())
        assertEquals(picked, earlier.later(today))
        // Two days short of today, it moves only those two.
        val close = PeriodSelection(Period.Custom, day("2026-12-22"), customStart = day("2026-12-18"))
        assertEquals(picked, close.later(today))
    }

    @Test
    fun `one that ends today follows the day, an earlier one stays`() {
        val tomorrow = today.plusDays(1)
        val onToday = PeriodSelection(Period.LastMonth, today)
        assertEquals(tomorrow, onToday.followingToday(before = today, tomorrow).day)
        val past = PeriodSelection(Period.LastMonth, day("2026-12-01"))
        assertEquals(past, past.followingToday(before = today, tomorrow))
    }

    @Test
    fun `when the day turns only a picked range stays (TOM-177)`() {
        val tomorrow = today.plusDays(1)
        Period.entries.forEach { period ->
            val start = day("2026-12-20").takeIf { period == Period.Custom }
            val onToday = PeriodSelection(period, today, start)
            val expected = if (period == Period.Custom) today else tomorrow
            assertEquals("$period", onToday.copy(day = expected), onToday.followingToday(before = today, tomorrow))
        }
        // West over midnight: the picked day is still ahead.
        val picked = PeriodSelection(Period.Custom, tomorrow, customStart = today)
        assertEquals(picked, picked.followingToday(before = tomorrow, today))
    }

    @Test
    fun `a day later the arrows move a picked range that ended today by its length, up to the new day`() {
        val picked = PeriodSelection(Period.Custom, today, customStart = day("2026-12-20"))
        assertEquals(range("2026-12-21", "2026-12-25"), picked.later(day("2026-12-25"))!!.range())
        assertEquals(range("2026-12-15", "2026-12-19"), picked.earlier()!!.range())
        assertEquals("a week later", range("2026-12-25", "2026-12-29"), picked.later(day("2026-12-31"))!!.range())
    }

    @Test
    fun `a preset after a picked range ends today, and after an earlier preset on its day`() {
        val yesterday = today.minusDays(1)
        val picked = PeriodSelection(Period.Custom, yesterday, customStart = day("2026-12-20"))
        assertEquals(PeriodSelection(Period.LastQuarter, today), picked.changedTo(Period.LastQuarter, today))
        val earlier = PeriodSelection(Period.LastMonth, yesterday)
        assertEquals(PeriodSelection(Period.LastYear, yesterday), earlier.changedTo(Period.LastYear, today))
    }
}
