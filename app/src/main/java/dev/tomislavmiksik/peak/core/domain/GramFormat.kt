package dev.tomislavmiksik.peak.core.domain

import kotlin.math.abs
import kotlin.math.floor

/**
 * Grams as people read them in Calories and macros (TOM-137): whole grams, rounded half up, so
 * half a 25 g block (12.5 g) reads "13". Stored grams stay exact.
 */
object GramFormat {

    private const val HALF = 0.5

    /** [grams] rounded to whole grams, half up (12.5 → 13), keeping the sign. */
    fun round(grams: Double): Int {
        val whole = floor(abs(grams) + HALF).toInt()
        return if (grams < 0) -whole else whole
    }

    fun format(grams: Double): String = round(grams).toString()
}
