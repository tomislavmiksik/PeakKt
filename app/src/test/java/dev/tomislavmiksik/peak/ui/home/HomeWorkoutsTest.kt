package dev.tomislavmiksik.peak.ui.home

import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.healthconnect.HealthConnectRepositoryImpl
import dev.tomislavmiksik.peak.testing.FakeHealthConnectClient
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import dev.tomislavmiksik.peak.ui.home.model.HealthConnection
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant

/** Home's Active tile and Recent activity, from Health Connect's records to the screen's state. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeWorkoutsTest {

    private val dispatcher = StandardTestDispatcher()
    private val healthConnect = FakeHealthConnectClient()
    private val now = Instant.parse("2026-12-23T18:00:00Z")
    private val watch = Device(type = Device.TYPE_WATCH)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.home(): Pair<HomeState, List<HomeEvent>> {
        val viewModel = HomeViewModel(
            HealthConnectRepositoryImpl(healthConnect.wrapper),
            FakeMeasurementRepository(),
            FakeUserRepository(),
            FakeNutritionRepository(),
            PeakPreferencesDataSource(InMemoryDataStore()),
            MutableClock(now),
        )
        val events = mutableListOf<HomeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.eventFlow.collect { events += it }
        }
        viewModel.trySendAction(HomeAction.CheckConnection)
        advanceUntilIdle()
        return viewModel.stateFlow.value to events
    }

    @Test
    fun `the tile and the list show the workout and not the short detected walk`() = runTest(dispatcher) {
        healthConnect.addSession("Walk", now.minusSeconds(3_600), Duration.ofMinutes(8), Metadata.autoRecorded(watch))
        healthConnect.addSession(
            title = "Push A",
            start = now.minusSeconds(7_200),
            length = Duration.ofMinutes(54),
            metadata = Metadata.activelyRecorded(watch),
            type = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
        )

        val (state, _) = home()

        assertEquals(54L, state.tiles?.activeMinutes)
        assertEquals(1, state.tiles?.workouts)
        assertEquals(listOf("Push A"), state.recentSessions.map { it.title })
    }

    @Test
    fun `only short detected walks looks like a day without workouts, not like an error`() = runTest(dispatcher) {
        healthConnect.steps = 6_840
        healthConnect.distanceMeters = 4_900.0
        healthConnect.addSession("Walk", now.minusSeconds(3_600), Duration.ofMinutes(12), Metadata.autoRecorded(watch))

        val (state, events) = home()

        assertEquals(0L, state.tiles?.activeMinutes)
        assertEquals(0, state.tiles?.workouts)
        assertTrue(state.recentSessions.isEmpty())
        assertEquals(HealthConnection.Connected, state.connection)
        assertEquals(6_840L, state.steps)
        assertEquals(4_900.0, state.distanceMeters, 0.0)
        assertTrue(events.none { it is HomeEvent.ShowMessage && it.message is HomeMessage.SyncFailed })
    }
}
