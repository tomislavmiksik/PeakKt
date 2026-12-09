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

    @Test
    fun `the suggestion follows the inputs of the selected day type`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        val training = viewModel.state.suggestion as BlockSuggestion.Valid
        assertEquals(listOf(7, 5, 2), listOf(training.proteinBlocks, training.carbBlocks, training.fatBlocks))

        send(viewModel, OnboardingAction.SelectDay(BuiltInDayType.Rest), OnboardingAction.CaloriesChanged("1500"))
        val rest = viewModel.state.suggestion as BlockSuggestion.Valid
        assertEquals(listOf(7, 4, 2), listOf(rest.proteinBlocks, rest.carbBlocks, rest.fatBlocks))
        assertEquals("1700", viewModel.state.inputs.getValue(BuiltInDayType.Training).kcal)
    }

    @Test
    fun `inputs keep digits only, up to 4 for calories and 3 for protein`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.CaloriesChanged("12a345"), OnboardingAction.ProteinChanged("1 2 3 4"))

        assertEquals("1234", viewModel.state.currentInputs.kcal)
        assertEquals("123", viewModel.state.currentInputs.proteinGrams)
    }

    @Test
    fun `protein over calories or empty calories can't be saved`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.ProteinChanged("450"))
        assertEquals(BlockSuggestion.Invalid(InvalidInput.ProteinOverCalories), viewModel.state.suggestion)
        assertFalse(viewModel.state.canSave)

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
                DayTargets("training", 7, 5, 2, CalculatorInputs(1700, 170, 75)),
                DayTargets("rest", 7, 4, 2, CalculatorInputs(1500, 170, 75)),
            ),
            regimen.dayTargets.first(),
        )
        assertEquals(BlockSizes.DEFAULT, regimen.blockSizes.first())
        assertTrue(preferences.isOnboardingCompleted())
        assertEquals(OnboardingEvent.NavigateToHome, events.last())
    }

    @Test
    fun `carb and fat blocks set by hand change the total and are what Save stores`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()

        send(
            viewModel,
            OnboardingAction.AdjustBlocks(AdjustableMacro.Carbs, 1),
            OnboardingAction.AdjustBlocks(AdjustableMacro.Fat, -1),
            OnboardingAction.AdjustBlocks(AdjustableMacro.Fat, 1),
            OnboardingAction.AdjustBlocks(AdjustableMacro.Fat, 1),
        )

        val shown = viewModel.state.suggestion as BlockSuggestion.Valid
        assertEquals(7 to 6, shown.proteinBlocks to shown.carbBlocks)
        assertEquals(3, shown.fatBlocks)
        assertEquals(180 to 30, shown.carbGrams to shown.fatGrams)
        // (700 + 720 + 270) kcal of blocks plus 15 %, to the nearest 100.
        assertEquals(1900, shown.totalKcal)
        assertTrue(viewModel.state.currentInputs.isAdjusted)

        send(viewModel, OnboardingAction.Save)
        assertEquals(
            DayTargets("training", 7, 6, 3, CalculatorInputs(1700, 170, 75)),
            regimen.dayTargets.first().first(),
        )
    }

    @Test
    fun `a new input or Reset brings back the suggestion, and blocks don't go below zero`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        fun carbs() = (viewModel.state.suggestion as BlockSuggestion.Valid).carbBlocks
        fun fat() = (viewModel.state.suggestion as BlockSuggestion.Valid).fatBlocks

        send(viewModel, OnboardingAction.AdjustBlocks(AdjustableMacro.Carbs, 1), OnboardingAction.ProteinChanged("200"))
        assertEquals(5, carbs())
        assertFalse(viewModel.state.currentInputs.isAdjusted)

        send(viewModel, OnboardingAction.AdjustBlocks(AdjustableMacro.Carbs, 1), OnboardingAction.ResetBlocks)
        assertEquals(5, carbs())

        send(viewModel, *Array(4) { OnboardingAction.AdjustBlocks(AdjustableMacro.Fat, -1) })
        assertEquals(0, fat())

        // Each day type keeps its own: Rest day is untouched.
        send(viewModel, OnboardingAction.SelectDay(BuiltInDayType.Rest))
        assertFalse(viewModel.state.currentInputs.isAdjusted)
    }

    @Test
    fun `stored block sizes are used for the suggestion and the save`() = runTest(dispatcher) {
        val sizes = BlockSizes(proteinGrams = 20, carbGrams = 25, fatGrams = 5)
        val custom = FakeRegimenRepository(sizes)
        val viewModel = OnboardingViewModel(healthConnect, custom, preferences)
        advanceUntilIdle()

        assertEquals(9, (viewModel.stateFlow.value.suggestion as BlockSuggestion.Valid).proteinBlocks)
        send(viewModel, OnboardingAction.Save)
        assertEquals(sizes, custom.blockSizes.first())
        assertEquals(9, custom.dayTargets.first().first().proteinBlocks)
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
    fun `Manual finishes onboarding without storing blocks and opens My regimen`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        send(viewModel, OnboardingAction.Manual)

        assertEquals(listOf(OnboardingEvent.NavigateToMyRegimen), events)
        assertTrue(preferences.isOnboardingCompleted())
        assertTrue(regimen.dayTargets.first().isEmpty())
    }
}
