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
    fun `without a goal there is no advice`() {
        listOf(weeks(98.0, 100.0), weeks(99.3, 100.0), weeks(100.0, 100.0, 100.0)).forEach { daily ->
            assertNull(advise(daily, plan(goal = null, pace = null)))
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

    //region Maintain and Gain (TOM-161)
    private val maintain = plan(goal = WeightGoal.MAINTAIN, pace = null)

    /** 0.25 kg a week at 100 kg is 0.25%. */
    private val gain = plan(goal = WeightGoal.GAIN, pace = GoalPace.KG_0_25)

    /** Three weeks ending on 100 × (1 + [last] %) with the week before gaining [before] %; negative for a loss. */
    private fun gains(last: Double, before: Double): Map<LocalDate, Double> =
        weeks(100.0 * (1 + last / 100), 100.0, 100.0 / (1 + before / 100))

    private fun moreOnTraining(advice: WeightAdvice?) {
        assertEquals(BuiltInDayType.Training, advice!!.change!!.dayType)
        assertEquals(Macro.Carb, advice.change!!.macro)
        assertEquals(1, advice.change!!.blocks)
        assertEquals(DayTargets("training", 6, 7, 6, inputs = null), advice.change!!.result)
    }

    private fun lessOnRest(advice: WeightAdvice?) {
        assertEquals(BuiltInDayType.Rest, advice!!.change!!.dayType)
        assertEquals(Macro.Carb, advice.change!!.macro)
        assertEquals(-1, advice.change!!.blocks)
        assertEquals(DayTargets("rest", 6, 5, 6, inputs = null), advice.change!!.result)
    }

    @Test
    fun `maintain is on track within a quarter of a percent, both ends included`() {
        listOf(-0.25, -0.1, 0.0, 0.1, 0.25).forEach { week ->
            assertEquals("$week", WeightAdvice.Steady, advise(gains(week, before = 1.0), maintain))
            assertEquals("$week", WeightAdvice.Steady, advise(gains(week, before = -1.0), maintain))
        }
    }

    @Test
    fun `maintain, losing more than a quarter of a percent two weeks in a row, adds a carb block on training days`() {
        val advice = advise(gains(-0.26, before = -0.26), maintain)

        assertTrue(advice is WeightAdvice.LosingWeight)
        moreOnTraining(advice)
    }

    @Test
    fun `maintain, gaining more than a quarter of a percent two weeks in a row, takes a carb block on rest days`() {
        val advice = advise(gains(0.26, before = 0.26), maintain)

        assertTrue(advice is WeightAdvice.GainingWeight)
        lessOnRest(advice)
    }

    @Test
    fun `maintain, one week outside alone or two in opposite directions, gives no advice`() {
        assertNull(advise(gains(-0.26, before = -0.25), maintain))
        assertNull(advise(gains(0.26, before = 0.25), maintain))
        assertNull(advise(gains(0.5, before = -0.5), maintain))
        assertNull(advise(gains(-0.5, before = 0.5), maintain))
        // No third week to compare with.
        assertNull(advise(weeks(99.0, 100.0), maintain))
    }

    @Test
    fun `maintain leaves the goal weight out`() {
        listOf(90.0, 110.0).forEach { goalKg ->
            val plan = maintain.copy(goalWeightKg = goalKg)
            assertEquals(WeightAdvice.Steady, advise(gains(0.0, before = 0.0), plan))
            assertTrue(advise(gains(-1.0, before = -1.0), plan) is WeightAdvice.LosingWeight)
            assertTrue(advise(gains(1.0, before = 1.0), plan) is WeightAdvice.GainingWeight)
        }
    }

    @Test
    fun `gain is on track within a quarter of the own pace, either way`() {
        // 0.5 kg at 100 kg is 0.5%: 0.38 to 0.62, but over 0.5 is a fast week.
        val halfKilo = gain.copy(pace = GoalPace.KG_0_5)
        listOf(0.38, 0.5).forEach { assertEquals("$it", WeightAdvice.GainingOnPace, advise(gains(it, 1.0), halfKilo)) }
        listOf(0.37, 0.51).forEach { assertNull("$it", advise(gains(it, 0.0), halfKilo)) }
        // 0.25 kg: 0.19 to 0.31.
        listOf(0.19, 0.25, 0.31).forEach {
            assertEquals("$it", WeightAdvice.GainingOnPace, advise(gains(it, 0.0), gain))
        }
        listOf(0.18, 0.32).forEach { assertNull("$it", advise(gains(it, 0.0), gain)) }
    }

    @Test
    fun `gain, under half the own pace two weeks in a row, adds a carb block on training days`() {
        listOf(0.12, 0.0, -0.5).forEach { week ->
            val advice = advise(gains(week, before = 0.12), gain)
            assertTrue("$week", advice is WeightAdvice.GainingSlowly)
            moreOnTraining(advice)
        }
        // Exactly half of 0.5% is not under it.
        val halfKilo = gain.copy(pace = GoalPace.KG_0_5)
        assertNull(advise(gains(0.25, before = 0.0), halfKilo))
        assertTrue(advise(gains(0.24, before = 0.0), halfKilo) is WeightAdvice.GainingSlowly)
    }

    @Test
    fun `gain, one slow week alone gives no advice`() {
        assertNull(advise(gains(0.0, before = 0.13), gain))
        assertNull(advise(weeks(100.0, 100.0), gain))
    }

    @Test
    fun `gain, over half a percent and the own pace two weeks in a row, takes a carb block on rest days`() {
        val advice = advise(gains(0.51, before = 0.51), gain)

        assertTrue(advice is WeightAdvice.GainingFast)
        lessOnRest(advice)
        assertNull(advise(gains(0.5, before = 0.51), gain))
        assertNull(advise(gains(0.51, before = 0.5), gain))
        assertNull(advise(weeks(101.0, 100.0), gain))
    }

    @Test
    fun `gain, over half a percent but not over a faster own pace, is not fast`() {
        // 0.75 kg at 100 kg is 0.75%.
        val faster = gain.copy(pace = GoalPace.KG_0_75)
        assertEquals(WeightAdvice.GainingOnPace, advise(gains(0.75, before = 0.75), faster))
        // Of the week before's 99.2 kg it is 0.76%, so 0.76% is still not over it.
        assertTrue(advise(gains(0.77, before = 0.77), faster) is WeightAdvice.GainingFast)
    }

    @Test
    fun `gain without a saved pace counts as a quarter of a kilo a week`() {
        val noPace = gain.copy(pace = null)
        assertEquals(WeightAdvice.GainingOnPace, advise(gains(0.25, before = 0.25), noPace))
        assertTrue(advise(gains(0.12, before = 0.12), noPace) is WeightAdvice.GainingSlowly)
    }

    @Test
    fun `at or past the goal weight, gain has only the advice for gaining fast`() {
        listOf(100.0, 95.0).forEach { goalKg ->
            val reached = gain.copy(goalWeightKg = goalKg)
            assertNull(advise(weeks(100.0, 100.0, 100.0), reached))
            assertNull(advise(weeks(100.25, 100.0), reached))
            assertTrue(advise(gains(1.0, before = 1.0), reached) is WeightAdvice.GainingFast)
        }
        assertTrue(advise(weeks(100.0, 100.0, 100.0), gain.copy(goalWeightKg = 100.1)) is WeightAdvice.GainingSlowly)
    }

    @Test
    fun `maintain and gain keep rest days that are already low`() {
        fun low(plan: WeightPlan, rest: DayTargets) =
            advise(gains(1.0, before = 1.0), plan.copy(dayTargets = listOf(training, rest)))

        listOf(maintain, gain).forEach { plan ->
            // The same limits as for Lose: 1,290 kcal can't lose a carb block, 1,430 kcal can.
            assertNull(low(plan, DayTargets("rest", 4, 3, 4, inputs = null))!!.change)
            assertNull(low(plan, DayTargets("rest", 8, 0, 8, inputs = null))!!.change)
            assertNull(low(plan, DayTargets("rest", 4, 4, 4, CalculatorInputs(1330, 100, 40)))!!.change)
            assertEquals(3, low(plan, DayTargets("rest", 4, 4, 4, inputs = null))!!.change!!.result.carbBlocks)
        }
    }

    @Test
    fun `maintain and gain wait 14 days after a change too, but still say on track`() {
        listOf(maintain, gain).forEach { plan ->
            fun held(daysAgo: Long) = plan.copy(targetsChangedOn = today.minusDays(daysAgo))
            listOf(gains(-1.0, before = -1.0), gains(1.0, before = 1.0)).forEach { daily ->
                assertNull(advise(daily, held(0)))
                assertNull(advise(daily, held(13)))
                assertTrue(advise(daily, held(14))!!.change != null)
            }
            assertTrue(advise(gains(0.25, before = 0.25), held(0))!!.isOnTrack)
        }
    }

    @Test
    fun `maintain and gain need four days with a weigh-in in every compared week`() {
        listOf(maintain, gain).forEach { plan ->
            assertTrue(advise(weeks(98.0, 99.0, 100.0, days = 4), plan)!!.change != null)
            assertNull(advise(weeks(98.0, 99.0, 100.0, days = 3), plan))
            assertNull(advise(weeks(98.0, 99.0) + (14L..16L).associate { today.minusDays(it) to 100.0 }, plan))
            assertTrue(advise(weeks(100.25, 100.0, days = 4), plan)!!.isOnTrack)
            assertNull(advise(weeks(100.25, 100.0, days = 3), plan))
        }
    }
    //endregion
}
