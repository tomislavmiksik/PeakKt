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
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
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

            is OnboardingAction.AboutYou -> updateAboutYou(action)
            OnboardingAction.AboutYouNext -> if (state.aboutYou.canGoOn) goTo(OnboardingStep.Goal)
            is OnboardingAction.PickGoal -> updateGoal { it.copy(goal = action.goal) }
            is OnboardingAction.PickPace -> updateGoal { it.copy(paces = it.paces + (action.goal to action.pace)) }
            is OnboardingAction.ShowWhy -> updateGoal { it.copy(isWhyOpen = action.show) }
            is OnboardingAction.UseOwnKcal -> updateGoal {
                it.copy(ownKcal = if (action.use) state.goalEstimate?.targetKcal?.toString().orEmpty() else null)
            }
            is OnboardingAction.OwnKcalChanged -> updateGoal {
                if (it.isOwn) it.copy(ownKcal = action.text.digitsOnly(KCAL_DIGITS)) else it
            }
            OnboardingAction.GoalContinue -> goalContinue()
            OnboardingAction.ChangeGoal -> goTo(OnboardingStep.Goal)

            is OnboardingAction.SelectDay -> mutableStateFlow.update { it.copy(selectedDay = action.day) }
            // New calories: the split starts over.
            is OnboardingAction.CaloriesChanged -> updateDay {
                DayInputs(kcal = action.text.digitsOnly(KCAL_DIGITS))
            }

            is OnboardingAction.AdjustBlocks -> adjustBlocks(action.macro, action.delta)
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
            updateGoal { it.copy(isWhyOpen = false) }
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

    @Suppress("TooGenericExceptionCaught") // Health Connect throws a mix of exception types.
    private suspend fun prefill(current: AboutYouInputs): AboutYouInputs {
        val user = try {
            userRepository.user.first()
        } catch (_: SQLException) {
            null
        }
        val connected = try {
            healthConnectRepository.getStatus() == HealthConnectStatus.Connected
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (connected) {
            // Copies Health Connect's weight and body fat into Peak first (TOM-104's sync).
            try {
                measurementRepository.sync()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Peak's own copies are still there; About you starts from those.
            }
        }
        val latestWeight = latest(MeasurementType.WEIGHT)
        val latestBodyFat = latest(MeasurementType.BODY_FAT)
        val weight = latestWeight?.value?.toDouble()
        val age = user?.birthDate?.let { LocalDate.now(clock).year - it.year }?.takeIf { it in AboutYouValidation.AGE }
        // Another app's record, copied from Health Connect, is marked "From Health Connect".
        val hcWeight = latestWeight?.takeIf { it.sourceApp != null }?.value?.toDouble()?.toFieldText()
        val hcBodyFat = latestBodyFat?.takeIf { it.sourceApp != null }?.value?.toDouble()?.toFieldText()
        val bodyFat = latestBodyFat?.value?.toDouble()?.toFieldText()
        return current.copy(
            sex = current.sex ?: user?.gender?.takeIf { it != Gender.OTHER },
            age = current.age.ifBlank { age?.toString().orEmpty() },
            height = current.height.ifBlank { user?.height?.toFieldText().orEmpty() },
            weight = current.weight.ifBlank { weight?.toFieldText().orEmpty() },
            bodyFat = current.bodyFat.ifBlank { bodyFat.orEmpty() },
            activity = current.activity ?: user?.activityLevel,
            hasHealthConnect = connected,
            weightFromHealthConnect = hcWeight,
            bodyFatFromHealthConnect = hcBodyFat,
            prefilledWeightKg = weight?.let { AboutYouValidation.parse(it.toFieldText()) },
        )
    }

    /**
     * Peak's newest weigh-in or body fat entry, its own or copied from Health Connect, by Progress's
     * rule: the latest wins, and Health Connect wins a tie.
     */
    private suspend fun latest(type: MeasurementType) = try {
        WeightTrend.latest(measurementRepository.getMeasurementData(type), type)
    } catch (_: SQLException) {
        null
    }

    private fun updateAboutYou(action: OnboardingAction.AboutYou) = mutableStateFlow.update {
        val inputs = it.aboutYou
        it.copy(
            aboutYou = when (action) {
                is OnboardingAction.AboutYou.Sex -> inputs.copy(sex = action.sex)
                is OnboardingAction.AboutYou.Text -> when (action.field) {
                    AboutYouField.Age -> inputs.copy(age = action.text.digitsOnly(AGE_DIGITS))
                    AboutYouField.Height -> inputs.copy(height = action.text.decimal())
                    AboutYouField.Weight -> inputs.copy(weight = action.text.decimal())
                    AboutYouField.BodyFat -> inputs.copy(bodyFat = action.text.decimal())
                }

                is OnboardingAction.AboutYou.Activity -> inputs.copy(activity = action.level)
                OnboardingAction.AboutYou.ToggleBodyFat -> inputs.copy(isBodyFatOpen = !inputs.isBodyFatOpen)
            },
        )
    }

    // endregion

    // region Your goal

    private fun updateGoal(change: (GoalInputs) -> GoalInputs) =
        mutableStateFlow.update { it.copy(goal = change(it.goal)) }

    /**
     * Opens the calculator with both day types at the goal's kcal (Decision 3). Coming back
     * with the same kcal keeps what the person did there; a new goal starts it over.
     */
    private fun goalContinue() {
        val kcal = state.goalResult?.targetKcal ?: return
        mutableStateFlow.update {
            if (it.calculatorStartKcal == kcal) {
                it.copy(step = OnboardingStep.Calculator)
            } else {
                it.copy(
                    step = OnboardingStep.Calculator,
                    calculatorStartKcal = kcal,
                    inputs = BuiltInDayType.entries.associateWith { DayInputs(kcal = kcal.toString()) },
                    selectedDay = BuiltInDayType.Training,
                )
            }
        }
    }

    // endregion

    // region Calculator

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
        val snapshot = state
        mutableStateFlow.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val sizes = regimenRepository.blockSizes.first()
                regimenRepository.save(
                    sizes,
                    BuiltInDayType.entries.map { targetsFor(it, snapshot.inputs.getValue(it), sizes) },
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
        val about = snapshot.aboutYou
        val profile = about.profile
        val goal = snapshot.goal.goal
        val result = snapshot.goalResult
        // Only after About you and Your goal were answered (not when Done comes straight from step 1).
        if (profile == null || goal == null || result == null) return
        userRepository.saveEnergyProfile(
            EnergyProfile(
                sex = requireNotNull(about.sex),
                birthYear = LocalDate.now(clock).year - profile.age,
                heightCm = profile.heightCm,
                activity = profile.activity,
                bodyFatPercent = profile.bodyFatPercent,
                goal = goal,
                pace = snapshot.goal.pace(goal).takeIf { goal != WeightGoal.MAINTAIN },
                goalKcal = result.targetKcal,
            )
        )
        // A weight left as it was pre-filled is already in Peak. A typed one is today's weigh-in,
        // which Progress's repository also writes to Health Connect when Peak may (TOM-104).
        if (profile.weightKg != about.prefilledWeightKg) {
            measurementRepository.saveToday(mapOf(MeasurementType.WEIGHT to profile.weightKg))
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

    // endregion

    private companion object {
        const val KCAL_DIGITS = 4
        const val AGE_DIGITS = 3
        const val DECIMAL_LENGTH = 5
    }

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
}

private fun String.digitsOnly(maxLength: Int) = filter(Char::isDigit).take(maxLength)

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
        /** Only until a goal sets the calories (previews). */
        const val DEFAULT_KCAL = "1700"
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
) {
    val currentInputs: DayInputs get() = inputs.getValue(selectedDay)

    val suggestion: BlockSuggestion get() = suggestionFor(selectedDay)

    val canSave: Boolean get() = !isSaving && suggestion.hasBlocks()

    /** Each goal's numbers at its pace; empty until About you is valid. */
    val goalResults: Map<WeightGoal, EnergyResult>
        get() = aboutYou.profile?.let { resultsFor(it, goal) }.orEmpty()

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
    data class PickGoal(val goal: WeightGoal) : OnboardingAction()
    data class PickPace(val goal: WeightGoal, val pace: GoalPace) : OnboardingAction()
    data class ShowWhy(val show: Boolean) : OnboardingAction()
    data class UseOwnKcal(val use: Boolean) : OnboardingAction()
    data class OwnKcalChanged(val text: String) : OnboardingAction()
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
