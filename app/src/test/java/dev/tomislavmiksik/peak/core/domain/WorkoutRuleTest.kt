package dev.tomislavmiksik.peak.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class WorkoutRuleTest {

    private fun counts(recording: SessionRecording, minutes: Long, seconds: Long = 0) =
        WorkoutRule.isWorkout(recording, Duration.ofMinutes(minutes).plusSeconds(seconds))

    @Test
    fun `a short detected session doesn't count`() = assertFalse(counts(SessionRecording.Automatic, 8))

    @Test
    fun `a long detected session counts`() = assertTrue(counts(SessionRecording.Automatic, 42))

    @Test
    fun `a detected session counts from exactly 20 minutes`() {
        assertFalse(counts(SessionRecording.Automatic, 19, seconds = 59))
        assertTrue(counts(SessionRecording.Automatic, 20))
        assertTrue(counts(SessionRecording.Automatic, 20, seconds = 1))
    }

    @Test
    fun `a session the person recorded counts whatever its length`() {
        assertTrue(counts(SessionRecording.Active, 1))
        assertTrue(counts(SessionRecording.Active, 54))
    }

    @Test
    fun `a session typed in by hand counts whatever its length`() {
        assertTrue(counts(SessionRecording.Manual, 1))
        assertTrue(counts(SessionRecording.Manual, 54))
    }

    @Test
    fun `an unknown recording method is treated like a detected session`() {
        assertFalse(counts(SessionRecording.Unknown, 19, seconds = 59))
        assertTrue(counts(SessionRecording.Unknown, 20))
    }
}
