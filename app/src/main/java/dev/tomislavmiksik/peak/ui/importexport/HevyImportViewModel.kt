package dev.tomislavmiksik.peak.ui.importexport

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.importexport.HevyFileReader
import dev.tomislavmiksik.peak.core.data.importexport.FoodLogImportPlanner
import dev.tomislavmiksik.peak.core.data.importexport.HevyImportPlanner
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.BODY_LENGTH_TYPES
import dev.tomislavmiksik.peak.core.domain.model.BodyAccess
import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.FoodLogFile
import dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan
import dev.tomislavmiksik.peak.core.domain.model.HEVY_SOURCE
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.core.domain.model.ImportSource
import dev.tomislavmiksik.peak.core.domain.model.PEAK_FILE_SOURCE
import dev.tomislavmiksik.peak.core.domain.model.PeakReadResult
import dev.tomislavmiksik.peak.core.domain.model.HevyFile
import dev.tomislavmiksik.peak.core.domain.model.HevyImportPlan
import dev.tomislavmiksik.peak.core.domain.model.HevyReadResult
import dev.tomislavmiksik.peak.core.domain.model.LimbPick
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import dev.tomislavmiksik.peak.ui.progress.ChartRange
import dev.tomislavmiksik.peak.ui.progress.ProgressRangeRequests
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Why a picked file can't be imported; the PEAK ones are for From a Peak export (TOM-151). */
enum class CantReadReason { WORKOUTS, OTHER, NOTHING, NOT_PEAK, NOTHING_PEAK }

/** Done's line about Health Connect. */
enum class DoneHealthConnect { NONE, SAVED, LATER }

/**
 * Import from Hevy (TOM-150) or from a Peak export (TOM-151): reading the file, the preview,
 * importing and the summary.
 */
sealed interface HevyImportState {
    data object Reading : HevyImportState

    /** Room couldn't be read for the preview; Try again reads the file again. */
    data object LoadFailed : HevyImportState

    data class CantRead(val fileName: String?, val reason: CantReadReason) : HevyImportState

    @Immutable
    data class Preview(
        val fileName: String,
        val firstDay: LocalDate,
        val lastDay: LocalDate,
        val days: Int,
        /** Values per kind in the file, Weight first; kinds without values are left out. */
        val kindCounts: Map<MeasurementType, Int>,
        val unreadableRows: Int,
        val hasArms: Boolean,
        val hasThighs: Boolean,
        val arms: LimbPick = LimbPick.AVERAGE,
        val thighs: LimbPick = LimbPick.AVERAGE,
        val choice: ExistingChoice = ExistingChoice.KEEP_PEAK,
        /** Peak may write weight or body fat: the switch shows. */
        val canWriteHealthConnect: Boolean,
        val toHealthConnect: Boolean = true,
        val plan: HevyImportPlan,
        val importing: Boolean = false,
        val saveFailed: Boolean = false,
        /** A Peak measurements export (TOM-151): no Hevy note, "Overwrite with the file's". */
        val source: ImportSource = ImportSource.HEVY,
    ) : HevyImportState {
        val hasLengths: Boolean get() = kindCounts.keys.any { it in BODY_LENGTH_TYPES }
        val daysToImport: Int get() = plan.changedDays.size
    }

    @Immutable
    data class Done(val plan: HevyImportPlan, val healthConnect: DoneHealthConnect) : HevyImportState

    /** A Peak food log export (TOM-151), before Import. */
    @Immutable
    data class FoodPreview(
        val fileName: String,
        val firstDay: LocalDate,
        val lastDay: LocalDate,
        val days: Int,
        /** Rows in the file with a food and grams, and the others. */
        val foods: Int,
        val quickAdds: Int,
        val unreadableRows: Int,
        val choice: ExistingChoice = ExistingChoice.KEEP_PEAK,
        val plan: FoodLogImportPlan,
        val importing: Boolean = false,
        val saveFailed: Boolean = false,
    ) : HevyImportState {
        val daysToImport: Int get() = plan.days.size
    }

    @Immutable
    data class FoodDone(val plan: FoodLogImportPlan) : HevyImportState
}

sealed interface HevyImportAction {
    data class FilePicked(val uri: String) : HevyImportAction
    data class PickArms(val pick: LimbPick) : HevyImportAction
    data class PickThighs(val pick: LimbPick) : HevyImportAction
    data class PickChoice(val choice: ExistingChoice) : HevyImportAction
    data class HealthConnectSwitch(val on: Boolean) : HevyImportAction
    data object Import : HevyImportAction
    data object Retry : HevyImportAction
    data object SeeOnProgress : HevyImportAction
}

@HiltViewModel
@Suppress("LongParameterList") // One repository per kind of data the import reads or saves.
class HevyImportViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val files: HevyFileReader,
    private val measurements: MeasurementRepository,
    private val healthConnect: HealthConnectRepository,
    private val rangeRequests: ProgressRangeRequests,
    private val clock: Clock,
    private val nutrition: NutritionRepository,
    private val foods: FoodRepository,
) : BaseViewModel<HevyImportState, Nothing, HevyImportAction>(initialState = HevyImportState.Reading) {

    private var readJob: Job? = null
    private var file: HevyFile? = null

    /** Every row Peak has on the file's days, read once per file. */
    private var existing: List<Measurement> = emptyList()

    /** A Peak food log being previewed, and the days Peak has any entry on (TOM-151). */
    private var foodLog: FoodLogFile? = null
    private var loggedDates: Set<LocalDate> = emptySet()

    /** Hevy's measurements export, or one of Peak's own (the route's `source`, TOM-151). */
    private val source: ImportSource =
        ImportSource.entries.firstOrNull { it.name == savedStateHandle.get<String>(SOURCE_KEY) } ?: ImportSource.HEVY

    /** The screen's title says which kind of file it reads. */
    val isPeak: Boolean get() = source == ImportSource.PEAK

    init {
        savedStateHandle.get<String>(URI_KEY)?.let(::read)
    }

    override fun handleAction(action: HevyImportAction) {
        when (action) {
            is HevyImportAction.FilePicked -> {
                savedStateHandle[URI_KEY] = action.uri
                read(action.uri)
            }
            is HevyImportAction.PickArms -> replan { copy(arms = action.pick) }
            is HevyImportAction.PickThighs -> replan { copy(thighs = action.pick) }
            is HevyImportAction.PickChoice -> if (state is HevyImportState.FoodPreview) {
                replanFood(action.choice)
            } else {
                replan { copy(choice = action.choice) }
            }
            is HevyImportAction.HealthConnectSwitch -> replan { copy(toHealthConnect = action.on) }
            HevyImportAction.Import -> if (state is HevyImportState.FoodPreview) importFood() else import()
            HevyImportAction.Retry -> savedStateHandle.get<String>(URI_KEY)?.let(::read)
            HevyImportAction.SeeOnProgress -> rangeRequests.request(ChartRange.ALL)
        }
    }

    private fun read(uri: String) {
        readJob?.cancel()
        mutableStateFlow.value = HevyImportState.Reading
        readJob = viewModelScope.launch {
            if (source == ImportSource.PEAK) {
                mutableStateFlow.value = readPeak(uri)
                return@launch
            }
            val (name, result) = files.read(uri)
            mutableStateFlow.value = when (result) {
                HevyReadResult.WorkoutExport -> HevyImportState.CantRead(name, CantReadReason.WORKOUTS)
                HevyReadResult.NotHevy -> HevyImportState.CantRead(name, CantReadReason.OTHER)
                HevyReadResult.NothingToImport -> HevyImportState.CantRead(name, CantReadReason.NOTHING)
                is HevyReadResult.Hevy -> preview(result.file)
            }
        }
    }

    private suspend fun readPeak(uri: String): HevyImportState {
        val (name, result) = files.readPeak(uri)
        return when (result) {
            PeakReadResult.NotPeak -> HevyImportState.CantRead(name, CantReadReason.NOT_PEAK)
            PeakReadResult.NothingToImport -> HevyImportState.CantRead(name, CantReadReason.NOTHING_PEAK)
            is PeakReadResult.Measurements -> preview(result.file)
            is PeakReadResult.FoodLog -> foodPreview(result.file)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun foodPreview(file: FoodLogFile): HevyImportState {
        val dates = try {
            nutrition.loggedDates.first()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Reading Peak's food log failed", e)
            return HevyImportState.LoadFailed
        }
        foodLog = file
        loggedDates = dates
        val rows = file.days.values.flatten()
        return HevyImportState.FoodPreview(
            fileName = file.name,
            firstDay = file.days.firstKey(),
            lastDay = file.days.lastKey(),
            days = file.days.size,
            foods = rows.count { it.isFood },
            quickAdds = rows.count { !it.isFood },
            unreadableRows = file.unreadableRows,
            plan = FoodLogImportPlanner.plan(file, dates, ExistingChoice.KEEP_PEAK),
        )
    }

    private fun replanFood(choice: ExistingChoice) {
        val preview = state as? HevyImportState.FoodPreview
        val file = foodLog
        if (preview == null || file == null || preview.importing) return
        mutableStateFlow.value = preview.copy(
            choice = choice,
            plan = FoodLogImportPlanner.plan(file, loggedDates, choice),
            saveFailed = false,
        )
    }

    @Suppress("TooGenericExceptionCaught")
    private fun importFood() {
        val preview = state as? HevyImportState.FoodPreview ?: return
        if (preview.importing || preview.daysToImport == 0) return
        mutableStateFlow.value = preview.copy(importing = true, saveFailed = false)
        viewModelScope.launch {
            mutableStateFlow.value = try {
                val names = preview.plan.days.values.flatten().filter { it.isFood }.mapNotNull { it.food }.toSet()
                nutrition.importFoodLog(preview.plan, foods.localFoodIdsByName(names))
                HevyImportState.FoodDone(preview.plan)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Saving the food log import failed", e)
                preview.copy(importing = false, saveFailed = true)
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun preview(hevy: HevyFile): HevyImportState {
        val loaded = try {
            measurements.measurementsBetween(hevy.days.firstKey(), hevy.days.lastKey())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Reading Peak's measurements failed", e)
            return HevyImportState.LoadFailed
        }
        val access = try {
            healthConnect.bodyAccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Checking Health Connect access failed", e)
            BodyAccess.NONE
        }
        file = hevy
        existing = loaded
        val values = HevyImportPlanner.resolve(hevy, LimbPick.AVERAGE, LimbPick.AVERAGE)
        val base = HevyImportState.Preview(
            fileName = hevy.name,
            firstDay = hevy.days.firstKey(),
            lastDay = hevy.days.lastKey(),
            days = hevy.days.size,
            kindCounts = KIND_ORDER.associateWith { type -> values.values.count { type in it } }
                .filterValues { it > 0 },
            unreadableRows = hevy.unreadableRows,
            hasArms = hevy.hasArms,
            hasThighs = hevy.hasThighs,
            canWriteHealthConnect = access.write.isNotEmpty(),
            plan = EMPTY_PLAN,
            source = source,
        )
        return base.withPlan(hevy)
    }

    private fun HevyImportState.Preview.withPlan(hevy: HevyFile): HevyImportState.Preview {
        val values = HevyImportPlanner.resolve(hevy, arms, thighs)
        val plan = HevyImportPlanner.plan(
            values,
            existing,
            choice,
            canWriteHealthConnect && toHealthConnect,
            clock.zone,
            clock.instant(),
            keptSource = if (source == ImportSource.PEAK) PEAK_FILE_SOURCE else HEVY_SOURCE,
        )
        return copy(plan = plan)
    }

    private fun replan(change: HevyImportState.Preview.() -> HevyImportState.Preview) {
        val preview = state as? HevyImportState.Preview
        val hevy = file
        if (preview != null && hevy != null && !preview.importing) {
            mutableStateFlow.value = preview.change().withPlan(hevy).copy(saveFailed = false)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun import() {
        val preview = state as? HevyImportState.Preview ?: return
        if (preview.importing || preview.daysToImport == 0) return
        mutableStateFlow.value = preview.copy(importing = true, saveFailed = false)
        viewModelScope.launch {
            mutableStateFlow.value = try {
                val result = measurements.importHevy(preview.plan)
                val line = when {
                    !(preview.canWriteHealthConnect && preview.toHealthConnect) -> DoneHealthConnect.NONE
                    result.healthConnect == HealthConnectWrite.Written -> DoneHealthConnect.SAVED
                    result.healthConnect == HealthConnectWrite.Refused -> DoneHealthConnect.LATER
                    else -> DoneHealthConnect.NONE
                }
                HevyImportState.Done(preview.plan, line)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Saving the import failed", e)
                preview.copy(importing = false, saveFailed = true)
            }
        }
    }

    private companion object {
        const val TAG = "HevyImport"

        /** The route's argument, `HevyImportRoute.uri`; a later pick replaces it. */
        const val URI_KEY = "uri"

        /** The route's `source`, an [ImportSource] name. */
        const val SOURCE_KEY = "source"

        val KIND_ORDER = listOf(MeasurementType.WEIGHT, MeasurementType.BODY_FAT) + BODY_LENGTH_TYPES

        val EMPTY_PLAN = HevyImportPlan(emptyList(), 0, emptyList(), 0, emptyMap())
    }
}
