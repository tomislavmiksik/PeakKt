package dev.tomislavmiksik.peak.ui.progress.photos

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

class PhotoComparisonTest {

    private val october = LocalDate.of(2026, 10, 6)
    private val december = LocalDate.of(2026, 12, 6)

    private fun photo(id: Long, date: LocalDate) = StoredPhoto(id, date, PhotoAngle.Front, File("$id.jpg"))

    private fun measured(date: LocalDate, type: MeasurementType, value: Float) =
        Measurement(date = date, timestamp = date.atStartOfDay().toInstant(ZoneOffset.UTC), type = type, value = value)

    private val photos = listOf(photo(3, december), photo(2, october.plusDays(20)), photo(1, october))

    @Test
    fun `the first photo is on the left and the latest on the right`() {
        val comparison = PhotoComparison.of(photos, emptyList())!!
        assertEquals(1L to 3L, comparison.left.id to comparison.right.id)
        assertEquals(61L, comparison.days)
        assertEquals(PhotoChange(missing = setOf(october, december)), comparison.weight)
        assertEquals(PhotoChange(missing = setOf(october, december)), comparison.waist)
    }

    @Test
    fun `one photo has nothing to compare with`() {
        assertNull(PhotoComparison.of(photos.take(1), emptyList()))
    }

    @Test
    fun `chosen photos stay on their side, and one deleted since falls back`() {
        val chosen = PhotoComparison.of(photos, emptyList(), leftId = 1, rightId = 2)!!
        assertEquals(1L to 2L, chosen.left.id to chosen.right.id)
        val deleted = PhotoComparison.of(photos, emptyList(), leftId = 1, rightId = 99)!!
        assertEquals(1L to 3L, deleted.left.id to deleted.right.id)
        // The latest chosen for the left: the right shows the newest other one.
        val latestLeft = PhotoComparison.of(photos, emptyList(), leftId = 3)!!
        assertEquals(3L to 2L, latestLeft.left.id to latestLeft.right.id)
    }

    @Test
    fun `the changes run from the older photo to the newer, also when swapped`() {
        val measurements = listOf(
            measured(october.minusDays(2), MeasurementType.WEIGHT, 97.6f),
            measured(october, MeasurementType.WEIGHT, 97.0f),
            measured(december, MeasurementType.WEIGHT, 94.1f),
            measured(october.plusDays(3), MeasurementType.WAIST, 102f),
            measured(december.minusDays(5), MeasurementType.WAIST, 98f),
        )
        listOf(1L to 3L, 3L to 1L).forEach { (left, right) ->
            val comparison = PhotoComparison.of(photos, measurements, left, right)!!
            assertEquals(-3.2, comparison.weight.value!!, 0.001)
            assertTrue(comparison.weight.nearest.isEmpty())
            assertEquals(-4.0, comparison.waist.value!!, 0.001)
            assertEquals(61L, comparison.days)
        }
    }

    @Test
    fun `a waist entry too far away, or the same for both, gives no change`() {
        val far = listOf(
            measured(october.plusDays(30), MeasurementType.WAIST, 102f),
            measured(december, MeasurementType.WAIST, 98f),
        )
        assertEquals(PhotoChange(missing = setOf(october)), PhotoComparison.of(photos, far)!!.waist)
        val close = listOf(photo(2, october.plusDays(2)), photo(1, october))
        val one = listOf(measured(october, MeasurementType.WAIST, 102f))
        assertEquals(PhotoChange(), PhotoComparison.of(close, one)!!.waist)
    }

    private fun weightChange(older: LocalDate, newer: LocalDate, vararg weighIns: Pair<LocalDate, Float>) =
        PhotoComparison.of(
            listOf(photo(2, newer), photo(1, older)),
            weighIns.map { (date, kg) -> measured(date, MeasurementType.WEIGHT, kg) },
        )!!.weight

    @Test
    fun `without a weigh-in in the week up to a photo, the nearest one within 7 days counts`() {
        val change = weightChange(october, december, october to 97.0f, december.plusDays(4) to 94.0f)
        assertEquals(-3.0, change.value!!, 0.001)
        assertEquals(mapOf(december to december.plusDays(4)), change.nearest)
        // 7 days before the photo is the day before its week.
        val before = weightChange(october, december, october.minusDays(7) to 97.0f, december to 94.0f)
        assertEquals(mapOf(october to october.minusDays(7)), before.nearest)
    }

    @Test
    fun `a weigh-in 8 days away doesn't count, and the photo's day is named`() {
        // Tomislav's weigh-ins: photos of April 25 and August 4 (TOM-174).
        val (april, august) = LocalDate.of(2026, 4, 25) to LocalDate.of(2026, 8, 4)
        val change = weightChange(
            april, august,
            april.minusDays(1) to 97.0f, april.plusDays(2) to 96.8f, LocalDate.of(2026, 7, 18) to 94.0f,
        )
        assertEquals(PhotoChange(missing = setOf(august)), change)
        assertEquals(
            PhotoChange(missing = setOf(october)),
            weightChange(october, december, october.plusDays(8) to 97.0f, december to 94.0f),
        )
    }

    @Test
    fun `the same weigh-in behind both photos gives no change`() {
        val newer = october.plusDays(4)
        assertEquals(PhotoChange(), weightChange(october, newer, october.plusDays(2) to 97.0f))
        assertEquals(PhotoChange(), weightChange(october, newer, october to 97.0f))
        assertEquals(PhotoChange(), weightChange(october, october, october to 97.0f))
    }
}
