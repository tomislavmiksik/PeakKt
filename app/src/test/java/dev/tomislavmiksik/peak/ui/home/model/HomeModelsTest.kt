package dev.tomislavmiksik.peak.ui.home.model

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class HomeModelsTest {

    // Wednesday
    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun `week starts on monday and marks today and future days`() {
        val week = buildWeekSteps(emptyMap(), today)

        assertEquals(LocalDate.of(2026, 11, 30), week.days.first().date)
        assertEquals(7, week.days.size)
        assertTrue(week.days[2].isToday)
        assertTrue(week.days.drop(3).all { it.isFuture })
    }

    @Test
    fun `average only counts days so far`() {
        val steps = mapOf(
            LocalDate.of(2026, 11, 30) to 9_000L,
            LocalDate.of(2026, 12, 1) to 6_000L,
            LocalDate.of(2026, 12, 2) to 3_000L,
        )

        val week = buildWeekSteps(steps, today)

        assertEquals(18_000L, week.total)
        assertEquals(6_000L, week.average)
    }

    @Test
    fun `change compares this week's daily average with last week's`() {
        val lastWeek = (1L..7L).associate { today.minusDays(2 + it) to 5_000L }
        val thisWeek = mapOf(
            LocalDate.of(2026, 11, 30) to 6_000L,
            LocalDate.of(2026, 12, 1) to 6_000L,
            LocalDate.of(2026, 12, 2) to 6_000L,
        )

        val week = buildWeekSteps(lastWeek + thisWeek, today)

        assertEquals(20, week.changeVsLastWeekPercent)
    }

    @Test
    fun `no change without last week's steps`() {
        assertNull(buildWeekSteps(mapOf(today to 4_000L), today).changeVsLastWeekPercent)
    }

    @Test
    fun `weekly weight averages the last 7 days against the 7 before`() {
        val measurements = listOf(
            weight(today, 94f),
            weight(today.minusDays(3), 94.2f),
            weight(today.minusDays(8), 95f),
            weight(today.minusDays(12), 94.6f),
            weight(today.minusDays(20), 99f),
        )

        val result = buildWeeklyWeight(measurements, today)!!

        assertEquals(94.1, result.averageKg, 0.01)
        assertEquals(-0.73, result.changePercent!!, 0.01)
    }

    @Test
    fun `no weekly weight without weigh-ins this week`() {
        assertNull(buildWeeklyWeight(listOf(weight(today.minusDays(9), 94f)), today))
    }

    @Test
    fun `weekly weight ignores other measurement types`() {
        val waist = weight(today, 88f).copy(type = MeasurementType.WAIST)

        assertNull(buildWeeklyWeight(listOf(waist), today))
    }

    private fun weight(date: LocalDate, kg: Float) = Measurement(
        date = date,
        timestamp = Instant.EPOCH,
        type = MeasurementType.WEIGHT,
        value = kg,
    )
}
