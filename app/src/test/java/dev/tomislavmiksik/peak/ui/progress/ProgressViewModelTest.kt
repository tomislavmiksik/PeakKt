package dev.tomislavmiksik.peak.ui.progress

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val measurements = FakeMeasurementRepository()
    private val healthConnect = FakeHealthConnectRepository()
    private val user = FakeUserRepository()
    private val clock = MutableClock(Instant.parse("2026-12-19T08:00:00Z"))
    private val today = LocalDate.of(2026, 12, 19)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(): Pair<ProgressViewModel, List<ProgressEvent>> {
        val viewModel = ProgressViewModel(measurements, healthConnect, user, clock)
        val events = mutableListOf<ProgressEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.eventFlow.collect { events += it }
        }
        return viewModel to events
    }

    private fun entry(type: MeasurementType, value: Float, daysAgo: Long = 0) = Measurement(
        date = today.minusDays(daysAgo),
        timestamp = clock.now.minusSeconds(daysAgo * 86_400),
        type = type,
        value = value,
    )

    @Test
    fun `without any measurement it is the first day`() = runTest {
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.stateFlow.value.isFirstDay)
    }

    @Test
    fun `weight card numbers follow the weigh-ins and the goal`() = runTest {
        user.storedUser.value = user.storedUser.value.copy(goalWeightKg = 90.0)
        measurements.weights = listOf(
            entry(MeasurementType.WEIGHT, 94.2f),
            entry(MeasurementType.WEIGHT, 97.4f, daysAgo = 30),
            entry(MeasurementType.BODY_FAT, 21.8f),
        )
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()

        val weight = viewModel.stateFlow.value.data!!.weight!!
        assertFalse(viewModel.stateFlow.value.isFirstDay)
        assertEquals(94.2, weight.averageKg, 0.01)
        assertEquals(4.2, weight.toGoalKg!!, 0.01)
        assertEquals(-3.2, weight.sinceStartKg!!, 0.01)
        assertEquals(21.8, weight.bodyFatPercent!!, 0.01)
    }

    @Test
    fun `opening syncs with Health Connect and shows where weight comes from`() = runTest {
        val (viewModel, _) = createViewModel()
        viewModel.trySendAction(ProgressAction.Resumed)
        advanceUntilIdle()

        assertEquals(1, measurements.syncCalls)
        assertTrue(viewModel.stateFlow.value.isConnected)
    }

    @Test
    fun `a failed pull to refresh says so, a failed sync on opening doesn't`() = runTest {
        measurements.failSync = true
        val (viewModel, events) = createViewModel()
        viewModel.trySendAction(ProgressAction.Resumed)
        advanceUntilIdle()
        assertTrue(events.isEmpty())

        viewModel.trySendAction(ProgressAction.Refresh)
        advanceUntilIdle()

        assertEquals(listOf(ProgressEvent.ShowSyncFailed), events)
        assertFalse(viewModel.stateFlow.value.isRefreshing)
    }

    @Test
    fun `saving stores metric values, closes the sheet and offers Undo`() = runTest {
        measurements.saveResult = HealthConnectWrite.Refused
        val (viewModel, events) = createViewModel()
        advanceUntilIdle()

        viewModel.trySendAction(ProgressAction.OpenSheet(MeasurementField.Weight))
        viewModel.trySendAction(ProgressAction.SheetText(MeasurementField.Weight, "94.2"))
        viewModel.trySendAction(ProgressAction.SheetText(MeasurementField.Waist, "98.5"))
        viewModel.trySendAction(ProgressAction.SheetSave)
        advanceUntilIdle()

        assertEquals(mapOf(MeasurementType.WEIGHT to 94.2, MeasurementType.WAIST to 98.5), measurements.saved.single())
        assertNull(viewModel.stateFlow.value.draft)
        val saved = events.single() as ProgressEvent.ShowSaved
        assertEquals(HealthConnectWrite.Refused, saved.result.healthConnect)

        viewModel.trySendAction(ProgressAction.Undo(saved.result.undo))
        advanceUntilIdle()
        assertEquals(1, measurements.undone.size)
    }

    @Test
    fun `invalid values don't save, and a failed save keeps the sheet open`() = runTest {
        val (viewModel, events) = createViewModel()
        advanceUntilIdle()
        viewModel.trySendAction(ProgressAction.OpenSheet(MeasurementField.Weight))
        viewModel.trySendAction(ProgressAction.SheetText(MeasurementField.Weight, "12"))
        viewModel.trySendAction(ProgressAction.SheetSave)
        advanceUntilIdle()
        assertTrue(measurements.saved.isEmpty())

        measurements.failSave = true
        viewModel.trySendAction(ProgressAction.SheetText(MeasurementField.Weight, "94.2"))
        viewModel.trySendAction(ProgressAction.SheetSave)
        advanceUntilIdle()

        assertEquals(listOf(ProgressEvent.ShowSaveFailed), events)
        assertFalse(viewModel.stateFlow.value.draft!!.isSaving)
    }
}
