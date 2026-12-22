package dev.tomislavmiksik.peak.ui.importexport

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.importexport.CsvExporter
import dev.tomislavmiksik.peak.core.data.importexport.PeakExportKind
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ImportExportViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val clock = MutableClock(Instant.parse("2026-12-22T10:00:00Z"))
    private val today = LocalDate.of(2026, 12, 22)
    private val measurements = FakeMeasurementRepository()
    private val nutrition = FakeNutritionRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val exported = mutableListOf<Set<PeakExportKind>>()
    private var failExport = false
    private val exporter = object : CsvExporter {
        override suspend fun export(kinds: Set<PeakExportKind>): List<String> {
            if (failExport) throw IOException("disk full")
            exported += kinds
            return kinds.map { "content://export/${it.prefix}" }
        }
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun weigh(date: LocalDate) = Measurement(
        date = date,
        timestamp = date.atStartOfDay().toInstant(java.time.ZoneOffset.UTC),
        type = MeasurementType.WEIGHT,
        value = 90f,
    )

    private fun TestScope.viewModel(): ImportExportViewModel {
        val viewModel = ImportExportViewModel(measurements, nutrition, preferences, exporter, clock)
        advanceUntilIdle()
        return viewModel
    }

    private fun withData() {
        measurements.stored.value = listOf(weigh(today), weigh(today), weigh(today.minusDays(1)))
        nutrition.loggedDates.value = setOf(today)
    }

    @Test
    fun `both kinds are ticked at first, with their days`() = runTest {
        withData()
        val state = viewModel().stateFlow.value

        assertEquals(2, state.measurementDays)
        assertEquals(1, state.foodDays)
        assertEquals(setOf(PeakExportKind.MEASUREMENTS, PeakExportKind.FOOD_LOG), state.kinds)
        assertNull(state.lastExport)
        assertTrue(state.hasData)
    }

    @Test
    fun `unticking one leaves one file, both leaves none`() = runTest {
        withData()
        val viewModel = viewModel()

        viewModel.trySendAction(ExportAction.ToggleFood)
        advanceUntilIdle()
        assertEquals(setOf(PeakExportKind.MEASUREMENTS), viewModel.stateFlow.value.kinds)

        viewModel.trySendAction(ExportAction.ToggleMeasurements)
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.kinds.isEmpty())

        viewModel.trySendAction(ExportAction.Export)
        advanceUntilIdle()
        assertTrue(exported.isEmpty())
    }

    @Test
    fun `nothing logged leaves nothing to tick or export`() = runTest {
        val viewModel = viewModel()
        viewModel.trySendAction(ExportAction.ToggleFood)
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(0, state.measurementDays)
        assertEquals(0, state.foodDays)
        assertTrue(state.kinds.isEmpty())
        assertFalse(state.hasData)
        assertTrue(state.foodTicked)
    }

    @Test
    fun `export shares the files and keeps today as the last export`() = runTest {
        withData()
        val viewModel = viewModel()
        val events = mutableListOf<ExportEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }

        viewModel.trySendAction(ExportAction.Export)
        advanceUntilIdle()

        assertEquals(listOf(setOf(PeakExportKind.MEASUREMENTS, PeakExportKind.FOOD_LOG)), exported)
        assertEquals(
            listOf(ExportEvent.Share(listOf("content://export/peak-measurements", "content://export/peak-food-log"))),
            events,
        )
        assertEquals(today, preferences.lastExportDateFlow.first())
        assertEquals(today, viewModel.stateFlow.value.lastExport)
    }

    @Test
    fun `a failed export says so and keeps the last date`() = runTest {
        withData()
        failExport = true
        val viewModel = viewModel()

        viewModel.trySendAction(ExportAction.Export)
        advanceUntilIdle()

        assertTrue(viewModel.stateFlow.value.failed)
        assertFalse(viewModel.stateFlow.value.exporting)
        assertNull(preferences.lastExportDateFlow.first())
    }
}
