package dev.tomislavmiksik.peak.core.units

import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitConverterTest {

    private fun tenths(value: Double) = UnitConverter.roundHalfUp(value, 1)

    @Test
    fun `the factors are the exact definitions`() {
        assertEquals(0.45359237, UnitConverter.lbToKg(1.0), 0.0)
        assertEquals(2.54, UnitConverter.inToCm(1.0), 0.0)
        assertEquals(1.609344, UnitConverter.miToKm(1.0), 0.0)
    }

    @Test
    fun `a weight typed in pounds is stored unrounded in kg and comes back the same`() {
        val stored = UnitConverter.weightToKg(207.5, WeightUnit.LBS)
        assertEquals(94.1204, stored, 0.0001)
        assertEquals(207.5, tenths(UnitConverter.weightFromKg(stored, WeightUnit.LBS)), 0.0)
        assertEquals(94.1, tenths(UnitConverter.weightFromKg(stored, WeightUnit.KG)), 0.0)
    }

    @Test
    fun `every weight from 20,0 to 300,0 kg shows the same after kg to lb to kg`() {
        for (tenth in 200..3000) {
            val kg = tenth / 10.0
            val lb = tenths(UnitConverter.kgToLb(kg))
            assertEquals("$kg kg", kg, tenths(UnitConverter.lbToKg(lb)), 0.0)
        }
    }

    @Test
    fun `every pound weight typed shows the same again`() {
        for (tenth in 440..6620) {
            val lb = tenth / 10.0
            assertEquals("$lb lb", lb, tenths(UnitConverter.kgToLb(UnitConverter.lbToKg(lb))), 0.0)
        }
    }

    @Test
    fun `heights round to whole inches before splitting into feet and inches`() {
        assertEquals(FeetAndInches(6, 1), UnitConverter.cmToFeetAndInches(186.0))
        assertEquals(FeetAndInches(6, 0), UnitConverter.cmToFeetAndInches(182.5))
        assertEquals(FeetAndInches(6, 1), UnitConverter.cmToFeetAndInches(185.42))
        // Every height from 100 to 250 cm in steps of 0.1: inches are always 0 to 11.
        for (tenth in 1000..2500) {
            val inches = UnitConverter.cmToFeetAndInches(tenth / 10.0).inches
            assertTrue("${tenth / 10.0} cm gave $inches in", inches in 0..11)
        }
    }

    @Test
    fun `a height typed in feet and inches is stored in cm and 12 inches are refused`() {
        assertEquals(185.42, UnitConverter.feetAndInchesToCm(6, 1)!!, 1e-9)
        assertEquals(FeetAndInches(6, 1), UnitConverter.cmToFeetAndInches(UnitConverter.feetAndInchesToCm(6, 1)!!))
        assertNull(UnitConverter.feetAndInchesToCm(5, 12))
        assertNull(UnitConverter.feetAndInchesToCm(5, -1))
        assertEquals(152.4, UnitConverter.feetAndInchesToCm(5, 0)!!, 1e-9)
        assertEquals(UnitConverter.inToCm(71.0), UnitConverter.feetAndInchesToCm(5, 11)!!, 1e-9)
    }

    @Test
    fun `halves round up`() {
        assertEquals(183.0, UnitConverter.roundHalfUp(182.5, 0), 0.0)
        assertEquals(0.3, UnitConverter.roundHalfUp(0.25, 1), 0.0)
    }
}
