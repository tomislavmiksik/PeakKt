package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets

/*
 * The block calculator's changes to its inputs, shared by onboarding and the calculator opened again
 * later (TOM-125), so both suggest, adjust and save the same way.
 */

private const val KCAL_DIGITS = 4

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
