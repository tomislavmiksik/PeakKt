package dev.tomislavmiksik.peak.ui.calculator

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.data.nutrition.MaintenanceHistoryReader
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.energy.MaintenanceHistory
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.GoalChoice
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.onboarding.AboutYouInputs
import dev.tomislavmiksik.peak.ui.onboarding.AboutYouPrefill
import dev.tomislavmiksik.peak.ui.onboarding.BlockCounts
import dev.tomislavmiksik.peak.ui.onboarding.DayInputs
import dev.tomislavmiksik.peak.ui.onboarding.GoalInputs
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingAction
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingState
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingStep
import dev.tomislavmiksik.peak.ui.onboarding.ReopenedCalculator
import dev.tomislavmiksik.peak.ui.onboarding.atCalculatorFromGoal
import dev.tomislavmiksik.peak.ui.onboarding.dayToFix
import dev.tomislavmiksik.peak.ui.onboarding.energyProfile
import dev.tomislavmiksik.peak.ui.onboarding.goalChoice
import dev.tomislavmiksik.peak.ui.onboarding.toTargets
import dev.tomislavmiksik.peak.ui.onboarding.typedWeightKg
import dev.tomislavmiksik.peak.ui.onboarding.withAboutYou
import dev.tomislavmiksik.peak.ui.onboarding.withBlocksAdjusted
import dev.tomislavmiksik.peak.ui.onboarding.withCalories
import dev.tomislavmiksik.peak.ui.onboarding.withGoalChange
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Clock
import javax.inject.Inject

/**
 * Onboarding's About you, Your goal and block calculator, opened again from Profile, My regimen or the
 * weight advice (TOM-125); [CalculatorMode] says on which step. It starts from what is saved, stores
 * nothing before Save, and then only the day types that changed.
 */
@HiltViewModel
@Suppress("TooManyFunctions", "LongParameterList") // Three steps, what they read and their saves.
class CalculatorViewModel @Inject constructor(
    private val regimenRepository: RegimenRepository,
    private val userRepository: UserRepository,
    private val preferences: PeakPreferencesDataSource,
    private val notices: CalculatorNotices,
    private val prefill: AboutYouPrefill,
    private val historyReader: MaintenanceHistoryReader,
    private val measurementRepository: MeasurementRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : BaseViewModel<CalculatorState, CalculatorEvent, CalculatorAction>(initialState = CalculatorState()) {

    private val mode = CalculatorRoute.modeOf(savedStateHandle)
    private var loadJob: Job? = null

    /** The profile as it was when the steps opened, for Undo; null in [CalculatorMode.Blocks]. */
    private var before: ProfileBefore? = null

    /** What the first of several tries to save replaced, so Undo after a retry goes all the way back. */
    private var replaced: SavedTargets? = null

    /** What was typed before Android stopped the app, or the advice's blocks on a first opening. */
    private val start = CalculatorSavedState.restore(savedStateHandle) ?: CalculatorRoute.startOf(savedStateHandle)

    /** The saved targets the screen started from; a day type equal to them isn't saved again. */
    private var stored: Map<BuiltInDayType, DayTargets> = emptyMap()
    private var isStarted = false

    init {
        load()
        viewModelScope.launch {
            stateFlow.collect { if (isStarted) CalculatorSavedState.save(it.steps, savedStateHandle) }
        }
    }

    override fun handleAction(action: CalculatorAction) {
        when (action) {
            is CalculatorAction.Step -> onStep(action.action)
            CalculatorAction.Retry -> load()
            is CalculatorAction.Internal.ProfileLoaded -> onProfileLoaded(action)
            is CalculatorAction.Internal.Loaded -> onLoaded(action.stored)
            CalculatorAction.Internal.LoadFailed -> update { copy(isLoading = false, isError = true) }
            CalculatorAction.Internal.SaveFailed -> updateSteps { copy(isSaving = false, saveFailed = true) }
        }
    }

    private fun onStep(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Back -> goBack()
            is OnboardingAction.AboutYou -> updateSteps { withAboutYou(action) }
            OnboardingAction.AboutYouNext -> updateSteps {
                if (aboutYou.canGoOn) copy(step = OnboardingStep.Goal) else this
            }
            is OnboardingAction.GoalChange -> updateSteps { withGoalChange(action).copy(saveFailed = false) }
            OnboardingAction.GoalContinue ->
                if (mode == CalculatorMode.Goal) saveGoal() else updateSteps { atCalculatorFromGoal() }
            OnboardingAction.ChangeGoal -> updateSteps { copy(step = OnboardingStep.Goal) }
            is OnboardingAction.SelectDay -> updateSteps { copy(selectedDay = action.day) }
            is OnboardingAction.CaloriesChanged -> updateSteps { withCalories(action.text) }
            is OnboardingAction.AdjustBlocks -> updateSteps { withBlocksAdjusted(action.macro, action.delta) }
            OnboardingAction.Save -> save()
            // Onboarding's other steps aren't opened from here.
            else -> Unit
        }
    }

    /** One step back, or out of the calculator from the step it opened on. */
    private fun goBack() {
        val steps = state.steps
        when {
            steps.goal.isWhyOpen -> updateSteps { withGoalChange(OnboardingAction.ShowWhy(false)) }
            state.isLoading || state.isError || steps.step == steps.reopened?.firstStep ->
                sendEvent(CalculatorEvent.Close)
            steps.step == OnboardingStep.Calculator -> updateSteps { copy(step = OnboardingStep.Goal) }
            else -> updateSteps { copy(step = OnboardingStep.AboutYou) }
        }
    }

    /** A failed read is an error with Retry: made-up values would look like the person's own. */
    private fun load() {
        loadJob?.cancel()
        update { copy(isLoading = true, isError = false) }
        loadJob = viewModelScope.launch {
            try {
                if (mode != CalculatorMode.Blocks && before == null) loadProfile()
                combine(
                    regimenRepository.blockSizes,
                    regimenRepository.dayTargets,
                    userRepository.user,
                    preferences.trackingFlow,
                ) { sizes, targets, user, tracking -> StoredBlocks(sizes, targets, user.goalKcal, tracking) }
                    .collect { sendAction(CalculatorAction.Internal.Loaded(it)) }
            } catch (_: SQLException) {
                sendAction(CalculatorAction.Internal.LoadFailed)
            } catch (_: IOException) {
                sendAction(CalculatorAction.Internal.LoadFailed)
            }
        }
    }

    /** About you's saved answers with the newest weight, the saved goal, and what maintenance is measured from. */
    private suspend fun loadProfile() {
        val profile = ProfileBefore(userRepository.user.first(), userRepository.units.first())
        val aboutYou = prefill.read(AboutYouInputs(), profile.user, failOnErrors = true)
        // After the prefill, which first copies new weigh-ins from Health Connect.
        sendAction(CalculatorAction.Internal.ProfileLoaded(profile, aboutYou, historyReader.read()))
    }

    private fun onProfileLoaded(loaded: CalculatorAction.Internal.ProfileLoaded) {
        before = loaded.profile
        val user = loaded.profile.user
        // Without a goal, or with an answer missing, Your goal has no numbers to show.
        // A height Health Connect filled in is shown first, so its numbers aren't a surprise (TOM-140).
        val hasAnswers = loaded.aboutYou.canGoOn && !loaded.aboutYou.isHeightFromHealthConnect
        val startsAtGoal = mode == CalculatorMode.Goal && user.weightGoal != null && hasAnswers
        val firstStep = if (startsAtGoal) OnboardingStep.Goal else OnboardingStep.AboutYou
        val kept = start.kept
        updateSteps {
            copy(
                step = kept?.step ?: firstStep,
                aboutYou = kept?.aboutYou?.withPrefill(loaded.aboutYou) ?: loaded.aboutYou,
                isAboutYouLoaded = true,
                goal = kept?.goal ?: GoalInputs.of(user),
                calculatorStartKcal = kept?.calculatorStartKcal,
                reopened = ReopenedCalculator(
                    firstStep = firstStep,
                    endsAtGoal = mode == CalculatorMode.Goal,
                    history = loaded.history,
                ),
            )
        }
    }

    private fun onLoaded(loaded: StoredBlocks) {
        // Once open, a day type keeps what the person did; the others follow what's saved.
        val edited = if (isStarted) state.steps.inputs.filterValues { !it.isCurrent } else start.edited
        val selectedDay = if (isStarted) state.steps.selectedDay else start.selectedDay
        stored = BuiltInDayType.entries
            .mapNotNull { day -> loaded.targets.firstOrNull { it.dayTypeId == day.id }?.let { day to it } }
            .toMap()
        isStarted = true
        update {
            copy(
                isLoading = false,
                isError = false,
                steps = steps.copy(
                    isLoading = false,
                    selectedDay = selectedDay,
                    blockSizes = loaded.sizes,
                    inputs = BuiltInDayType.entries.associateWith { edited[it] ?: loaded.inputsFor(stored[it]) },
                    reopened = (steps.reopened ?: ReopenedCalculator())
                        .copy(tracking = loaded.tracking, trendDay = start.trendDay),
                ),
            )
        }
    }

    /** The day type as saved; without one, the goal's calories to suggest from, or none to type. */
    private fun StoredBlocks.inputsFor(targets: DayTargets?): DayInputs = when (targets) {
        null -> DayInputs(kcal = goalKcal?.toString().orEmpty())
        else -> DayInputs(
            kcal = targets.kcal(sizes).toString(),
            counts = BlockCounts(targets.proteinBlocks, targets.carbBlocks, targets.fatBlocks),
            isCurrent = true,
        )
    }

    private fun save() {
        val steps = state.steps
        if (state.isLoading || state.isError || steps.isSaving) return
        val dayToFix = steps.dayToFix()
        val changed = if (dayToFix == null) steps.changedTargets() else emptyList()
        when {
            // The current tab is valid (Save is enabled), so this is the other one: show its error.
            dayToFix != null -> updateSteps { copy(selectedDay = dayToFix) }
            changed.isEmpty() && mode == CalculatorMode.Blocks -> sendEvent(CalculatorEvent.Close)
            else -> write { saveBlocks(changed, steps) }
        }
    }

    /** The day types whose blocks or calories differ from the saved ones. */
    private fun OnboardingState.changedTargets(): List<DayTargets> = inputs.filterValues { !it.isCurrent }
        .map { (day, inputs) -> inputs.toTargets(day, blockSizes) to stored[day] }
        .filter { (new, old) -> old == null || !new.isSameAs(old, blockSizes) }
        .map { (new, _) -> new }

    private suspend fun saveBlocks(changed: List<DayTargets>, steps: OnboardingState) {
        if (changed.isNotEmpty()) {
            val undo = regimenRepository.saveTargets(changed)
            if (replaced == null) replaced = SavedTargets(undo)
        }
        if (mode == CalculatorMode.Recalculate) saveProfile(steps)
        replaced?.let { saved ->
            notices.post(SavedBlocks(saved.undo?.let { BlocksUndo(it, before) }, steps.reopened?.inGrams == true))
        }
    }

    /**
     * Goal and pace's Save: only the goal, or About you too when it was asked on the way. Profile then
     * offers new blocks (the blocks themselves stay as they are).
     */
    private fun saveGoal() {
        val steps = state.steps
        val choice = steps.goalChoice()
        val profile = before
        if (choice == null || profile == null || steps.isSaving) return
        val asksAboutYou = steps.reopened?.firstStep == OnboardingStep.AboutYou
        if (!asksAboutYou && choice == profile.user.goalChoice()) {
            sendEvent(CalculatorEvent.Close)
            return
        }
        write {
            if (asksAboutYou) saveProfile(steps) else userRepository.saveGoal(choice)
            notices.post(SavedGoal(profile))
        }
    }

    /** About you and Your goal, and a typed weight as today's weigh-in, as onboarding saves them. */
    private suspend fun saveProfile(steps: OnboardingState) {
        userRepository.saveEnergyProfile(steps.energyProfile(clock) ?: return)
        steps.aboutYou.typedWeightKg?.let { measurementRepository.saveToday(mapOf(MeasurementType.WEIGHT to it)) }
    }

    /** Saves and closes. A save the person started finishes even if they leave at once. */
    private fun write(block: suspend () -> Unit) {
        updateSteps { copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                withContext(NonCancellable) { block() }
                sendEvent(CalculatorEvent.Close)
            } catch (_: SQLException) {
                sendAction(CalculatorAction.Internal.SaveFailed)
            }
        }
    }

    private inline fun update(transform: CalculatorState.() -> CalculatorState) {
        mutableStateFlow.value = state.transform()
    }

    private inline fun updateSteps(transform: OnboardingState.() -> OnboardingState) =
        update { copy(steps = steps.transform()) }
}

/** The calories a day type counts to in Calories and macros: the saved ones, else its blocks'. */
internal fun DayTargets.kcal(sizes: BlockSizes): Int =
    inputs?.kcal ?: BlockCalculator.totalKcal(proteinBlocks, carbBlocks, fatBlocks, sizes)

internal fun DayTargets.hasSameBlocksAs(other: DayTargets): Boolean =
    proteinBlocks == other.proteinBlocks && carbBlocks == other.carbBlocks && fatBlocks == other.fatBlocks

private fun DayTargets.isSameAs(other: DayTargets, sizes: BlockSizes): Boolean =
    hasSameBlocksAs(other) && kcal(sizes) == other.kcal(sizes)

private fun User.goalChoice(): GoalChoice? {
    val goal = weightGoal
    val kcal = goalKcal
    return if (goal == null || kcal == null) null else GoalChoice(goal, weightGoalPace, kcal, goalKcalIsOwn)
}

/** The answer of `RegimenRepository.saveTargets`; [undo] is null when there were no blocks before. */
private class SavedTargets(val undo: TargetsUndo?)

/** What the calculator reads: the regimen, the goal's calories and how Peak shows nutrition. */
data class StoredBlocks(
    val sizes: BlockSizes,
    val targets: List<DayTargets>,
    val goalKcal: Int?,
    val tracking: NutritionTracking,
)

data class CalculatorState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    /** The steps' own state, as in onboarding. */
    val steps: OnboardingState = OnboardingState(
        step = OnboardingStep.Calculator,
        reopened = ReopenedCalculator(),
    ),
)

sealed interface CalculatorEvent {
    /** Back to the screen the calculator was opened from. */
    data object Close : CalculatorEvent
}

sealed interface CalculatorAction {
    /** An action of the steps shared with onboarding. */
    data class Step(val action: OnboardingAction) : CalculatorAction
    data object Retry : CalculatorAction

    sealed interface Internal : CalculatorAction {
        data class ProfileLoaded(
            val profile: ProfileBefore,
            val aboutYou: AboutYouInputs,
            val history: MaintenanceHistory,
        ) : Internal
        data class Loaded(val stored: StoredBlocks) : Internal
        data object LoadFailed : Internal
        data object SaveFailed : Internal
    }
}
