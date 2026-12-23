package dev.tomislavmiksik.peak.ui.importexport

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.importexport.CsvExporter
import dev.tomislavmiksik.peak.core.data.importexport.PeakExportKind
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** The Export card (TOM-151). Days are null until read; a kind with no days can't be ticked. */
@Immutable
data class ExportState(
    val measurementDays: Int? = null,
    val foodDays: Int? = null,
    val measurementsTicked: Boolean = true,
    val foodTicked: Boolean = true,
    val lastExport: LocalDate? = null,
    val today: LocalDate,
    val exporting: Boolean = false,
    val failed: Boolean = false,
) {
    /** The kinds that will be exported: ticked and with something logged. */
    val kinds: Set<PeakExportKind>
        get() = buildSet {
            if (measurementsTicked && (measurementDays ?: 0) > 0) add(PeakExportKind.MEASUREMENTS)
            if (foodTicked && (foodDays ?: 0) > 0) add(PeakExportKind.FOOD_LOG)
        }

    val hasData: Boolean get() = (measurementDays ?: 0) > 0 || (foodDays ?: 0) > 0
}

sealed interface ExportAction {
    data object ToggleMeasurements : ExportAction
    data object ToggleFood : ExportAction
    data object Export : ExportAction
}

sealed interface ExportEvent {
    /** Opens Android's share menu with these `content://` URIs. */
    data class Share(val uris: List<String>) : ExportEvent
}

/** Import and export's Export card: the days per kind, the ticks, and writing the files. */
@HiltViewModel
class ImportExportViewModel @Inject constructor(
    measurements: MeasurementRepository,
    nutrition: NutritionRepository,
    private val preferences: PeakPreferencesDataSource,
    private val exporter: CsvExporter,
    private val clock: Clock,
) : BaseViewModel<ExportState, ExportEvent, ExportAction>(
    initialState = ExportState(today = LocalDate.now(clock)),
) {

    init {
        combine(
            measurements.measurements.map { rows -> rows.map { it.date }.toSet().size }.distinctUntilChanged(),
            nutrition.loggedDates.map { it.size }.distinctUntilChanged(),
            preferences.lastExportDateFlow,
        ) { measurementDays, foodDays, last -> Triple(measurementDays, foodDays, last) }
            .onEach { (measurementDays, foodDays, last) ->
                mutableStateFlow.value = state.copy(
                    measurementDays = measurementDays,
                    foodDays = foodDays,
                    lastExport = last,
                )
            }
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: ExportAction) {
        when (action) {
            ExportAction.ToggleMeasurements -> if ((state.measurementDays ?: 0) > 0) {
                mutableStateFlow.value = state.copy(measurementsTicked = !state.measurementsTicked, failed = false)
            }
            ExportAction.ToggleFood -> if ((state.foodDays ?: 0) > 0) {
                mutableStateFlow.value = state.copy(foodTicked = !state.foodTicked, failed = false)
            }
            ExportAction.Export -> export()
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun export() {
        val kinds = state.kinds
        if (kinds.isEmpty() || state.exporting) return
        mutableStateFlow.value = state.copy(exporting = true, failed = false)
        viewModelScope.launch {
            try {
                val uris = exporter.export(kinds)
                preferences.setLastExportDate(LocalDate.now(clock))
                mutableStateFlow.value = state.copy(exporting = false)
                sendEvent(ExportEvent.Share(uris))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Writing the export failed", e)
                mutableStateFlow.value = state.copy(exporting = false, failed = true)
            }
        }
    }

    private companion object {
        const val TAG = "Export"
    }
}
