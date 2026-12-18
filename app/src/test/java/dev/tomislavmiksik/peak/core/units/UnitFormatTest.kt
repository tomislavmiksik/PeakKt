package dev.tomislavmiksik.peak.core.units

import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** Strings: unit_weight_lb is "%1$s lb", unit_height_ft_in "%1$s ft %2$s in", and so on. */
class UnitFormatTest {

    private val us = Locale.US

    private fun kg(n: String) = UnitText(R.string.unit_weight_kg, listOf(n))
    private fun lb(n: String) = UnitText(R.string.unit_weight_lb, listOf(n))
    private fun km(n: String) = UnitText(R.string.unit_distance_km, listOf(n))
    private fun mi(n: String) = UnitText(R.string.unit_distance_mi, listOf(n))
    private fun cm(n: String) = UnitText(R.string.unit_height_cm, listOf(n))
    private fun ftIn(feet: String, inches: String) = UnitText(R.string.unit_height_ft_in, listOf(feet, inches))

    @Test
    fun `weight reads in pounds or kilograms to one decimal`() {
        assertEquals(lb("207.5"), UnitFormat.weight(94.1, WeightUnit.LBS, us))
        assertEquals(kg("94.1"), UnitFormat.weight(94.1, WeightUnit.KG, us))
        // A weight typed as 207.5 lb, stored unrounded, reads the same in both units.
        val typed = UnitConverter.lbToKg(207.5)
        assertEquals(lb("207.5"), UnitFormat.weight(typed, WeightUnit.LBS, us))
        assertEquals(kg("94.1"), UnitFormat.weight(typed, WeightUnit.KG, us))
    }

    @Test
    fun `distance reads in miles or kilometres to one decimal`() {
        assertEquals(mi("4.7"), UnitFormat.distance(7_500.0, DistanceUnit.MI, us))
        assertEquals(km("7.5"), UnitFormat.distance(7_500.0, DistanceUnit.KM, us))
        assertEquals(km("0.0"), UnitFormat.distance(0.0, DistanceUnit.KM, us))
    }

    @Test
    fun `height reads in feet and inches, never 12 inches, or whole centimetres rounding halves up`() {
        assertEquals(ftIn("6", "1"), UnitFormat.height(186.0, LengthUnit.IN, us))
        assertEquals(ftIn("6", "0"), UnitFormat.height(182.5, LengthUnit.IN, us))
        assertEquals(cm("186"), UnitFormat.height(186.0, LengthUnit.CM, us))
        assertEquals(cm("183"), UnitFormat.height(182.5, LengthUnit.CM, us))
        // 6 ft 1 in typed is stored as 185.42 cm.
        assertEquals(ftIn("6", "1"), UnitFormat.height(185.42, LengthUnit.IN, us))
        assertEquals(cm("185"), UnitFormat.height(185.42, LengthUnit.CM, us))
    }

    @Test
    fun `the decimal separator follows the locale`() {
        assertEquals(listOf("207,5"), UnitFormat.weight(94.1, WeightUnit.LBS, Locale.GERMANY).args)
        assertEquals(listOf("4,7"), UnitFormat.distance(7_500.0, DistanceUnit.MI, Locale.GERMANY).args)
    }

    @Test
    fun `halves round up in weight and distance`() {
        assertEquals(listOf("0.3"), UnitFormat.weight(0.25, WeightUnit.KG, us).args)
        assertEquals(listOf("0.3"), UnitFormat.distance(250.0, DistanceUnit.KM, us).args)
    }
}
