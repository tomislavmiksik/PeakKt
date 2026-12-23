package dev.tomislavmiksik.peak.ui.progress.photos

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        assertNull(comparison.weightChangeKg)
        assertNull(comparison.waistChangeCm)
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
            assertEquals(-3.2, comparison.weightChangeKg!!, 0.001)
            assertEquals(-4.0, comparison.waistChangeCm!!, 0.001)
            assertEquals(61L, comparison.days)
        }
    }

    @Test
    fun `a waist entry too far away, or the same for both, gives no change`() {
        val far = listOf(
            measured(october.plusDays(30), MeasurementType.WAIST, 102f),
            measured(december, MeasurementType.WAIST, 98f),
        )
        assertNull(PhotoComparison.of(photos, far)!!.waistChangeCm)
        val close = listOf(photo(2, october.plusDays(2)), photo(1, october))
        val one = listOf(measured(october, MeasurementType.WAIST, 102f))
        assertNull(PhotoComparison.of(close, one)!!.waistChangeCm)
    }
}
