package dev.tomislavmiksik.peak.ui.progress

import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The weight chart's maths (TOM-104, change 0023, design.md "Chart model"). */
class WeightChartModelTest {

    private val today = LocalDate.of(2026, 12, 21)

    private fun build(
        daily: Map<LocalDate, Double>,
        period: Period = Period.LastMonth,
        unit: WeightUnit = WeightUnit.KG,
        goalKg: Double? = null,
        customStart: LocalDate? = null,
    ) = WeightChartModel.build(daily, PeriodSelection(period, today, customStart), unit, goalKg)

    private fun daysAgo(n: Long) = today.minusDays(n)

    // Range and points

    @Test
    fun `one month shows only the weigh-ins since the same day last month`() {
        val model = build(mapOf(daysAgo(40) to 95.0, daysAgo(20) to 94.0, today to 93.0))

        assertEquals(today.minusMonths(1), model.start)
        assertEquals(today, model.end)
        assertEquals(listOf(daysAgo(20), today), model.points.map { it.date })
    }

    @Test
    fun `each range counts back from today`() {
        val daily = mapOf(daysAgo(800) to 100.0, today to 90.0)

        assertEquals(today.minusMonths(3), build(daily, Period.LastQuarter).start)
        assertEquals(today.minusYears(1), build(daily, Period.LastYear).start)
        assertEquals(daysAgo(800), build(daily, Period.All).start)
    }

    @Test
    fun `all with no weigh-ins starts and ends today`() {
        val model = build(emptyMap(), Period.All)

        assertEquals(today, model.start)
        assertTrue(model.isEmpty)
    }

    @Test
    fun `the trend looks back before the range starts so the line doesn't jump`() {
        val start = today.minusMonths(1)
        val model = build(mapOf(start.minusDays(2) to 96.0, start to 94.0))

        val first = model.points.single()
        assertEquals(94.0, first.value, DELTA)
        assertEquals(95.0, first.trend, DELTA)
    }

    @Test
    fun `values are shown in pounds when the unit is pounds`() {
        val model = build(mapOf(today to 100.0), unit = WeightUnit.LBS, goalKg = 90.0)

        assertEquals(220.462, model.points.single().value, 0.01)
        assertEquals(198.416, model.goal!!, 0.01)
    }

    // Empty and thin

    @Test
    fun `no weigh-ins in the range is empty, with no change`() {
        val model = build(mapOf(daysAgo(60) to 90.0))

        assertTrue(model.isEmpty)
        assertFalse(model.isThin)
        assertNull(model.change)
        assertNull(model.perWeek)
        assertTrue(model.yTicks.size in 3..5)
    }

    @Test
    fun `one weigh-in is thin and has no change`() {
        val model = build(mapOf(today to 90.0))

        assertTrue(model.isThin)
        assertNull(model.change)
        assertTrue(model.yMin <= 90.0 && model.yMax >= 90.0)
    }

    // Change and per week

    @Test
    fun `change is last trend minus first trend, and per week spreads it over the days`() {
        val model = build(mapOf(daysAgo(14) to 90.0, today to 89.0))

        assertEquals(-1.0, model.change!!, DELTA)
        assertEquals(-0.5, model.perWeek!!, DELTA)
    }

    @Test
    fun `no change without two weigh-ins at least seven days apart`() {
        val model = build(mapOf(daysAgo(6) to 90.0, today to 89.0))

        assertNull(model.change)
        assertNull(model.perWeek)
    }

    @Test
    fun `lowest and highest are the day's weights, not the trend`() {
        val model = build(mapOf(daysAgo(10) to 91.0, daysAgo(5) to 88.5, today to 90.0))

        assertEquals(daysAgo(5), model.lowest!!.date)
        assertEquals(daysAgo(10), model.highest!!.date)
    }

    // Goal

    @Test
    fun `no goal means no goal line`() {
        assertEquals(GoalPlacement.NONE, build(mapOf(today to 90.0)).goalPlacement)
    }

    @Test
    fun `a goal near the data is drawn and the axis reaches it`() {
        val model = build(mapOf(daysAgo(10) to 92.0, today to 90.0), goalKg = 88.0)

        assertEquals(GoalPlacement.ON_CHART, model.goalPlacement)
        assertTrue(model.yMin <= 88.0)
    }

    @Test
    fun `a goal far below or above the data sits off the chart and leaves the axis alone`() {
        val daily = mapOf(daysAgo(10) to 92.0, today to 90.0)
        val below = build(daily, goalKg = 70.0)
        val above = build(daily, goalKg = 120.0)

        assertEquals(GoalPlacement.BELOW, below.goalPlacement)
        assertTrue(below.yMin > 70.0)
        assertEquals(GoalPlacement.ABOVE, above.goalPlacement)
        assertTrue(above.yMax < 120.0)
    }

    @Test
    fun `with no weigh-ins the axis centres on the goal`() {
        val model = build(emptyMap(), goalKg = 80.0)

        assertEquals(GoalPlacement.ON_CHART, model.goalPlacement)
        assertTrue(model.yMin <= 80.0 && model.yMax >= 80.0)
    }

    // Weight axis

    @Test
    fun `ticks are three to five round values covering the span`() {
        val spans = listOf(
            70.3 to 72.2, 70.0 to 71.0, 89.95 to 90.05, 60.0 to 95.0, 150.4 to 152.9,
            80.1 to 80.2, 0.0 to 100.0, 198.4 to 220.5, 90.0 to 90.0,
        )
        spans.forEach { (low, high) ->
            val ticks = WeightChartModel.ticks(low, high)
            val step = ticks[1] - ticks[0]
            assertTrue("$low..$high gave ${ticks.size} ticks", ticks.size in 3..5)
            assertTrue("$low..$high starts at ${ticks.first()}", ticks.first() <= low + DELTA)
            assertTrue("$low..$high ends at ${ticks.last()}", ticks.last() >= high - DELTA)
            assertTrue("$low..$high step $step", ROUND_STEPS.any { kotlin.math.abs(it - step) < DELTA })
        }
    }

    @Test
    fun `ticks around a narrow span widen to at least one unit`() {
        val ticks = WeightChartModel.ticks(80.1, 80.2)

        assertTrue(ticks.last() - ticks.first() >= 1.0 - DELTA)
    }

    // Date axis

    @Test
    fun `one month labels days, a week apart`() {
        val model = build(mapOf(today to 90.0))

        assertEquals(DateLabelStyle.DAY, model.xLabelStyle)
        assertEquals(today, model.xTicks.last())
        assertEquals(7L, java.time.temporal.ChronoUnit.DAYS.between(model.xTicks[0], model.xTicks[1]))
    }

    @Test
    fun `months get the year whenever the range reaches into another year`() {
        val daily = mapOf(daysAgo(900) to 100.0, today to 90.0)

        assertEquals(DateLabelStyle.MONTH, build(daily, Period.LastQuarter).xLabelStyle)
        assertEquals(DateLabelStyle.MONTH_YEAR, build(daily, Period.LastYear).xLabelStyle)
        val all = build(daily, Period.All)
        assertEquals(DateLabelStyle.MONTH_YEAR, all.xLabelStyle)
        assertTrue(all.xTicks.size <= 6)
        assertTrue(all.xTicks.all { it.dayOfMonth == 1 })
    }

    // Custom range (task 1.5)

    @Test
    fun `a range picked in the calendar starts on its first day`() {
        val start = daysAgo(9)
        val daily = mapOf(daysAgo(12) to 91.0, daysAgo(9) to 90.5, today to 90.0)
        val model = build(daily, Period.Custom, customStart = start)

        assertEquals(start, model.start)
        assertEquals(listOf(daysAgo(9), today), model.points.map { it.date })
    }

    // Positions

    @Test
    fun `positions run from start to end and bottom to top, and nearest finds the closest day`() {
        val model = build(mapOf(daysAgo(20) to 92.0, daysAgo(2) to 90.0))

        assertEquals(0f, model.xFraction(model.start), 0.0001f)
        assertEquals(1f, model.xFraction(model.end), 0.0001f)
        assertEquals(0f, model.yFraction(model.yMin), 0.0001f)
        assertEquals(1f, model.yFraction(model.yMax), 0.0001f)
        assertEquals(daysAgo(2), model.nearest(0.95f)!!.date)
        assertEquals(daysAgo(20), model.nearest(0.1f)!!.date)
    }

    private companion object {
        const val DELTA = 1e-6
        val ROUND_STEPS = listOf(0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0)
    }
}
