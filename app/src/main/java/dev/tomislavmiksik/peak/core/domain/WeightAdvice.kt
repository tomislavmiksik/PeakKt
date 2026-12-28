package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.energy.EnergyCalculator
import dev.tomislavmiksik.peak.core.domain.energy.EnergyConfig
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BlockTargets
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign

/** What the person wants their weight to do and the blocks they eat for it (TOM-102). */
data class WeightPlan(
    val goal: WeightGoal?,
    val pace: GoalPace?,
    val goalWeightKg: Double?,
    val blockSizes: BlockSizes,
    val dayTargets: List<DayTargets>,
    /** The day Training's or Rest's targets last changed, or null while they are the first ones. */
    val targetsChangedOn: LocalDate? = null,
)

/**
 * A suggested change of [blocks] (+1 or −1) of [macro] on [dayType], in blocks of [blockSizes].
 * [result] is the whole day type after it, so the calculator can open with those exact blocks
 * (TOM-125): a kcal alone would be split into other blocks.
 */
data class BlockChange(
    val dayType: BuiltInDayType,
    val macro: Macro,
    val blocks: Int,
    val blockSizes: BlockSizes,
    val result: DayTargets,
)

/**
 * What the last weeks' average weight says about the blocks. Only a suggestion: nothing is saved.
 * The first three are for the goal Lose weight, the rest for Maintain and Gain (TOM-161).
 */
sealed interface WeightAdvice {
    /** The change to suggest, or null to keep the blocks. */
    val change: BlockChange? get() = null

    /** It goes as the person wants: keep the blocks. */
    val isOnTrack: Boolean get() = false

    /** Losing 0.5–1% a week. */
    data object OnTrack : WeightAdvice {
        override val isOnTrack = true
    }

    /** Losing more than 1% a week. */
    data class LosingFast(override val change: BlockChange) : WeightAdvice

    /** Little or no loss two weeks in a row; [change] is null when rest days are already low. */
    data class Stalled(override val change: BlockChange?) : WeightAdvice

    /** Maintain, within 0.25% a week. */
    data object Steady : WeightAdvice {
        override val isOnTrack = true
    }

    /** Maintain, but losing more than that two weeks in a row. */
    data class LosingWeight(override val change: BlockChange) : WeightAdvice

    /** Maintain, but gaining more than that two weeks in a row; [change] as in [Stalled]. */
    data class GainingWeight(override val change: BlockChange?) : WeightAdvice

    /** Gain, at about the person's own pace. */
    data object GainingOnPace : WeightAdvice {
        override val isOnTrack = true
    }

    /** Gain, but under half the person's own pace, or losing, two weeks in a row. */
    data class GainingSlowly(override val change: BlockChange) : WeightAdvice

    /** Gain, over 0.5% a week and the person's own pace two weeks in a row; [change] as in [Stalled]. */
    data class GainingFast(override val change: BlockChange?) : WeightAdvice
}

/** The weekly weight rules: TOM-102 (change 0034) to lose weight, TOM-161 (change 0068) to maintain or gain it. */
object WeightAdvisor {

    /** Days with a weigh-in a week needs before its average counts. */
    const val MIN_WEIGH_IN_DAYS = 4

    /**
     * After Training or Rest change, the weigh-ins show the old pace until both compared weeks are
     * new, so for this many days there is no advice to change them again (TOM-125).
     */
    const val HOLD_DAYS = 14L

    // Losses are compared in whole tenths of a percent, as the banner's text gives them.
    private const val TENTHS = 10
    private const val ON_TRACK_FROM_TENTHS = 5
    private const val ON_TRACK_TO_TENTHS = 10
    private const val HALF = 0.5
    private const val PERCENT = 100.0

    // Weights are stored as floats: keeps an exact half from landing just under it.
    private const val FLOAT_NOISE = 1e-4

    // Maintain and Gain compare whole hundredths: 0.25% and half a pace don't fit in tenths.
    private const val HUNDREDTHS = 100
    private const val HUNDREDTHS_NOISE = 1e-3
    private const val STEADY_HUNDREDTHS = 25
    private const val GAINING_FAST_HUNDREDTHS = 50

    /**
     * The advice for [today] from each day's weigh-in ([daily]), or null when there is none to give:
     * no goal, no blocks saved, too few weigh-ins, or a pace no rule covers. Within
     * [HOLD_DAYS] of a change to the blocks, only that it's on track.
     */
    fun advise(daily: Map<LocalDate, Double>, today: LocalDate, plan: WeightPlan): WeightAdvice? =
        verdict(daily, today, plan)?.takeIf { it.isOnTrack || !isHeld(today, plan) }

    /** A date after today (the phone's clock was moved) doesn't hold anything. */
    private fun isHeld(today: LocalDate, plan: WeightPlan): Boolean =
        plan.targetsChangedOn != null && ChronoUnit.DAYS.between(plan.targetsChangedOn, today) in 0 until HOLD_DAYS

    private fun verdict(daily: Map<LocalDate, Double>, today: LocalDate, plan: WeightPlan): WeightAdvice? {
        val training = plan.targets(BuiltInDayType.Training)
        val rest = plan.targets(BuiltInDayType.Rest)
        val loss = lossTenths(daily, today)
        if (training == null || rest == null || loss == null) return null
        val weeks = TwoWeeks(daily, today, plan)
        return when (plan.goal) {
            WeightGoal.LOSE -> when {
                loss > ON_TRACK_TO_TENTHS -> WeightAdvice.LosingFast(oneCarbMore(training, plan))
                // Past the goal weight, nobody should be told to keep losing or to eat less.
                isGoalReached(daily, today, plan) -> null
                loss >= ON_TRACK_FROM_TENTHS -> WeightAdvice.OnTrack
                isSlow(daily, today, plan) && isSlow(daily, today.minusDays(WeightTrend.DAYS_IN_WEEK), plan) ->
                    WeightAdvice.Stalled(oneCarbLess(rest, plan))
                else -> null
            }

            WeightGoal.MAINTAIN -> when {
                weeks.now { abs(gain) <= STEADY_HUNDREDTHS } -> WeightAdvice.Steady
                weeks.both { gain < -STEADY_HUNDREDTHS } -> WeightAdvice.LosingWeight(oneCarbMore(training, plan))
                weeks.both { gain > STEADY_HUNDREDTHS } -> WeightAdvice.GainingWeight(oneCarbLess(rest, plan))
                else -> null
            }

            WeightGoal.GAIN -> when {
                weeks.both { isFastGain } -> WeightAdvice.GainingFast(oneCarbLess(rest, plan))
                // Past the goal weight, nobody should be told to keep gaining or to eat more.
                weeks.now { isFastGain } || isGoalReached(daily, today, plan) -> null
                weeks.now { isAboutPace } -> WeightAdvice.GainingOnPace
                weeks.both { isUnderHalfPace } -> WeightAdvice.GainingSlowly(oneCarbMore(training, plan))
                else -> null
            }

            null -> null
        }
    }

    /** A week's [gain], negative for a loss, and the person's own [pace], in hundredths of a percent. */
    private data class Week(val gain: Int, val pace: Int) {
        val isFastGain get() = gain > maxOf(GAINING_FAST_HUNDREDTHS, pace)
        val isUnderHalfPace get() = gain * 2 < pace

        /** Within a quarter of the pace either way. */
        val isAboutPace get() = gain * 4 in pace * 3..pace * 5
    }

    /** The week ending today and the one before it, each null when it can't be compared. */
    private class TwoWeeks(daily: Map<LocalDate, Double>, today: LocalDate, plan: WeightPlan) {
        private val last = week(daily, today, plan)
        private val before = week(daily, today.minusDays(WeightTrend.DAYS_IN_WEEK), plan)

        fun now(rule: Week.() -> Boolean): Boolean = last != null && last.rule()
        fun both(rule: Week.() -> Boolean): Boolean = now(rule) && before != null && before.rule()
    }

    private fun week(daily: Map<LocalDate, Double>, end: LocalDate, plan: WeightPlan): Week? {
        val gain = WeightTrend.weekChangePercent(daily, end, MIN_WEIGH_IN_DAYS)
        val before = WeightTrend.weekAverage(daily, end.minusDays(WeightTrend.DAYS_IN_WEEK), MIN_WEIGH_IN_DAYS)
        if (gain == null || before == null) return null
        // Without a saved pace, the one the calculator uses for the goal.
        val pace = plan.pace ?: plan.goal?.let(EnergyCalculator::defaultPace)
        return Week(hundredths(gain), hundredths((pace?.kgPerWeek ?: 0.0) / before * PERCENT))
    }

    /** Rounded half away from zero, so a loss and a gain of the same size count the same. */
    private fun hundredths(value: Double): Int =
        (sign(value) * floor(abs(value) * HUNDREDTHS + HALF + HUNDREDTHS_NOISE)).toInt()

    /** The week's loss in tenths of a percent, rounded half up; negative for a gain. */
    private fun lossTenths(daily: Map<LocalDate, Double>, end: LocalDate): Int? =
        WeightTrend.weekChangePercent(daily, end, MIN_WEIGH_IN_DAYS)?.let { tenths(-it) }

    private fun tenths(value: Double): Int = floor(value * TENTHS + HALF + FLOAT_NOISE).toInt()

    private fun isGoalReached(daily: Map<LocalDate, Double>, today: LocalDate, plan: WeightPlan): Boolean {
        val average = WeightTrend.weekAverage(daily, today, MIN_WEIGH_IN_DAYS)
        if (average == null || plan.goalWeightKg == null) return false
        val left = tenths(average) - tenths(plan.goalWeightKg)
        return if (plan.goal == WeightGoal.GAIN) left >= 0 else left <= 0
    }

    /** Below 0.5%, or below the person's own pace when that is slower. */
    private fun isSlow(daily: Map<LocalDate, Double>, end: LocalDate, plan: WeightPlan): Boolean {
        val loss = lossTenths(daily, end)
        val before = WeightTrend.weekAverage(daily, end.minusDays(WeightTrend.DAYS_IN_WEEK), MIN_WEIGH_IN_DAYS)
        if (loss == null || before == null) return false
        val ownPace = plan.pace?.let { tenths(it.kgPerWeek / before * PERCENT) } ?: ON_TRACK_FROM_TENTHS
        return loss < minOf(ownPace, ON_TRACK_FROM_TENTHS)
    }

    private fun oneCarbMore(training: DayTargets, plan: WeightPlan) =
        carbChange(BuiltInDayType.Training, training, 1, plan)

    /** One carb block less, or null without one to take or under the lowest kcal Peak suggests. */
    private fun oneCarbLess(rest: DayTargets, plan: WeightPlan): BlockChange? {
        if (rest.carbBlocks < 1) return null
        val change = carbChange(BuiltInDayType.Rest, rest, -1, plan)
        val sizes = plan.blockSizes
        val blocksKcal = with(change.result) { BlockTargets(proteinBlocks, carbBlocks, fatBlocks, sizes).blocksKcal }
        // Calories and macros counts down from the saved kcal, which can be a little lower.
        val savedKcal = rest.inputs?.kcal?.let { it - BlockCalculator.totalKcal(0, 1, 0, sizes) }
        val lowest = minOf(blocksKcal, savedKcal ?: blocksKcal)
        return change.takeIf { lowest >= EnergyConfig.Default.minimumKcal }
    }

    private fun carbChange(dayType: BuiltInDayType, targets: DayTargets, blocks: Int, plan: WeightPlan) = BlockChange(
        dayType = dayType,
        macro = Macro.Carb,
        blocks = blocks,
        blockSizes = plan.blockSizes,
        // The calculator's inputs describe the blocks before the change, as in My regimen.
        result = targets.copy(carbBlocks = targets.carbBlocks + blocks, inputs = null),
    )

    private fun WeightPlan.targets(dayType: BuiltInDayType): DayTargets? =
        dayTargets.firstOrNull { it.dayTypeId == dayType.id }
}
