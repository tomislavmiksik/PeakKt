package dev.tomislavmiksik.peak.ui.calculator

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.BlockChange
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import dev.tomislavmiksik.peak.testing.FakeRegimenRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.ui.onboarding.Macro
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingAction
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingState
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
import dev.tomislavmiksik.peak.core.domain.model.Macro as DomainMacro

/** The calculator opened again from My regimen and the weight advice (TOM-125). */
@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val training = DayTargets("training", 6, 5, 5, inputs = null)
    private val rest = DayTargets("rest", 4, 4, 4, CalculatorInputs(1500, 100, 40))
    private val refeed = DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed")
    private val regimen = FakeRegimenRepository().apply { storedTargets.value = listOf(training, rest, refeed) }
    private val users = FakeUserRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val notices = CalculatorNotices()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(
        handle: SavedStateHandle = SavedStateHandle(),
    ): Pair<CalculatorViewModel, List<CalculatorEvent>> {
        val viewModel = CalculatorViewModel(regimen, users, preferences, notices, handle)
        val events = mutableListOf<CalculatorEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        advanceUntilIdle()
        return viewModel to events
    }

    private fun TestScope.send(viewModel: CalculatorViewModel, vararg actions: OnboardingAction) {
        actions.forEach { viewModel.trySendAction(CalculatorAction.Step(it)) }
        advanceUntilIdle()
    }

    private val CalculatorViewModel.steps: OnboardingState get() = stateFlow.value.steps

    private fun OnboardingState.shown(): List<Int> = with(suggestion as BlockSuggestion.Valid) {
        listOf(proteinBlocks, carbBlocks, fatBlocks)
    }

    private fun trendHandle() = CalculatorRoute.fromTrend(
        BlockChange(
            BuiltInDayType.Rest, DomainMacro.Carb, -1, BlockSizes.DEFAULT, DayTargets("rest", 6, 5, 6, inputs = null),
        ),
    ).let {
        // As navigation fills it: one entry per field.
        SavedStateHandle(
            mapOf(
                "trendDay" to it.trendDay, "trendProtein" to it.trendProtein, "trendCarbs" to it.trendCarbs,
                "trendFat" to it.trendFat, "trendKcal" to it.trendKcal,
            ),
        )
    }

    @Test
    fun `it opens with the saved blocks as they are, not split again`() = runTest(dispatcher) {
        val (viewModel, _) = open()

        assertFalse(viewModel.stateFlow.value.isLoading)
        assertEquals(listOf(6, 5, 5), viewModel.steps.shown())
        assertEquals("1900", viewModel.steps.currentInputs.kcal)
        assertTrue(viewModel.steps.currentInputs.isCurrent)
        assertTrue(viewModel.steps.canSave)

        send(viewModel, OnboardingAction.SelectDay(BuiltInDayType.Rest))
        // The calories Rest was saved with, not its blocks' 1,430.
        assertEquals("1500", viewModel.steps.currentInputs.kcal)
    }

    @Test
    fun `new calories suggest new blocks, and only what changed is saved`() = runTest(dispatcher) {
        val (viewModel, events) = open()

        send(viewModel, OnboardingAction.CaloriesChanged("2020"))
        assertEquals(listOf(5, 6, 6), viewModel.steps.shown())
        assertFalse(viewModel.steps.currentInputs.isCurrent)
        assertTrue(regimen.savedTargets.isEmpty())

        send(viewModel, OnboardingAction.Save)
        val saved = DayTargets("training", 5, 6, 6, CalculatorInputs(2020, 125, 40))
        assertEquals(listOf(listOf(saved)), regimen.savedTargets)
        assertEquals(listOf(saved, rest, refeed), regimen.storedTargets.value)
        assertEquals(SavedBlocks(TargetsUndo(listOf(training), null), inGrams = false), notices.pending.value)
        assertEquals(listOf(CalculatorEvent.Close), events)
    }

    @Test
    fun `saving without a change, or after going back to the same blocks, writes nothing`() = runTest(dispatcher) {
        val (viewModel, events) = open()

        send(
            viewModel,
            OnboardingAction.AdjustBlocks(Macro.Carbs, 1),
            OnboardingAction.AdjustBlocks(Macro.Carbs, -1),
            OnboardingAction.Save,
        )

        assertTrue(regimen.savedTargets.isEmpty())
        assertNull(notices.pending.value)
        assertEquals(listOf(CalculatorEvent.Close), events)
    }

    @Test
    fun `Back closes and stores nothing`() = runTest(dispatcher) {
        val (viewModel, events) = open()

        send(viewModel, OnboardingAction.CaloriesChanged("2500"), OnboardingAction.Back)

        assertEquals(listOf(CalculatorEvent.Close), events)
        assertEquals(listOf(training, rest, refeed), regimen.storedTargets.value)
        assertNull(notices.pending.value)
    }

    @Test
    fun `the weight advice opens its day type with its exact blocks`() = runTest(dispatcher) {
        regimen.storedTargets.value = listOf(DayTargets("training", 6, 6, 6, null), DayTargets("rest", 6, 6, 6, null))
        val (viewModel, _) = open(trendHandle())

        assertEquals(BuiltInDayType.Rest, viewModel.steps.selectedDay)
        assertEquals(BuiltInDayType.Rest, viewModel.steps.reopened?.trendDay)
        // 2,000 kcal alone would be split into 5 / 6 / 6.
        assertEquals("2000", viewModel.steps.currentInputs.kcal)
        assertEquals(listOf(6, 5, 6), viewModel.steps.shown())

        send(viewModel, OnboardingAction.Save)
        assertEquals(
            listOf(listOf(DayTargets("rest", 6, 5, 6, CalculatorInputs(2000, 150, 40)))),
            regimen.savedTargets,
        )
    }

    @Test
    fun `what was typed comes back after Android stopped the app`() = runTest(dispatcher) {
        val handle = trendHandle()
        val (first, _) = open(handle)
        send(
            first,
            OnboardingAction.AdjustBlocks(Macro.Fat, -1),
            OnboardingAction.SelectDay(BuiltInDayType.Training),
            OnboardingAction.CaloriesChanged(""),
        )

        val (viewModel, _) = open(handle)

        assertEquals(BuiltInDayType.Training, viewModel.steps.selectedDay)
        assertEquals("", viewModel.steps.currentInputs.kcal)
        assertFalse(viewModel.steps.canSave)
        send(viewModel, OnboardingAction.SelectDay(BuiltInDayType.Rest))
        assertEquals(listOf(6, 5, 5), viewModel.steps.shown())
        assertEquals(BuiltInDayType.Rest, viewModel.steps.reopened?.trendDay)
    }

    @Test
    fun `day types nobody changed still follow the regimen after a restart`() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        open(handle)
        regimen.storedTargets.value = listOf(training.copy(proteinBlocks = 7), rest)

        val (viewModel, _) = open(handle)

        assertEquals(listOf(7, 5, 5), viewModel.steps.shown())
        assertTrue(viewModel.steps.currentInputs.isCurrent)
    }

    @Test
    fun `without saved blocks it starts from the goal's calories, or from an empty field`() = runTest(dispatcher) {
        regimen.storedTargets.value = emptyList()
        val (empty, _) = open()
        assertEquals("", empty.steps.currentInputs.kcal)
        assertFalse(empty.steps.canSave)

        users.storedUser.value = User(goalKcal = 2730)
        val (viewModel, events) = open()
        assertEquals("2730", viewModel.steps.currentInputs.kcal)
        assertFalse(viewModel.steps.currentInputs.isCurrent)

        send(viewModel, OnboardingAction.Save)
        assertEquals(listOf("training", "rest"), regimen.savedTargets.single().map { it.dayTypeId })
        // Nothing to put back, so no Undo.
        assertEquals(SavedBlocks(undo = null, inGrams = false), notices.pending.value)
        assertEquals(listOf(CalculatorEvent.Close), events)
    }

    @Test
    fun `an empty other day type is shown instead of saved, a saved one without blocks isn't touched`() =
        runTest(dispatcher) {
            val fasting = DayTargets("rest", 0, 0, 0, inputs = null)
            regimen.storedTargets.value = listOf(training, fasting)
            val (viewModel, events) = open()

            send(viewModel, OnboardingAction.CaloriesChanged(""), OnboardingAction.SelectDay(BuiltInDayType.Rest))
            send(viewModel, OnboardingAction.Save)
            assertEquals(BuiltInDayType.Training, viewModel.steps.selectedDay)
            assertTrue(events.isEmpty())

            send(viewModel, OnboardingAction.CaloriesChanged("2020"), OnboardingAction.Save)
            assertEquals(listOf("training"), regimen.savedTargets.single().map { it.dayTypeId })
            assertEquals(listOf(CalculatorEvent.Close), events)
        }

    @Test
    fun `a failed read is an error with Retry, never made-up blocks`() = runTest(dispatcher) {
        regimen.failReads = true
        val (viewModel, _) = open()
        assertTrue(viewModel.stateFlow.value.isError)

        regimen.failReads = false
        viewModel.trySendAction(CalculatorAction.Retry)
        advanceUntilIdle()

        assertFalse(viewModel.stateFlow.value.isError)
        assertEquals(listOf(6, 5, 5), viewModel.steps.shown())
    }

    @Test
    fun `a failed save says so and keeps what was typed`() = runTest(dispatcher) {
        val (viewModel, events) = open()
        regimen.failSaves = true

        send(viewModel, OnboardingAction.CaloriesChanged("2020"), OnboardingAction.Save)
        assertTrue(viewModel.steps.saveFailed)
        assertFalse(viewModel.steps.isSaving)
        assertEquals("2020", viewModel.steps.currentInputs.kcal)
        assertTrue(events.isEmpty())
        assertNull(notices.pending.value)

        regimen.failSaves = false
        send(viewModel, OnboardingAction.Save)
        assertEquals(listOf(CalculatorEvent.Close), events)
    }

    @Test
    fun `Calories and macros reaches the steps and the notice`() = runTest(dispatcher) {
        preferences.setTracking(NutritionTracking.Macros)
        val (viewModel, _) = open()
        assertTrue(viewModel.steps.reopened?.inGrams == true)

        send(viewModel, OnboardingAction.AdjustBlocks(Macro.Carbs, 1), OnboardingAction.Save)
        assertEquals(true, notices.pending.value?.inGrams)
    }

    @Test
    fun `block sizes saved a moment before opening are used`() = runTest(dispatcher) {
        val (viewModel, _) = open()

        regimen.saveBlockSizes(BlockSizes(20, 30, 10))
        advanceUntilIdle()

        // 6 / 5 / 5 at 20 / 30 / 10 g.
        assertEquals("1760", viewModel.steps.currentInputs.kcal)
    }
}
