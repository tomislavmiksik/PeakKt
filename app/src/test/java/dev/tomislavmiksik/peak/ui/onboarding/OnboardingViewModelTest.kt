package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.InvalidInput
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeRegimenRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val healthConnect = FakeHealthConnectRepository()
    private val regimen = FakeRegimenRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(): Pair<OnboardingViewModel, List<OnboardingEvent>> {
        val viewModel = OnboardingViewModel(healthConnect, regimen, preferences)
        val events = mutableListOf<OnboardingEvent>()
        // Unconfined: advanceUntilIdle() doesn't run background work, so collect eagerly.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.eventFlow.collect { events += it }
        }
        advanceUntilIdle()
        return viewModel to events
    }

    private fun TestScope.send(viewModel: OnboardingViewModel, vararg actions: OnboardingAction) {
        actions.forEach { viewModel.trySendAction(it) }
        advanceUntilIdle()
    }

    private val OnboardingViewModel.state get() = stateFlow.value

    @Test
    fun `Next goes from Welcome to step 1, and Back walks back to Welcome`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        assertEquals(OnboardingStep.Welcome, viewModel.state.step)

        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        assertEquals(OnboardingStep.Calculator, viewModel.state.step)

        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.HealthConnect, viewModel.state.step)
        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.Welcome, viewModel.state.step)
        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.Welcome, viewModel.state.step)
    }

    @Test
    fun `Connect asks Health Connect once, and any answer goes on to the calculator`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Connect, OnboardingAction.Connect)
        assertEquals(listOf(OnboardingEvent.LaunchPermissionRequest(setOf("steps"))), events)
        assertTrue(viewModel.state.isRequestingPermissions)

        send(viewModel, OnboardingAction.PermissionsResult(granted = emptySet()))
        assertEquals(OnboardingStep.Calculator, viewModel.state.step)
        assertFalse(viewModel.state.isRequestingPermissions)
        assertFalse(preferences.isOnboardingCompleted())
    }

    @Test
    fun `without Health Connect, the main button opens Google Play and step 1 stays`() = runTest(dispatcher) {
        healthConnect.available = false
        val (viewModel, events) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Connect)

        assertFalse(viewModel.state.isHealthConnectAvailable)
        assertEquals(OnboardingStep.HealthConnect, viewModel.state.step)
        assertEquals(listOf(OnboardingEvent.OpenHealthConnectInstall), events)

        send(viewModel, OnboardingAction.Later)
        assertEquals(OnboardingStep.Calculator, viewModel.state.step)
    }

    @Test
    fun `back from Google Play with Health Connect installed, Connect asks for permissions`() = runTest(dispatcher) {
        healthConnect.available = false
        val (viewModel, events) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Connect)

        healthConnect.available = true
        send(viewModel, OnboardingAction.Resumed)
        send(viewModel, OnboardingAction.Connect)

        assertTrue(viewModel.state.isHealthConnectAvailable)
        assertEquals(
            listOf(OnboardingEvent.OpenHealthConnectInstall, OnboardingEvent.LaunchPermissionRequest(setOf("steps"))),
            events,
        )
    }

    private fun OnboardingViewModel.counts() =
        (state.suggestion as BlockSuggestion.Valid).let { listOf(it.proteinBlocks, it.carbBlocks, it.fatBlocks) }

    @Test
    fun `the suggestion follows the calories of the selected day type`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        assertEquals(listOf(4, 5, 5), viewModel.counts())

        send(viewModel, OnboardingAction.SelectDay(BuiltInDayType.Rest), OnboardingAction.CaloriesChanged("1500"))
        assertEquals(listOf(4, 4, 4), viewModel.counts())
        assertEquals("1700", viewModel.state.inputs.getValue(BuiltInDayType.Training).kcal)
    }

    @Test
    fun `calories keep digits only, up to 4`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.CaloriesChanged("12a345"))

        assertEquals("1234", viewModel.state.currentInputs.kcal)
    }

    @Test
    fun `empty calories can't be saved`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.CaloriesChanged(""))

        assertEquals(BlockSuggestion.Invalid(InvalidInput.MissingCalories), viewModel.state.suggestion)
        assertFalse(viewModel.state.canSave)
    }

    @Test
    fun `unlikely values can still be saved`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.CaloriesChanged("9000"))

        assertTrue((viewModel.state.suggestion as BlockSuggestion.Valid).isUnlikely)
        assertTrue(viewModel.state.canSave)
    }

    @Test
    fun `Save and start stores both day types with the block sizes, then opens Home`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        send(
            viewModel,
            OnboardingAction.SelectDay(BuiltInDayType.Rest),
            OnboardingAction.CaloriesChanged("1500"),
            OnboardingAction.Save,
        )

        assertEquals(
            listOf(
                DayTargets("training", 4, 5, 5, CalculatorInputs(1700, 100, 40)),
                DayTargets("rest", 4, 4, 4, CalculatorInputs(1500, 100, 40)),
            ),
            regimen.dayTargets.first(),
        )
        assertEquals(BlockSizes.DEFAULT, regimen.blockSizes.first())
        assertTrue(preferences.isOnboardingCompleted())
        assertEquals(OnboardingEvent.NavigateToHome, events.last())
    }

    @Test
    fun `each block set by hand moves the calories, and Save stores what is shown`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.AdjustBlocks(Macro.Protein, 1))
        assertEquals(listOf(5, 5, 5), viewModel.counts())
        // (500 + 600 + 450) kcal plus 15 %, to the nearest 10.
        assertEquals("1780", viewModel.state.currentInputs.kcal)

        send(viewModel, OnboardingAction.AdjustBlocks(Macro.Carbs, 1))
        assertEquals("1920", viewModel.state.currentInputs.kcal)

        send(viewModel, OnboardingAction.AdjustBlocks(Macro.Fat, -1))
        assertEquals(listOf(5, 6, 4), viewModel.counts())
        assertEquals("1820", viewModel.state.currentInputs.kcal)

        send(viewModel, OnboardingAction.Save)
        assertEquals(
            DayTargets("training", 5, 6, 4, CalculatorInputs(1820, 125, 40)),
            regimen.dayTargets.first().first(),
        )
    }

    @Test
    fun `typing calories starts the split over, and each day type keeps its own blocks`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.AdjustBlocks(Macro.Protein, 1), OnboardingAction.CaloriesChanged("2000"))
        assertEquals(listOf(5, 6, 6), viewModel.counts())
        assertEquals(null, viewModel.state.currentInputs.counts)

        send(viewModel, OnboardingAction.AdjustBlocks(Macro.Fat, 1), OnboardingAction.SelectDay(BuiltInDayType.Rest))
        assertEquals(listOf(4, 5, 5), viewModel.counts())
        send(viewModel, OnboardingAction.SelectDay(BuiltInDayType.Training))
        assertEquals(listOf(5, 6, 7), viewModel.counts())
    }

    @Test
    fun `blocks stop at zero and below 10000 kcal, and no blocks can't be saved`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, *Array(6) { OnboardingAction.AdjustBlocks(Macro.Fat, -1) })
        assertEquals(listOf(4, 5, 0), viewModel.counts())
        assertFalse(viewModel.state.canAdjust(Macro.Fat, -1))

        send(
            viewModel,
            *Array(4) { OnboardingAction.AdjustBlocks(Macro.Protein, -1) },
            *Array(5) { OnboardingAction.AdjustBlocks(Macro.Carbs, -1) },
        )
        assertEquals("0", viewModel.state.currentInputs.kcal)
        assertFalse(viewModel.state.canSave)

        // 26 / 29 / 29 blocks make 9990 kcal: one more protein block would need five digits.
        send(viewModel, OnboardingAction.CaloriesChanged("9999"))
        assertEquals(listOf(26, 29, 29), viewModel.counts())
        assertFalse(viewModel.state.canAdjust(Macro.Protein, 1))
        send(viewModel, OnboardingAction.AdjustBlocks(Macro.Protein, 1))
        assertEquals("9999", viewModel.state.currentInputs.kcal)
    }

    @Test
    fun `stored block sizes are used for the suggestion and the save`() = runTest(dispatcher) {
        val sizes = BlockSizes(proteinGrams = 20, carbGrams = 25, fatGrams = 5)
        val custom = FakeRegimenRepository(sizes)
        val viewModel = OnboardingViewModel(healthConnect, custom, preferences)
        advanceUntilIdle()

        assertEquals(6, (viewModel.stateFlow.value.suggestion as BlockSuggestion.Valid).proteinBlocks)
        send(viewModel, OnboardingAction.Save)
        assertEquals(sizes, custom.blockSizes.first())
        assertEquals(6, custom.dayTargets.first().first().proteinBlocks)
    }

    @Test
    fun `Save with the other day type invalid switches to it instead of saving`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        send(
            viewModel,
            OnboardingAction.SelectDay(BuiltInDayType.Rest),
            OnboardingAction.CaloriesChanged(""),
            OnboardingAction.SelectDay(BuiltInDayType.Training),
            OnboardingAction.Save,
        )

        assertEquals(BuiltInDayType.Rest, viewModel.state.selectedDay)
        assertTrue(regimen.dayTargets.first().isEmpty())
        assertTrue(events.isEmpty())
    }

    @Test
    fun `a failed save shows an error and keeps onboarding open`() = runTest(dispatcher) {
        regimen.failSaves = true
        val (viewModel, events) = createViewModel()

        send(viewModel, OnboardingAction.Save)

        assertTrue(viewModel.state.saveFailed)
        assertFalse(viewModel.state.isSaving)
        assertFalse(preferences.isOnboardingCompleted())
        assertTrue(events.isEmpty())
    }

    @Test
    fun `Manual opens My regimen without finishing onboarding or storing blocks`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        send(viewModel, OnboardingAction.Manual)

        assertEquals(listOf(OnboardingEvent.NavigateToMyRegimen), events)
        assertFalse(preferences.isOnboardingCompleted())
        assertTrue(regimen.dayTargets.first().isEmpty())
    }

    @Test
    fun `Done on My regimen finishes onboarding and opens Home`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        send(viewModel, OnboardingAction.Manual, OnboardingAction.ManualDone)

        assertEquals(listOf(OnboardingEvent.NavigateToMyRegimen, OnboardingEvent.NavigateToHome), events)
        assertTrue(preferences.isOnboardingCompleted())
        assertTrue(regimen.dayTargets.first().isEmpty())
    }

    @Test
    fun `block sizes changed on My regimen show in the calculator after Back`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Manual)

        regimen.saveBlockSizes(BlockSizes(proteinGrams = 20, carbGrams = 25, fatGrams = 5))
        advanceUntilIdle()

        assertEquals(6, (viewModel.state.suggestion as BlockSuggestion.Valid).proteinBlocks)
    }
}
