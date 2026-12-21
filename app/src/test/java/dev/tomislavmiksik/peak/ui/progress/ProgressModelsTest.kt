package dev.tomislavmiksik.peak.ui.progress

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

/** What Progress's cards are built from (TOM-104, change 0023). */
class ProgressModelsTest {

    private val today = LocalDate.of(2026, 12, 19)
    private val noon = Instant.parse("2026-12-19T12:00:00Z")

    private fun entry(type: MeasurementType, value: Float, daysAgo: Long, hour: Long = 0) = Measurement(
        date = today.minusDays(daysAgo),
        timestamp = noon.minusSeconds(daysAgo * 86_400).plusSeconds(hour * 3_600),
        type = type,
        value = value,
    )

    @Test
    fun `the weight card keeps the latest day's weigh-in and every day for the chart`() {
        val data = buildProgress(
            listOf(
                entry(MeasurementType.WEIGHT, 95.0f, daysAgo = 10),
                entry(MeasurementType.WEIGHT, 94.5f, daysAgo = 3),
                entry(MeasurementType.WEIGHT, 94.2f, daysAgo = 3, hour = 2),
            ),
            today,
            goalKg = null,
        )

        val weight = data.weight!!
        assertEquals(94.2, weight.latestKg, 0.01)
        assertEquals(today.minusDays(3), weight.latestDate)
        assertEquals(listOf(today.minusDays(10), today.minusDays(3)), weight.daily.keys.toList())
    }

    @Test
    fun `each length row keeps its dated history, oldest first`() {
        val data = buildProgress(
            listOf(
                entry(MeasurementType.WAIST, 99.0f, daysAgo = 20),
                entry(MeasurementType.WAIST, 97.5f, daysAgo = 2),
            ),
            today,
            goalKg = null,
        )

        val waist = data.lengths.rows.single { it.type == MeasurementType.WAIST }
        assertEquals(mapOf(today.minusDays(20) to 99.0, today.minusDays(2) to 97.5), waist.history)
        assertEquals(-1.5, waist.changeCm!!, 0.01)
        assertTrue(data.lengths.rows.single { it.type == MeasurementType.CHEST }.history.isEmpty())
    }
}
