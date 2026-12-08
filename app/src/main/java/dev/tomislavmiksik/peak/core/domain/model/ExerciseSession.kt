package dev.tomislavmiksik.peak.core.domain.model

import java.time.Instant

data class ExerciseSession(
    val id: String,
    val title: String?,
    val category: ExerciseCategory,
    val startTime: Instant,
    val endTime: Instant,
    /** User-facing name of the app that recorded the session, e.g. "Hevy". */
    val sourceApp: String?,
)

enum class ExerciseCategory { Strength, Cardio, Walking, Running, Cycling, Other }
