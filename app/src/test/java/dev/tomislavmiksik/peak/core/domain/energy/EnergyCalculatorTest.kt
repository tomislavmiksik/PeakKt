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
    fun `Ten Haaf in kJ divided by 4,184`() {
        assertEquals(2233.413, EnergyCalculator.tenHaaf(sample(ActivityLevel.TRAINING)), 1e-3)
        // A woman, 30, 165 cm, 60 kg: no 799.257 term.
        val woman = BodyProfile(Sex.FEMALE, 30, 165.0, 60.0, ActivityLevel.TRAINING)
        assertEquals(1471.300, EnergyCalculator.tenHaaf(woman), 1e-3)
    }

    @Test
    fun `Cunningham from fat-free mass`() {
        // 94.1 kg at 21.8 % fat: 73.586 kg fat-free; 500 + 22 × 73.586
        assertEquals(2118.896, EnergyCalculator.cunningham(94.1, 21.8), 1e-3)
    }

    // endregion

    // region Formula choice

    @Test
    fun `sitting and on my feet use Mifflin-St Jeor`() {
        for (level in listOf(ActivityLevel.SITTING, ActivityLevel.ON_FEET)) {
            assertEquals(RestingFormula.MIFFLIN_ST_JEOR, target(sample(level), WeightGoal.MAINTAIN).formula)
        }
    }

    @Test
    fun `training and very active use Ten Haaf`() {
        for (level in listOf(ActivityLevel.TRAINING, ActivityLevel.VERY_ACTIVE)) {
            assertEquals(RestingFormula.TEN_HAAF, target(sample(level), WeightGoal.MAINTAIN).formula)
        }
    }

    @Test
    fun `body fat uses Cunningham, also for active people`() {
        assertEquals(RestingFormula.CUNNINGHAM, target(sample(bodyFat = 21.8), WeightGoal.MAINTAIN).formula)
        assertEquals(
            RestingFormula.CUNNINGHAM,
            target(sample(ActivityLevel.VERY_ACTIVE, bodyFat = 21.8), WeightGoal.MAINTAIN).formula,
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
            ActivityLevel.TRAINING to 3460, // 2233.4 × 1.55 (Ten Haaf)
            ActivityLevel.VERY_ACTIVE to 3850, // 2233.4 × 1.725 (Ten Haaf)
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
        assertEquals(2180, target(sample(), WeightGoal.LOSE, GoalPace.STANDARD).targetKcal)
        assertEquals(2450, target(sample(), WeightGoal.LOSE, GoalPace.GENTLE).targetKcal)
        assertEquals(3000, target(sample(), WeightGoal.GAIN, GoalPace.GENTLE).targetKcal)
        assertEquals(3280, target(sample(), WeightGoal.GAIN, GoalPace.STANDARD).targetKcal)
    }

    @Test
    fun `without a pace, lose is Standard and gain Gentle`() {
        assertEquals(2180, target(sample(), WeightGoal.LOSE).targetKcal)
        assertEquals(3000, target(sample(), WeightGoal.GAIN).targetKcal)
    }

    @Test
    fun `scenario numbers for Ten Haaf and Cunningham`() {
        val training = target(sample(ActivityLevel.TRAINING), WeightGoal.MAINTAIN)
        assertEquals(2230, training.rows[0].kcal)
        assertEquals(3460, training.targetKcal)
        val lean = target(sample(bodyFat = 21.8), WeightGoal.MAINTAIN)
        assertEquals(2120, lean.rows[0].kcal)
        assertEquals(2910, lean.targetKcal)
    }

    // endregion

    // region Explanation rows

    @Test
    fun `the rows lead from rest to the target`() {
        val result = target(sample(), WeightGoal.LOSE, GoalPace.STANDARD)
        assertEquals(
            listOf(
                ExplanationRow.Resting(RestingFormula.MIFFLIN_ST_JEOR, 1980),
                ExplanationRow.Activity(ActivityLevel.ON_FEET, 1.375, 2730),
                ExplanationRow.Pace(WeightGoal.LOSE, GoalPace.STANDARD, -550, 2180),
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
        val lose = target(small, WeightGoal.LOSE, GoalPace.STANDARD)
        assertTrue(lose.raisedToFloor)
        assertEquals(1200, lose.targetKcal)
        assertEquals(
            listOf(1010, 1210, 660, 1200),
            lose.rows.map { it.kcal },
        )
        assertEquals(ExplanationRow.Floor(1200), lose.rows.last())

        val gentle = target(small, WeightGoal.LOSE, GoalPace.GENTLE)
        assertTrue(gentle.raisedToFloor)
        assertEquals(1200, gentle.targetKcal)

        val maintain = target(small, WeightGoal.MAINTAIN)
        assertFalse(maintain.raisedToFloor)
        assertEquals(1210, maintain.targetKcal)
    }

    @Test
    fun `the floor is the energy at rest when that is higher than 1,200`() {
        // Measured 2,000 at rest, sitting: 2,400 − 550 = 1,850 stays; a 1,000 kcal pace would not.
        val config = EnergyConfig(paceKcal = mapOf(GoalPace.GENTLE to 275, GoalPace.STANDARD to 1000))
        val result = EnergyCalculator.calculate(
            sample(ActivityLevel.SITTING, measured = 2000),
            WeightGoal.LOSE,
            GoalPace.STANDARD,
            config,
        )
        assertTrue(result.raisedToFloor)
        assertEquals(2000, result.targetKcal)
    }

    @Test
    fun `the sample's goals are never raised`() {
        for (goal in WeightGoal.entries) {
            for (pace in listOf(GoalPace.GENTLE, GoalPace.STANDARD)) {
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
