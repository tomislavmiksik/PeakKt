package dev.tomislavmiksik.peak.core.domain.energy

import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import kotlin.math.floor

/**
 * Sex as Mifflin–St Jeor uses it: the kcal it adds. The equation has a value for men and one for women;
 * [OTHER] takes the middle, so it is 83 kcal from either (TOM-163).
 */
enum class Sex(val mifflinKcal: Int) { MALE(5), FEMALE(-161), OTHER(-78) }

/** The equation the energy at rest came from; [MIFFLIN_ST_JEOR_MIDDLE] is its value for [Sex.OTHER]. */
enum class RestingFormula { MEASURED, CUNNINGHAM, MIFFLIN_ST_JEOR, MIFFLIN_ST_JEOR_MIDDLE }

/**
 * Who the person is, from About you (TOM-122). [bodyFatPercent] and [measuredRestingKcal] are
 * optional; a measured value (a lab test) wins over every equation.
 */
data class BodyProfile(
    val sex: Sex,
    val age: Int,
    val heightCm: Double,
    val weightKg: Double,
    val activity: ActivityLevel,
    val bodyFatPercent: Double? = null,
    val measuredRestingKcal: Int? = null,
)

/**
 * Every number the engine uses, in one place so they can move to settings later (TOM-121).
 * Activity counts the day outside training only (change 0022).
 */
data class EnergyConfig(
    val activityFactors: Map<ActivityLevel, Double> = mapOf(
        ActivityLevel.SITTING to 1.2,
        ActivityLevel.ON_FEET to 1.375,
        ActivityLevel.PHYSICAL_WORK to 1.5,
    ),
    /** kcal a day for each pace: 275 per 0.25 kg a week (7,700 kcal per kg). */
    val paceKcal: Map<GoalPace, Int> = mapOf(
        GoalPace.KG_0_25 to 275,
        GoalPace.KG_0_5 to 550,
        GoalPace.KG_0_75 to 825,
        GoalPace.KG_1 to 1100,
    ),
    /** Never suggest less than this (change 0022: a plain floor, not the energy at rest). */
    val minimumKcal: Int = 1200,
    val roundingKcal: Int = 10,
) {
    companion object {
        val Default = EnergyConfig()
    }
}

/** One step of "Why this number?": what it is and the kcal after it, rounded to 10. */
sealed interface ExplanationRow {
    val kcal: Int

    data class Resting(val formula: RestingFormula, override val kcal: Int) : ExplanationRow
    data class Activity(val level: ActivityLevel, val factor: Double, override val kcal: Int) : ExplanationRow

    /** The formula's maintenance blended with the measured one (TOM-157). */
    data class Measured(override val kcal: Int) : ExplanationRow
    data class Pace(
        val goal: WeightGoal,
        val pace: GoalPace,
        val deltaKcal: Int,
        override val kcal: Int,
    ) : ExplanationRow

    /** The target was raised to the floor of 1,200 kcal. */
    data class Floor(override val kcal: Int) : ExplanationRow
}

/**
 * The engine's answer. [restingKcal] is unrounded; the kcal values are rounded to 10.
 * [rows] lead from the energy at rest to [targetKcal], so the sheet always agrees with it.
 */
data class EnergyResult(
    val restingKcal: Double,
    val formula: RestingFormula,
    val maintenanceKcal: Int,
    val targetKcal: Int,
    val raisedToFloor: Boolean,
    val rows: List<ExplanationRow>,
    /** The measured part of [maintenanceKcal], or null when it is the formula's alone (TOM-157). */
    val measured: MeasuredMaintenance? = null,
)

/**
 * Energy needs and goal calories (TOM-121): energy at rest × activity ± pace, rounded to 10 kcal
 * and never below 1,200 kcal. With a [MaintenanceHistory] that allows it, energy at rest × activity
 * is blended with the maintenance measured from it (TOM-157). Pure Kotlin.
 */
object EnergyCalculator {

    private const val PERCENT = 100.0

    fun calculate(
        profile: BodyProfile,
        goal: WeightGoal,
        pace: GoalPace?,
        history: MaintenanceHistory? = null,
        config: EnergyConfig = EnergyConfig.Default,
    ): EnergyResult {
        val (formula, resting) = resting(profile)
        val factor = config.activityFactors.getValue(profile.activity)
        val fromFormula = resting * factor
        val measured = history?.let { MaintenanceMeter.measure(it, fromFormula) }
        val maintenance = measured?.blendedWith(fromFormula) ?: fromFormula
        val delta = when (goal) {
            WeightGoal.MAINTAIN -> 0
            WeightGoal.LOSE -> -config.paceKcal.getValue(pace ?: GoalPace.KG_0_5)
            WeightGoal.GAIN -> config.paceKcal.getValue(pace ?: GoalPace.KG_0_25)
        }
        val raw = maintenance + delta
        val floor = config.minimumKcal.toDouble()
        val raised = raw < floor
        val target = if (raised) floor else raw

        val rows = buildList {
            add(ExplanationRow.Resting(formula, round(resting, config)))
            add(ExplanationRow.Activity(profile.activity, factor, round(fromFormula, config)))
            if (measured != null) add(ExplanationRow.Measured(round(maintenance, config)))
            if (delta != 0) {
                add(ExplanationRow.Pace(goal, requireNotNull(pace ?: defaultPace(goal)), delta, round(raw, config)))
            }
            if (raised) add(ExplanationRow.Floor(round(floor, config)))
        }
        return EnergyResult(
            restingKcal = resting,
            formula = formula,
            maintenanceKcal = round(maintenance, config),
            targetKcal = round(target, config),
            raisedToFloor = raised,
            rows = rows,
            measured = measured,
        )
    }

    /** The pace a goal starts on when none is picked: 0.5 kg to lose, 0.25 kg to gain. */
    fun defaultPace(goal: WeightGoal): GoalPace? = when (goal) {
        WeightGoal.LOSE -> GoalPace.KG_0_5
        WeightGoal.MAINTAIN -> null
        WeightGoal.GAIN -> GoalPace.KG_0_25
    }

    /**
     * The person's own daily kcal over the [estimate] (change 0022): never below the floor, and
     * flagged when raised to it. The estimate's rows stay, for "Why this number?".
     */
    fun withOwnTarget(estimate: EnergyResult, ownKcal: Int, config: EnergyConfig = EnergyConfig.Default): EnergyResult {
        val raised = ownKcal < config.minimumKcal
        return estimate.copy(targetKcal = maxOf(ownKcal, config.minimumKcal), raisedToFloor = raised)
    }

    /** The energy at rest, in kcal, and the equation it came from. */
    fun resting(profile: BodyProfile): Pair<RestingFormula, Double> =
        when {
            profile.measuredRestingKcal != null -> RestingFormula.MEASURED to profile.measuredRestingKcal.toDouble()
            profile.bodyFatPercent != null ->
                RestingFormula.CUNNINGHAM to cunningham(profile.weightKg, profile.bodyFatPercent)
            profile.sex == Sex.OTHER -> RestingFormula.MIFFLIN_ST_JEOR_MIDDLE to mifflinStJeor(profile)
            else -> RestingFormula.MIFFLIN_ST_JEOR to mifflinStJeor(profile)
        }

    /** Mifflin–St Jeor (1990): 10 × kg + 6.25 × cm − 5 × age, and [Sex.mifflinKcal]. */
    fun mifflinStJeor(profile: BodyProfile): Double =
        10 * profile.weightKg + 6.25 * profile.heightCm - 5 * profile.age + profile.sex.mifflinKcal

    /** Cunningham (1980): 500 + 22 × fat-free mass (kg). */
    fun cunningham(weightKg: Double, bodyFatPercent: Double): Double =
        500 + 22 * weightKg * (1 - bodyFatPercent / PERCENT)

    /** To the nearest [EnergyConfig.roundingKcal], half up. */
    fun round(kcal: Double, config: EnergyConfig = EnergyConfig.Default): Int {
        val step = config.roundingKcal
        return (floor(kcal / step + 0.5) * step).toInt()
    }
}
