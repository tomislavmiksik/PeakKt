package dev.tomislavmiksik.peak.ui.progress.history

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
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
class MeasurementHistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val measurements = FakeMeasurementRepository()
    private val clock = MutableClock(Instant.parse("2026-12-19T08:00:00Z"))
    private val today = LocalDate.of(2026, 12, 19)
    private val events = mutableListOf<MeasurementHistoryEvent>()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        measurements.weights = listOf(
            entry(0, MeasurementType.CHEST, 108f),
            entry(100, MeasurementType.CHEST, 110f),
            entry(200, MeasurementType.CHEST, 112f),
            entry(0, MeasurementType.ARMS, 38f),
        )
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun entry(daysAgo: Long, type: MeasurementType, value: Float) = Measurement(
        date = today.minusDays(daysAgo),
        timestamp = clock.now.minusSeconds(daysAgo * 86_400),
        type = type,
        value = value,
    )

    private fun TestScope.createViewModel(saved: SavedStateHandle = SavedStateHandle()): MeasurementHistoryViewModel {
        val viewModel = MeasurementHistoryViewModel(saved, measurements, FakeUserRepository(), clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.send(viewModel: MeasurementHistoryViewModel, vararg actions: MeasurementHistoryAction) {
        actions.forEach(viewModel::trySendAction)
        advanceUntilIdle()
    }

    @Test
    fun `it opens on the first body part with entries`() = runTest(dispatcher) {
        val state = createViewModel().stateFlow.value
        assertEquals(MeasurementType.CHEST, state.type)
        assertEquals(108.0, state.latestCm!!, 0.001)
        assertEquals(-4.0, state.changeCm!!, 0.001)
        assertEquals(today.minusDays(200), state.firstDate)
    }

    @Test
    fun `a range leaves out older entries but keeps the latest value`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, MeasurementHistoryAction.SelectPeriod(PeriodSelection(Period.LastHalf, today)))
        assertEquals(2, viewModel.stateFlow.value.entries.size)
        assertEquals(-2.0, viewModel.stateFlow.value.changeCm!!, 0.001)
        send(viewModel, MeasurementHistoryAction.SelectPeriod(PeriodSelection(Period.LastQuarter, today)))
        assertNull(viewModel.stateFlow.value.changeCm)
        assertEquals(108.0, viewModel.stateFlow.value.latestCm!!, 0.001)
    }

    @Test
    fun `an earlier last day is as of that day, and survives the app being closed in the background`() =
        runTest(dispatcher) {
            val saved = SavedStateHandle()
            val earlier = PeriodSelection(Period.All, today.minusDays(1))
            send(createViewModel(saved), MeasurementHistoryAction.SelectPeriod(earlier))

            val state = createViewModel(saved).stateFlow.value
            assertEquals(earlier, state.selection)
            assertEquals(110.0, state.latestCm!!, 0.001)
            assertEquals(2, state.entries.size)
        }

    @Test
    fun `changing an entry saves only that body part on that day`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, MeasurementHistoryAction.Edit(today.minusDays(100)))
        assertEquals("110.0", viewModel.stateFlow.value.entry!!.let { it.draft.text(it.field) }.replace(',', '.'))
        send(viewModel, MeasurementHistoryAction.EditText("109,5"), MeasurementHistoryAction.EditSave)

        assertEquals(mapOf(MeasurementType.CHEST to 109.5), measurements.saved.single())
        assertEquals(today.minusDays(100), measurements.savedOn.single())
        assertNull(viewModel.stateFlow.value.entry)
        assertTrue(events.single() is MeasurementHistoryEvent.ShowSaved)
    }

    @Test
    fun `a value out of range, or none, isn't saved`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, MeasurementHistoryAction.Edit(today))
        listOf("5", "", "abc").forEach { text ->
            send(viewModel, MeasurementHistoryAction.EditText(text), MeasurementHistoryAction.EditSave)
            assertFalse(viewModel.stateFlow.value.entry!!.draft.canSave)
        }
        assertTrue(measurements.saved.isEmpty())
    }

    @Test
    fun `deleting offers Undo with the deleted entry`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, MeasurementHistoryAction.Edit(today), MeasurementHistoryAction.EditDelete)
        assertEquals(110.0, viewModel.stateFlow.value.latestCm!!, 0.001)

        val undo = (events.single() as MeasurementHistoryEvent.ShowDeleted).undo
        assertEquals(108f, undo.previous.getValue(MeasurementType.CHEST)!!.value)
        send(viewModel, MeasurementHistoryAction.Undo(undo))
        assertEquals(listOf(undo), measurements.undone)
    }

    @Test
    fun `a failed save keeps the dialog with what was typed`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        measurements.failSave = true
        send(
            viewModel,
            MeasurementHistoryAction.Edit(today),
            MeasurementHistoryAction.EditText("107"),
            MeasurementHistoryAction.EditSave,
        )
        val entry = viewModel.stateFlow.value.entry!!
        assertEquals("107", entry.draft.text(entry.field))
        assertFalse(entry.draft.isSaving)
        assertEquals(MeasurementHistoryEvent.ShowFailed, events.single())
    }

    @Test
    fun `days with only photos are listed, but aren't entries`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val before = viewModel.stateFlow.value
        val oldest = today.minusDays(300)
        val rows = before.rows(setOf(today, today.minusDays(3), oldest))
        assertEquals(
            listOf(
                today to 108.0,
                today.minusDays(3) to null,
                today.minusDays(100) to 110.0,
                today.minusDays(200) to 112.0,
                oldest to null,
            ),
            rows,
        )
        assertEquals("the first entry stays", today.minusDays(200), before.firstDate)
        assertEquals(3, before.entries.size)

        // Today has a chest but no thighs.
        send(viewModel, MeasurementHistoryAction.SelectType(MeasurementType.THIGHS))
        assertEquals(listOf(today to null), viewModel.stateFlow.value.rows(setOf(today)))
        send(viewModel, MeasurementHistoryAction.SelectPeriod(PeriodSelection(Period.LastQuarter, today)))
        assertTrue(viewModel.stateFlow.value.rows(setOf(oldest)).isEmpty())
    }

    @Test
    fun `All starts on the first listed day, an entry or a photo`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        val chest = viewModel.stateFlow.value
        val firstChest = today.minusDays(200)
        val older = today.minusDays(300)
        assertEquals(firstChest, chest.firstListedDay(emptySet()))
        assertEquals(firstChest, chest.firstListedDay(setOf(today.minusDays(3))))
        assertEquals(older, chest.firstListedDay(setOf(today.minusDays(3), older)))

        // No thighs on any day: only the photos count, not the chest's older entries.
        send(viewModel, MeasurementHistoryAction.SelectType(MeasurementType.THIGHS))
        val thighs = viewModel.stateFlow.value
        assertEquals(today.minusDays(3), thighs.firstListedDay(setOf(today, today.minusDays(3))))
        assertNull(thighs.firstListedDay(emptySet()))
    }

    @Test
    fun `no listed day is outside the dates in the bar`() = runTest(dispatcher) {
        measurements.weights = emptyList()
        val viewModel = createViewModel()
        val photoDays = setOf(today.minusDays(18), today.minusDays(5))
        listOf(today, today.minusDays(10), today.minusDays(30)).forEach { lastDay ->
            send(viewModel, MeasurementHistoryAction.SelectPeriod(PeriodSelection(Period.All, lastDay)))
            val state = viewModel.stateFlow.value
            val bar = state.selection.range(state.firstListedDay(photoDays))
            assertEquals(photoDays.filter { it in bar }.sortedDescending(), state.rows(photoDays).map { it.first })
        }
    }
}
