package dev.tomislavmiksik.peak.ui.progress.history

import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WeightHistoryTest {

    /** A Saturday, in ISO week 51. */
    private val today = LocalDate.of(2026, 12, 19)

    private fun build(
        daily: Map<LocalDate, Double>,
        period: Period = Period.All,
        day: LocalDate = today,
        goalKg: Double? = null,
        unit: WeightUnit = WeightUnit.KG,
    ) = WeightHistory.build(daily.toSortedMap(), PeriodSelection(period, day), unit, goalKg)

    /** One weigh-in every day of [weeks] seven-day blocks ending today, [perWeek] apart, ending at 94 kg. */
    private fun steady(weeks: Int, perWeek: Double) = (0 until weeks * 7L)
        .associate { today.minusDays(it) to 94.0 - perWeek * (it / 7) }

    @Test
    fun `without weigh-ins there is no history`() {
        assertNull(build(emptyMap()))
    }

    @Test
    fun `weeks run Monday to Sunday, newest first, with the change from the week before`() {
        val history = build(
            mapOf(
                LocalDate.of(2026, 12, 6) to 96.0, // Sunday, week 49
                LocalDate.of(2026, 12, 7) to 95.5, // Monday, week 50
                LocalDate.of(2026, 12, 13) to 94.5, // Sunday, week 50
                LocalDate.of(2026, 12, 14) to 94.0, // Monday, week 51
            ),
        )!!
        assertEquals(listOf(51, 50, 49), history.weeks.map { it.number })
        val middle = history.weeks[1]
        assertEquals(95.0, middle.average, 0.001)
        assertEquals(-1.0, middle.change!!, 0.001)
        assertEquals(94.5 to 95.5, middle.lowest to middle.highest)
        assertEquals(listOf(13, 7), middle.days.map { it.first.dayOfMonth })
        assertNull(history.weeks.last().change)
    }

    @Test
    fun `the first days of January belong to the last week of the year before`() {
        val newYear = LocalDate.of(2027, 1, 1)
        val history = build(mapOf(newYear to 94.0), day = newYear)!!
        assertEquals(2026 to 53, history.weeks.single().let { it.year to it.number })
    }

    @Test
    fun `a range shows whole weeks and keeps the change from the one before it`() {
        val history = build(steady(10, -0.5), Period.LastMonth)!!
        // 19 Nov to 19 Dec: weeks 47 to 51, the first one from its Monday on.
        assertEquals(listOf(51, 50, 49, 48, 47), history.weeks.map { it.number })
        assertEquals(LocalDate.of(2026, 11, 16), history.weeks.last().monday)
        assertEquals(7, history.weeks.last().days.size)
        assertNotNull(history.weeks.last().change)
    }

    @Test
    fun `an earlier last day leaves out what came after it`() {
        val daily = mapOf(today.minusDays(9) to 95.0, today to 94.0)
        val history = build(daily, day = today.minusDays(3))!!
        assertEquals(95.0, history.average, 0.001)
        assertEquals(1, history.weeks.size)
        assertNull(build(daily, day = today.minusDays(10)))
    }

    @Test
    fun `pace and goal date follow the trend towards the goal`() {
        val history = build(steady(9, -0.5), Period.LastQuarter, goalKg = 90.0)!!
        assertEquals(94.0, history.average, 0.001)
        assertEquals(4.0, history.toGoal!!, 0.001)
        // The oldest seven days average 98.0 kg at most, and the pace is about half a kilo a week.
        assertEquals(history.chart.perWeek!! / history.chart.points.first().trend * 100, history.pacePercent!!, 0.001)
        assertEquals(-0.5, history.pacePercent!!, 0.05)
        val weeksToGo = 4.0 / -history.chart.perWeek!!
        val expected = today.plusDays(kotlin.math.ceil(weeksToGo * 7).toLong())
        assertEquals(expected, history.goalDate)
        assertEquals(2027, history.goalDate!!.year)
    }

    @Test
    fun `no goal date without a goal, away from it, or too far off`() {
        assertNull(build(steady(9, -0.5))!!.goalDate)
        assertNull(build(steady(9, 0.5), goalKg = 90.0)!!.goalDate)
        assertNull(build(steady(9, -0.02), goalKg = 90.0)!!.goalDate)
        assertNull("one weigh-in has no pace", build(mapOf(today to 94.0), goalKg = 90.0)!!.goalDate)
    }

    @Test
    fun `everything is in the unit shown`() {
        val history = build(mapOf(today to 100.0), goalKg = 90.0, unit = WeightUnit.LBS)!!
        assertEquals(220.5, history.average, 0.05)
        assertEquals(22.0, history.toGoal!!, 0.05)
        assertEquals(220.5, history.weeks.single().average, 0.05)
    }
}
