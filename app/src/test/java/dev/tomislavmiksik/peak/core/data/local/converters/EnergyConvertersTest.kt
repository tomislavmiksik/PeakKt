package dev.tomislavmiksik.peak.core.data.local.converters

import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Change 0022: answers stored by change 0018 read as the new levels and paces. */
class EnergyConvertersTest {

    private val converters = EnergyConverters()

    @Test
    fun `0018's activity levels read as the new ones`() {
        assertEquals(ActivityLevel.SITTING, converters.toActivityLevel("TRAINING"))
        assertEquals(ActivityLevel.PHYSICAL_WORK, converters.toActivityLevel("VERY_ACTIVE"))
        assertEquals(ActivityLevel.SITTING, converters.toActivityLevel("SITTING"))
        assertEquals(ActivityLevel.ON_FEET, converters.toActivityLevel("ON_FEET"))
    }

    @Test
    fun `0018's paces read as kg a week`() {
        assertEquals(GoalPace.KG_0_25, converters.toGoalPace("GENTLE"))
        assertEquals(GoalPace.KG_0_5, converters.toGoalPace("STANDARD"))
    }

    @Test
    fun `new values round-trip by name`() {
        for (level in ActivityLevel.entries) {
            assertEquals(level, converters.toActivityLevel(converters.fromActivityLevel(level)))
        }
        for (pace in GoalPace.entries) {
            assertEquals(pace, converters.toGoalPace(converters.fromGoalPace(pace)))
        }
        assertNull(converters.toActivityLevel(null))
        assertNull(converters.toGoalPace(null))
    }
}
