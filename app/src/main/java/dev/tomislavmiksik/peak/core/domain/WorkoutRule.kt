package dev.tomislavmiksik.peak.core.domain

import java.time.Duration

/** How an exercise session got into Health Connect. */
enum class SessionRecording {
    /** The person started and stopped it. */
    Active,

    /** A phone or watch detected it by itself. */
    Automatic,

    /** The person typed it in. */
    Manual,

    /** The app that wrote it didn't say. */
    Unknown,
}

/**
 * The one rule for which exercise sessions are workouts (TOM-130, decided by Tomislav, 2026-12-22).
 * Phones and watches save every short walk as a session, so a session nobody logged counts only
 * from [MINIMUM_UNLOGGED] up. [HealthConnectRepository][dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository]
 * applies it, so its sessions are workouts already; don't filter them again.
 */
object WorkoutRule {
    val MINIMUM_UNLOGGED: Duration = Duration.ofMinutes(20)

    fun isWorkout(recording: SessionRecording, duration: Duration): Boolean = when (recording) {
        SessionRecording.Active, SessionRecording.Manual -> true
        // Nothing shows the person logged an unknown one.
        SessionRecording.Automatic, SessionRecording.Unknown -> duration >= MINIMUM_UNLOGGED
    }
}
