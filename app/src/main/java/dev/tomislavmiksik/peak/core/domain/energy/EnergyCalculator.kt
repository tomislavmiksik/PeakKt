package dev.tomislavmiksik.peak.core.domain.energy

import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import kotlin.math.floor

/** Sex as the equations use it. */
enum class Sex { MALE, FEMALE }

/** The equation the energy at rest came from. */
enum class RestingFormula { MEASURED, CUNNINGHAM, TEN_HAAF, MIFFLIN_ST_JEOR }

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
 * The defaults are the ticket's.
 */
data class EnergyConfig(
    val activityFactors: Map<ActivityLevel, Double> = mapOf(
        ActivityLevel.SITTING to 1.2,
        ActivityLevel.ON_FEET to 1.375,
        ActivityLevel.TRAINING to 1.55,
        ActivityLevel.VERY_ACTIVE to 1.725,
    ),
    val paceKcal: Map<GoalPace, Int> = mapOf(GoalPace.GENTLE to 275, GoalPace.STANDARD to 550),
    /** Never suggest less than this, nor less than the energy at rest (Decision 5). */
    val minimumKcal: Int = 1200,
    val roundingKcal: Int = 10,
    /** The levels whose energy at rest comes from Ten Haaf instead of Mifflin–St Jeor. */
    val athleteLevels: Set<ActivityLevel> = setOf(ActivityLevel.TRAINING, ActivityLevel.VERY_ACTIVE),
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
    data class Pace(
        val goal: WeightGoal,
        val pace: GoalPace,
        val deltaKcal: Int,
        override val kcal: Int,
    ) : ExplanationRow

    /** The target was raised to the floor: the larger of the energy at rest and the minimum. */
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
)

/**
 * Energy needs and goal calories (TOM-121): energy at rest × activity ± pace, rounded to 10 kcal
 * and never below the floor. Pure Kotlin: Onboarding, and later Profile and My regimen, call it.
 */
object EnergyCalculator {

    private const val KJ_PER_KCAL = 4.184
    private const val CM_PER_M = 100.0
    private const val PERCENT = 100.0

    fun calculate(
        profile: BodyProfile,
        goal: WeightGoal,
        pace: GoalPace?,
        config: EnergyConfig = EnergyConfig.Default,
    ): EnergyResult {
        val (formula, resting) = resting(profile, config)
        val factor = config.activityFactors.getValue(profile.activity)
        val maintenance = resting * factor
        val delta = when (goal) {
            WeightGoal.MAINTAIN -> 0
            WeightGoal.LOSE -> -config.paceKcal.getValue(pace ?: GoalPace.STANDARD)
            WeightGoal.GAIN -> config.paceKcal.getValue(pace ?: GoalPace.GENTLE)
        }
        val raw = maintenance + delta
        val floor = maxOf(resting, config.minimumKcal.toDouble())
        val raised = raw < floor
        val target = if (raised) floor else raw

        val rows = buildList {
            add(ExplanationRow.Resting(formula, round(resting, config)))
            add(ExplanationRow.Activity(profile.activity, factor, round(maintenance, config)))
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
        )
    }

    /** The pace a goal starts on when none is picked: Standard to lose, Gentle to gain (design). */
    fun defaultPace(goal: WeightGoal): GoalPace? = when (goal) {
        WeightGoal.LOSE -> GoalPace.STANDARD
        WeightGoal.MAINTAIN -> null
        WeightGoal.GAIN -> GoalPace.GENTLE
    }

    /** The energy at rest, in kcal, and the equation it came from. */
    fun resting(profile: BodyProfile, config: EnergyConfig = EnergyConfig.Default): Pair<RestingFormula, Double> =
        when {
            profile.measuredRestingKcal != null -> RestingFormula.MEASURED to profile.measuredRestingKcal.toDouble()
            profile.bodyFatPercent != null ->
                RestingFormula.CUNNINGHAM to cunningham(profile.weightKg, profile.bodyFatPercent)
            profile.activity in config.athleteLevels -> RestingFormula.TEN_HAAF to tenHaaf(profile)
            else -> RestingFormula.MIFFLIN_ST_JEOR to mifflinStJeor(profile)
        }

    /** Mifflin–St Jeor (1990): 10 × kg + 6.25 × cm − 5 × age, + 5 for men, − 161 for women. */
    fun mifflinStJeor(profile: BodyProfile): Double {
        val base = 10 * profile.weightKg + 6.25 * profile.heightCm - 5 * profile.age
        return base + if (profile.sex == Sex.MALE) 5 else -161
    }

    /**
     * Ten Haaf & Weijs (2014), weight-based, in kJ: 49.940 × kg + 2459.053 × height (m)
     * − 34.014 × age + 799.257 × (male = 1) + 122.502; returned in kcal.
     */
    fun tenHaaf(profile: BodyProfile): Double {
        val male = if (profile.sex == Sex.MALE) 1 else 0
        val kj = 49.940 * profile.weightKg + 2459.053 * (profile.heightCm / CM_PER_M) -
            34.014 * profile.age + 799.257 * male + 122.502
        return kj / KJ_PER_KCAL
    }

    /** Cunningham (1980): 500 + 22 × fat-free mass (kg). */
    fun cunningham(weightKg: Double, bodyFatPercent: Double): Double =
        500 + 22 * weightKg * (1 - bodyFatPercent / PERCENT)

    /** To the nearest [EnergyConfig.roundingKcal], half up. */
    fun round(kcal: Double, config: EnergyConfig = EnergyConfig.Default): Int {
        val step = config.roundingKcal
        return (floor(kcal / step + 0.5) * step).toInt()
    }
}
