package dev.tomislavmiksik.peak.core.domain.energy

import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnergyCalculatorTest {

    /** The design's sample person: male, 25, 186 cm, 94.1 kg. */
    private fun sample(
        activity: ActivityLevel = ActivityLevel.ON_FEET,
        bodyFat: Double? = null,
        measured: Int? = null,
    ) = BodyProfile(
        Sex.MALE,
        age = 25,
        heightCm = 186.0,
        weightKg = 94.1,
        activity = activity,
        bodyFatPercent = bodyFat,
        measuredRestingKcal = measured,
    )

    /** The floor case: female, 60, 155 cm, 50 kg, mostly sitting. */
    private val small =
        BodyProfile(Sex.FEMALE, age = 60, heightCm = 155.0, weightKg = 50.0, activity = ActivityLevel.SITTING)

    private fun target(profile: BodyProfile, goal: WeightGoal, pace: GoalPace? = null) =
        EnergyCalculator.calculate(profile, goal, pace)

    // region Equations

    @Test
    fun `Mifflin-St Jeor for men and women`() {
        assertEquals(1983.5, EnergyCalculator.mifflinStJeor(sample()), 1e-9)
        // 10 × 50 + 6.25 × 155 − 5 × 60 − 161
        assertEquals(1007.75, EnergyCalculator.mifflinStJeor(small), 1e-9)
    }

    @Test
    fun `Other takes the middle, 83 kcal from men and women`() {
        val (men, women, other) = listOf(Sex.MALE, Sex.FEMALE, Sex.OTHER)
            .map { EnergyCalculator.mifflinStJeor(sample().copy(sex = it)) }
        assertEquals(1900.5, other, 1e-9)
        assertEquals(83.0, men - other, 1e-9)
        assertEquals(83.0, other - women, 1e-9)
    }

    @Test
    fun `Cunningham from fat-free mass`() {
        // 94.1 kg at 21.8 % fat: 73.586 kg fat-free; 500 + 22 × 73.586
        assertEquals(2118.896, EnergyCalculator.cunningham(94.1, 21.8), 1e-3)
    }

    // endregion

    // region Formula choice

    @Test
    fun `every activity level uses Mifflin-St Jeor without body fat`() {
        for (level in ActivityLevel.entries) {
            assertEquals(RestingFormula.MIFFLIN_ST_JEOR, target(sample(level), WeightGoal.MAINTAIN).formula)
        }
    }

    @Test
    fun `body fat uses Cunningham, also for active people`() {
        assertEquals(RestingFormula.CUNNINGHAM, target(sample(bodyFat = 21.8), WeightGoal.MAINTAIN).formula)
        assertEquals(
            RestingFormula.CUNNINGHAM,
            target(sample(ActivityLevel.PHYSICAL_WORK, bodyFat = 21.8), WeightGoal.MAINTAIN).formula,
        )
    }

    @Test
    fun `Other names the middle value only when the equation uses sex`() {
        val other = sample().copy(sex = Sex.OTHER)
        val result = target(other, WeightGoal.LOSE, GoalPace.KG_0_5)
        assertEquals(RestingFormula.MIFFLIN_ST_JEOR_MIDDLE, result.formula)
        assertEquals(listOf(1900, 2610, 2060), result.rows.map { it.kcal })
        assertEquals(
            target(sample(bodyFat = 21.8), WeightGoal.MAINTAIN),
            target(other.copy(bodyFatPercent = 21.8), WeightGoal.MAINTAIN),
        )
    }

    @Test
    fun `a measured resting rate is used as is, over body fat`() {
        val result = target(sample(bodyFat = 21.8, measured = 2000), WeightGoal.MAINTAIN)
        assertEquals(RestingFormula.MEASURED, result.formula)
        assertEquals(2000.0, result.restingKcal, 0.0)
        assertEquals(2750, result.maintenanceKcal) // 2000 × 1.375
    }

    // endregion

    // region Activity levels

    @Test
    fun `every activity level multiplies the energy at rest`() {
        val expected = mapOf(
            ActivityLevel.SITTING to 2380, // 1983.5 × 1.2 (Mifflin)
            ActivityLevel.ON_FEET to 2730, // 1983.5 × 1.375 (Mifflin)
            ActivityLevel.PHYSICAL_WORK to 2980, // 1983.5 × 1.5 (Mifflin), no training on top
        )
        for ((level, kcal) in expected) {
            assertEquals(level.name, kcal, target(sample(level), WeightGoal.MAINTAIN).targetKcal)
        }
    }

    // endregion

    // region Goals and paces: the design's sample case

    @Test
    fun `the sample case gives the design's numbers for all five goals`() {
        val maintain = target(sample(), WeightGoal.MAINTAIN)
        assertEquals(1983.5, maintain.restingKcal, 1e-9)
        assertEquals(1980, EnergyCalculator.round(maintain.restingKcal))
        assertEquals(2730, maintain.targetKcal)
        assertEquals(2450, target(sample(), WeightGoal.LOSE, GoalPace.KG_0_25).targetKcal)
        assertEquals(2180, target(sample(), WeightGoal.LOSE, GoalPace.KG_0_5).targetKcal)
        assertEquals(1900, target(sample(), WeightGoal.LOSE, GoalPace.KG_0_75).targetKcal)
        assertEquals(1630, target(sample(), WeightGoal.LOSE, GoalPace.KG_1).targetKcal)
        assertEquals(3000, target(sample(), WeightGoal.GAIN, GoalPace.KG_0_25).targetKcal)
        assertEquals(3280, target(sample(), WeightGoal.GAIN, GoalPace.KG_0_5).targetKcal)
        assertEquals(3550, target(sample(), WeightGoal.GAIN, GoalPace.KG_0_75).targetKcal)
        assertEquals(3830, target(sample(), WeightGoal.GAIN, GoalPace.KG_1).targetKcal)
    }

    @Test
    fun `Tomislav's case, sitting and losing 0,5 kg a week, lands near 1,800`() {
        // Male, 30, 178 cm, 94 kg: 1,907.5 at rest × 1.2 = 2,289 − 550 = 1,739 → 1,740.
        val tomislav =
            BodyProfile(Sex.MALE, age = 30, heightCm = 178.0, weightKg = 94.0, activity = ActivityLevel.SITTING)
        val result = target(tomislav, WeightGoal.LOSE, GoalPace.KG_0_5)
        assertEquals(1740, result.targetKcal)
        assertEquals(2290, result.maintenanceKcal)
        assertFalse(result.raisedToFloor)
    }

    @Test
    fun `sitting gives the scenario's numbers, and the energy at rest is no floor`() {
        val sitting = sample(ActivityLevel.SITTING)
        assertEquals(2380, target(sitting, WeightGoal.MAINTAIN).targetKcal)
        assertEquals(1830, target(sitting, WeightGoal.LOSE, GoalPace.KG_0_5).targetKcal)
        val fast = target(sitting, WeightGoal.LOSE, GoalPace.KG_1)
        // 1,280 is below the 1,980 at rest but above 1,200: it stands, without the notice.
        assertEquals(1280, fast.targetKcal)
        assertFalse(fast.raisedToFloor)
    }

    @Test
    fun `without a pace, lose is 0,5 kg and gain 0,25 kg`() {
        assertEquals(2180, target(sample(), WeightGoal.LOSE).targetKcal)
        assertEquals(3000, target(sample(), WeightGoal.GAIN).targetKcal)
    }

    @Test
    fun `scenario numbers for physical work and Cunningham`() {
        val work = target(sample(ActivityLevel.PHYSICAL_WORK), WeightGoal.MAINTAIN)
        assertEquals(1980, work.rows[0].kcal)
        assertEquals(2980, work.targetKcal)
        val lean = target(sample(bodyFat = 21.8), WeightGoal.MAINTAIN)
        assertEquals(2120, lean.rows[0].kcal)
        assertEquals(2910, lean.targetKcal)
    }

    // endregion

    // region Explanation rows

    @Test
    fun `the rows lead from rest to the target`() {
        val result = target(sample(), WeightGoal.LOSE, GoalPace.KG_0_5)
        assertEquals(
            listOf(
                ExplanationRow.Resting(RestingFormula.MIFFLIN_ST_JEOR, 1980),
                ExplanationRow.Activity(ActivityLevel.ON_FEET, 1.375, 2730),
                ExplanationRow.Pace(WeightGoal.LOSE, GoalPace.KG_0_5, -550, 2180),
            ),
            result.rows,
        )
        assertEquals(result.targetKcal, result.rows.last().kcal)
    }

    @Test
    fun `maintain has no pace row`() {
        val rows = target(sample(), WeightGoal.MAINTAIN).rows
        assertEquals(2, rows.size)
        assertEquals(2730, rows.last().kcal)
    }

    // endregion

    // region Floor

    @Test
    fun `a goal below 1,200 kcal is raised to it, with a floor row`() {
        val lose = target(small, WeightGoal.LOSE, GoalPace.KG_0_5)
        assertTrue(lose.raisedToFloor)
        assertEquals(1200, lose.targetKcal)
        assertEquals(
            listOf(1010, 1210, 660, 1200),
            lose.rows.map { it.kcal },
        )
        assertEquals(ExplanationRow.Floor(1200), lose.rows.last())

        val gentle = target(small, WeightGoal.LOSE, GoalPace.KG_0_25)
        assertTrue(gentle.raisedToFloor)
        assertEquals(1200, gentle.targetKcal)

        val maintain = target(small, WeightGoal.MAINTAIN)
        assertFalse(maintain.raisedToFloor)
        assertEquals(1210, maintain.targetKcal)
    }

    @Test
    fun `the floor is a plain 1,200, not the energy at rest`() {
        // Measured 2,000 at rest, sitting: 2,400 − 1,100 = 1,300 stays below the energy at rest.
        val result = target(sample(ActivityLevel.SITTING, measured = 2000), WeightGoal.LOSE, GoalPace.KG_1)
        assertFalse(result.raisedToFloor)
        assertEquals(1300, result.targetKcal)
    }

    @Test
    fun `an own number replaces the target, never below 1,200`() {
        val estimate = target(sample(), WeightGoal.LOSE, GoalPace.KG_0_5)
        val own = EnergyCalculator.withOwnTarget(estimate, 1800)
        assertEquals(1800, own.targetKcal)
        assertFalse(own.raisedToFloor)
        assertEquals(estimate.rows, own.rows)
        val low = EnergyCalculator.withOwnTarget(estimate, 1000)
        assertEquals(1200, low.targetKcal)
        assertTrue(low.raisedToFloor)
    }

    @Test
    fun `the sample's goals are never raised`() {
        for (goal in WeightGoal.entries) {
            for (pace in GoalPace.entries) {
                assertFalse(target(sample(), goal, pace).raisedToFloor)
            }
        }
    }

    // endregion

    @Test
    fun `rounding is to 10 kcal, half up`() {
        assertEquals(1980, EnergyCalculator.round(1983.5))
        assertEquals(1990, EnergyCalculator.round(1985.0))
        assertEquals(1980, EnergyCalculator.round(1984.99))
    }
}
