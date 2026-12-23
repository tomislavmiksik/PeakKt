package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.domain.energy.MaintenanceHistory
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking

/**
 * What the steps show when they are opened again after onboarding (TOM-125): a back arrow instead
 * of the progress bar, and Save instead of Save and start.
 */
data class ReopenedCalculator(
    /** Calories and macros shows grams on the tiles instead of blocks. */
    val tracking: NutritionTracking = NutritionTracking.Blocks,
    /** The day type whose blocks the weight advice changed, when it opened the calculator. */
    val trendDay: BuiltInDayType? = null,
    /** The step it was opened on: Back there closes it. */
    val firstStep: OnboardingStep = OnboardingStep.Calculator,
    /** Your goal is the last step, with Save (Profile's Goal and pace). */
    val endsAtGoal: Boolean = false,
    /** The food log and weigh-ins Your goal measures maintenance from (TOM-157). */
    val history: MaintenanceHistory? = null,
) {
    val inGrams: Boolean get() = tracking == NutritionTracking.Macros
}
