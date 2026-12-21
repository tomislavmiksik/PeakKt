package dev.tomislavmiksik.peak.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal

/**
 * The step and the answers of About you and Your goal, kept in the [SavedStateHandle] so they
 * survive Android stopping the app in the background (TOM-123). Only plain strings, which the
 * saved state can hold. The calculator's own inputs start again from the goal.
 */
internal object OnboardingSavedState {
    private const val STEP = "onboarding.step"
    private const val SEX = "onboarding.sex"
    private const val AGE = "onboarding.age"
    private const val HEIGHT = "onboarding.height"
    private const val WEIGHT = "onboarding.weight"
    private const val BODY_FAT = "onboarding.bodyFat"
    private const val ACTIVITY = "onboarding.activity"
    private const val GOAL = "onboarding.goal"
    private const val LOSE_PACE = "onboarding.losePace"
    private const val GAIN_PACE = "onboarding.gainPace"
    private const val OWN_KCAL = "onboarding.ownKcal"

    fun save(state: OnboardingState, handle: SavedStateHandle) {
        // The calculator comes back as Your goal: its inputs aren't kept.
        val step = if (state.step == OnboardingStep.Calculator) OnboardingStep.Goal else state.step
        handle[STEP] = step.name
        with(state.aboutYou) {
            handle[SEX] = sex?.name
            handle[AGE] = age
            handle[HEIGHT] = height
            handle[WEIGHT] = weight
            handle[BODY_FAT] = bodyFat
            handle[ACTIVITY] = activity?.name
        }
        handle[GOAL] = state.goal.goal?.name
        handle[LOSE_PACE] = state.goal.pace(WeightGoal.LOSE)?.name
        handle[GAIN_PACE] = state.goal.pace(WeightGoal.GAIN)?.name
        handle[OWN_KCAL] = state.goal.ownKcal
    }

    /** The saved state, or null on a fresh start. */
    fun restore(handle: SavedStateHandle): OnboardingState? {
        val step = handle.get<String>(STEP)?.let(OnboardingStep::valueOf) ?: return null
        val paces = GoalInputs().paces +
            listOfNotNull(
                handle.get<String>(LOSE_PACE)?.let { WeightGoal.LOSE to GoalPace.fromStoredName(it) },
                handle.get<String>(GAIN_PACE)?.let { WeightGoal.GAIN to GoalPace.fromStoredName(it) },
            )
        return OnboardingState(
            step = step,
            aboutYou = AboutYouInputs(
                sex = handle.get<String>(SEX)?.let(Gender::valueOf),
                age = handle[AGE] ?: "",
                height = handle[HEIGHT] ?: "",
                weight = handle[WEIGHT] ?: "",
                bodyFat = handle[BODY_FAT] ?: "",
                activity = handle.get<String>(ACTIVITY)?.let(ActivityLevel::fromStoredName),
            ),
            // Typed answers are back; the read fills in only where the person left a gap.
            isAboutYouLoaded = false,
            goal = GoalInputs(
                goal = handle.get<String>(GOAL)?.let(WeightGoal::valueOf),
                paces = paces,
                ownKcal = handle[OWN_KCAL],
            ),
        )
    }
}
