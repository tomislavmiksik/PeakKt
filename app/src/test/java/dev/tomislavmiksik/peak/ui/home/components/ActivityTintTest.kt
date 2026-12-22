package dev.tomislavmiksik.peak.ui.home.components

import dev.tomislavmiksik.peak.core.domain.model.ExerciseCategory
import dev.tomislavmiksik.peak.ui.home.model.DaySteps
import dev.tomislavmiksik.peak.ui.theme.extendedDark
import dev.tomislavmiksik.peak.ui.theme.extendedLight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Home's badges and week bars take the tints TOM-146 names. */
class ActivityTintTest {

    private val themes = listOf(extendedLight.data, extendedDark.data)

    @Test
    fun `strength, walking, running and cycling use the activity tint`() {
        val activityCategories = listOf(
            ExerciseCategory.Strength,
            ExerciseCategory.Walking,
            ExerciseCategory.Running,
            ExerciseCategory.Cycling,
        )
        themes.forEach { data ->
            activityCategories.forEach { category ->
                assertEquals("$category", data.activity, category.dataFamily(data))
            }
        }
    }

    @Test
    fun `cardio uses the heart tint`() {
        themes.forEach { data ->
            assertEquals(data.heart, ExerciseCategory.Cardio.dataFamily(data))
        }
    }

    @Test
    fun `other stays neutral`() {
        themes.forEach { data ->
            assertNull(ExerciseCategory.Other.dataFamily(data))
        }
    }

    @Test
    fun `future days and days without steps are neutral stubs`() {
        assertEquals(WeekBarTone.Neutral, day(steps = 0).barTone(GOAL))
        assertEquals(WeekBarTone.Neutral, day(steps = 0, isFuture = true).barTone(GOAL))
    }

    @Test
    fun `days under the goal are soft, today included`() {
        assertEquals(WeekBarTone.Soft, day(steps = 6_100).barTone(GOAL))
        assertEquals(WeekBarTone.Soft, day(steps = 4_200, isToday = true).barTone(GOAL))
        assertEquals(WeekBarTone.Soft, day(steps = GOAL - 1).barTone(GOAL))
    }

    @Test
    fun `days that reached the goal are full`() {
        assertEquals(WeekBarTone.Full, day(steps = GOAL).barTone(GOAL))
        assertEquals(WeekBarTone.Full, day(steps = 12_400).barTone(GOAL))
    }

    private fun day(steps: Long, isToday: Boolean = false, isFuture: Boolean = false) =
        DaySteps(date = LocalDate.of(2026, 12, 21), steps = steps, isToday = isToday, isFuture = isFuture)

    private companion object {
        const val GOAL = 10_000L
    }
}
