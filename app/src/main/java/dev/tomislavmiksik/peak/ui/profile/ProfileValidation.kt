package dev.tomislavmiksik.peak.ui.profile

import dev.tomislavmiksik.peak.core.units.UnitConverter

/** How a typed number stands against its allowed range. */
enum class FieldState {
    /** Nothing typed: the value is cleared. */
    Empty,

    Valid,

    /** Not valid yet, but more digits can still make it valid ("16" on the way to 168): no message. */
    Incomplete,

    /** No more digits can make it valid ("30" for a height in cm): the field shows its message. */
    Invalid,
}

/** Which message the height field shows. */
enum class HeightError { CmRange, FeetInchesRange, Inches }

/** The Edit profile sheet's ranges (TOM-133): height 100–250 cm, inches 0–11, ages 13–100. */
object ProfileValidation {
    val HEIGHT_CM = 100..250
    val FEET = 3..8
    val INCHES = 0 until UnitConverter.INCHES_PER_FOOT
    const val MIN_AGE = 13
    const val MAX_AGE = 100

    /** Birth years for ages 13 to 100 in [currentYear]. */
    fun birthYears(currentYear: Int): IntRange = (currentYear - MAX_AGE)..(currentYear - MIN_AGE)

    fun check(text: String, range: IntRange): FieldState {
        if (text.isEmpty()) return FieldState.Empty
        val value = text.toIntOrNull()
        return when {
            value != null && value in range -> FieldState.Valid
            range.any { it.toString().startsWith(text) } -> FieldState.Incomplete
            else -> FieldState.Invalid
        }
    }

    /** A height typed in centimetres: its state and, when valid, its value. */
    fun heightCm(text: String): Pair<FieldState, Double?> {
        val state = check(text, HEIGHT_CM)
        return state to text.toIntOrNull()?.toDouble()?.takeIf { state == FieldState.Valid }
    }

    /**
     * A height typed in feet and inches. Empty inches count as 0 once feet are typed; the two
     * together must still be 100–250 cm (3 ft 4 in to 8 ft 2 in).
     */
    fun heightFeetInches(feet: String, inches: String): Triple<FieldState, HeightError?, Double?> {
        val inchState = check(inches, INCHES)
        val feetState = check(feet, FEET)
        return when {
            inchState == FieldState.Invalid -> Triple(FieldState.Invalid, HeightError.Inches, null)
            feetState == FieldState.Invalid -> Triple(FieldState.Invalid, HeightError.FeetInchesRange, null)
            feetState == FieldState.Empty && inchState == FieldState.Empty -> Triple(FieldState.Empty, null, null)
            feetState != FieldState.Valid || inchState == FieldState.Incomplete ->
                Triple(FieldState.Incomplete, null, null)

            else -> {
                val cm = UnitConverter.feetAndInchesToCm(feet.toInt(), inches.toIntOrNull() ?: 0)
                if (cm != null && cm >= HEIGHT_CM.first && cm <= HEIGHT_CM.last) {
                    Triple(FieldState.Valid, null, cm)
                } else {
                    Triple(FieldState.Invalid, HeightError.FeetInchesRange, null)
                }
            }
        }
    }
}
