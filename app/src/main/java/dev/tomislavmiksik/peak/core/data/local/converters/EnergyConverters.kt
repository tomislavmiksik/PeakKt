package dev.tomislavmiksik.peak.core.data.local.converters

import androidx.room.TypeConverter
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal

/**
 * About you and Your goal's answers (TOM-122, TOM-123), stored by name. Change 0018's names
 * read as change 0022's levels and paces, so no migration is needed.
 */
class EnergyConverters {
    @TypeConverter
    fun fromActivityLevel(level: ActivityLevel?): String? = level?.name

    @TypeConverter
    fun toActivityLevel(name: String?): ActivityLevel? = name?.let(ActivityLevel::fromStoredName)

    @TypeConverter
    fun fromWeightGoal(goal: WeightGoal?): String? = goal?.name

    @TypeConverter
    fun toWeightGoal(name: String?): WeightGoal? = name?.let { WeightGoal.valueOf(it) }

    @TypeConverter
    fun fromGoalPace(pace: GoalPace?): String? = pace?.name

    @TypeConverter
    fun toGoalPace(name: String?): GoalPace? = name?.let(GoalPace::fromStoredName)
}
