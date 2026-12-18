package dev.tomislavmiksik.peak.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class GramFormatTest {

    @Test
    fun `grams read as whole grams, half up`() {
        assertEquals("0", GramFormat.format(0.0))
        assertEquals("13", GramFormat.format(12.5))
        assertEquals("25", GramFormat.format(25.0))
        assertEquals("5", GramFormat.format(4.6))
        assertEquals("4", GramFormat.format(4.4))
    }

    @Test
    fun `negative grams keep their sign and round away from zero at a half`() {
        assertEquals(-13, GramFormat.round(-12.5))
        assertEquals(0, GramFormat.round(-0.2))
    }
}
