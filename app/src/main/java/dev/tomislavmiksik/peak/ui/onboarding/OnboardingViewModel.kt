package dev.tomislavmiksik.peak.ui.onboarding

import android.database.SQLException
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val healthConnectRepository: HealthConnectRepository,
    private val regimenRepository: RegimenRepository,
    private val preferencesDataSource: PeakPreferencesDataSource,
) : BaseViewModel<OnboardingState, OnboardingEvent, OnboardingAction>(
    initialState = OnboardingState()
) {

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
    }

    override fun handleAction(action: OnboardingAction) {
        when (action) {
            OnboardingAction.Next -> goTo(OnboardingStep.HealthConnect)
            OnboardingAction.Back -> goBack()
            OnboardingAction.Connect -> connect()
            OnboardingAction.Later -> goTo(OnboardingStep.Calculator)
            // Whatever was granted, step 2 comes next; Home shows the matching state afterwards.
            is OnboardingAction.PermissionsResult -> mutableStateFlow.update {
                it.copy(isRequestingPermissions = false, step = OnboardingStep.Calculator)
            }

            is OnboardingAction.SelectDay -> mutableStateFlow.update { it.copy(selectedDay = action.day) }
            // New calories: the split starts over.
            is OnboardingAction.CaloriesChanged -> updateDay {
                DayInputs(kcal = action.text.digitsOnly(KCAL_DIGITS))
            }

            is OnboardingAction.AdjustBlocks -> adjustBlocks(action.macro, action.delta)
            OnboardingAction.Save -> save()
            // My regimen opens as onboarding's own step: Back returns here, Done finishes.
            OnboardingAction.Manual -> sendEvent(OnboardingEvent.NavigateToMyRegimen)
            OnboardingAction.ManualDone -> finish(OnboardingEvent.NavigateToHome)
            // Back from Google Play: Health Connect may be installed now.
            OnboardingAction.Resumed -> checkHealthConnect()
            is OnboardingAction.Internal.HealthConnectAvailable -> mutableStateFlow.update {
                it.copy(isLoading = false, isHealthConnectAvailable = action.available)
            }

            is OnboardingAction.Internal.BlockSizesLoaded -> mutableStateFlow.update {
                it.copy(blockSizes = action.sizes)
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
        val previous = when (state.step) {
            OnboardingStep.Welcome -> return
            OnboardingStep.HealthConnect -> OnboardingStep.Welcome
            OnboardingStep.Calculator -> OnboardingStep.HealthConnect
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

    private fun updateDay(change: (DayInputs) -> DayInputs) = mutableStateFlow.update {
        it.copy(inputs = it.inputs + (it.selectedDay to change(it.inputs.getValue(it.selectedDay))), saveFailed = false)
    }

    /** One block more or fewer; the calories field takes the blocks' new total. */
    private fun adjustBlocks(macro: Macro, delta: Int) {
        val counts = state.currentInputs.countsAfter(macro, delta, state.blockSizes) ?: return
        val total = BlockCalculator.totalKcal(counts.protein, counts.carbs, counts.fat, state.blockSizes)
        updateDay { DayInputs(kcal = total.toString(), counts = counts) }
    }

    private fun save() {
        if (state.isSaving) return
        val invalidDay = BuiltInDayType.entries.firstOrNull { !state.suggestionFor(it).hasBlocks() }
        if (invalidDay != null) {
            // The current tab is valid (Save is enabled), so this is the other one: show its error.
            mutableStateFlow.update { it.copy(selectedDay = invalidDay) }
            return
        }
        val inputs = state.inputs
        mutableStateFlow.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val sizes = regimenRepository.blockSizes.first()
                regimenRepository.save(sizes, BuiltInDayType.entries.map { targetsFor(it, inputs.getValue(it), sizes) })
                finish(OnboardingEvent.NavigateToHome)
            } catch (_: SQLException) {
                sendAction(OnboardingAction.Internal.SaveFailed)
            }
        }
    }

    private fun targetsFor(day: BuiltInDayType, inputs: DayInputs, sizes: BlockSizes): DayTargets {
        // What the screen shows, hand-set blocks included.
        val blocks = inputs.suggestion(sizes) as BlockSuggestion.Valid
        val calculatorInputs = CalculatorInputs(
            // The calories field: what was typed, or the blocks' total after − and +.
            kcal = requireNotNull(inputs.kcal.toIntOrNull()),
            proteinGrams = blocks.proteinGrams,
            carbShare = BlockCalculator.CARB_PERCENT,
        )
        return DayTargets(day.id, blocks.proteinBlocks, blocks.carbBlocks, blocks.fatBlocks, calculatorInputs)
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

    private companion object {
        const val KCAL_DIGITS = 4
    }
}

private fun String.digitsOnly(maxLength: Int) = filter(Char::isDigit).take(maxLength)

enum class OnboardingStep { Welcome, HealthConnect, Calculator }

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
 * suggestion for the calories.
 */
data class DayInputs(
    val kcal: String = DEFAULT_KCAL,
    val counts: BlockCounts? = null,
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
        const val DEFAULT_KCAL = "1700"
    }
}

data class OnboardingState(
    val isLoading: Boolean = true,
    val step: OnboardingStep = OnboardingStep.Welcome,
    val isHealthConnectAvailable: Boolean = false,
    val isRequestingPermissions: Boolean = false,
    val selectedDay: BuiltInDayType = BuiltInDayType.Training,
    val inputs: Map<BuiltInDayType, DayInputs> = BuiltInDayType.entries.associateWith { DayInputs() },
    val blockSizes: BlockSizes = BlockSizes.DEFAULT,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val currentInputs: DayInputs get() = inputs.getValue(selectedDay)

    val suggestion: BlockSuggestion get() = suggestionFor(selectedDay)

    val canSave: Boolean get() = !isSaving && suggestion.hasBlocks()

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
        data object SaveFailed : Internal()
    }
}
