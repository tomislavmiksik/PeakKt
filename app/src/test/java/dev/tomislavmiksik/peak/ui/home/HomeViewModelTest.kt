package dev.tomislavmiksik.peak.ui.home

import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BlockTargets
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.MutableClock
import dev.tomislavmiksik.peak.ui.home.model.ClimbUiState
import dev.tomislavmiksik.peak.ui.home.model.HealthConnection
import dev.tomislavmiksik.peak.ui.home.model.MacroBlocks
import dev.tomislavmiksik.peak.ui.nutrition.DayKind
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.units.UnitFormat
import java.time.LocalTime
import java.util.Locale
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val healthConnect = FakeHealthConnectRepository()
    private val measurements = FakeMeasurementRepository()
    private val nutrition = FakeNutritionRepository()
    private val user = FakeUserRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())

    // Sunday evening, so the day after is a new week too.
    private val clock = MutableClock(Instant.parse("2026-12-06T20:00:00Z"))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(): Pair<HomeViewModel, List<HomeEvent>> {
        val viewModel = HomeViewModel(healthConnect, measurements, user, nutrition, preferences, clock)
        val events = mutableListOf<HomeEvent>()
        // Unconfined: advanceUntilIdle() doesn't run background work, so collect eagerly.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.eventFlow.collect { events += it }
        }
        return viewModel to events
    }

    private fun TestScope.connectedViewModel(): Pair<HomeViewModel, List<HomeEvent>> {
        val (viewModel, events) = createViewModel()
        viewModel.trySendAction(HomeAction.CheckConnection)
        advanceUntilIdle()
        return viewModel to events
    }

    @Test
    fun `a failed read on refresh keeps the previous data and offers retry`() = runTest(dispatcher) {
        healthConnect.snapshot = { HealthSnapshot(steps = 4_200) }
        val (viewModel, events) = connectedViewModel()
        val synced = viewModel.stateFlow.value
        assertEquals(4_200L, synced.steps)

        healthConnect.snapshot = { throw IOException("Health Connect read failed") }
        viewModel.trySendAction(HomeAction.Refresh)
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(4_200L, state.steps)
        assertEquals(synced.lastSyncedAt, state.lastSyncedAt)
        assertFalse(state.isRefreshing)
        assertEquals(HomeEvent.ShowMessage(HomeMessage.SyncFailed(synced.lastSyncedAt)), events.last())
        assertFalse(events.contains(HomeEvent.ShowMessage(HomeMessage.Refreshed)))
    }

    @Test
    fun `a failing parallel read ends in a sync failure instead of escaping`() = runTest(dispatcher) {
        healthConnect.sessions = { throw IllegalStateException("not a Health Connect exception") }
        val (viewModel, events) = connectedViewModel()

        assertEquals(HealthConnection.Unavailable, viewModel.stateFlow.value.connection)
        assertTrue(events.contains(HomeEvent.ShowMessage(HomeMessage.SyncFailed(null))))
    }

    @Test
    fun `a failed first status check offers try again, and a retry recovers`() = runTest(dispatcher) {
        healthConnect.status = { throw IOException("Health Connect unreachable") }
        val (viewModel, events) = connectedViewModel()

        assertEquals(ClimbUiState.Unavailable, viewModel.stateFlow.value.climb)
        assertTrue(events.contains(HomeEvent.ShowMessage(HomeMessage.SyncFailed(null))))

        healthConnect.status = { HealthConnectStatus.Connected }
        healthConnect.snapshot = { HealthSnapshot(steps = 900) }
        viewModel.trySendAction(HomeAction.Refresh)
        advanceUntilIdle()

        val climb = viewModel.stateFlow.value.climb
        assertTrue(climb is ClimbUiState.Progress)
        assertEquals(900L, (climb as ClimbUiState.Progress).steps)
    }

    @Test
    fun `refresh stops and shows reconnect when access was revoked`() = runTest(dispatcher) {
        val (viewModel, events) = connectedViewModel()
        val loadsBefore = healthConnect.snapshotCalls

        healthConnect.status = { HealthConnectStatus.NoPermission }
        viewModel.trySendAction(HomeAction.Refresh)
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(HealthConnection.NoAccess, state.connection)
        assertFalse(state.isRefreshing)
        assertNull(state.tiles)
        assertEquals(loadsBefore, healthConnect.snapshotCalls)
        assertFalse(events.contains(HomeEvent.ShowMessage(HomeMessage.Refreshed)))
    }

    @Test
    fun `weekly weight shows without Health Connect`() = runTest(dispatcher) {
        healthConnect.status = { HealthConnectStatus.NoPermission }
        measurements.weights = listOf(weighIn(LocalDate.now(clock), 80f))
        val (viewModel, _) = connectedViewModel()

        val state = viewModel.stateFlow.value
        assertEquals(HealthConnection.NoAccess, state.connection)
        assertNotNull(state.weight)
        assertEquals(80.0, state.weight!!.averageKg, 0.001)
    }

    @Test
    fun `the weight card and the climb card follow the units, and change with them`() = runTest(dispatcher) {
        healthConnect.snapshot = { HealthSnapshot(steps = 10_412, distanceMeters = 7_500.0) }
        val (viewModel, _) = connectedViewModel()
        assertEquals(Units(), viewModel.stateFlow.value.units)
        assertEquals(DistanceUnit.KM, (viewModel.stateFlow.value.climb as ClimbUiState.Progress).distanceUnit)

        user.setWeightUnit(WeightUnit.LBS)
        user.setDistanceUnit(DistanceUnit.MI)
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(WeightUnit.LBS, state.units.weight)
        val climb = state.climb as ClimbUiState.Progress
        assertEquals(DistanceUnit.MI, climb.distanceUnit)
        assertEquals(7_500.0, climb.distanceMeters, 0.0)
        assertEquals(listOf("4.7"), UnitFormat.distance(climb.distanceMeters, climb.distanceUnit, Locale.US).args)
    }

    @Test
    fun `a slower earlier load can't overwrite a newer refresh`() = runTest(dispatcher) {
        val slow = CompletableDeferred<HealthSnapshot>()
        healthConnect.snapshot = { slow.await() }
        val (viewModel, _) = connectedViewModel()

        healthConnect.snapshot = { HealthSnapshot(steps = 7_000) }
        viewModel.trySendAction(HomeAction.Refresh)
        advanceUntilIdle()
        slow.complete(HealthSnapshot(steps = 10))
        advanceUntilIdle()

        assertEquals(7_000L, viewModel.stateFlow.value.steps)
    }

    @Test
    fun `losing access drops data from a load that was still running`() = runTest(dispatcher) {
        val slow = CompletableDeferred<HealthSnapshot>()
        healthConnect.snapshot = { slow.await() }
        val (viewModel, _) = connectedViewModel()

        healthConnect.status = { HealthConnectStatus.NoPermission }
        viewModel.trySendAction(HomeAction.CheckConnection)
        advanceUntilIdle()
        slow.complete(HealthSnapshot(steps = 5_000))
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(HealthConnection.NoAccess, state.connection)
        assertNull(state.tiles)
        assertEquals(0L, state.steps)
    }

    @Test
    fun `revoking access clears the climb, so a reconnect syncs again or offers try again`() =
        runTest(dispatcher) {
            healthConnect.snapshot = { HealthSnapshot(steps = 6_000) }
            val (viewModel, _) = connectedViewModel()

            healthConnect.status = { HealthConnectStatus.NoPermission }
            viewModel.trySendAction(HomeAction.CheckConnection)
            advanceUntilIdle()
            val revoked = viewModel.stateFlow.value
            assertEquals(0L, revoked.steps)
            assertNull(revoked.lastSyncedAt)

            val read = CompletableDeferred<HealthSnapshot>()
            healthConnect.snapshot = { read.await() }
            viewModel.trySendAction(HomeAction.PermissionsResult(setOf("steps")))
            advanceUntilIdle()
            assertEquals(ClimbUiState.Syncing, viewModel.stateFlow.value.climb)

            read.completeExceptionally(IOException("Health Connect read failed"))
            advanceUntilIdle()
            assertEquals(ClimbUiState.Unavailable, viewModel.stateFlow.value.climb)
        }

    @Test
    fun `a new day drops yesterday's climb and week, even when the sync fails`() = runTest(dispatcher) {
        healthConnect.snapshot = { HealthSnapshot(steps = 9_000) }
        val (viewModel, _) = connectedViewModel()
        assertEquals(9_000L, viewModel.stateFlow.value.steps)
        assertNotNull(viewModel.stateFlow.value.week)

        clock.now = clock.now.plus(Duration.ofDays(1))
        healthConnect.snapshot = { throw IOException("Health Connect read failed") }
        viewModel.trySendAction(HomeAction.CheckConnection)
        advanceUntilIdle()

        val state = viewModel.stateFlow.value
        assertEquals(LocalDate.of(2026, 12, 7), state.today)
        assertEquals(0L, state.steps)
        assertNull(state.week)
        assertNull(state.tiles)
        assertEquals(ClimbUiState.Unavailable, state.climb)
    }

    @Test
    fun `the sleep tile says when its sleep ended yesterday, also once midnight has passed`() = runTest(dispatcher) {
        val lastNight = HealthSnapshot(sleepDurationMinutes = 450).apply { sleepDate = LocalDate.now(clock) }
        healthConnect.snapshot = { lastNight }
        val (viewModel, _) = connectedViewModel()
        assertEquals(false, viewModel.stateFlow.value.tiles?.sleepIsYesterdays)

        clock.now = clock.now.plus(Duration.ofDays(1))
        viewModel.trySendAction(HomeAction.CheckConnection)
        advanceUntilIdle()
        assertEquals(true, viewModel.stateFlow.value.tiles?.sleepIsYesterdays)
    }

    @Test
    fun `the sleep tile has its sleep's times, for the phone's own clock format`() = runTest(dispatcher) {
        healthConnect.snapshot = {
            HealthSnapshot(sleepDurationMinutes = 450, sleepStartTime = "23:00", sleepEndTime = "06:30")
        }
        val (viewModel, _) = connectedViewModel()
        val tiles = viewModel.stateFlow.value.tiles
        assertEquals(LocalTime.of(23, 0) to LocalTime.of(6, 30), tiles?.sleepStart to tiles?.sleepEnd)
    }

    private fun weighIn(date: LocalDate, kg: Float) = Measurement(
        date = date,
        timestamp = clock.now,
        type = MeasurementType.WEIGHT,
        value = kg,
    )

    @Test
    fun `the nutrition card shows today's blocks against the target`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        nutrition.day.value = NutritionDay(
            date = LocalDate.of(2026, 12, 6),
            dayTypeId = BuiltInDayType.Training.id,
            targets = BlockTargets(4, 5, 5, BlockSizes.DEFAULT),
            eaten = MacroGrams(protein = 25.0, fat = 5.0),
            buttons = null,
            movedFrom = null,
        )
        advanceUntilIdle()

        val card = requireNotNull(viewModel.stateFlow.value.nutrition)
        assertEquals(DayKind.Training, card.dayKind)
        assertEquals(MacroBlocks(1.0, 4, 25), card.protein)
        assertEquals(MacroBlocks(0.0, 5, 30), card.carbs)
        assertEquals(MacroBlocks(0.5, 5, 10), card.fat)
        assertFalse(card.isEmpty)
    }

    @Test
    fun `in Calories and macros the nutrition card shows grams and kcal`() = runTest(dispatcher) {
        preferences.setTracking(NutritionTracking.Macros)
        val (viewModel, _) = createViewModel()
        nutrition.day.value = NutritionDay(
            date = LocalDate.of(2026, 12, 6),
            dayTypeId = BuiltInDayType.Training.id,
            targets = BlockTargets(4, 5, 5, BlockSizes.DEFAULT),
            eaten = MacroGrams(protein = 25.0, fat = 5.0),
            buttons = null,
            movedFrom = null,
            // As stored with the entry (TOM-116): (25 × 4 + 5 × 9) × 1.15.
            eatenKcal = 166.75,
        )
        advanceUntilIdle()

        val card = requireNotNull(viewModel.stateFlow.value.nutrition)
        assertEquals(NutritionTracking.Macros, card.tracking)
        assertEquals(listOf(25.0, 0.0, 5.0), listOf(card.protein, card.carbs, card.fat).map { it.eatenGrams })
        assertEquals(listOf(100, 150, 50), listOf(card.protein, card.carbs, card.fat).map { it.targetGrams })
        assertEquals(167, card.eatenKcal)
        assertEquals(1670, card.targetKcal)

        // With the goal's kcal stored for today, Calories and macros counts down from it (TOM-124).
        nutrition.day.value = nutrition.day.value!!.copy(
            targets = BlockTargets(4, 5, 5, BlockSizes.DEFAULT, kcal = 2180),
        )
        advanceUntilIdle()
        assertEquals(2180, viewModel.stateFlow.value.nutrition?.targetKcal)

        preferences.setTracking(NutritionTracking.Blocks)
        advanceUntilIdle()
        assertEquals(NutritionTracking.Blocks, viewModel.stateFlow.value.nutrition?.tracking)
        // Blocks keep the blocks' own kcal.
        assertEquals(1670, viewModel.stateFlow.value.nutrition?.targetKcal)
    }

    @Test
    fun `without a target the nutrition card keeps its first-meal state`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        nutrition.day.value = NutritionDay(
            date = LocalDate.of(2026, 12, 6),
            dayTypeId = null,
            targets = null,
            eaten = MacroGrams.ZERO,
            buttons = null,
            movedFrom = null,
        )
        advanceUntilIdle()
        assertNull(viewModel.stateFlow.value.nutrition)
    }
}
