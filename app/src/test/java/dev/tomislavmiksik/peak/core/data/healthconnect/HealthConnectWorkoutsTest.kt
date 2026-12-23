package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import dev.tomislavmiksik.peak.testing.FakeHealthConnectClient
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

/** Which sessions the repository counts as workouts (TOM-130), from Health Connect's own records. */
class HealthConnectWorkoutsTest {

    private val healthConnect = FakeHealthConnectClient()
    private val repository = HealthConnectRepositoryImpl(healthConnect.wrapper)
    private val noon = Instant.parse("2026-12-23T12:00:00Z")
    private val today = LocalDate.of(2026, 12, 23)

    private val detected = Metadata.autoRecorded(Device(type = Device.TYPE_WATCH))
    private val recorded = Metadata.activelyRecorded(Device(type = Device.TYPE_WATCH))
    private val typedIn = Metadata.manualEntry()
    private val unknown = Metadata.unknownRecordingMethod()

    private fun add(
        title: String,
        minutes: Long,
        metadata: Metadata,
        seconds: Long = 0,
        type: Int = ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
    ) = healthConnect.addSession(
        title = title,
        start = noon.plusSeconds(healthConnect.sessions.size.toLong()),
        length = Duration.ofMinutes(minutes).plusSeconds(seconds),
        metadata = metadata,
        type = type,
    )

    /** The day's total (Active tile) and the list (Recent activity) have to agree. */
    private suspend fun assertWorkouts(minutes: Long, vararg titles: String) {
        val snapshot = repository.getTodaySnapshot()
        assertEquals(minutes, snapshot.exerciseDurationMinutes)
        assertEquals(titles.size, snapshot.exerciseCount)
        assertEquals(titles.toSet(), repository.getExerciseSessions(today, today).map { it.title }.toSet())
    }

    @Test
    fun `a short detected walk is left out next to a recorded strength session`() = runTest {
        add("Walk", 8, detected)
        add("Push A", 54, recorded, type = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING)
        assertWorkouts(54, "Push A")
    }

    @Test
    fun `detected walks count from exactly 20 minutes`() = runTest {
        add("Just under", 19, detected, seconds = 59)
        add("Exactly", 20, detected)
        add("Long", 42, detected)
        assertWorkouts(62, "Exactly", "Long")
    }

    @Test
    fun `short sessions the person recorded or typed in count`() = runTest {
        add("Run", 6, recorded, type = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING)
        add("Core", 10, typedIn, type = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING)
        assertWorkouts(16, "Run", "Core")
    }

    @Test
    fun `without a recording method a session counts from 20 minutes`() = runTest {
        add("Short", 15, unknown)
        add("Half an hour", 30, unknown)
        assertWorkouts(30, "Half an hour")
    }

    @Test
    fun `short detected walks don't count, their steps and distance do`() = runTest {
        healthConnect.steps = 6_840
        healthConnect.distanceMeters = 4_900.0
        add("Walk 1", 5, detected)
        add("Walk 2", 12, detected)

        assertWorkouts(0)
        val snapshot = repository.getTodaySnapshot()
        assertEquals(6_840L, snapshot.steps)
        assertEquals(4_900.0, snapshot.distanceMeters, 0.0)
    }
}
