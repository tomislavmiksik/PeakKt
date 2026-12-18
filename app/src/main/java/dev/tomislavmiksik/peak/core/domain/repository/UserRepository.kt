package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    /** The user's profile and goals; defaults until the user saves their own. */
    val user: Flow<User>

    /** The unit settings: kg, cm and km until the person changes them. */
    val units: Flow<Units>

    suspend fun setWeightUnit(unit: WeightUnit)

    /** Height and body lengths; `IN` shows heights as feet and inches. */
    suspend fun setLengthUnit(unit: LengthUnit)

    suspend fun setDistanceUnit(unit: DistanceUnit)
}
