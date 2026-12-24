package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DetailPeriod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DetailPeriodTest {
    private fun day(text: String) = LocalDate.parse(text)

    @Test
    fun `a week runs Monday to Sunday, over a year's end too`() {
        val week = DayRange(day("2026-12-28"), day("2027-01-03"))
        assertEquals(week, DetailPeriod.Week.range(day("2026-12-28")))
        assertEquals(week, DetailPeriod.Week.range(day("2027-01-03")))
        assertEquals(7, week.days.size)
    }

    @Test
    fun `a month has all its days`() {
        assertEquals(28, DetailPeriod.Month.range(day("2026-02-10")).days.size)
        assertEquals(31, DetailPeriod.Month.range(day("2026-12-31")).days.size)
    }

    @Test
    fun `an earlier month from the 31st is the month before, not the same one`() {
        val shifted = DetailPeriod.Month.shift(day("2026-12-31"), -1)
        assertEquals(DayRange(day("2026-11-01"), day("2026-11-30")), DetailPeriod.Month.range(shifted))
    }
}
