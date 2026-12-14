package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The person's block sizes: how many grams of each macro make one block, and the last meal time
 * ([lastMealMinutes] after midnight, null until set). One row (id 1). Changed in My regimen
 * (TOM-105, TOM-118); onboarding stores the defaults.
 */
@Entity(tableName = "regimen")
data class Regimen(
    @PrimaryKey
    val id: Int = SINGLE_ROW_ID,
    val proteinBlockGrams: Int,
    val carbBlockGrams: Int,
    val fatBlockGrams: Int,
    val lastMealMinutes: Int? = null,
) {
    companion object {
        const val SINGLE_ROW_ID = 1
    }
}
