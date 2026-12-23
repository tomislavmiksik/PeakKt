package dev.tomislavmiksik.peak.core.domain.energy

import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MaintenanceMeterTest {

    private val today = LocalDate.of(2026, 12, 23)
    private val formula = 2500.0

    /** Logged [kcal] and a weigh-in on each of the last [days] days, by how many days ago. */
    private fun history(
        days: Int = 35,
        changedDaysAgo: Long? = null,
        weight: (Int) -> Double? = { 90.0 },
        kcal: (Int) -> Double? = { 2400.0 },
    ) = MaintenanceHistory(
        today = today,
        kcalByDay = byDay(days, kcal),
        weightKgByDay = byDay(days, weight),
        targetsChangedOn = changedDaysAgo?.let(today::minusDays),
    )

    private fun byDay(days: Int, value: (Int) -> Double?): Map<LocalDate, Double> =
        (1..days).mapNotNull { n -> value(n)?.let { today.minusDays(n.toLong()) to it } }.toMap()

    private fun measure(history: MaintenanceHistory) = MaintenanceMeter.measure(history, formula)

    private fun assertMeasured(kcal: Double, days: Int, history: MaintenanceHistory) {
        val measured = requireNotNull(measure(history))
        assertEquals(days, measured.days)
        assertEquals(kcal, measured.kcal, 1e-6)
    }

    // region The formula

    @Test
    fun `at a stable weight, maintenance is the average logged kcal`() {
        assertMeasured(2400.0, 28, history { if (it % 2 == 0) 2200.0 else 2600.0 })
    }

    @Test
    fun `losing half a kilo a week adds 550 kcal a day`() {
        // A steady loss, so every 7-day average moves by exactly 0.5 kg a week.
        assertMeasured(2550.0, 28, history(weight = { 90.0 + it * 0.5 / 7 }) { 2000.0 })
        assertMeasured(2550.0, 14, history(days = 21, weight = { 90.0 + it * 0.5 / 7 }) { 2000.0 })
    }

    @Test
    fun `gaining takes the stored energy off`() {
        assertMeasured(2525.0, 28, history(weight = { 90.0 - it * 0.25 / 7 }) { 2800.0 })
    }

    @Test
    fun `one odd weigh-in moves only its week's average`() {
        // 1 kg up yesterday: a seventh of it in the last week's average, over 21 days.
        assertMeasured(2400.0 - 7700.0 / 7 / 21, 28, history(weight = { if (it == 1) 91.0 else 90.0 }))
    }

    // endregion

    // region Which days count

    @Test
    fun `today never counts`() {
        val before = history()
        val withToday = before.copy(
            kcalByDay = before.kcalByDay + (today to 9000.0),
            weightKgByDay = before.weightKgByDay + (today to 120.0),
        )
        assertEquals(measure(before), measure(withToday))
    }

    @Test
    fun `a new food log needs its first week and 14 days`() {
        assertNull(measure(history(days = 0)))
        assertNull(measure(history(days = 20)))
        assertEquals(14, measure(history(days = 21))?.days)
        assertEquals(27, measure(history(days = 34))?.days)
        assertEquals(28, measure(history(days = 50))?.days)
    }

    @Test
    fun `gaps in logging leave the formula from more than a fifth of the days`() {
        // Every third day missing is 67 % logged.
        assertNull(measure(history { if (it % 3 == 0) null else 2400.0 }))
        // Every fifth day missing is 80 %, and the average is of the logged days only.
        assertMeasured(2400.0, 28, history(days = 36) { if (it % 5 == 0) null else 2400.0 })
    }

    @Test
    fun `a window that has the gaps gives way to a shorter one without them`() {
        // Nothing logged 18 to 28 days ago.
        assertEquals(21, measure(history(days = 45) { if (it in 18..28) null else 2400.0 })?.days)
    }

    @Test
    fun `half-logged days count as not logged`() {
        assertNull(measure(history { if (it % 3 == 0) 300.0 else 2400.0 }))
        assertMeasured(2400.0, 28, history { if (it % 7 == 0) 999.0 else 2400.0 })
        // A full day on a low target counts.
        assertMeasured((2400.0 * 24 + 1100.0 * 4) / 28, 28, history { if (it % 7 == 0) 1100.0 else 2400.0 })
        // Half of a small person's maintenance is under 1,000 kcal.
        val small = history { if (it % 7 == 0) 850.0 else 1600.0 }
        assertEquals((1600.0 * 24 + 850.0 * 4) / 28, MaintenanceMeter.measure(small, 1600.0)?.kcal ?: 0.0, 1e-6)
    }

    @Test
    fun `without 4 weigh-ins in the first and last week there is no trend`() {
        assertNull(measure(history(weight = { null })))
        assertNull(measure(history(weight = { if (it in 1..4) null else 90.0 })))
        assertNotNull(measure(history(weight = { if (it in 1..3) null else 90.0 })))
    }

    // endregion

    // region A new target

    @Test
    fun `a new target's first week doesn't count`() {
        // 2 kg of water gone in the first week, then a stable weight.
        val water = { n: Int -> if (n > 28) 92.0 else if (n > 21) 91.0 else 90.0 }
        assertMeasured(2400.0, 21, history(days = 50, changedDaysAgo = 28, weight = water))
    }

    @Test
    fun `until a new target has 14 counted days, the days before it are used`() {
        // Saving a new target today doesn't change the number.
        assertEquals(measure(history(days = 56)), measure(history(days = 56, changedDaysAgo = 0)))
        val dropAfterChange = { n: Int -> if (n <= 20) 88.0 else 90.0 }
        assertMeasured(2400.0, 28, history(days = 56, changedDaysAgo = 20, weight = dropAfterChange))
        assertMeasured(2400.0, 14, history(days = 56, changedDaysAgo = 21, weight = { 90.0 }))
    }

    @Test
    fun `the days before a change are not used forever`() {
        fun loggedUntilChange(daysAgo: Long) =
            history(days = 56, changedDaysAgo = daysAgo) { if (it <= daysAgo) null else 2400.0 }
        assertNotNull(measure(loggedUntilChange(20)))
        assertNull(measure(loggedUntilChange(21)))
    }

    @Test
    fun `a change dated after today is ignored`() {
        assertEquals(measure(history()), measure(history(changedDaysAgo = -3)))
    }

    // endregion

    // region Blend and limits

    @Test
    fun `the measured share grows from a fifth at 14 days to four fifths at 28`() {
        assertEquals(0.2, measure(history(days = 21))?.share ?: 0.0, 1e-9)
        assertFalse(requireNotNull(measure(history(days = 27))).isMostlyMeasured)
        assertEquals(0.5, measure(history(days = 28))?.share ?: 0.0, 1e-9)
        assertTrue(requireNotNull(measure(history(days = 28))).isMostlyMeasured)
        assertEquals(0.8, measure(history(days = 35))?.share ?: 0.0, 1e-9)
    }

    @Test
    fun `absurd logs stay within 30 percent of the formula`() {
        assertMeasured(3250.0, 28, history { 20_000.0 })
        assertMeasured(1750.0, 28, history { 1010.0 })
    }

    // endregion

    // region In the calculator

    private val sample = BodyProfile(
        Sex.MALE, age = 25, heightCm = 186.0, weightKg = 94.1, activity = ActivityLevel.ON_FEET,
    )

    @Test
    fun `the calculator takes the pace off the blend and explains it`() {
        val history = history(weight = { 90.0 + it * 0.5 / 7 }) { 2000.0 }
        val result = EnergyCalculator.calculate(sample, WeightGoal.LOSE, GoalPace.KG_0_5, history)

        // 0.8 × 2,550 + 0.2 × 2,727.3 = 2,585.5
        assertEquals(2590, result.maintenanceKcal)
        assertEquals(2040, result.targetKcal)
        assertEquals(listOf(1980, 2730, 2590, 2040), result.rows.map { it.kcal })
        assertEquals(ExplanationRow.Measured(2590), result.rows[2])
        assertEquals(28, result.measured?.days)
    }

    @Test
    fun `without enough history the calculator is the formula alone`() {
        val alone = EnergyCalculator.calculate(sample, WeightGoal.LOSE, GoalPace.KG_0_5)
        assertNull(alone.measured)
        assertEquals(
            alone,
            EnergyCalculator.calculate(sample, WeightGoal.LOSE, GoalPace.KG_0_5, history(days = 20)),
        )
    }

    @Test
    fun `the floor holds after the blend`() {
        val small =
            BodyProfile(Sex.FEMALE, age = 60, heightCm = 155.0, weightKg = 50.0, activity = ActivityLevel.SITTING)
        val result = EnergyCalculator.calculate(small, WeightGoal.LOSE, GoalPace.KG_0_5, history { 1000.0 })
        assertTrue(result.raisedToFloor)
        assertEquals(1200, result.targetKcal)
    }

    // endregion
}
