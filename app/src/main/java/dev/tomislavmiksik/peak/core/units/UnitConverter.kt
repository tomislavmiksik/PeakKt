package dev.tomislavmiksik.peak.core.units

import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import java.math.BigDecimal
import java.math.RoundingMode

/** A height in whole feet and inches; [inches] is 0 to 11. */
data class FeetAndInches(val feet: Int, val inches: Int)

/**
 * Converts between metric, which Peak stores, and the units the person picked. The factors are the
 * exact definitions. Nothing here rounds except [cmToFeetAndInches] and [roundHalfUp]; values typed
 * in lb or feet and inches are stored unrounded, so they show the same again.
 */
object UnitConverter {
    const val KG_PER_LB = 0.45359237
    const val CM_PER_IN = 2.54
    const val KM_PER_MI = 1.609344
    const val INCHES_PER_FOOT = 12
    private const val METERS_PER_KM = 1000.0

    fun kgToLb(kg: Double): Double = kg / KG_PER_LB
    fun lbToKg(lb: Double): Double = lb * KG_PER_LB
    fun cmToIn(cm: Double): Double = cm / CM_PER_IN
    fun inToCm(inches: Double): Double = inches * CM_PER_IN
    fun kmToMi(km: Double): Double = km / KM_PER_MI
    fun miToKm(mi: Double): Double = mi * KM_PER_MI

    /** A weight in kilograms, in [unit]. */
    fun weightFromKg(kg: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> kg
        WeightUnit.LBS -> kgToLb(kg)
    }

    /** A weight typed in [unit], in kilograms for storing. */
    fun weightToKg(value: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> value
        WeightUnit.LBS -> lbToKg(value)
    }

    /** A distance in metres, in kilometres or miles. */
    fun distanceFromMeters(meters: Double, unit: DistanceUnit): Double {
        val km = meters / METERS_PER_KM
        return when (unit) {
            DistanceUnit.KM -> km
            DistanceUnit.MI -> kmToMi(km)
        }
    }

    /**
     * Rounds to whole inches first, then splits, so 182.5 cm (71.85 in) is 6 ft 0 in, never
     * 5 ft 12 in.
     */
    fun cmToFeetAndInches(cm: Double): FeetAndInches {
        val totalInches = roundHalfUp(cmToIn(cm), 0).toInt()
        return FeetAndInches(totalInches / INCHES_PER_FOOT, totalInches % INCHES_PER_FOOT)
    }

    /** A height typed as feet and inches, in centimetres; null when inches aren't 0 to 11. */
    fun feetAndInchesToCm(feet: Int, inches: Int): Double? {
        if (feet < 0 || inches !in 0 until INCHES_PER_FOOT) return null
        return inToCm((feet * INCHES_PER_FOOT + inches).toDouble())
    }

    /** A height in centimetres for storing, from what was typed in [unit]. */
    fun heightToCm(value: Double, unit: LengthUnit): Double = when (unit) {
        LengthUnit.CM -> value
        LengthUnit.IN -> inToCm(value)
    }

    /** Rounds halves up (182.5 to 183); `NumberFormat` on its own rounds them to even. */
    fun roundHalfUp(value: Double, digits: Int): Double =
        BigDecimal.valueOf(value).setScale(digits, RoundingMode.HALF_UP).toDouble()
}
