package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.data.local.entity.Gender

/** How active the person is on a usual day (TOM-122). Stored by name. */
enum class ActivityLevel { SITTING, ON_FEET, TRAINING, VERY_ACTIVE }

/** What the person wants their weight to do (TOM-123). Stored by name. */
enum class WeightGoal { LOSE, MAINTAIN, GAIN }

/** How fast to lose or gain; Maintain has none. Stored by name. */
enum class GoalPace { GENTLE, STANDARD }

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
)
