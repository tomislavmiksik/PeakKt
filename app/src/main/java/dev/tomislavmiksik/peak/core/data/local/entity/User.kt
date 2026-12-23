package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "user")
data class User(
    @PrimaryKey
    val id: Int = 1,

    val name: String? = null,

    val goalSteps: Int = 10_000,
    val goalCalories: Int = 500,
    val goalActiveMinutes: Int = 30,

    /** The goal weight in kg, unrounded; null until the person sets one (TOM-114). */
    val goalWeightKg: Double? = null,

    /** Minutes of cardio a week (TOM-114). */
    @ColumnInfo(defaultValue = "120")
    val goalCardioMinutesWeekly: Int = 120,

    val weightUnit: WeightUnit = WeightUnit.KG,
    val lengthUnit: LengthUnit = LengthUnit.CM,

    /** Height in cm, unrounded. */
    val height: Double? = null,

    /** Only the year is asked for; stored as 1 January of that year. */
    val birthDate: LocalDate? = null,
    val gender: Gender? = null,

    /** From About you (TOM-122); null until onboarding asks. */
    val activityLevel: ActivityLevel? = null,

    /** Body fat in percent from About you, optional (TOM-122). */
    val bodyFatPercent: Double? = null,

    /** From Your goal (TOM-123); [weightGoalPace] is null for Maintain. */
    val weightGoal: WeightGoal? = null,
    val weightGoalPace: GoalPace? = null,

    /** The engine's daily kcal for the goal when it was saved (TOM-121). */
    val goalKcal: Int? = null,

    /** [goalKcal] is the number the person typed over Peak's estimate (TOM-125). */
    @ColumnInfo(defaultValue = "0")
    val goalKcalIsOwn: Boolean = false,

    val createdAt: Instant = Instant.now(),
)


enum class Gender { MALE, FEMALE, OTHER }
