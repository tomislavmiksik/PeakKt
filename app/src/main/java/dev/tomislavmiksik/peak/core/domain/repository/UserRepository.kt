package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.EnergyProfile
import dev.tomislavmiksik.peak.core.domain.model.GoalChoice
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.ProfileDetails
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

    /** Name, height, birth year and sex; they stay in Peak (TOM-114). */
    suspend fun saveProfile(details: ProfileDetails)

    /** About you and Your goal (TOM-121 to TOM-123); keeps the name and the other goals. */
    suspend fun saveEnergyProfile(profile: EnergyProfile)

    /** Your goal alone (TOM-125); About you's answers stay. */
    suspend fun saveGoal(choice: GoalChoice)

    suspend fun setStepGoal(steps: Int)

    suspend fun setCardioGoalMinutesWeekly(minutes: Int)

    /** The goal weight in kg, unrounded. */
    suspend fun setGoalWeightKg(kg: Double)

    /** Puts back a user and units read earlier: Profile's Undo. */
    suspend fun restore(user: User, units: Units)
}
