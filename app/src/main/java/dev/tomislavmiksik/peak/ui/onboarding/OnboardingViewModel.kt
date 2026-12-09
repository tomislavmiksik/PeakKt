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
            // failed read here never ends up stored as targets.
            try {
                sendAction(OnboardingAction.Internal.BlockSizesLoaded(regimenRepository.blockSizes.first()))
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
            is OnboardingAction.CaloriesChanged -> updateInputs { it.copy(kcal = action.text.digitsOnly(KCAL_DIGITS)) }
            is OnboardingAction.ProteinChanged -> updateInputs {
                it.copy(proteinGrams = action.text.digitsOnly(PROTEIN_DIGITS))
            }

            is OnboardingAction.AdjustBlocks -> adjustBlocks(action.macro, action.delta)
            OnboardingAction.ResetBlocks -> updateDay { it.copy(carbBlocks = null, fatBlocks = null) }
            OnboardingAction.Save -> save()
            OnboardingAction.Manual -> finish(OnboardingEvent.NavigateToMyRegimen)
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

    /** A new calorie, protein or split value: the suggestion starts over, without hand-set blocks. */
    private fun updateInputs(change: (DayInputs) -> DayInputs) =
        updateDay { change(it).copy(carbBlocks = null, fatBlocks = null) }

    private fun updateDay(change: (DayInputs) -> DayInputs) = mutableStateFlow.update {
        it.copy(inputs = it.inputs + (it.selectedDay to change(it.inputs.getValue(it.selectedDay))), saveFailed = false)
    }

    private fun adjustBlocks(macro: AdjustableMacro, delta: Int) {
        val shown = state.suggestion as? BlockSuggestion.Valid ?: return
        val range = 0..DayInputs.MAX_ADJUSTED_BLOCKS
        updateDay {
            when (macro) {
                AdjustableMacro.Carbs -> it.copy(carbBlocks = (shown.carbBlocks + delta).coerceIn(range))
                AdjustableMacro.Fat -> it.copy(fatBlocks = (shown.fatBlocks + delta).coerceIn(range))
            }
        }
    }

    private fun save() {
        if (state.isSaving) return
        val invalidDay = BuiltInDayType.entries.firstOrNull { state.suggestionFor(it) !is BlockSuggestion.Valid }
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
        val calculatorInputs = CalculatorInputs(
            kcal = requireNotNull(inputs.kcal.toIntOrNull()),
            proteinGrams = requireNotNull(inputs.proteinGrams.toIntOrNull()),
            carbShare = inputs.carbShare,
        )
        // What the screen shows, hand-set carb and fat blocks included.
        val blocks = inputs.suggestion(sizes) as BlockSuggestion.Valid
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
        const val PROTEIN_DIGITS = 3
    }
}

private fun String.digitsOnly(maxLength: Int) = filter(Char::isDigit).take(maxLength)

enum class OnboardingStep { Welcome, HealthConnect, Calculator }

/**
 * What the person entered for one day type; text, so a field can be empty while editing.
 * [carbBlocks] and [fatBlocks] are counts set by hand with the steppers, null while the
 * suggestion's own count stands.
 */
data class DayInputs(
    val kcal: String = DEFAULT_KCAL,
    val proteinGrams: String = DEFAULT_PROTEIN,
    val carbShare: Int = DEFAULT_CARB_SHARE,
    val carbBlocks: Int? = null,
    val fatBlocks: Int? = null,
) {
    val isAdjusted: Boolean get() = carbBlocks != null || fatBlocks != null

    /** The calculator's suggestion, with the hand-set carb and fat counts in place of its own. */
    fun suggestion(sizes: BlockSizes): BlockSuggestion {
        val kcalValue = kcal.toIntOrNull()
        val proteinValue = proteinGrams.toIntOrNull()
        val suggested = BlockCalculator.suggest(kcalValue, proteinValue, carbShare, sizes)
        if (suggested !is BlockSuggestion.Valid || !isAdjusted) return suggested
        return BlockCalculator.withBlocks(
            entered = CalculatorInputs(requireNotNull(kcalValue), requireNotNull(proteinValue), carbShare),
            proteinBlocks = suggested.proteinBlocks,
            carbBlocks = carbBlocks ?: suggested.carbBlocks,
            fatBlocks = fatBlocks ?: suggested.fatBlocks,
            sizes = sizes,
        )
    }

    companion object {
        // The canvas's starting values.
        const val DEFAULT_KCAL = "1700"
        const val DEFAULT_PROTEIN = "170"
        const val DEFAULT_CARB_SHARE = 75
        const val MAX_ADJUSTED_BLOCKS = 40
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

    val canSave: Boolean get() = !isSaving && suggestion is BlockSuggestion.Valid

    fun suggestionFor(day: BuiltInDayType): BlockSuggestion = inputs.getValue(day).suggestion(blockSizes)
}

/** The macros whose blocks can be set by hand; protein follows the protein entered. */
enum class AdjustableMacro { Carbs, Fat }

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
    data class ProteinChanged(val text: String) : OnboardingAction()
    data class AdjustBlocks(val macro: AdjustableMacro, val delta: Int) : OnboardingAction()
    data object ResetBlocks : OnboardingAction()
    data object Save : OnboardingAction()
    data object Manual : OnboardingAction()
    data object Resumed : OnboardingAction()

    sealed class Internal : OnboardingAction() {
        data class HealthConnectAvailable(val available: Boolean) : Internal()
        data class BlockSizesLoaded(val sizes: BlockSizes) : Internal()
        data object SaveFailed : Internal()
    }
}
