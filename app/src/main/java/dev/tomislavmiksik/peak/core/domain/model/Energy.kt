package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.data.local.entity.Gender

/**
 * How active the person's day is outside training (TOM-122, change 0022): training is never
 * counted. Stored by name; [fromStoredName] also reads change 0018's levels.
 */
enum class ActivityLevel {
    SITTING,
    ON_FEET,
    PHYSICAL_WORK,
    ;

    companion object {
        /** 0018's "Training 3–5× a week" described training, so it reads as Mostly sitting. */
        fun fromStoredName(name: String): ActivityLevel = when (name) {
            "TRAINING" -> SITTING
            "VERY_ACTIVE" -> PHYSICAL_WORK
            else -> valueOf(name)
        }
    }
}

/** What the person wants their weight to do (TOM-123). Stored by name. */
enum class WeightGoal { LOSE, MAINTAIN, GAIN }

/**
 * How fast to lose or gain, in kg a week; Maintain has none (change 0022). Stored by name;
 * [fromStoredName] also reads change 0018's Gentle (0.25) and Standard (0.5).
 */
enum class GoalPace(val kgPerWeek: Double) {
    KG_0_25(0.25),
    KG_0_5(0.5),
    KG_0_75(0.75),
    KG_1(1.0),
    ;

    companion object {
        fun fromStoredName(name: String): GoalPace = when (name) {
            "GENTLE" -> KG_0_25
            "STANDARD" -> KG_0_5
            else -> valueOf(name)
        }
    }
}

/** What About you and Your goal save on the profile (TOM-122, TOM-123). Height in cm. */
data class EnergyProfile(
    val sex: Gender,
    val birthYear: Int,
    val heightCm: Double,
    val activity: ActivityLevel,
    val bodyFatPercent: Double?,
    val goal: WeightGoal,
    val pace: GoalPace?,
    val goalKcal: Int,
    /** [goalKcal] is the person's own number, not Peak's estimate. */
    val isOwnKcal: Boolean = false,
)

/** Your goal alone, changed from Profile (TOM-125): the rest of [EnergyProfile] stays as it is. */
data class GoalChoice(val goal: WeightGoal, val pace: GoalPace?, val kcal: Int, val isOwnKcal: Boolean)
