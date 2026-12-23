package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeightAdvisorTest {

    private val today = LocalDate.of(2026, 12, 23)

    /** 6 / 6 / 6 blocks at 25 / 30 / 10 g: 2,140 kcal. */
    private val training = DayTargets("training", 6, 6, 6, CalculatorInputs(2180, 150, 40))
    private val rest = DayTargets("rest", 6, 6, 6, CalculatorInputs(2180, 150, 40))

    private fun plan(
        goal: WeightGoal? = WeightGoal.LOSE,
        pace: GoalPace? = GoalPace.KG_0_5,
        goalWeightKg: Double? = null,
        dayTargets: List<DayTargets> = listOf(training, rest),
    ) = WeightPlan(goal, pace, goalWeightKg, BlockSizes.DEFAULT, dayTargets)

    /** Weigh-ins on [days] days of each week, newest week first, all at that week's kg. */
    private fun weeks(vararg kg: Double, days: Int = 7): Map<LocalDate, Double> =
        kg.flatMapIndexed { week, value ->
            (0 until days).map { today.minusDays(week * 7L + it) to value.toFloat().toDouble() }
        }.toMap()

    private fun advise(daily: Map<LocalDate, Double>, plan: WeightPlan = plan()) =
        WeightAdvisor.advise(daily, today, plan)

    @Test
    fun `a loss of half to one percent is on track, both ends included after rounding`() {
        listOf(99.55, 99.5, 99.3, 99.0, 98.96).forEach { kg ->
            assertEquals("$kg", WeightAdvice.OnTrack, advise(weeks(kg, 100.0)))
        }
    }

    @Test
    fun `more than one percent suggests one carb block more on training days`() {
        val advice = advise(weeks(98.95, 100.0)) as WeightAdvice.LosingFast

        assertEquals(BuiltInDayType.Training, advice.change.dayType)
        assertEquals(Macro.Carb, advice.change.macro)
        assertEquals(1, advice.change.blocks)
        assertEquals(DayTargets("training", 6, 7, 6, inputs = null), advice.change.result)
    }

    @Test
    fun `under half a percent for two weeks suggests one carb block less on rest days, as exact blocks`() {
        val advice = advise(weeks(99.4, 99.7, 100.0)) as WeightAdvice.Stalled

        assertEquals(BuiltInDayType.Rest, advice.change!!.dayType)
        assertEquals(Macro.Carb, advice.change.macro)
        assertEquals(-1, advice.change.blocks)
        assertEquals(DayTargets("rest", 6, 5, 6, inputs = null), advice.change.result)
    }

    @Test
    fun `no change and gaining count as little or no loss`() {
        assertTrue(advise(weeks(100.0, 100.0, 100.0)) is WeightAdvice.Stalled)
        assertTrue(advise(weeks(101.0, 100.5, 100.0)) is WeightAdvice.Stalled)
    }

    @Test
    fun `just under half a percent is slow, not on track`() {
        assertTrue(advise(weeks(99.56, 100.0, 100.4)) is WeightAdvice.Stalled)
    }

    @Test
    fun `one slow week alone gives no advice`() {
        assertNull(advise(weeks(99.8, 100.0, 101.0)))
        assertNull(advise(weeks(99.8, 100.0)))
    }

    @Test
    fun `slow two weeks ago but on track now is on track`() {
        assertEquals(WeightAdvice.OnTrack, advise(weeks(99.3, 100.0, 100.0)))
    }

    @Test
    fun `each week needs four days with a weigh-in`() {
        assertTrue(advise(weeks(98.0, 100.0, days = 4)) is WeightAdvice.LosingFast)
        assertNull(advise(weeks(98.0, 100.0, days = 3)))
        // Only last week is short.
        assertNull(advise(weeks(98.0) + (7L..9L).associate { today.minusDays(it) to 100.0 }))
        // For two slow weeks, the third week back counts too.
        assertNull(advise(weeks(100.0, 100.0) + (14L..16L).associate { today.minusDays(it) to 100.0 }))
    }

    @Test
    fun `without weigh-ins, or with old ones only, there is no advice`() {
        assertNull(advise(emptyMap()))
        assertNull(advise(weeks(98.0, 100.0).mapKeys { (date, _) -> date.minusDays(21) }))
    }

    @Test
    fun `a missing week between two is never bridged`() {
        val daily = weeks(98.0) + weeks(100.0).mapKeys { (date, _) -> date.minusDays(14) }

        assertNull(advise(daily))
    }

    @Test
    fun `other goals, and no goal, get no advice`() {
        listOf(WeightGoal.MAINTAIN, WeightGoal.GAIN, null).forEach { goal ->
            listOf(weeks(98.0, 100.0), weeks(99.3, 100.0), weeks(100.0, 100.0, 100.0)).forEach { daily ->
                assertNull("$goal", advise(daily, plan(goal = goal, pace = null)))
            }
        }
    }

    @Test
    fun `losing at a chosen pace slower than half a percent is not little or no loss`() {
        // 0.25 kg a week at 100 kg is 0.3 % rounded.
        val asPicked = weeks(99.5, 99.75, 100.0)

        assertNull(advise(asPicked, plan(pace = GoalPace.KG_0_25)))
        assertTrue(advise(asPicked, plan(pace = GoalPace.KG_0_5)) is WeightAdvice.Stalled)
        assertTrue(advise(asPicked, plan(pace = null)) is WeightAdvice.Stalled)
        assertTrue(advise(weeks(99.8, 99.9, 100.0), plan(pace = GoalPace.KG_0_25)) is WeightAdvice.Stalled)
    }

    @Test
    fun `a faster pace doesn't move the one percent limit`() {
        assertTrue(advise(weeks(78.9, 80.0), plan(pace = GoalPace.KG_1)) is WeightAdvice.LosingFast)
    }

    @Test
    fun `at or below the goal weight only losing fast shows`() {
        val slow = weeks(94.1, 94.3, 94.5)

        assertNull(advise(slow, plan(goalWeightKg = 94.1)))
        assertNull(advise(slow, plan(goalWeightKg = 95.0)))
        assertNull(advise(weeks(94.1, 94.7), plan(goalWeightKg = 95.0)))
        assertTrue(advise(weeks(94.1, 95.5), plan(goalWeightKg = 95.0)) is WeightAdvice.LosingFast)
        assertTrue(advise(slow, plan(goalWeightKg = 94.0)) is WeightAdvice.Stalled)
    }

    @Test
    fun `rest days without carbs or near the lowest kcal keep their blocks`() {
        val slow = weeks(100.0, 100.0, 100.0)
        fun restChange(rest: DayTargets) =
            (advise(slow, plan(dayTargets = listOf(training, rest))) as WeightAdvice.Stalled).change

        assertNull(restChange(DayTargets("rest", 8, 0, 8, inputs = null)))
        // 4 / 3 / 4 is 1,290 kcal: one carb block less would be 1,150.
        assertNull(restChange(DayTargets("rest", 4, 3, 4, inputs = null)))
        // 4 / 4 / 4 is 1,430 kcal: one less is 1,290.
        assertEquals(3, restChange(DayTargets("rest", 4, 4, 4, inputs = null))!!.result.carbBlocks)
        // The same blocks saved from 1,330 kcal, what Calories and macros shows: 1,190 after it.
        assertNull(restChange(DayTargets("rest", 4, 4, 4, CalculatorInputs(1330, 100, 40))))
    }

    @Test
    fun `without blocks for training and rest there is no advice`() {
        val daily = weeks(98.0, 100.0)

        assertNull(advise(daily, plan(dayTargets = emptyList())))
        assertNull(advise(daily, plan(dayTargets = listOf(training))))
    }

    @Test
    fun `for 14 days after the blocks changed there is no advice to change them again`() {
        fun held(daysAgo: Long) = plan().copy(targetsChangedOn = today.minusDays(daysAgo))
        val fast = weeks(98.0, 100.0)
        val slow = weeks(100.0, 100.0, 100.0)

        listOf(0L, 1L, 13L).forEach { daysAgo ->
            assertNull("fast, $daysAgo", advise(fast, held(daysAgo)))
            assertNull("slow, $daysAgo", advise(slow, held(daysAgo)))
            assertEquals(WeightAdvice.OnTrack, advise(weeks(99.3, 100.0), held(daysAgo)))
        }
        assertTrue(advise(fast, held(14)) is WeightAdvice.LosingFast)
        assertTrue(advise(slow, held(14)) is WeightAdvice.Stalled)
        // The phone's clock was ahead when the blocks changed.
        assertTrue(advise(fast, held(-3)) is WeightAdvice.LosingFast)
    }
}
