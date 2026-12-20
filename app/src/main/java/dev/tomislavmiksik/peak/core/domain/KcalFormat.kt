package dev.tomislavmiksik.peak.core.domain

import kotlin.math.floor

/** kcal as people read them (TOM-116): whole kcal, rounded half up. Stored kcal keep decimals. */
object KcalFormat {

    private const val HALF = 0.5

    fun whole(kcal: Double): Int = floor(kcal + HALF).toInt()
}
