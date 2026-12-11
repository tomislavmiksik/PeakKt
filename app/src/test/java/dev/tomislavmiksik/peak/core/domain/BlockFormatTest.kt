package dev.tomislavmiksik.peak.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class BlockFormatTest {

    private fun f(blocks: Double) = BlockFormat.format(blocks, Locale.US)

    @Test
    fun `halves read as one-half, whole numbers plain, other values with one decimal`() {
        assertEquals("0", f(0.0))
        assertEquals("½", f(0.5))
        assertEquals("1½", f(1.5))
        assertEquals("4", f(4.0))
        assertEquals("1.6", f(1.6))
        assertEquals("2", f(1.98))
    }

    @Test
    fun `the decimal separator follows the locale`() {
        assertEquals("1,6", BlockFormat.format(1.6, Locale.GERMANY))
    }
}
