package dev.tomislavmiksik.peak.ui.home.components

import dev.tomislavmiksik.peak.core.domain.model.ExerciseCategory
import dev.tomislavmiksik.peak.ui.home.model.DaySteps
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.DataColors

/**
 * The data tint of a Recent activity category's badge (TOM-146): activity for strength, walking,
 * running and cycling, heart for cardio, and none for Other, which stays neutral.
 */
internal fun ExerciseCategory.dataFamily(data: DataColors): ColorFamily? = when (this) {
    ExerciseCategory.Strength,
    ExerciseCategory.Walking,
    ExerciseCategory.Running,
    ExerciseCategory.Cycling,
    -> data.activity

    ExerciseCategory.Cardio -> data.heart
    ExerciseCategory.Other -> null
}

/** How a day's bar in the Week chart is filled. */
internal enum class WeekBarTone {
    /** A future day or a day without steps: a neutral stub. */
    Neutral,

    /** Steps under the goal: the activity family's soft tint. */
    Soft,

    /** The goal reached: the activity family's colour. */
    Full,
}

internal fun DaySteps.barTone(goal: Long): WeekBarTone = when {
    isFuture || steps == 0L -> WeekBarTone.Neutral
    steps >= goal -> WeekBarTone.Full
    else -> WeekBarTone.Soft
}
