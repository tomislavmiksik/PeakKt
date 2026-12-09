package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A kind of day with its own block targets. The built-in ones have the ids [TRAINING] and
 * [REST] and no [name] (the UI names them from strings); custom day types (TOM-105) get their
 * own id and a name.
 *
 * The `calc…` columns keep the calculator's inputs that produced the targets, so My regimen can
 * start from them; they are null when the targets were entered by hand.
 */
@Entity(tableName = "day_type")
data class DayType(
    @PrimaryKey
    val id: String,
    val name: String?,
    val proteinBlocks: Int,
    val carbBlocks: Int,
    val fatBlocks: Int,
    val calcKcal: Int?,
    val calcProteinGrams: Int?,
    val calcCarbShare: Int?,
    val sortOrder: Int,
) {
    companion object {
        const val TRAINING = "training"
        const val REST = "rest"
    }
}
