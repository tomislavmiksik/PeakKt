package dev.tomislavmiksik.peak.core.domain.model

/** How active the person is on a usual day (TOM-122). Stored by name. */
enum class ActivityLevel { SITTING, ON_FEET, TRAINING, VERY_ACTIVE }

/** What the person wants their weight to do (TOM-123). Stored by name. */
enum class WeightGoal { LOSE, MAINTAIN, GAIN }

/** How fast to lose or gain; Maintain has none. Stored by name. */
enum class GoalPace { GENTLE, STANDARD }
