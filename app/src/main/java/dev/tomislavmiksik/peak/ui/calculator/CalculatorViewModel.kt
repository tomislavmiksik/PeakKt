package dev.tomislavmiksik.peak.ui.calculator

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.onboarding.BlockCounts
import dev.tomislavmiksik.peak.ui.onboarding.DayInputs
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingAction
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingState
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingStep
import dev.tomislavmiksik.peak.ui.onboarding.ReopenedCalculator
import dev.tomislavmiksik.peak.ui.onboarding.dayToFix
import dev.tomislavmiksik.peak.ui.onboarding.toTargets
import dev.tomislavmiksik.peak.ui.onboarding.withBlocksAdjusted
import dev.tomislavmiksik.peak.ui.onboarding.withCalories
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/**
 * Onboarding's block calculator, opened again from My regimen or the weight advice (TOM-125). It
 * starts from the saved blocks, stores nothing before Save, and then only the day types that changed.
 */
@HiltViewModel
class CalculatorViewModel @Inject constructor(
    private val regimenRepository: RegimenRepository,
    private val userRepository: UserRepository,
    private val preferences: PeakPreferencesDataSource,
    private val notices: CalculatorNotices,
    private val savedStateHandle: SavedStateHandle,
) : BaseViewModel<CalculatorState, CalculatorEvent, CalculatorAction>(initialState = CalculatorState()) {

    private var loadJob: Job? = null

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
            is CalculatorAction.Internal.Loaded -> onLoaded(action.stored)
            CalculatorAction.Internal.LoadFailed -> update { copy(isLoading = false, isError = true) }
            CalculatorAction.Internal.SaveFailed -> updateSteps { copy(isSaving = false, saveFailed = true) }
        }
    }

    private fun onStep(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Back -> sendEvent(CalculatorEvent.Close)
            is OnboardingAction.SelectDay -> updateSteps { copy(selectedDay = action.day) }
            is OnboardingAction.CaloriesChanged -> updateSteps { withCalories(action.text) }
            is OnboardingAction.AdjustBlocks -> updateSteps { withBlocksAdjusted(action.macro, action.delta) }
            OnboardingAction.Save -> save()
            // Onboarding's other steps aren't opened from here.
            else -> Unit
        }
    }

    /** A failed read is an error with Retry: made-up blocks would look like the person's own. */
    private fun load() {
        loadJob?.cancel()
        update { copy(isLoading = true, isError = false) }
        loadJob = combine(
            regimenRepository.blockSizes,
            regimenRepository.dayTargets,
            userRepository.user,
            preferences.trackingFlow,
        ) { sizes, targets, user, tracking -> StoredBlocks(sizes, targets, user.goalKcal, tracking) }
            .onEach { trySendAction(CalculatorAction.Internal.Loaded(it)) }
            .catch { e ->
                if (e !is SQLException && e !is IOException) throw e
                trySendAction(CalculatorAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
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
                    reopened = ReopenedCalculator(loaded.tracking, start.trendDay),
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
            changed.isEmpty() -> sendEvent(CalculatorEvent.Close)
            else -> write(changed, inGrams = steps.reopened?.inGrams == true)
        }
    }

    /** The day types whose blocks or calories differ from the saved ones. */
    private fun OnboardingState.changedTargets(): List<DayTargets> = inputs.filterValues { !it.isCurrent }
        .map { (day, inputs) -> inputs.toTargets(day, blockSizes) to stored[day] }
        .filter { (new, old) -> old == null || !new.isSameAs(old, blockSizes) }
        .map { (new, _) -> new }

    private fun write(changed: List<DayTargets>, inGrams: Boolean) {
        updateSteps { copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                // A save the person started finishes even if they leave at once.
                withContext(NonCancellable) {
                    notices.post(SavedBlocks(regimenRepository.saveTargets(changed), inGrams))
                }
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
private fun DayTargets.kcal(sizes: BlockSizes): Int =
    inputs?.kcal ?: BlockCalculator.totalKcal(proteinBlocks, carbBlocks, fatBlocks, sizes)

private fun DayTargets.isSameAs(other: DayTargets, sizes: BlockSizes): Boolean =
    proteinBlocks == other.proteinBlocks && carbBlocks == other.carbBlocks && fatBlocks == other.fatBlocks &&
        kcal(sizes) == other.kcal(sizes)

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
        data class Loaded(val stored: StoredBlocks) : Internal
        data object LoadFailed : Internal
        data object SaveFailed : Internal
    }
}
