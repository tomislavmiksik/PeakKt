package dev.tomislavmiksik.peak.core.units

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** A value ready to show: a string such as "%1$s lb" and its formatted numbers. */
data class UnitText(@param:StringRes val resId: Int, val args: List<String>) {
    @Composable
    fun asString(): String = stringResource(resId, *args.toTypedArray())
}

/**
 * Weight, height and distance as text in the person's units: weight to 0.1 kg or lb, height in
 * whole centimetres or feet and whole inches, distance to 0.1 km or mi. Halves round up. Numbers
 * use [Locale]'s decimal separator.
 */
object UnitFormat {

    fun weight(kg: Double, unit: WeightUnit, locale: Locale = Locale.getDefault()): UnitText {
        val number = decimal(UnitConverter.weightFromKg(kg, unit), 1, locale)
        return when (unit) {
            WeightUnit.KG -> UnitText(R.string.unit_weight_kg, listOf(number))
            WeightUnit.LBS -> UnitText(R.string.unit_weight_lb, listOf(number))
        }
    }

    fun height(cm: Double, unit: LengthUnit, locale: Locale = Locale.getDefault()): UnitText = when (unit) {
        LengthUnit.CM -> UnitText(R.string.unit_height_cm, listOf(decimal(cm, 0, locale)))
        LengthUnit.IN -> {
            val (feet, inches) = UnitConverter.cmToFeetAndInches(cm)
            val integer = NumberFormat.getIntegerInstance(locale)
            UnitText(R.string.unit_height_ft_in, listOf(integer.format(feet), integer.format(inches)))
        }
    }

    fun distance(meters: Double, unit: DistanceUnit, locale: Locale = Locale.getDefault()): UnitText {
        val number = decimal(UnitConverter.distanceFromMeters(meters, unit), 1, locale)
        return when (unit) {
            DistanceUnit.KM -> UnitText(R.string.unit_distance_km, listOf(number))
            DistanceUnit.MI -> UnitText(R.string.unit_distance_mi, listOf(number))
        }
    }

    private fun decimal(value: Double, digits: Int, locale: Locale): String =
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = digits
            maximumFractionDigits = digits
            roundingMode = RoundingMode.HALF_UP
        }.format(BigDecimal.valueOf(value).setScale(digits, RoundingMode.HALF_UP))
}
