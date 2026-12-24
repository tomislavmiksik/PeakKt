package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.averageTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class AverageTimeTest {
    private fun times(vararg texts: String) = texts.map { LocalTime.parse(it) }

    @Test
    fun `bedtimes around midnight average to midnight, not noon`() {
        assertEquals(LocalTime.MIDNIGHT, averageTime(times("23:30", "00:30")))
        assertEquals(LocalTime.of(23, 35), averageTime(times("23:10", "00:00")))
    }

    @Test
    fun `one time is its own average, none has none`() {
        assertEquals(LocalTime.of(6, 48), averageTime(times("06:48")))
        assertNull(averageTime(emptyList()))
        assertNull(averageTime(times("00:00", "12:00")))
    }
}
