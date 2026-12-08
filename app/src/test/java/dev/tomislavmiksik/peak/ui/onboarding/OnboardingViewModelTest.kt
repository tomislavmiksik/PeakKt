package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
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

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val healthConnect = FakeHealthConnectRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(): Pair<OnboardingViewModel, List<OnboardingEvent>> {
        val viewModel = OnboardingViewModel(healthConnect, preferences)
        val events = mutableListOf<OnboardingEvent>()
        // Unconfined: advanceUntilIdle() doesn't run background work, so collect eagerly.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.eventFlow.collect { events += it }
        }
        advanceUntilIdle()
        return viewModel to events
    }

    @Test
    fun `without Health Connect, Get Started finishes onboarding and leaves the install to Home`() =
        runTest(dispatcher) {
            healthConnect.available = false
            val (viewModel, events) = createViewModel()

            viewModel.trySendAction(OnboardingAction.RequestPermissions)
            advanceUntilIdle()

            assertEquals(listOf(OnboardingEvent.NavigateToDashboard), events)
            assertTrue(preferences.isOnboardingCompleted())
        }

    @Test
    fun `denying every permission still finishes onboarding`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        viewModel.trySendAction(OnboardingAction.RequestPermissions)
        advanceUntilIdle()
        assertTrue(events.single() is OnboardingEvent.LaunchPermissionRequest)

        viewModel.trySendAction(OnboardingAction.PermissionsResult(granted = emptySet()))
        advanceUntilIdle()

        assertEquals(OnboardingEvent.NavigateToDashboard, events.last())
        assertTrue(preferences.isOnboardingCompleted())
    }
}
