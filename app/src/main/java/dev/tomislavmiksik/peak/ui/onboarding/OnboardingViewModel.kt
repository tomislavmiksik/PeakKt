package dev.tomislavmiksik.peak.ui.onboarding

import android.database.SQLException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.energy.EnergyCalculator
import dev.tomislavmiksik.peak.core.domain.energy.EnergyResult
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.EnergyProfile
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

@HiltViewModel
@Suppress("TooManyFunctions", "LongParameterList") // One flow of five steps; each handler is small.
class OnboardingViewModel @Inject constructor(
    private val healthConnectRepository: HealthConnectRepository,
    private val regimenRepository: RegimenRepository,
    private val preferencesDataSource: PeakPreferencesDataSource,
    private val userRepository: UserRepository,
    private val measurementRepository: MeasurementRepository,
    private val savedStateHandle: SavedStateHandle,
    private val clock: Clock,
) : BaseViewModel<OnboardingState, OnboardingEvent, OnboardingAction>(
    initialState = OnboardingSavedState.restore(savedStateHandle) ?: OnboardingState()
) {

    private val prefill =
        AboutYouPrefill(healthConnectRepository, measurementRepository, clock)

    init {
        checkHealthConnect()
        viewModelScope.launch {
            // For drawing the suggestion only. Save reads them again and reports a failure, so a
            // failed read here never ends up stored as targets. Collected, not read once: sizes
            // changed on My regimen (Manual, then Back) show here at once.
            try {
                regimenRepository.blockSizes.collect { sendAction(OnboardingAction.Internal.BlockSizesLoaded(it)) }
            } catch (_: SQLException) {
                // Keeps the defaults on screen; saving will fail visibly if the database is broken.
            }
        }
        // About you and Your goal survive the process being stopped in the background (TOM-123).
        viewModelScope.launch { stateFlow.collect { OnboardingSavedState.save(it, savedStateHandle) } }
        // Restored on About you or later: fill in what Peak knows again, keeping the answers.
        if (state.step >= OnboardingStep.AboutYou && !state.isAboutYouLoaded) {
            viewModelScope.launch { sendAction(OnboardingAction.Internal.AboutYouLoaded(prefill(AboutYouInputs()))) }
        }
    }

    override fun handleAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Next -> goTo(OnboardingStep.HealthConnect)
            OnboardingAction.Back -> goBack()
            OnboardingAction.Connect -> connect()
            OnboardingAction.Later -> openAboutYou()
            // Whatever was granted, About you comes next; Home shows the matching state afterwards.
            is OnboardingAction.PermissionsResult -> {
                mutableStateFlow.update { it.copy(isRequestingPermissions = false) }
                openAboutYou()
            }

            is OnboardingAction.AboutYou -> mutableStateFlow.update { it.withAboutYou(action) }
            OnboardingAction.AboutYouNext -> if (state.aboutYou.canGoOn) goTo(OnboardingStep.Goal)
            is OnboardingAction.GoalChange -> mutableStateFlow.update { it.withGoalChange(action) }
            OnboardingAction.GoalContinue -> mutableStateFlow.update { it.atCalculatorFromGoal() }
            OnboardingAction.ChangeGoal -> goTo(OnboardingStep.Goal)

            is OnboardingAction.SelectDay -> mutableStateFlow.update { it.copy(selectedDay = action.day) }
            // New calories: the split starts over.
            is OnboardingAction.CaloriesChanged -> mutableStateFlow.update { it.withCalories(action.text) }
            is OnboardingAction.AdjustBlocks -> mutableStateFlow.update {
                it.withBlocksAdjusted(action.macro, action.delta)
            }

            OnboardingAction.Save -> save()
            // My regimen opens as onboarding's own step: Back returns here, Done finishes.
            OnboardingAction.Manual -> sendEvent(OnboardingEvent.NavigateToMyRegimen)
            OnboardingAction.ManualDone -> manualDone()
            // Back from Google Play: Health Connect may be installed now.
            OnboardingAction.Resumed -> checkHealthConnect()
            is OnboardingAction.Internal.HealthConnectAvailable -> mutableStateFlow.update {
                it.copy(isLoading = false, isHealthConnectAvailable = action.available)
            }

            is OnboardingAction.Internal.BlockSizesLoaded -> mutableStateFlow.update {
                it.copy(blockSizes = action.sizes)
            }

            is OnboardingAction.Internal.AboutYouLoaded -> mutableStateFlow.update {
                // Anything typed while the read ran stays; only empty answers are filled in.
                it.copy(aboutYou = it.aboutYou.withPrefill(action.inputs), isAboutYouLoaded = true)
            }

            OnboardingAction.Internal.SaveFailed -> mutableStateFlow.update {
                it.copy(isSaving = false, saveFailed = true)
            }
        }
    }

    private fun checkHealthConnect() {
        viewModelScope.launch {
            val available = healthConnectRepository.isAvailable()
            sendAction(OnboardingAction.Internal.HealthConnectAvailable(available))
        }
    }

    private fun goTo(step: OnboardingStep) = mutableStateFlow.update { it.copy(step = step) }

    private fun goBack() {
        if (state.goal.isWhyOpen) {
            mutableStateFlow.update { it.withGoalChange(OnboardingAction.ShowWhy(false)) }
            return
        }
        val previous = when (state.step) {
            OnboardingStep.Welcome -> return
            OnboardingStep.HealthConnect -> OnboardingStep.Welcome
            OnboardingStep.AboutYou -> OnboardingStep.HealthConnect
            OnboardingStep.Goal -> OnboardingStep.AboutYou
            OnboardingStep.Calculator -> OnboardingStep.Goal
        }
        goTo(previous)
    }

    private fun connect() {
        when {
            state.isRequestingPermissions -> Unit
            state.isHealthConnectAvailable -> {
                mutableStateFlow.update { it.copy(isRequestingPermissions = true) }
                sendEvent(OnboardingEvent.LaunchPermissionRequest(healthConnectRepository.getRequiredPermissions()))
            }
            // Missing or out of date: the button reads "Get Health Connect" and opens Google Play.
            // The step stays; Resumed checks again when the person comes back.
            else -> sendEvent(OnboardingEvent.OpenHealthConnectInstall)
        }
    }

    // region About you

    /**
     * Opens About you. The first time, it fills in what Peak already knows: sex, age and height
     * from the profile, and weight and body fat from Health Connect (or Peak's latest weigh-in).
     * A failed read leaves the fields empty: onboarding never stops on it.
     */
    private fun openAboutYou() {
        goTo(OnboardingStep.AboutYou)
        if (state.isAboutYouLoaded) return
        viewModelScope.launch {
            sendAction(OnboardingAction.Internal.AboutYouLoaded(prefill(AboutYouInputs())))
        }
    }

    private suspend fun prefill(current: AboutYouInputs): AboutYouInputs {
        val user = try {
            userRepository.user.first()
        } catch (_: SQLException) {
            null
        }
        return prefill.read(current, user, failOnErrors = false)
    }

    // endregion

    // region Calculator

    private fun save() {
        if (state.isSaving) return
        val invalidDay = state.dayToFix()
        if (invalidDay != null) {
            // The current tab is valid (Save is enabled), so this is the other one: show its error.
            mutableStateFlow.update { it.copy(selectedDay = invalidDay) }
            return
        }
        val snapshot = state
        mutableStateFlow.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val sizes = regimenRepository.blockSizes.first()
                regimenRepository.save(
                    sizes,
                    BuiltInDayType.entries.map { snapshot.inputs.getValue(it).toTargets(it, sizes) },
                )
                saveProfile(snapshot)
                finish(OnboardingEvent.NavigateToHome)
            } catch (_: SQLException) {
                sendAction(OnboardingAction.Internal.SaveFailed)
            }
        }
    }

    private fun manualDone() {
        val snapshot = state
        viewModelScope.launch {
            try {
                saveProfile(snapshot)
                finish(OnboardingEvent.NavigateToHome)
            } catch (_: SQLException) {
                sendAction(OnboardingAction.Internal.SaveFailed)
            }
        }
    }

    /** About you and Your goal on the profile, and a typed weight as a weigh-in (Decision 7). */
    private suspend fun saveProfile(snapshot: OnboardingState) {
        // Only after About you and Your goal were answered (not when Done comes straight from step 1).
        userRepository.saveEnergyProfile(snapshot.energyProfile(clock) ?: return)
        // A typed weight is today's weigh-in, which Progress's repository also writes to Health
        // Connect when Peak may (TOM-104).
        snapshot.aboutYou.typedWeightKg?.let { measurementRepository.saveToday(mapOf(MeasurementType.WEIGHT to it)) }
    }

    /** Marks onboarding done (Room first, then this flag: a retry just saves the same rows again). */
    private fun finish(then: OnboardingEvent) {
        viewModelScope.launch {
            try {
                preferencesDataSource.setOnboardingCompleted(true)
                sendEvent(then)
            } catch (_: IOException) {
                sendAction(OnboardingAction.Internal.SaveFailed)
            }
        }
    }

    // endregion
}

enum class OnboardingStep { Welcome, HealthConnect, AboutYou, Goal, Calculator }

/** Protein, carb and fat block counts. */
data class BlockCounts(val protein: Int, val carbs: Int, val fat: Int) {
    fun of(macro: Macro) = when (macro) {
        Macro.Protein -> protein
        Macro.Carbs -> carbs
        Macro.Fat -> fat
    }

    fun plus(macro: Macro, delta: Int) = when (macro) {
        Macro.Protein -> copy(protein = protein + delta)
        Macro.Carbs -> copy(carbs = carbs + delta)
        Macro.Fat -> copy(fat = fat + delta)
    }
}

/**
 * One day type's calculator: the calories as text, so the field can be empty while editing, and
 * [counts] once the person has set blocks with − and +. Until then the blocks are the
 * suggestion for the calories. [isCurrent] marks the saved blocks, shown until the person changes
 * them (only in the calculator opened again after onboarding, TOM-125).
 */
data class DayInputs(
    val kcal: String = DEFAULT_KCAL,
    val counts: BlockCounts? = null,
    val isCurrent: Boolean = false,
) {
    fun suggestion(sizes: BlockSizes): BlockSuggestion = when (counts) {
        null -> BlockCalculator.suggest(kcal.toIntOrNull(), sizes)
        else -> BlockCalculator.withBlocks(counts.protein, counts.carbs, counts.fat, sizes)
    }

    /**
     * The counts after one step, or null when the step isn't possible: no blocks yet, below
     * zero, or a total the calories field can't hold.
     */
    fun countsAfter(macro: Macro, delta: Int, sizes: BlockSizes): BlockCounts? {
        val shown = suggestion(sizes) as? BlockSuggestion.Valid ?: return null
        val next = BlockCounts(shown.proteinBlocks, shown.carbBlocks, shown.fatBlocks).plus(macro, delta)
        val total = BlockCalculator.totalKcal(next.protein, next.carbs, next.fat, sizes)
        return next.takeIf { it.of(macro) >= 0 && total <= BlockCalculator.MAX_KCAL }
    }

    companion object {
        /** Only until a goal sets the calories (previews). */
        const val DEFAULT_KCAL = "1700"

        /** Blocks set one by one, with their own calories. */
        fun ofBlocks(counts: BlockCounts, sizes: BlockSizes) = DayInputs(
            kcal = BlockCalculator.totalKcal(counts.protein, counts.carbs, counts.fat, sizes).toString(),
            counts = counts,
        )
    }
}

data class OnboardingState(
    val isLoading: Boolean = true,
    val step: OnboardingStep = OnboardingStep.Welcome,
    val isHealthConnectAvailable: Boolean = false,
    val isRequestingPermissions: Boolean = false,
    val aboutYou: AboutYouInputs = AboutYouInputs(),
    val isAboutYouLoaded: Boolean = false,
    val goal: GoalInputs = GoalInputs(),
    /** The goal kcal the calculator's calories started from; a different goal starts them over. */
    val calculatorStartKcal: Int? = null,
    val selectedDay: BuiltInDayType = BuiltInDayType.Training,
    val inputs: Map<BuiltInDayType, DayInputs> = BuiltInDayType.entries.associateWith { DayInputs() },
    val blockSizes: BlockSizes = BlockSizes.DEFAULT,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    /** Set when the steps are opened again after onboarding (TOM-125); null in onboarding. */
    val reopened: ReopenedCalculator? = null,
) {
    val currentInputs: DayInputs get() = inputs.getValue(selectedDay)

    val suggestion: BlockSuggestion get() = suggestionFor(selectedDay)

    /** Saved blocks can stay as they are, also a day type set to none. */
    val canSave: Boolean get() = !isSaving && (currentInputs.isCurrent || suggestion.hasBlocks())

    /** Each goal's numbers at its pace; empty until About you is valid. */
    val goalResults: Map<WeightGoal, EnergyResult>
        get() = aboutYou.profile?.let { resultsFor(it, goal, reopened?.history) }.orEmpty()

    /** Peak's estimate for the picked goal, which "Why this number?" explains. */
    val goalEstimate: EnergyResult? get() = goal.goal?.let { goalResults[it] }

    /**
     * The picked goal's target: the estimate, or the person's own number over it (never below
     * the floor). Null while nothing is picked or the own number can't be used.
     */
    val goalResult: EnergyResult?
        get() {
            val estimate = goalEstimate ?: return null
            if (!goal.isOwn) return estimate
            val own = goal.ownKcalValue ?: return null
            return EnergyCalculator.withOwnTarget(estimate, own)
        }

    fun suggestionFor(day: BuiltInDayType): BlockSuggestion = inputs.getValue(day).suggestion(blockSizes)

    fun canAdjust(macro: Macro, delta: Int): Boolean = currentInputs.countsAfter(macro, delta, blockSizes) != null
}

/** Something to save: valid, and at least one block. */
internal fun BlockSuggestion.hasBlocks() = this is BlockSuggestion.Valid && totalKcal > 0

enum class Macro { Protein, Carbs, Fat }

sealed class OnboardingEvent {
    data class LaunchPermissionRequest(val permissions: Set<String>) : OnboardingEvent()
    data object NavigateToHome : OnboardingEvent()
    data object NavigateToMyRegimen : OnboardingEvent()
    data object OpenHealthConnectInstall : OnboardingEvent()
}

sealed class OnboardingAction {
    data object Next : OnboardingAction()
    data object Back : OnboardingAction()
    data object Connect : OnboardingAction()
    data object Later : OnboardingAction()
    data class PermissionsResult(val granted: Set<String>) : OnboardingAction()

    /** An answer on About you. */
    sealed class AboutYou : OnboardingAction() {
        data class Sex(val sex: Gender) : AboutYou()
        data class Text(val field: AboutYouField, val text: String) : AboutYou()
        data class Activity(val level: ActivityLevel) : AboutYou()
        data object ToggleBodyFat : AboutYou()
    }

    data object AboutYouNext : OnboardingAction()

    /** An answer on Your goal. */
    sealed class GoalChange : OnboardingAction()
    data class PickGoal(val goal: WeightGoal) : GoalChange()
    data class PickPace(val goal: WeightGoal, val pace: GoalPace) : GoalChange()
    data class ShowWhy(val show: Boolean) : GoalChange()
    data class UseOwnKcal(val use: Boolean) : GoalChange()
    data class OwnKcalChanged(val text: String) : GoalChange()

    data object GoalContinue : OnboardingAction()
    data object ChangeGoal : OnboardingAction()
    data class SelectDay(val day: BuiltInDayType) : OnboardingAction()
    data class CaloriesChanged(val text: String) : OnboardingAction()
    data class AdjustBlocks(val macro: Macro, val delta: Int) : OnboardingAction()
    data object Save : OnboardingAction()
    data object Manual : OnboardingAction()
    data object ManualDone : OnboardingAction()
    data object Resumed : OnboardingAction()

    sealed class Internal : OnboardingAction() {
        data class HealthConnectAvailable(val available: Boolean) : Internal()
        data class BlockSizesLoaded(val sizes: BlockSizes) : Internal()
        data class AboutYouLoaded(val inputs: AboutYouInputs) : Internal()
        data object SaveFailed : Internal()
    }
}
