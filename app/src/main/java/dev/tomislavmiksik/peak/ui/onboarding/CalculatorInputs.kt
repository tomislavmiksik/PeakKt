package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.EnergyProfile
import dev.tomislavmiksik.peak.core.domain.model.GoalChoice
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import java.time.Clock
import java.time.LocalDate

/*
 * The changes to About you, Your goal and the block calculator, shared by onboarding and the steps
 * opened again later (TOM-125), so both suggest, adjust and save the same way.
 */

private const val KCAL_DIGITS = 4
private const val AGE_DIGITS = 3
private const val DECIMAL_LENGTH = 5

internal fun OnboardingState.withAboutYou(action: OnboardingAction.AboutYou): OnboardingState = copy(
    aboutYou = when (action) {
        is OnboardingAction.AboutYou.Sex -> aboutYou.copy(sex = action.sex)
        is OnboardingAction.AboutYou.Text -> when (action.field) {
            AboutYouField.Age -> aboutYou.copy(age = action.text.digitsOnly(AGE_DIGITS))
            AboutYouField.Height -> aboutYou.copy(height = action.text.decimal())
            AboutYouField.Weight -> aboutYou.copy(weight = action.text.decimal())
            AboutYouField.BodyFat -> aboutYou.copy(bodyFat = action.text.decimal())
        }

        is OnboardingAction.AboutYou.Activity -> aboutYou.copy(activity = action.level)
        OnboardingAction.AboutYou.ToggleBodyFat -> aboutYou.copy(isBodyFatOpen = !aboutYou.isBodyFatOpen)
    },
)

internal fun OnboardingState.withGoalChange(action: OnboardingAction.GoalChange): OnboardingState = copy(
    goal = when (action) {
        is OnboardingAction.PickGoal -> goal.copy(goal = action.goal)
        is OnboardingAction.PickPace -> goal.copy(paces = goal.paces + (action.goal to action.pace))
        is OnboardingAction.ShowWhy -> goal.copy(isWhyOpen = action.show)
        is OnboardingAction.UseOwnKcal ->
            goal.copy(ownKcal = if (action.use) goalEstimate?.targetKcal?.toString().orEmpty() else null)
        is OnboardingAction.OwnKcalChanged ->
            if (goal.isOwn) goal.copy(ownKcal = action.text.digitsOnly(KCAL_DIGITS)) else goal
    },
)

/**
 * The calculator with both day types at the goal's kcal (0018, Decision 3). Coming back with the same
 * kcal keeps what the person did there; a new goal starts it over.
 */
internal fun OnboardingState.atCalculatorFromGoal(): OnboardingState {
    val kcal = goalResult?.targetKcal ?: return this
    return if (calculatorStartKcal == kcal) {
        copy(step = OnboardingStep.Calculator)
    } else {
        copy(
            step = OnboardingStep.Calculator,
            calculatorStartKcal = kcal,
            inputs = BuiltInDayType.entries.associateWith { DayInputs(kcal = kcal.toString()) },
            selectedDay = BuiltInDayType.Training,
        )
    }
}

/** Your goal's answer to save, or null until it can be. */
internal fun OnboardingState.goalChoice(): GoalChoice? {
    val picked = goal.goal
    val kcal = goalResult?.targetKcal
    if (picked == null || kcal == null) return null
    return GoalChoice(picked, goal.pace(picked).takeIf { picked != WeightGoal.MAINTAIN }, kcal, goal.isOwn)
}

/** About you and Your goal to save, or null until both are answered. */
internal fun OnboardingState.energyProfile(clock: Clock): EnergyProfile? {
    val profile = aboutYou.profile
    val choice = goalChoice()
    if (profile == null || choice == null) return null
    return EnergyProfile(
        sex = requireNotNull(aboutYou.sex),
        birthYear = LocalDate.now(clock).year - profile.age,
        heightCm = profile.heightCm,
        activity = profile.activity,
        bodyFatPercent = profile.bodyFatPercent,
        goal = choice.goal,
        pace = choice.pace,
        goalKcal = choice.kcal,
        isOwnKcal = choice.isOwnKcal,
    )
}

/** A weight typed on About you, which is saved as today's weigh-in; one left as pre-filled already is. */
internal val AboutYouInputs.typedWeightKg: Double?
    get() = profile?.weightKg?.takeIf { it != prefilledWeightKg }

/** New calories for the selected day: its split starts over. */
internal fun OnboardingState.withCalories(text: String): OnboardingState =
    withDay(DayInputs(kcal = text.digitsOnly(KCAL_DIGITS)))

/** One block more or fewer; the calories field takes the blocks' new total. */
internal fun OnboardingState.withBlocksAdjusted(macro: Macro, delta: Int): OnboardingState {
    val counts = currentInputs.countsAfter(macro, delta, blockSizes) ?: return this
    return withDay(DayInputs.ofBlocks(counts, blockSizes))
}

private fun OnboardingState.withDay(day: DayInputs) =
    copy(inputs = inputs + (selectedDay to day), saveFailed = false)

/** The first day type that can't be saved, or null. Blocks nobody changed are fine as they are. */
internal fun OnboardingState.dayToFix(): BuiltInDayType? =
    BuiltInDayType.entries.firstOrNull { !inputs.getValue(it).isCurrent && !suggestionFor(it).hasBlocks() }

/** What the screen shows for [day], hand-set blocks included, as targets to save. */
internal fun DayInputs.toTargets(day: BuiltInDayType, sizes: BlockSizes): DayTargets {
    val blocks = suggestion(sizes) as BlockSuggestion.Valid
    val calculatorInputs = CalculatorInputs(
        // The calories field: what was typed, or the blocks' total after − and +.
        kcal = requireNotNull(kcal.toIntOrNull()),
        proteinGrams = blocks.proteinGrams,
        carbShare = BlockCalculator.CARB_PERCENT,
    )
    return DayTargets(day.id, blocks.proteinBlocks, blocks.carbBlocks, blocks.fatBlocks, calculatorInputs)
}

internal fun String.digitsOnly(maxLength: Int) = filter(Char::isDigit).take(maxLength)

/** Digits with at most one decimal separator, a dot or a comma. */
private fun String.decimal(): String {
    var separator = false
    return filter { c ->
        when {
            c.isDigit() -> true
            (c == '.' || c == ',') && !separator -> true.also { separator = true }
            else -> false
        }
    }.take(DECIMAL_LENGTH)
}
