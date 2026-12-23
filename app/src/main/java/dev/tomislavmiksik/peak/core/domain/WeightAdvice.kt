package dev.tomislavmiksik.peak.core.domain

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
import kotlin.math.floor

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

/** What the last weeks' average weight says about the blocks. Only a suggestion: nothing is saved. */
sealed interface WeightAdvice {
    /** Losing 0.5–1% a week: keep the blocks. */
    data object OnTrack : WeightAdvice

    /** Losing more than 1% a week. */
    data class LosingFast(val change: BlockChange) : WeightAdvice

    /** Little or no loss two weeks in a row; [change] is null when rest days are already low. */
    data class Stalled(val change: BlockChange?) : WeightAdvice
}

/** The weekly weight rules of TOM-102 (change 0034), for a person who wants to lose weight. */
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

    /**
     * The advice for [today] from each day's weigh-in ([daily]), or null when there is none to give:
     * another goal or none, no blocks saved, too few weigh-ins, or a pace no rule covers. Within
     * [HOLD_DAYS] of a change to the blocks, only On track.
     */
    fun advise(daily: Map<LocalDate, Double>, today: LocalDate, plan: WeightPlan): WeightAdvice? =
        verdict(daily, today, plan).takeIf { it == WeightAdvice.OnTrack || !isHeld(today, plan) }

    /** A date after today (the phone's clock was moved) doesn't hold anything. */
    private fun isHeld(today: LocalDate, plan: WeightPlan): Boolean =
        plan.targetsChangedOn != null && ChronoUnit.DAYS.between(plan.targetsChangedOn, today) in 0 until HOLD_DAYS

    private fun verdict(daily: Map<LocalDate, Double>, today: LocalDate, plan: WeightPlan): WeightAdvice? {
        val training = plan.targets(BuiltInDayType.Training)
        val rest = plan.targets(BuiltInDayType.Rest)
        val loss = lossTenths(daily, today)
        if (training == null || rest == null || loss == null) return null
        return when {
            plan.goal != WeightGoal.LOSE -> null
            loss > ON_TRACK_TO_TENTHS ->
                WeightAdvice.LosingFast(carbChange(BuiltInDayType.Training, training, 1, plan))
            // Past the goal weight, nobody should be told to keep losing or to eat less.
            isGoalReached(daily, today, plan) -> null
            loss >= ON_TRACK_FROM_TENTHS -> WeightAdvice.OnTrack
            isSlow(daily, today, plan) && isSlow(daily, today.minusDays(WeightTrend.DAYS_IN_WEEK), plan) ->
                WeightAdvice.Stalled(oneCarbLess(rest, plan))
            else -> null
        }
    }

    /** The week's loss in tenths of a percent, rounded half up; negative for a gain. */
    private fun lossTenths(daily: Map<LocalDate, Double>, end: LocalDate): Int? =
        WeightTrend.weekChangePercent(daily, end, MIN_WEIGH_IN_DAYS)?.let { tenths(-it) }

    private fun tenths(value: Double): Int = floor(value * TENTHS + HALF + FLOAT_NOISE).toInt()

    private fun isGoalReached(daily: Map<LocalDate, Double>, today: LocalDate, plan: WeightPlan): Boolean {
        val average = WeightTrend.weekAverage(daily, today, MIN_WEIGH_IN_DAYS)
        return average != null && plan.goalWeightKg != null && tenths(average) <= tenths(plan.goalWeightKg)
    }

    /** Below 0.5%, or below the person's own pace when that is slower. */
    private fun isSlow(daily: Map<LocalDate, Double>, end: LocalDate, plan: WeightPlan): Boolean {
        val loss = lossTenths(daily, end)
        val before = WeightTrend.weekAverage(daily, end.minusDays(WeightTrend.DAYS_IN_WEEK), MIN_WEIGH_IN_DAYS)
        if (loss == null || before == null) return false
        val ownPace = plan.pace?.let { tenths(it.kgPerWeek / before * PERCENT) } ?: ON_TRACK_FROM_TENTHS
        return loss < minOf(ownPace, ON_TRACK_FROM_TENTHS)
    }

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
