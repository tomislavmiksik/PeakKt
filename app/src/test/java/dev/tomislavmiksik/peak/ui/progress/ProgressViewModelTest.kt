package dev.tomislavmiksik.peak.ui.progress

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightAdvice
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeProgressPhotoRepository
import dev.tomislavmiksik.peak.testing.FakeRegimenRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import dev.tomislavmiksik.peak.ui.progress.photos.PhotoProblem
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
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val measurements = FakeMeasurementRepository()
    private val healthConnect = FakeHealthConnectRepository()
    private val user = FakeUserRepository()
    private val photos = FakeProgressPhotoRepository()
    private val regimen = FakeRegimenRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val clock = MutableClock(Instant.parse("2026-12-19T08:00:00Z"))
    private val today = LocalDate.of(2026, 12, 19)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(
        saved: SavedStateHandle = SavedStateHandle(),
    ): Pair<ProgressViewModel, List<ProgressEvent>> {
        val viewModel =
            ProgressViewModel(saved, measurements, healthConnect, user, photos, regimen, preferences, clock)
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
        val viewModel = ProgressViewModel(
            SavedStateHandle(), measurements, healthConnect, user, photos, regimen, preferences, clock, requests,
        )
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
        assertTrue("there are later ones", state.data.weightStartsLater)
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
    fun `the period comes back after Android ended the app, and one up to today follows the day`() = runTest {
        val saved = SavedStateHandle()
        fun restored() = createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
            .first.stateFlow
        val (before, _) = createViewModel(saved)
        before.trySendAction(pick(today, Period.LastMonth))
        advanceUntilIdle()
        assertEquals(PeriodSelection(Period.LastMonth, today), restored().value.selection)

        clock.now = clock.now.plusSeconds(86_400)
        val nextDay = restored()
        advanceUntilIdle()
        assertEquals(PeriodSelection(Period.LastMonth, today.plusDays(1)), nextDay.value.selection)

        val range = PeriodSelection(Period.Custom, yesterday, customStart = today.minusDays(5))
        before.trySendAction(ProgressAction.SelectPeriod(range))
        advanceUntilIdle()
        assertEquals("an earlier last day stays", range, restored().value.selection)

        before.trySendAction(ProgressAction.LogWeightToday)
        advanceUntilIdle()
        assertEquals("Log weight leaves picked days", range, restored().value.selection)

        before.trySendAction(pick(yesterday))
        before.trySendAction(ProgressAction.LogWeightToday)
        advanceUntilIdle()
        assertEquals("Log weight goes back to today", today.plusDays(1), restored().value.selection.day)
    }

    /** [selection] picked today, as Progress shows it the next day: still open, and after Android ended Peak. */
    private fun TestScope.nextDay(selection: PeriodSelection): Pair<ProgressState, ProgressState> {
        val start = clock.now
        val saved = SavedStateHandle()
        val (open, _) = createViewModel(saved)
        open.trySendAction(ProgressAction.SelectPeriod(selection))
        advanceUntilIdle()
        val kept = SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) })
        clock.now = clock.now.plusSeconds(86_400)
        // Nothing new was logged: only coming back tells Progress about the new day.
        open.trySendAction(ProgressAction.Resumed)
        val (reopened, _) = createViewModel(kept)
        advanceUntilIdle()
        clock.now = start
        return open.stateFlow.value to reopened.stateFlow.value
    }

    @Test
    fun `a picked range up to today keeps both days the next day, open or reopened (TOM-177)`() = runTest {
        measurements.weights = listOf(entry(MeasurementType.WEIGHT, 94.1f))
        val picked = PeriodSelection(Period.Custom, today, customStart = today.minusDays(4))
        nextDay(picked).toList().forEach { state ->
            assertEquals(today.plusDays(1), state.today)
            assertEquals(picked, state.selection)
            assertEquals(today, state.chart!!.end)
            assertFalse(state.isToday)
        }
    }

    @Test
    fun `each preset up to today ends on the new day, open or reopened (TOM-177)`() = runTest {
        listOf(Period.LastMonth, Period.LastQuarter, Period.LastYear, Period.All).forEach { period ->
            nextDay(PeriodSelection(period, today)).toList().forEach { state ->
                assertEquals(PeriodSelection(period, today.plusDays(1)), state.selection)
            }
        }
    }

    @Test
    fun `a range saved by an older version ends on the day it is opened, and stays there (TOM-177)`() = runTest {
        val start = today.minusDays(4)
        // Before TOM-177 the last day was left out when it was today.
        val saved = SavedStateHandle(mapOf("period" to "Custom", "period-start" to start.toString()))
        createViewModel(saved)
        advanceUntilIdle()
        clock.now = clock.now.plusSeconds(86_400)
        val (viewModel, _) = createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        advanceUntilIdle()
        assertEquals(PeriodSelection(Period.Custom, today, start), viewModel.stateFlow.value.selection)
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
        assertEquals(HealthConnectWrite.Refused, saved.saved.measurements!!.healthConnect)

        viewModel.trySendAction(ProgressAction.Undo(saved.saved))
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

    private fun TestScope.send(viewModel: ProgressViewModel, vararg actions: ProgressAction) {
        actions.forEach(viewModel::trySendAction)
        advanceUntilIdle()
    }

    /** New measurement on yesterday with weight 94.6 and a Front photo. */
    private suspend fun TestScope.openWithPhoto(viewModel: ProgressViewModel) {
        send(
            viewModel,
            ProgressAction.OpenSheet(MeasurementField.Weight),
            ProgressAction.SheetDay(today.minusDays(1)),
            ProgressAction.SheetText(MeasurementField.Weight, "94.6"),
        )
        send(viewModel, ProgressAction.SheetPhoto(PhotoAngle.Front, photos.addDraft("a")))
    }

    @Test
    fun `numbers and photos are saved on the sheet's day, and Undo takes both back`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()
        openWithPhoto(viewModel)
        send(viewModel, ProgressAction.SheetSave)

        assertNull(viewModel.stateFlow.value.draft)
        assertEquals(listOf<LocalDate?>(today.minusDays(1)), measurements.savedOn)
        val photo = photos.stored.value.single()
        assertEquals(today.minusDays(1) to PhotoAngle.Front, photo.date to photo.angle)
        assertTrue("no copy is left", photos.drafts.isEmpty())

        send(viewModel, ProgressAction.Undo((events.single() as ProgressEvent.ShowSaved).saved))
        assertEquals(1, measurements.undone.size)
        assertTrue(photos.stored.value.isEmpty())
    }

    @Test
    fun `photos without numbers can be saved`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()
        send(viewModel, ProgressAction.OpenSheet(MeasurementField.Weight))
        assertFalse(viewModel.stateFlow.value.draft!!.canSave)
        send(viewModel, ProgressAction.SheetPhoto(PhotoAngle.Back, photos.addDraft("a")))
        assertTrue(viewModel.stateFlow.value.draft!!.canSave)
        send(viewModel, ProgressAction.SheetSave)

        assertTrue(measurements.saved.isEmpty())
        assertEquals(SavedDay(null, listOf(1)), (events.single() as ProgressEvent.ShowSaved).saved)
    }

    @Test
    fun `replacing, removing and Cancel delete the copies the sheet doesn't need`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        openWithPhoto(viewModel)
        val second = photos.addDraft("b")
        send(viewModel, ProgressAction.SheetPhoto(PhotoAngle.Front, second))
        assertEquals(setOf(second), photos.drafts)

        send(viewModel, ProgressAction.SheetPhotoRemove(PhotoAngle.Front))
        assertTrue(photos.drafts.isEmpty())

        send(viewModel, ProgressAction.SheetPhoto(PhotoAngle.Side, photos.addDraft("c")), ProgressAction.SheetCancel)
        assertTrue(photos.drafts.isEmpty())
        // One whose copy was finished only after Cancel.
        send(viewModel, ProgressAction.SheetPhoto(PhotoAngle.Side, photos.addDraft("d")))
        assertTrue(photos.drafts.isEmpty())
        assertTrue(photos.stored.value.isEmpty())
    }

    @Test
    fun `a value, a photo or another day changes New measurement, and undoing it doesn't`() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val (viewModel, _) = createViewModel(saved)
        val isChanged = { viewModel.stateFlow.value.draft!!.isChanged }
        send(viewModel, ProgressAction.OpenSheet(MeasurementField.Weight))
        assertFalse(isChanged())

        send(viewModel, ProgressAction.SheetText(MeasurementField.Waist, "98"))
        assertTrue(isChanged())
        send(viewModel, ProgressAction.SheetText(MeasurementField.Waist, ""))
        assertFalse(isChanged())

        send(viewModel, ProgressAction.SheetPhoto(PhotoAngle.Front, photos.addDraft("a")))
        assertTrue(isChanged())
        send(viewModel, ProgressAction.SheetPhotoRemove(PhotoAngle.Front))
        assertFalse(isChanged())

        send(viewModel, ProgressAction.SheetDay(today.minusDays(1)))
        assertTrue(isChanged())
        val (after, _) = createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        assertTrue("also after Android ended the app", after.stateFlow.value.draft!!.isChanged)
        send(viewModel, ProgressAction.SheetDay(today))
        assertFalse(isChanged())
    }

    @Test
    fun `when one of the two can't be saved neither is, and the sheet keeps both`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()
        openWithPhoto(viewModel)
        photos.saveDraftsError = IOException("disk full")
        send(viewModel, ProgressAction.SheetSave)
        assertEquals(PhotoProblem.NotSaved, viewModel.stateFlow.value.draft!!.photoProblem)
        assertTrue(measurements.saved.isEmpty())

        photos.saveDraftsError = null
        measurements.failSave = true
        send(viewModel, ProgressAction.SheetSave)
        assertTrue("the photo is taken back", photos.stored.value.isEmpty())
        assertEquals(ProgressEvent.ShowSaveFailed, events.last())
        val draft = viewModel.stateFlow.value.draft!!
        assertEquals("94.6", draft.text(MeasurementField.Weight))
        assertEquals(photos.drafts, draft.photos.values.toSet())
        assertTrue(draft.canSave)
    }

    @Test
    fun `the sheet comes back after Android ended the app, and then takes the open camera's photo`() =
        runTest(dispatcher) {
            measurements.weights = listOf(entry(MeasurementType.WEIGHT, 94.0f, daysAgo = 3))
            val saved = SavedStateHandle()
            val (before, _) = createViewModel(saved)
            openWithPhoto(before)
            val strayFile = photos.addDraft("stray")

            val (after, _) = createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
            advanceUntilIdle()
            assertFalse(strayFile in photos.drafts)
            send(after, ProgressAction.SheetPhoto(PhotoAngle.Side, photos.addDraft("b")))

            val draft = after.stateFlow.value.draft!!
            assertEquals(today.minusDays(1), draft.date)
            assertEquals("94.6", draft.text(MeasurementField.Weight))
            assertEquals(94.0, draft.lastWeightKg!!, 0.01)
            assertEquals(setOf(PhotoAngle.Front, PhotoAngle.Side), draft.photos.keys)
            assertEquals(photos.drafts, draft.photos.values.toSet())
        }
}
