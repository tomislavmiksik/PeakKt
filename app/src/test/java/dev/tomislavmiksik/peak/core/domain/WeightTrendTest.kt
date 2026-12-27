package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class WeightTrendTest {

    private val today = LocalDate.of(2026, 12, 19)

    private fun weight(date: LocalDate, kg: Float, at: String = "08:00:00", source: String? = null) = Measurement(
        date = date,
        timestamp = Instant.parse("${date}T${at}Z"),
        type = MeasurementType.WEIGHT,
        value = kg,
        sourceApp = source,
    )

    @Test
    fun `a day counts once, with its latest weigh-in from any app`() {
        val daily = WeightTrend.dailyValues(
            listOf(
                weight(today, 95f, "07:00:00"),
                weight(today, 94f, "09:00:00", source = "com.scale"),
                weight(today.minusDays(1), 96f),
            ),
            MeasurementType.WEIGHT,
        )

        assertEquals(mapOf(today.minusDays(1) to 96.0, today to 94.0), daily)
    }

    @Test
    fun `Health Connect wins a tie`() {
        val latest = WeightTrend.latest(
            listOf(weight(today, 95f), weight(today, 94f, source = "com.scale")),
            MeasurementType.WEIGHT,
        )

        assertEquals(94f, latest!!.value)
    }

    @Test
    fun `the nearest day counts within its reach, the earlier of two as near`() {
        val daily = sortedMapOf(today.minusDays(3) to 95.0, today.plusDays(3) to 94.0, today.plusDays(20) to 93.0)

        assertEquals(95.0, WeightTrend.nearest(daily, today, reach = 7)!!.value, 0.0)
        assertEquals(94.0, WeightTrend.nearest(daily, today.plusDays(1), reach = 7)!!.value, 0.0)
        assertEquals(94.0, WeightTrend.nearest(daily, today.plusDays(10), reach = 7)!!.value, 0.0)
        assertNull(WeightTrend.nearest(daily, today.plusDays(11), reach = 7))
        assertNull(WeightTrend.nearest(sortedMapOf(), today, reach = 7))
    }

    @Test
    fun `weekly averages and the change against the week before`() {
        val daily = WeightTrend.dailyValues(
            listOf(
                weight(today, 94f),
                weight(today.minusDays(3), 95f),
                weight(today.minusDays(8), 96f),
            ),
            MeasurementType.WEIGHT,
        )

        assertEquals(94.5, WeightTrend.weekAverage(daily, today)!!, 0.001)
        assertEquals(-1.5625, WeightTrend.weekChangePercent(daily, today)!!, 0.001)
        val weeks = WeightTrend.weeklyAverages(daily, today)
        assertEquals(8, weeks.size)
        assertEquals(94.5, weeks.last()!!, 0.001)
        assertEquals(96.0, weeks[6]!!, 0.001)
        assertNull(weeks.first())
    }

    @Test
    fun `a week with fewer weigh-in days than asked for has no average and no change`() {
        val daily = (0L..3L).associate { today.minusDays(it) to 94.0 } +
            (7L..9L).associate { today.minusDays(it) to 95.0 }

        assertEquals(94.0, WeightTrend.weekAverage(daily, today, minDays = 4)!!, 0.001)
        assertNull(WeightTrend.weekAverage(daily, today.minusDays(7), minDays = 4))
        assertNull(WeightTrend.weekChangePercent(daily, today, minDays = 4))
        assertEquals(-1.0526, WeightTrend.weekChangePercent(daily, today, minDays = 3)!!, 0.001)
    }
}
