package dev.tomislavmiksik.peak.ui.profile

import android.util.Log
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import android.database.sqlite.SQLiteException
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.AppVersion
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.ProfileDetails
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.core.units.UnitConverter
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * Profile and settings, its Edit profile and Edit goal sheets, the Units dialog (TOM-114, TOM-133)
 * and the Tracking dialog (TOM-137).
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val measurementRepository: MeasurementRepository,
    private val healthConnectRepository: HealthConnectRepository,
    private val preferences: PeakPreferencesDataSource,
    private val clock: Clock,
    appVersion: AppVersion,
) : BaseViewModel<ProfileState, ProfileEvent, ProfileAction>(
    initialState = ProfileState(version = appVersion),
) {
    private var statusJob: Job? = null
    private var averageJob: Job? = null
    private var weightJob: Job? = null
    private var heightJob: Job? = null

    /** What Undo puts back: the user and units from before the last save. */
    private var undoSnapshot: Pair<User, Units>? = null

    init {
        combine(userRepository.user, userRepository.units, ::Pair)
            .onEach { (user, units) -> trySendAction(ProfileAction.Internal.Loaded(user, units)) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                trySendAction(ProfileAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
        // The data source falls back to Blocks on a failed read.
        preferences.trackingFlow
            .onEach { trySendAction(ProfileAction.Internal.TrackingLoaded(it)) }
            .launchIn(viewModelScope)
        loadLatestWeight()
    }

    override fun handleAction(action: ProfileAction) {
        when (action) {
            is ProfileAction.Internal -> onInternal(action)
            ProfileAction.Resumed -> {
                checkConnection()
                loadLatestWeight()
            }

            ProfileAction.EditProfileClick -> openProfileEditor()
            is ProfileAction.GoalClick -> openGoalEditor(action.kind)
            ProfileAction.UnitsClick -> update { copy(editor = ProfileEditor.UnitsDraft(units)) }
            ProfileAction.TrackingClick -> update { copy(editor = ProfileEditor.Tracking) }
            ProfileAction.TrackingDismiss -> update { copy(editor = null) }
            is ProfileAction.TrackingPicked -> pickTracking(action.tracking)
            ProfileAction.ConnectClick ->
                sendEvent(ProfileEvent.LaunchPermissionRequest(healthConnectRepository.getRequiredPermissions()))

            is ProfileAction.PermissionsResult -> {
                checkConnection()
                // Pushes weigh-ins saved before connecting and reads Health Connect's (TOM-104).
                loadLatestWeight()
            }
            ProfileAction.HealthConnectClick -> sendEvent(ProfileEvent.OpenHealthConnectSettings)
            ProfileAction.GetHealthConnectClick -> sendEvent(ProfileEvent.OpenHealthConnectInstall)
            ProfileAction.FeedbackClick -> sendEvent(ProfileEvent.ComposeFeedback(state.version))
            ProfileAction.FeedbackAppMissing -> sendEvent(ProfileEvent.ShowNoEmailApp)
            ProfileAction.Undo -> undo()
            is ProfileAction.Edit -> onEdit(action)
        }
    }

    private fun onInternal(action: ProfileAction.Internal) {
        when (action) {
            is ProfileAction.Internal.Loaded -> update {
                copy(isLoading = false, isError = false, user = action.user, units = action.units)
            }

            ProfileAction.Internal.LoadFailed -> update { copy(isLoading = false, isError = true) }
            is ProfileAction.Internal.TrackingLoaded -> update { copy(tracking = action.tracking) }
            is ProfileAction.Internal.WeightLoaded -> update { copy(latestWeightKg = action.kg) }
            is ProfileAction.Internal.StatusLoaded -> update { copy(healthConnect = action.status) }
            is ProfileAction.Internal.HeightLoaded -> {
                val editor = state.editor as? ProfileEditor.Profile ?: return
                update { copy(editor = editor.withHealthConnectHeight(action.cm)) }
            }

            is ProfileAction.Internal.StepAverageLoaded -> {
                val editor = state.editor as? ProfileEditor.Goal ?: return
                if (editor.kind == GoalKind.Steps) update { copy(editor = editor.copy(stepAverage = action.average)) }
            }
        }
    }

    // region Loading

    /**
     * Weigh-ins live in Room, as for Home's weight card (0010, Decision 6), with Health Connect's
     * copied in (TOM-104): Room first, then again after the sync.
     */
    private fun loadLatestWeight() {
        weightJob?.cancel()
        weightJob = viewModelScope.launch {
            showLatestWeight()
            try {
                measurementRepository.sync()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                // Health Connect failed: the header keeps Peak's latest weigh-in.
                Log.w(TAG, "Syncing weigh-ins failed", e)
                return@launch
            }
            showLatestWeight()
        }
    }

    private suspend fun showLatestWeight() {
        val kg = try {
            WeightTrend.latest(measurementRepository.getMeasurementData(MeasurementType.WEIGHT), MeasurementType.WEIGHT)
                ?.value?.toDouble()
        } catch (_: SQLiteException) {
            // The header leaves the weight out; the rest of Profile still works.
            null
        }
        sendAction(ProfileAction.Internal.WeightLoaded(kg))
    }

    private fun checkConnection() {
        statusJob?.cancel()
        statusJob = viewModelScope.launch {
            val status = try {
                healthConnectRepository.getStatus()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                // Health Connect's client throws on a broken provider: treat it as not there.
                HealthConnectStatus.NotInstalled
            }
            sendAction(ProfileAction.Internal.StatusLoaded(status))
        }
    }

    private fun loadStepAverage() {
        averageJob?.cancel()
        if (state.healthConnect != HealthConnectStatus.Connected) return
        averageJob = viewModelScope.launch {
            val today = LocalDate.now(clock)
            val average = try {
                val steps = healthConnectRepository.getStepsForDateRange(
                    today.minusDays(AVERAGE_DAYS.toLong()),
                    today.minusDays(1),
                )
                steps.values.sum().takeIf { it > 0 }?.let { it / AVERAGE_DAYS }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                // The average is a hint: without it the sheet just leaves the line out.
                null
            }
            sendAction(ProfileAction.Internal.StepAverageLoaded(average))
        }
    }

    // endregion

    // region Editors

    private fun openProfileEditor() {
        val user = state.user ?: return
        val draft = ProfileEditor.Profile(
            name = user.name.orEmpty(),
            birthYear = user.birthDate?.year?.toString().orEmpty(),
            sex = user.gender,
            lengthUnit = state.units.length,
            birthYears = ProfileValidation.birthYears(LocalDate.now(clock).year),
        ).let { if (user.height == null) it else it.withHeight(user.height) }
        update { copy(editor = draft.copy(original = draft)) }
        heightJob?.cancel()
        if (user.height == null) loadHeight()
    }

    /** Health Connect's height, for a person Peak has none for (TOM-140). Until it is there they can type one. */
    private fun loadHeight() {
        heightJob = viewModelScope.launch {
            healthConnectRepository.latestHeightCm()?.let { sendAction(ProfileAction.Internal.HeightLoaded(it)) }
        }
    }

    private fun openGoalEditor(kind: GoalKind) {
        val user = state.user ?: return
        val weightUnit = state.units.weight
        val spec = GoalSpec.of(kind, weightUnit)
        val start = when (kind) {
            GoalKind.Steps -> user.goalSteps.toDouble()
            GoalKind.Cardio -> user.goalCardioMinutesWeekly.toDouble()
            GoalKind.GoalWeight -> {
                val kg = user.goalWeightKg ?: state.latestWeightKg ?: DEFAULT_GOAL_WEIGHT_KG
                spec.snap(UnitConverter.weightFromKg(kg, weightUnit))
            }
        }
        update { copy(editor = ProfileEditor.Goal(kind, start, start, weightUnit)) }
        if (kind == GoalKind.Steps) loadStepAverage()
    }

    private fun onEdit(action: ProfileAction.Edit) {
        when (val editor = state.editor) {
            is ProfileEditor.Profile -> onProfileEdit(editor, action)
            is ProfileEditor.Goal -> onGoalEdit(editor, action)
            is ProfileEditor.UnitsDraft -> onUnitsEdit(editor, action)
            ProfileEditor.Tracking, null -> Unit
        }
    }

    private fun onProfileEdit(editor: ProfileEditor.Profile, action: ProfileAction.Edit) {
        val next = when (action) {
            is ProfileAction.Edit.NameChanged -> editor.copy(name = action.text.take(MAX_NAME_LENGTH))
            is ProfileAction.Edit.HeightCmChanged -> editor.copy(heightCm = action.text.digits(HEIGHT_CM_DIGITS))
            is ProfileAction.Edit.FeetChanged -> editor.copy(feet = action.text.digits(1))
            is ProfileAction.Edit.InchesChanged -> editor.copy(inches = action.text.digits(2))
            is ProfileAction.Edit.BirthYearChanged -> editor.copy(birthYear = action.text.digits(YEAR_DIGITS))
            is ProfileAction.Edit.SexChanged -> editor.copy(sex = action.sex)
            ProfileAction.Edit.Cancel -> null
            ProfileAction.Edit.Save -> {
                saveProfile(editor)
                return
            }

            else -> return
        }
        update { copy(editor = next) }
    }

    private fun saveProfile(editor: ProfileEditor.Profile) {
        if (!editor.canSave) return
        val user = state.user ?: return
        val details = ProfileDetails(
            name = editor.name,
            // Untouched height text keeps the exact value, so 182.5 cm isn't rounded to 183 by a save.
            heightCm = if (editor.isHeightUnchanged) user.height ?: editor.healthConnectCm else editor.heightValue,
            birthYear = editor.birthYear.toIntOrNull(),
            sex = editor.sex,
        )
        save { userRepository.saveProfile(details) }
    }

    private fun onGoalEdit(editor: ProfileEditor.Goal, action: ProfileAction.Edit) {
        val spec = GoalSpec.of(editor.kind, editor.weightUnit)
        when (action) {
            is ProfileAction.Edit.GoalAdjust -> {
                val next = editor.value + action.steps * spec.step
                if (next >= spec.min && next <= spec.max) update { copy(editor = editor.copy(value = next)) }
            }

            is ProfileAction.Edit.GoalPreset -> update { copy(editor = editor.copy(value = action.value.toDouble())) }
            ProfileAction.Edit.Cancel -> update { copy(editor = null) }
            ProfileAction.Edit.Save -> saveGoal(editor)
            else -> Unit
        }
    }

    private fun saveGoal(editor: ProfileEditor.Goal) {
        val user = state.user ?: return
        when (editor.kind) {
            GoalKind.Steps -> save { userRepository.setStepGoal(editor.value.roundToInt()) }
            GoalKind.Cardio -> save { userRepository.setCardioGoalMinutesWeekly(editor.value.roundToInt()) }
            GoalKind.GoalWeight -> {
                // An untouched stepper keeps the stored, unrounded goal.
                val kg = if (editor.value == editor.start && user.goalWeightKg != null) {
                    user.goalWeightKg
                } else {
                    UnitConverter.weightToKg(editor.value, editor.weightUnit)
                }
                save { userRepository.setGoalWeightKg(kg) }
            }
        }
    }

    private fun onUnitsEdit(editor: ProfileEditor.UnitsDraft, action: ProfileAction.Edit) {
        val units = editor.units
        when (action) {
            is ProfileAction.Edit.WeightUnitChanged -> updateUnits(editor, units.copy(weight = action.unit))
            is ProfileAction.Edit.LengthUnitChanged -> updateUnits(editor, units.copy(length = action.unit))
            is ProfileAction.Edit.DistanceUnitChanged -> updateUnits(editor, units.copy(distance = action.unit))

            ProfileAction.Edit.Cancel -> update { copy(editor = null) }
            ProfileAction.Edit.Save -> saveUnits(units)
            else -> Unit
        }
    }

    private fun updateUnits(editor: ProfileEditor.UnitsDraft, units: Units) =
        update { copy(editor = editor.copy(units = units)) }

    private fun saveUnits(units: Units) {
        val saved = state.units
        save {
            if (units.weight != saved.weight) userRepository.setWeightUnit(units.weight)
            if (units.length != saved.length) userRepository.setLengthUnit(units.length)
            if (units.distance != saved.distance) userRepository.setDistanceUnit(units.distance)
        }
    }

    /** OK in the Tracking dialog: saved at once; only how Peak shows nutrition changes. */
    private fun pickTracking(tracking: NutritionTracking) {
        update { copy(editor = null) }
        if (tracking != state.tracking) write { preferences.setTracking(tracking) }
    }

    // endregion

    /** Closes the editor, saves, then offers Undo with what was there before. */
    private fun save(block: suspend () -> Unit) {
        val snapshot = (state.user ?: User()) to state.units
        update { copy(editor = null) }
        write {
            block()
            undoSnapshot = snapshot
            sendEvent(ProfileEvent.ShowSaved)
        }
    }

    private fun undo() {
        val (user, units) = undoSnapshot ?: return
        undoSnapshot = null
        write { userRepository.restore(user, units) }
    }

    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                // A save the person started finishes even if they leave Profile at once.
                withContext(NonCancellable) { block() }
            } catch (_: SQLiteException) {
                sendEvent(ProfileEvent.ShowWriteFailed)
            } catch (_: IOException) {
                sendEvent(ProfileEvent.ShowWriteFailed)
            }
        }
    }

    private inline fun update(transform: ProfileState.() -> ProfileState) {
        mutableStateFlow.value = state.transform()
    }

    companion object {
        const val DEFAULT_GOAL_WEIGHT_KG = 70.0
        const val AVERAGE_DAYS = 28
        const val MAX_NAME_LENGTH = 40
        private const val HEIGHT_CM_DIGITS = 3
        private const val YEAR_DIGITS = 4
        private const val TAG = "ProfileViewModel"
    }
}

private fun String.digits(max: Int): String = filter(Char::isDigit).take(max)

enum class GoalKind { Steps, Cardio, GoalWeight }

/** A goal stepper's step and range, in the unit the sheet shows. */
data class GoalSpec(val step: Double, val min: Double, val max: Double) {
    /** The nearest value on the stepper's steps, within its range. */
    fun snap(value: Double): Double = ((value / step).roundToInt() * step).coerceIn(min, max)

    companion object {
        /** Steps 6,000 to 12,000 as one-tap presets, as designed. */
        val STEP_PRESETS = listOf(6_000, 8_000, 10_000, 12_000)

        @Suppress("MagicNumber")
        fun of(kind: GoalKind, weightUnit: WeightUnit): GoalSpec = when (kind) {
            GoalKind.Steps -> GoalSpec(step = 500.0, min = 1_000.0, max = 50_000.0)
            GoalKind.Cardio -> GoalSpec(step = 10.0, min = 0.0, max = 1_000.0)
            // 30 to 300 kg, in either unit.
            GoalKind.GoalWeight -> when (weightUnit) {
                WeightUnit.KG -> GoalSpec(step = 0.5, min = 30.0, max = 300.0)
                WeightUnit.LBS -> GoalSpec(step = 1.0, min = 67.0, max = 661.0)
            }
        }
    }
}

/** The sheet or dialog open over Profile, with its draft. */
sealed interface ProfileEditor {
    data class Profile(
        val name: String,
        val heightCm: String = "",
        val feet: String = "",
        val inches: String = "",
        val birthYear: String,
        val sex: Gender?,
        val lengthUnit: LengthUnit,
        val birthYears: IntRange,
        /** The draft as it opened, to tell an untouched height from a new one. */
        val original: Profile? = null,
        /** The height Health Connect filled in, unrounded; null when the sheet opened with Peak's or none. */
        val healthConnectCm: Double? = null,
    ) : ProfileEditor {
        val isChanged: Boolean get() = original != null && copy(original = null) != original

        val isHeightUnchanged: Boolean
            get() = original != null && when (lengthUnit) {
                LengthUnit.CM -> heightCm == original.heightCm
                LengthUnit.IN -> feet == original.feet && inches == original.inches
            }

        val isHeightFromHealthConnect: Boolean get() = healthConnectCm != null && isHeightUnchanged

        /** The fields for [cm] in both units. */
        fun withHeight(cm: Double): Profile {
            val (ft, inch) = UnitConverter.cmToFeetAndInches(cm)
            val rounded = UnitConverter.roundHalfUp(cm, 0).toInt()
            return copy(heightCm = rounded.toString(), feet = ft.toString(), inches = inch.toString())
        }

        /**
         * [cm] in an empty height, as if the sheet had opened with it, so it isn't a change to discard. One
         * already typed stays, and one out of the sheet's range is ignored (TOM-140).
         */
        fun withHealthConnectHeight(cm: Double): Profile {
            val isEmpty = heightCm.isEmpty() && feet.isEmpty() && inches.isEmpty()
            val filled = withHeight(cm).copy(healthConnectCm = cm)
            if (!isEmpty || filled.heightValue == null) return this
            return filled.copy(original = original?.withHeight(cm)?.copy(healthConnectCm = cm))
        }

        private val height: Triple<FieldState, HeightError?, Double?>
            get() = when (lengthUnit) {
                LengthUnit.CM -> ProfileValidation.heightCm(heightCm).let { (state, cm) ->
                    Triple(state, HeightError.CmRange.takeIf { state == FieldState.Invalid }, cm)
                }

                LengthUnit.IN -> ProfileValidation.heightFeetInches(feet, inches)
            }

        val heightError: HeightError? get() = height.second
        val heightValue: Double? get() = height.third

        private val birthYearState: FieldState get() = ProfileValidation.check(birthYear, birthYears)
        val birthYearError: Boolean get() = birthYearState == FieldState.Invalid

        val canSave: Boolean
            get() = height.first in SAVABLE && birthYearState in SAVABLE

        private companion object {
            val SAVABLE = setOf(FieldState.Empty, FieldState.Valid)
        }
    }

    data class Goal(
        val kind: GoalKind,
        val value: Double,
        /** Where the stepper started. */
        val start: Double,
        val weightUnit: WeightUnit,
        /** Average steps a day over the last 4 weeks; null when unknown. */
        val stepAverage: Long? = null,
    ) : ProfileEditor {
        val isChanged: Boolean get() = value != start
        val spec: GoalSpec get() = GoalSpec.of(kind, weightUnit)
        val canDecrease: Boolean get() = value - spec.step >= spec.min
        val canIncrease: Boolean get() = value + spec.step <= spec.max
    }

    data class UnitsDraft(val units: Units) : ProfileEditor

    /** The Tracking dialog; it keeps its own selection until OK (TOM-137). */
    data object Tracking : ProfileEditor
}

data class ProfileState(
    val version: AppVersion,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val user: User? = null,
    val units: Units = Units(),
    val tracking: NutritionTracking = NutritionTracking.Blocks,
    val latestWeightKg: Double? = null,
    /** Null until the first check. */
    val healthConnect: HealthConnectStatus? = null,
    val editor: ProfileEditor? = null,
)

sealed interface ProfileEvent {
    data object ShowSaved : ProfileEvent
    data object ShowWriteFailed : ProfileEvent
    data object ShowNoEmailApp : ProfileEvent
    data class LaunchPermissionRequest(val permissions: Set<String>) : ProfileEvent
    data object OpenHealthConnectSettings : ProfileEvent
    data object OpenHealthConnectInstall : ProfileEvent

    /** Opens the email app; the screen builds the subject from [version]. */
    data class ComposeFeedback(val version: AppVersion) : ProfileEvent
}

sealed interface ProfileAction {
    /** Profile is on screen again (also after Health Connect's screens). */
    data object Resumed : ProfileAction
    data object EditProfileClick : ProfileAction
    data class GoalClick(val kind: GoalKind) : ProfileAction
    data object UnitsClick : ProfileAction
    data object TrackingClick : ProfileAction
    data class TrackingPicked(val tracking: NutritionTracking) : ProfileAction
    data object TrackingDismiss : ProfileAction
    data object ConnectClick : ProfileAction
    data class PermissionsResult(val granted: Set<String>) : ProfileAction
    data object HealthConnectClick : ProfileAction
    data object GetHealthConnectClick : ProfileAction
    data object FeedbackClick : ProfileAction
    data object FeedbackAppMissing : ProfileAction
    data object Undo : ProfileAction

    /** Changes to the open sheet or dialog. */
    sealed interface Edit : ProfileAction {
        data class NameChanged(val text: String) : Edit
        data class HeightCmChanged(val text: String) : Edit
        data class FeetChanged(val text: String) : Edit
        data class InchesChanged(val text: String) : Edit
        data class BirthYearChanged(val text: String) : Edit
        data class SexChanged(val sex: Gender) : Edit

        /** [steps] stepper steps up (positive) or down. */
        data class GoalAdjust(val steps: Int) : Edit
        data class GoalPreset(val value: Int) : Edit
        data class WeightUnitChanged(val unit: WeightUnit) : Edit
        data class LengthUnitChanged(val unit: LengthUnit) : Edit
        data class DistanceUnitChanged(val unit: DistanceUnit) : Edit
        data object Save : Edit
        data object Cancel : Edit
    }

    sealed interface Internal : ProfileAction {
        data class Loaded(val user: User, val units: Units) : Internal
        data object LoadFailed : Internal
        data class WeightLoaded(val kg: Double?) : Internal
        data class StatusLoaded(val status: HealthConnectStatus) : Internal
        data class HeightLoaded(val cm: Double) : Internal
        data class StepAverageLoaded(val average: Long?) : Internal
        data class TrackingLoaded(val tracking: NutritionTracking) : Internal
    }
}
