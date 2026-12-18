package dev.tomislavmiksik.peak.ui.home.model

import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.nutrition.DayKind
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** Where Home is in the Health Connect flow. */
enum class HealthConnection {
    /** Status not known yet (first launch of the screen). */
    Checking,

    /** Health Connect missing or outdated. */
    NoApp,

    /** User chose "Not now" on the missing-app prompt. */
    NoAppDismissed,

    /** Installed, but Peak can't read steps. */
    NoAccess,

    /** The system permission sheet is open. */
    Connecting,

    /** The user didn't allow steps in the permission sheet. */
    Denied,

    /** Peak can read steps. */
    Connected,

    /** Health Connect couldn't be reached and there is no earlier data to show. */
    Unavailable,
}

/** What the Today's climb slot shows. */
sealed interface ClimbUiState {
    data class Progress(
        val steps: Long,
        val goal: Long,
        val distanceMeters: Double,
        val lastSyncedAt: Instant?,
        val distanceUnit: DistanceUnit = DistanceUnit.KM,
    ) : ClimbUiState {
        val fraction: Float get() = if (goal <= 0) 0f else steps.toFloat() / goal
        val reachedGoal: Boolean get() = steps >= goal
        val remaining: Long get() = (goal - steps).coerceAtLeast(0)
    }

    data object NoAccess : ClimbUiState
    data object Connecting : ClimbUiState
    data object Denied : ClimbUiState
    data object NoApp : ClimbUiState
    data object Syncing : ClimbUiState
    data object Unavailable : ClimbUiState
    data object Hidden : ClimbUiState
}

/** Values for the 2×2 Today tiles. Zero means no data for that tile. */
data class TodayTiles(
    val sleepMinutes: Long = 0,
    val sleepStart: String? = null,
    val sleepEnd: String? = null,
    val heartRate: Long = 0,
    val totalCalories: Double = 0.0,
    val activeCalories: Double = 0.0,
    val activeMinutes: Long = 0,
    val workouts: Int = 0,
) {
    companion object {
        val NoData = TodayTiles()
    }
}

/**
 * Home's Nutrition today card: blocks, or grams and kcal when [tracking] is Macros (TOM-137).
 * [estimateKcal] and [targetKcal] are the same numbers Nutrition today shows.
 */
data class NutritionToday(
    val dayKind: DayKind,
    val windowEnd: String?,
    val protein: MacroBlocks,
    val carbs: MacroBlocks,
    val fat: MacroBlocks,
    val tracking: NutritionTracking = NutritionTracking.Blocks,
    val estimateKcal: Int = 0,
    val targetKcal: Int = 0,
) {
    val isEmpty: Boolean get() = protein.eaten + carbs.eaten + fat.eaten == 0.0
}

/** Home's card for [NutritionDay]; null when there is no target to count against yet. */
fun NutritionDay.toNutritionToday(tracking: NutritionTracking = NutritionTracking.Blocks): NutritionToday? {
    val targets = targets ?: return null
    fun blocks(macro: Macro) = MacroBlocks(
        eaten = BlockCalculator.toBlocks(eaten[macro], targets.gramsPerBlock(macro)) ?: 0.0,
        target = targets[macro],
        gramsPerBlock = targets.gramsPerBlock(macro),
        eatenGrams = eaten[macro],
    )
    return NutritionToday(
        dayKind = when (dayTypeId) {
            BuiltInDayType.Training.id -> DayKind.Training
            BuiltInDayType.Rest.id -> DayKind.Rest
            else -> DayKind.Other
        },
        // The eating window comes with My regimen (TOM-118).
        windowEnd = null,
        protein = blocks(Macro.Protein),
        carbs = blocks(Macro.Carb),
        fat = blocks(Macro.Fat),
        tracking = tracking,
        estimateKcal = BlockCalculator.estimateKcal(eaten),
        targetKcal = BlockCalculator.totalKcal(targets.protein, targets.carb, targets.fat, targets.sizes),
    )
}

/** One macro on Home's card: [eaten] in blocks and [eatenGrams] in grams, against [target] blocks. */
data class MacroBlocks(
    val eaten: Double,
    val target: Int,
    val gramsPerBlock: Int,
    val eatenGrams: Double = eaten * gramsPerBlock,
) {
    val targetGrams: Int get() = target * gramsPerBlock
}

data class DaySteps(
    val date: LocalDate,
    val steps: Long,
    val isToday: Boolean,
    val isFuture: Boolean,
)

data class WeekSteps(
    val days: List<DaySteps>,
    /** Average steps per day this week (days so far) vs last week, in percent. */
    val changeVsLastWeekPercent: Int?,
) {
    val total: Long get() = days.filterNot { it.isFuture }.sumOf { it.steps }
    val average: Long
        get() = days.count { !it.isFuture }.let { elapsed -> if (elapsed == 0) 0 else total / elapsed }
}

data class WeeklyWeight(
    val averageKg: Double,
    /** Change of the 7-day average vs the 7 days before, in percent. Null without data. */
    val changePercent: Double?,
)

/** Builds Monday-to-Sunday steps for the week of [today], compared with the week before. */
fun buildWeekSteps(stepsByDate: Map<LocalDate, Long>, today: LocalDate): WeekSteps {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val days = (0L until DAYS_IN_WEEK).map { offset ->
        val date = monday.plusDays(offset)
        DaySteps(
            date = date,
            steps = if (date.isAfter(today)) 0 else stepsByDate[date] ?: 0,
            isToday = date == today,
            isFuture = date.isAfter(today),
        )
    }
    val lastWeekTotal = (1L..DAYS_IN_WEEK).sumOf { stepsByDate[monday.minusDays(it)] ?: 0L }
    val week = WeekSteps(days, changeVsLastWeekPercent = null)
    if (lastWeekTotal == 0L) return week
    val lastWeekAverage = lastWeekTotal.toDouble() / DAYS_IN_WEEK
    val change = ((week.average - lastWeekAverage) / lastWeekAverage * PERCENT).roundToInt()
    return week.copy(changeVsLastWeekPercent = change)
}

/** Average of the last 7 days of weigh-ins vs the 7 days before. Null without weigh-ins. */
fun buildWeeklyWeight(measurements: List<Measurement>, today: LocalDate): WeeklyWeight? {
    val weights = measurements.filter { it.type == MeasurementType.WEIGHT }
    fun averageBetween(from: LocalDate, to: LocalDate): Double? = weights
        .filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
        .map { it.value.toDouble() }
        .takeIf { it.isNotEmpty() }
        ?.average()

    val thisWeek = averageBetween(today.minusDays(DAYS_IN_WEEK - 1), today) ?: return null
    val lastWeek = averageBetween(
        today.minusDays(2 * DAYS_IN_WEEK - 1),
        today.minusDays(DAYS_IN_WEEK),
    )
    return WeeklyWeight(
        averageKg = thisWeek,
        changePercent = lastWeek?.let { (thisWeek - it) / it * PERCENT },
    )
}

private const val DAYS_IN_WEEK = 7L
private const val PERCENT = 100
