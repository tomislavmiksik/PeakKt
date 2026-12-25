package dev.tomislavmiksik.peak.ui.progress

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightAdvice
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeRegimenRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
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
    private val regimen = FakeRegimenRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val clock = MutableClock(Instant.parse("2026-12-19T08:00:00Z"))
    private val today = LocalDate.of(2026, 12, 19)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(): Pair<ProgressViewModel, List<ProgressEvent>> {
        val viewModel = ProgressViewModel(measurements, healthConnect, user, regimen, preferences, clock)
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
        assertEquals(94.2, weight.latestKg, 0.01)
        assertEquals(21.8, weight.bodyFatPercent!!, 0.01)
        val chart = viewModel.stateFlow.value.chart!!
        assertEquals(Period.LastQuarter, chart.period)
        assertEquals(-3.2, chart.change!!, 0.01)
    }

    @Test
    fun `a range request from the Hevy import opens the All range once (TOM-150)`() = runTest {
        measurements.weights = listOf(
            entry(MeasurementType.WEIGHT, 94.2f),
            entry(MeasurementType.WEIGHT, 97.4f, daysAgo = 200),
        )
        val requests = ProgressRangeRequests()
        val viewModel = ProgressViewModel(measurements, healthConnect, user, regimen, preferences, clock, requests)
        val events = mutableListOf<ProgressEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        advanceUntilIdle()

        requests.request(Period.All)
        advanceUntilIdle()

        assertEquals(PeriodSelection(Period.All, today), viewModel.stateFlow.value.selection)
        assertEquals(2, viewModel.stateFlow.value.chart!!.points.size)
        assertNull(requests.range.value)
        assertEquals("leaves the Photos tab", listOf(ProgressEvent.ShowMeasurements), events)
    }

    @Test
    fun `picking a range rebuilds the chart for it`() = runTest {
        measurements.weights = listOf(
            entry(MeasurementType.WEIGHT, 94.2f),
            entry(MeasurementType.WEIGHT, 97.4f, daysAgo = 60),
        )
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()
        assertEquals(2, viewModel.stateFlow.value.chart!!.points.size)

        viewModel.trySendAction(pick(today, Period.LastMonth))
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(Period.LastMonth, state.selection.period)
        assertEquals(1, state.chart!!.points.size)
        assertNull(state.chart.change)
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

    // Chosen period (change 0054)

    private fun pick(day: LocalDate, period: Period = Period.LastQuarter) =
        ProgressAction.SelectPeriod(PeriodSelection(period, day))

    private val yesterday get() = today.minusDays(1)

    private fun TestScope.loadedWithTwoDays(): ProgressViewModel {
        measurements.weights = listOf(
            entry(MeasurementType.WEIGHT, 94.1f),
            entry(MeasurementType.WEIGHT, 94.6f, daysAgo = 1),
            entry(MeasurementType.WAIST, 98.0f, daysAgo = 5),
        )
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `Progress starts on today and knows the days with entries`() = runTest {
        val state = loadedWithTwoDays().stateFlow.value

        assertEquals(today, state.selection.day)
        assertTrue(state.isToday)
        assertEquals(setOf(today, yesterday, today.minusDays(5)), state.loggedDays)
        assertEquals(94.1, state.data!!.weight!!.latestKg, 0.01)
    }

    @Test
    fun `an earlier day shows only what was logged up to it`() = runTest {
        val viewModel = loadedWithTwoDays()

        viewModel.trySendAction(pick(yesterday))
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(yesterday, state.selection.day)
        assertFalse(state.isToday)
        assertEquals(94.6, state.data!!.weight!!.latestKg, 0.01)
        assertEquals(yesterday, state.data.weight!!.latestDate)
        assertEquals(yesterday, state.chart!!.end)
        assertEquals(listOf(yesterday), state.chart.points.map { it.date })
        // The calendar still marks every day.
        assertEquals(3, state.loggedDays.size)

        viewModel.trySendAction(pick(today))
        advanceUntilIdle()
        assertEquals(94.1, viewModel.stateFlow.value.data!!.weight!!.latestKg, 0.01)
    }

    @Test
    fun `a day before the first entry is empty but not the first-day state`() = runTest {
        val viewModel = loadedWithTwoDays()

        viewModel.trySendAction(pick(today.minusDays(30)))
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertNull(state.data!!.weight)
        assertNull(state.chart)
        assertFalse(state.isFirstDay)
    }

    @Test
    fun `a future day is never chosen`() = runTest {
        val viewModel = loadedWithTwoDays()

        viewModel.trySendAction(pick(today.plusDays(3)))
        advanceUntilIdle()

        assertEquals(today, viewModel.stateFlow.value.selection.day)
    }

    @Test
    fun `New measurement starts on today and saves to the day picked in it`() = runTest {
        val viewModel = loadedWithTwoDays()
        viewModel.trySendAction(pick(yesterday))

        viewModel.trySendAction(ProgressAction.OpenSheet(MeasurementField.Weight))
        advanceUntilIdle()
        assertEquals(today, viewModel.stateFlow.value.draft!!.date)
        assertEquals(94.1, viewModel.stateFlow.value.draft!!.lastWeightKg!!, 0.01)

        viewModel.trySendAction(ProgressAction.SheetText(MeasurementField.Weight, "94.4"))
        viewModel.trySendAction(ProgressAction.SheetDay(yesterday))
        advanceUntilIdle()
        val draft = viewModel.stateFlow.value.draft!!
        assertEquals("the last weigh-in up to that day", 94.6, draft.lastWeightKg!!, 0.01)
        assertEquals("what was typed stays", "94.4", draft.text(MeasurementField.Weight))

        viewModel.trySendAction(ProgressAction.SheetSave)
        advanceUntilIdle()
        assertEquals(listOf<LocalDate?>(yesterday), measurements.savedOn)
        assertEquals(mapOf(MeasurementType.WEIGHT to 94.4), measurements.saved.single())
        assertEquals("Progress stays on its period", yesterday, viewModel.stateFlow.value.selection.day)
    }

    @Test
    fun `a range picked in the calendar sets both cards' span, and a chip clears it`() = runTest {
        measurements.weights = listOf(
            entry(MeasurementType.WEIGHT, 94.1f),
            entry(MeasurementType.WEIGHT, 94.6f, daysAgo = 1),
            entry(MeasurementType.WAIST, 99.0f, daysAgo = 5),
            entry(MeasurementType.WAIST, 98.0f, daysAgo = 1),
            entry(MeasurementType.WAIST, 97.0f),
        )
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()
        fun waist() = viewModel.stateFlow.value.data!!.lengths.rows.single { it.type == MeasurementType.WAIST }
        assertEquals(-2.0, waist().changeCm!!, 0.01)

        val picked = PeriodSelection(Period.Custom, today, customStart = yesterday)
        viewModel.trySendAction(ProgressAction.SelectPeriod(picked))
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(yesterday, state.chart!!.start)
        assertEquals(listOf(yesterday, today), state.chart.points.map { it.date })
        assertEquals(-1.0, waist().changeCm!!, 0.01)

        viewModel.trySendAction(pick(today))
        advanceUntilIdle()
        assertEquals(Period.LastQuarter, viewModel.stateFlow.value.chart!!.period)
        assertEquals(-2.0, waist().changeCm!!, 0.01)
    }

    @Test
    fun `when the day turns, today moves on and an earlier day stays`() = runTest {
        val viewModel = loadedWithTwoDays()

        clock.now = clock.now.plusSeconds(86_400)
        measurements.weights = measurements.weights + entry(MeasurementType.CHEST, 100f, daysAgo = 2)
        advanceUntilIdle()
        assertEquals(today.plusDays(1), viewModel.stateFlow.value.selection.day)

        viewModel.trySendAction(pick(yesterday))
        clock.now = clock.now.plusSeconds(86_400)
        measurements.weights = measurements.weights + entry(MeasurementType.HIPS, 100f, daysAgo = 3)
        advanceUntilIdle()
        assertEquals(yesterday, viewModel.stateFlow.value.selection.day)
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

    //region Weekly weight advice (TOM-102)
    private fun loseFast() {
        user.storedUser.value = user.storedUser.value.copy(weightGoal = WeightGoal.LOSE)
        regimen.storedTargets.value = listOf(
            DayTargets("training", 6, 6, 6, inputs = null),
            DayTargets("rest", 6, 6, 6, inputs = null),
        )
        measurements.weights = (0L..13L).map { entry(MeasurementType.WEIGHT, if (it < 7) 94.1f else 95.5f, it) }
    }

    @Test
    fun `the advice shows on today and not on an earlier day`() = runTest {
        loseFast()
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.advice is WeightAdvice.LosingFast)

        viewModel.trySendAction(pick(today.minusDays(1)))
        advanceUntilIdle()
        assertNull(viewModel.stateFlow.value.advice)

        viewModel.trySendAction(pick(today))
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.advice is WeightAdvice.LosingFast)
    }

    @Test
    fun `changing the blocks holds the advice, and Undo brings it back`() = runTest {
        loseFast()
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()

        regimen.storedChangedOn.value = today
        advanceUntilIdle()
        assertNull(viewModel.stateFlow.value.advice)

        regimen.storedChangedOn.value = null
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.advice is WeightAdvice.LosingFast)
    }

    @Test
    fun `the advice follows the goal and never saves blocks`() = runTest {
        loseFast()
        val before = regimen.storedTargets.value
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()

        user.storedUser.value = user.storedUser.value.copy(weightGoal = WeightGoal.GAIN)
        advanceUntilIdle()

        assertNull(viewModel.stateFlow.value.advice)
        assertEquals(before, regimen.storedTargets.value)
    }

    @Test
    fun `tracking reaches the state for the advice's wording`() = runTest {
        preferences.setTracking(NutritionTracking.Macros)
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()

        assertEquals(NutritionTracking.Macros, viewModel.stateFlow.value.tracking)
    }

    @Test
    fun `a failed read of the blocks is an error, not missing advice`() = runTest {
        loseFast()
        regimen.failReads = true
        val (viewModel, _) = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.isError)

        regimen.failReads = false
        viewModel.trySendAction(ProgressAction.Retry)
        advanceUntilIdle()
        assertFalse(viewModel.stateFlow.value.isError)
        assertTrue(viewModel.stateFlow.value.advice is WeightAdvice.LosingFast)
    }
    //endregion
}
