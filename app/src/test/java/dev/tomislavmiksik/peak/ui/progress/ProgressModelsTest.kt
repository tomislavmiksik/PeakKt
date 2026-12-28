package dev.tomislavmiksik.peak.ui.progress

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
            DayRange(today.minusMonths(3), today),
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
            DayRange(today.minusMonths(3), today),
            goalKg = null,
        )

        val waist = data.lengths.rows.single { it.type == MeasurementType.WAIST }
        assertEquals(mapOf(today.minusDays(20) to 99.0, today.minusDays(2) to 97.5), waist.history)
        assertEquals(-1.5, waist.changeCm!!, 0.01)
        assertTrue(data.lengths.rows.single { it.type == MeasurementType.CHEST }.history.isEmpty())
    }

    @Test
    fun `the lengths follow the period, and the latest value stays without an entry in it`() {
        val entries = listOf(
            entry(MeasurementType.WAIST, 99.0f, daysAgo = 40),
            entry(MeasurementType.WAIST, 98.0f, daysAgo = 20),
            entry(MeasurementType.WAIST, 97.0f, daysAgo = 10),
            entry(MeasurementType.WAIST, 96.0f, daysAgo = 0),
        )
        fun waist(from: Long, to: Long) =
            buildProgress(entries, DayRange(today.minusDays(from), today.minusDays(to)), goalKg = null)
                .lengths.rows.single { it.type == MeasurementType.WAIST }

        assertEquals(-3.0, waist(90, 0).changeCm!!, 0.01)
        assertEquals(-2.0, waist(30, 0).changeCm!!, 0.01)
        assertEquals("as of its last day", 97.0, waist(30, 5).latestCm!!, 0.01)
        val empty = waist(9, 1)
        assertEquals(97.0, empty.latestCm!!, 0.01)
        assertNull(empty.changeCm)
        assertTrue(empty.history.isEmpty())
    }

    @Test
    fun `none up to the period's last day is told apart from none at all`() {
        val upToYesterday = DayRange(today.minusMonths(3), today.minusDays(1))
        fun build(vararg entries: Measurement) = buildProgress(entries.toList(), upToYesterday, goalKg = null)
        val weightToday = entry(MeasurementType.WEIGHT, 94.1f, daysAgo = 0)
        val waistToday = entry(MeasurementType.WAIST, 98.5f, daysAgo = 0)

        val onlyWeight = build(weightToday)
        assertNull(onlyWeight.weight)
        assertTrue(onlyWeight.weightStartsLater)
        assertFalse("no measurements on any day", onlyWeight.lengths.startsLater)

        val onlyWaist = build(waistToday)
        assertFalse("no weigh-ins on any day", onlyWaist.weightStartsLater)
        assertNull(onlyWaist.lengths.lastDate)
        assertTrue(onlyWaist.lengths.startsLater)

        val older = build(
            weightToday,
            waistToday,
            entry(MeasurementType.WEIGHT, 95f, daysAgo = 200),
            entry(MeasurementType.WAIST, 99f, daysAgo = 200),
        )
        assertFalse("an older one still shows", older.weightStartsLater || older.lengths.startsLater)
    }

    @Test
    fun `Measurement history opens with measurements up to the period's last day, or with photos (TOM-178)`() {
        fun lengths(vararg entries: Measurement) =
            buildProgress(entries.toList(), DayRange(today.minusMonths(3), today.minusDays(1)), goalKg = null).lengths
        val weighIn = entry(MeasurementType.WEIGHT, 94.1f, daysAgo = 1)
        val none = lengths(weighIn)
        val measured = lengths(weighIn, entry(MeasurementType.WAIST, 98.5f, daysAgo = 1))
        val beforePeriod = lengths(entry(MeasurementType.WAIST, 99f, daysAgo = 200))
        val measuredLater = lengths(weighIn, entry(MeasurementType.WAIST, 98.5f, daysAgo = 0))

        assertFalse("neither", none.hasHistory(hasPhotos = false))
        assertTrue("only photos", none.hasHistory(hasPhotos = true))
        assertTrue("only measurements", measured.hasHistory(hasPhotos = false))
        assertTrue("both", measured.hasHistory(hasPhotos = true))
        assertTrue("only measurements before the period", beforePeriod.hasHistory(hasPhotos = false))
        assertFalse("only measurements after the period", measuredLater.hasHistory(hasPhotos = false))
        assertTrue("and photos", measuredLater.hasHistory(hasPhotos = true))
    }
}
