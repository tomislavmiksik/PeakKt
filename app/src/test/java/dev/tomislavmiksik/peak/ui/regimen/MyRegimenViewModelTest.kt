package dev.tomislavmiksik.peak.ui.regimen

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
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
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

/** My regimen's ViewModel over an in-memory regimen (change 0007). */
@OptIn(ExperimentalCoroutinesApi::class)
class MyRegimenViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRegimenRepository().apply {
        storedTargets.value = listOf(
            DayTargets("training", 4, 5, 5, CalculatorInputs(1700, 100, 40)),
            DayTargets("rest", 4, 4, 4, CalculatorInputs(1500, 100, 40)),
        )
    }

    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.loaded(): MyRegimenViewModel =
        MyRegimenViewModel(repository, preferences).also { advanceUntilIdle() }

    private fun MyRegimenViewModel.act(action: MyRegimenAction) = trySendAction(action)

    @Test
    fun `in Calories and macros the day type cards carry grams and the same kcal`() = runTest(dispatcher) {
        preferences.setTracking(NutritionTracking.Macros)
        val state = loaded().stateFlow.value

        assertEquals(NutritionTracking.Macros, state.tracking)
        assertEquals(listOf(BlockCounts(100, 150, 50), BlockCounts(100, 120, 40)), state.dayTypes.map { it.grams })
        assertEquals(listOf(1670, 1430), state.dayTypes.map { it.kcal })
    }

    @Test
    fun `shows the onboarding regimen with kcal, the default schedule and no last meal`() = runTest(dispatcher) {
        val state = loaded().stateFlow.value

        assertFalse(state.isLoading)
        assertEquals(mapOf(Macro.Protein to "25", Macro.Carb to "30", Macro.Fat to "10"), state.sizeInputs)
        assertEquals(listOf(1670, 1430), state.dayTypes.map { it.kcal })
        assertEquals(
            listOf("training", "rest", "training", "rest", "training", "rest", "training"),
            state.schedule.map { it.dayTypeId },
        )
        assertNull(state.lastMeal)
    }

    @Test
    fun `after Manual, Training and Rest show as not set and the schedule can't change`() = runTest(dispatcher) {
        repository.storedTargets.value = emptyList()
        val viewModel = loaded()

        assertEquals(listOf(null, null), viewModel.stateFlow.value.dayTypes.map { it.blocks })
        viewModel.act(MyRegimenAction.ScheduleClick(DayOfWeek.TUESDAY))
        advanceUntilIdle()
        assertEquals(emptyMap<DayOfWeek, String>(), repository.storedSchedule.value)
    }

    @Test
    fun `a valid block size saves on leaving the field and changes the kcal`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.BlockSizeChanged(Macro.Protein, "2"))
        viewModel.act(MyRegimenAction.BlockSizeChanged(Macro.Protein, "20"))
        advanceUntilIdle()
        assertEquals(BlockSizes.DEFAULT, repository.blockSizes.first())
        assertEquals(1670, viewModel.stateFlow.value.dayTypes.first().kcal)

        viewModel.act(MyRegimenAction.BlockSizeFocusLost(Macro.Protein))
        advanceUntilIdle()

        assertEquals(BlockSizes(20, 30, 10), repository.blockSizes.first())
        assertEquals(1580, viewModel.stateFlow.value.dayTypes.first().kcal)
    }

    @Test
    fun `an empty or zero block size shows an error, isn't saved, and leaving puts the saved one back`() =
        runTest(dispatcher) {
            val viewModel = loaded()

            viewModel.act(MyRegimenAction.BlockSizeChanged(Macro.Protein, ""))
            advanceUntilIdle()
            assertTrue(viewModel.stateFlow.value.sizeError(Macro.Protein))
            viewModel.act(MyRegimenAction.BlockSizeChanged(Macro.Protein, "0"))
            advanceUntilIdle()
            assertTrue(viewModel.stateFlow.value.sizeError(Macro.Protein))
            assertEquals(BlockSizes.DEFAULT, repository.blockSizes.first())

            viewModel.act(MyRegimenAction.BlockSizeFocusLost(Macro.Protein))
            advanceUntilIdle()
            assertEquals("25", viewModel.stateFlow.value.sizeInputs[Macro.Protein])
            assertFalse(viewModel.stateFlow.value.sizeError(Macro.Protein))
        }

    @Test
    fun `raising Training's protein saves 5 blocks and drops the calculator inputs`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.DayTypeClick("training"))
        viewModel.act(MyRegimenAction.Sheet.Adjust(Macro.Protein, +1))
        advanceUntilIdle()
        val sheet = viewModel.stateFlow.value.sheet!!
        assertEquals(1780, sheet.blocks.kcal(BlockSizes.DEFAULT))
        viewModel.act(MyRegimenAction.Sheet.Save)
        advanceUntilIdle()

        assertNull(viewModel.stateFlow.value.sheet)
        assertEquals(DayTargets("training", 5, 5, 5, inputs = null), repository.storedTargets.value.first())
    }

    @Test
    fun `Cancel leaves the day type as it was`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.DayTypeClick("training"))
        viewModel.act(MyRegimenAction.Sheet.Adjust(Macro.Protein, +1))
        viewModel.act(MyRegimenAction.Sheet.Cancel)
        advanceUntilIdle()

        assertNull(viewModel.stateFlow.value.sheet)
        assertEquals(4, repository.storedTargets.value.first().proteinBlocks)
    }

    @Test
    fun `a day type is changed only while its name or blocks differ`() = runTest(dispatcher) {
        val viewModel = loaded()
        fun isChangedAfter(vararg actions: MyRegimenAction): Boolean {
            actions.forEach { viewModel.act(it) }
            advanceUntilIdle()
            return viewModel.stateFlow.value.sheet!!.isChanged
        }

        assertFalse(isChangedAfter(MyRegimenAction.DayTypeClick("training")))
        assertTrue(isChangedAfter(MyRegimenAction.Sheet.Adjust(Macro.Protein, +1)))
        assertFalse(isChangedAfter(MyRegimenAction.Sheet.Adjust(Macro.Protein, -1)))

        assertFalse(isChangedAfter(MyRegimenAction.NewDayTypeClick))
        assertTrue(isChangedAfter(MyRegimenAction.Sheet.NameChanged("Refeed")))
        assertFalse(isChangedAfter(MyRegimenAction.Sheet.NameChanged("")))
    }

    @Test
    fun `blocks stay between 0 and 30`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.NewDayTypeClick)
        viewModel.act(MyRegimenAction.Sheet.Adjust(Macro.Fat, -1))
        advanceUntilIdle()

        assertEquals(0, viewModel.stateFlow.value.sheet?.blocks?.fat)
    }

    @Test
    fun `a new day type needs a name no other type has`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.NewDayTypeClick)
        advanceUntilIdle()
        var state = viewModel.stateFlow.value
        assertEquals(NameError.Empty, state.nameError(state.sheet!!))

        viewModel.act(MyRegimenAction.Sheet.NameChanged("rest"))
        advanceUntilIdle()
        state = viewModel.stateFlow.value
        assertEquals(NameError.Taken("rest", null), state.nameError(state.sheet!!))

        // Save does nothing while the name is taken.
        viewModel.act(MyRegimenAction.Sheet.Save)
        advanceUntilIdle()
        assertEquals(2, repository.storedTargets.value.size)
    }

    @Test
    fun `the built-in names are taken in Croatian too`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.NewDayTypeClick)
        viewModel.act(MyRegimenAction.Sheet.NameChanged("Odmor"))
        advanceUntilIdle()
        var state = viewModel.stateFlow.value
        assertEquals(NameError.Taken("rest", null), state.nameError(state.sheet!!))

        viewModel.act(MyRegimenAction.Sheet.NameChanged("dan treninga"))
        advanceUntilIdle()
        state = viewModel.stateFlow.value
        assertEquals(NameError.Taken("training", null), state.nameError(state.sheet!!))
    }

    @Test
    fun `adding Refeed lists it after Rest with its kcal`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.NewDayTypeClick)
        viewModel.act(MyRegimenAction.Sheet.NameChanged(" Refeed "))
        repeat(4) { viewModel.act(MyRegimenAction.Sheet.Adjust(Macro.Protein, +1)) }
        repeat(8) { viewModel.act(MyRegimenAction.Sheet.Adjust(Macro.Carb, +1)) }
        repeat(2) { viewModel.act(MyRegimenAction.Sheet.Adjust(Macro.Fat, +1)) }
        viewModel.act(MyRegimenAction.Sheet.Save)
        advanceUntilIdle()

        val refeed = viewModel.stateFlow.value.dayTypes.last()
        assertEquals("Refeed", refeed.name)
        assertEquals(BlockCounts(4, 8, 2), refeed.blocks)
        assertEquals(1770, refeed.kcal)
    }

    @Test
    fun `deleting asks first, and Delete removes the type`() = runTest(dispatcher) {
        repository.storedTargets.value += DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed")
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.DayTypeClick("refeed-1"))
        viewModel.act(MyRegimenAction.Sheet.DeleteClick)
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.isConfirmingDelete)

        viewModel.act(MyRegimenAction.Sheet.DeleteCancel)
        advanceUntilIdle()
        assertFalse(viewModel.stateFlow.value.isConfirmingDelete)
        assertEquals(3, repository.storedTargets.value.size)

        viewModel.act(MyRegimenAction.Sheet.DeleteClick)
        viewModel.act(MyRegimenAction.Sheet.DeleteConfirm)
        advanceUntilIdle()
        assertNull(viewModel.stateFlow.value.sheet)
        assertEquals(listOf("training", "rest"), repository.storedTargets.value.map { it.dayTypeId })
    }

    @Test
    fun `Training can't be deleted`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.DayTypeClick("training"))
        viewModel.act(MyRegimenAction.Sheet.DeleteClick)
        advanceUntilIdle()

        assertFalse(viewModel.stateFlow.value.isConfirmingDelete)
    }

    @Test
    fun `tapping a weekday cycles it through the day types and saves the whole week`() = runTest(dispatcher) {
        repository.storedTargets.value += DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed")
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.ScheduleClick(DayOfWeek.TUESDAY))
        advanceUntilIdle()
        assertEquals(7, repository.storedSchedule.value.size)
        assertEquals("refeed-1", repository.storedSchedule.value[DayOfWeek.TUESDAY])

        viewModel.act(MyRegimenAction.ScheduleClick(DayOfWeek.TUESDAY))
        advanceUntilIdle()
        assertEquals("training", repository.storedSchedule.value[DayOfWeek.TUESDAY])
        viewModel.act(MyRegimenAction.ScheduleClick(DayOfWeek.TUESDAY))
        advanceUntilIdle()
        assertEquals("rest", repository.storedSchedule.value[DayOfWeek.TUESDAY])
    }

    @Test
    fun `picking a last meal time saves it`() = runTest(dispatcher) {
        val viewModel = loaded()

        viewModel.act(MyRegimenAction.LastMealClick)
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.isPickingTime)
        viewModel.act(MyRegimenAction.TimePicked(LocalTime.of(17, 30)))
        advanceUntilIdle()

        assertFalse(viewModel.stateFlow.value.isPickingTime)
        assertEquals(LocalTime.of(17, 30), viewModel.stateFlow.value.lastMeal)
    }

    @Test
    fun `a failed save shows the error snackbar`() = runTest(dispatcher) {
        repository.failSaves = true
        val viewModel = loaded()
        val events = mutableListOf<MyRegimenEvent>()
        launchCollect(viewModel, events)

        viewModel.act(MyRegimenAction.BlockSizeChanged(Macro.Protein, "20"))
        viewModel.act(MyRegimenAction.BlockSizeFocusLost(Macro.Protein))
        advanceUntilIdle()

        assertEquals(listOf(MyRegimenEvent.ShowWriteFailed), events)
    }
}

private fun TestScope.launchCollect(viewModel: MyRegimenViewModel, into: MutableList<MyRegimenEvent>) {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { into += it } }
    runCurrent()
}
