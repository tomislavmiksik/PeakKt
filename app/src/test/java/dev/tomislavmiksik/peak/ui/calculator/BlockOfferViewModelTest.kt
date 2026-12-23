package dev.tomislavmiksik.peak.ui.calculator

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.testing.FakeRegimenRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The offer to update the blocks after a new goal, and Undo of what it saves (TOM-125). */
@OptIn(ExperimentalCoroutinesApi::class)
class BlockOfferViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val saved = CalculatorInputs(2180, 150, 40)
    private val training = DayTargets("training", 6, 6, 6, saved)
    private val rest = DayTargets("rest", 6, 6, 6, saved)
    private val refeed = DayTargets("refeed-1", 4, 8, 2, inputs = null, name = "Refeed")
    private val regimen = FakeRegimenRepository().apply { storedTargets.value = listOf(training, rest, refeed) }
    private val users = FakeUserRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val notices = CalculatorNotices()
    private val before = ProfileBefore(User(goalKcal = 2180), Units())

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.afterGoal(kcal: Int, own: Boolean = false): BlockOfferViewModel {
        users.storedUser.value = User(goalKcal = kcal, goalKcalIsOwn = own)
        val viewModel = BlockOfferViewModel(regimen, users, preferences, notices)
        notices.post(SavedGoal(before))
        advanceUntilIdle()
        return viewModel
    }

    private fun DayTargets.blocks() = listOf(proteinBlocks, carbBlocks, fatBlocks)

    @Test
    fun `a goal the blocks don't fit offers the same new blocks for both day types`() = runTest(dispatcher) {
        val offer = requireNotNull(afterGoal(2450).stateFlow.value)

        assertEquals(2450, offer.goalKcal)
        assertEquals(listOf(training, rest), offer.days.map { it.now })
        assertEquals(listOf(listOf(6, 7, 7), listOf(6, 7, 7)), offer.days.map { it.suggested.blocks() })
        assertNull(notices.goal.value)
        assertTrue(regimen.savedTargets.isEmpty())
    }

    @Test
    fun `a goal the blocks already fit offers nothing`() = runTest(dispatcher) {
        assertNull(afterGoal(2190).stateFlow.value)
    }

    @Test
    fun `in Calories and macros the calories have to fit too`() = runTest(dispatcher) {
        preferences.setTracking(NutritionTracking.Macros)
        val offer = requireNotNull(afterGoal(2190).stateFlow.value)

        assertTrue(offer.inGrams)
        assertEquals(2190, offer.days.first().suggested.inputs?.kcal)
    }

    @Test
    fun `one day type changed by hand is enough for an offer`() = runTest(dispatcher) {
        regimen.storedTargets.value = listOf(training, rest.copy(carbBlocks = 5, inputs = null))

        assertEquals(5, afterGoal(2190).stateFlow.value?.days?.last()?.now?.carbBlocks)
    }

    @Test
    fun `Update saves Training and Rest, closes, and hands over the Undo`() = runTest(dispatcher) {
        val viewModel = afterGoal(2450)

        viewModel.trySendAction(BlockOfferAction.Update)
        advanceUntilIdle()

        assertNull(viewModel.stateFlow.value)
        assertEquals(listOf("training", "rest", "refeed-1"), regimen.storedTargets.value.map { it.dayTypeId })
        assertEquals(listOf(6, 7, 7), regimen.storedTargets.value.first().blocks())
        assertEquals(refeed, regimen.storedTargets.value.last())
        val undo = requireNotNull(notices.pending.value?.undo)
        assertEquals(before, undo.profile)
        assertEquals(listOf(training, rest), undo.targets.targets)
    }

    @Test
    fun `Keep closes and leaves the blocks`() = runTest(dispatcher) {
        val viewModel = afterGoal(2450)

        viewModel.trySendAction(BlockOfferAction.Keep)
        advanceUntilIdle()

        assertNull(viewModel.stateFlow.value)
        assertTrue(regimen.savedTargets.isEmpty())
        assertNull(notices.pending.value)
        assertEquals(2450, users.storedUser.value.goalKcal)
    }

    @Test
    fun `without blocks yet the offer has nothing to undo`() = runTest(dispatcher) {
        regimen.storedTargets.value = emptyList()
        val viewModel = afterGoal(2450, own = true)
        assertEquals(listOf(null, null), viewModel.stateFlow.value?.days?.map { it.now })
        assertTrue(viewModel.stateFlow.value?.isOwnKcal == true)

        viewModel.trySendAction(BlockOfferAction.Update)
        advanceUntilIdle()
        assertEquals(SavedBlocks(undo = null, inGrams = false), notices.pending.value)
    }

    @Test
    fun `a failed save keeps the offer open and says so`() = runTest(dispatcher) {
        val viewModel = afterGoal(2450)
        regimen.failSaves = true

        viewModel.trySendAction(BlockOfferAction.Update)
        advanceUntilIdle()

        val offer = requireNotNull(viewModel.stateFlow.value)
        assertTrue(offer.saveFailed)
        assertFalse(offer.isSaving)
        assertNull(notices.pending.value)
    }

    @Test
    fun `a failed read is reported, not taken for fitting blocks`() = runTest(dispatcher) {
        regimen.failReads = true
        val viewModel = BlockOfferViewModel(regimen, users, preferences, notices)
        val events = mutableListOf<BlockOfferEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        users.storedUser.value = User(goalKcal = 2450)

        notices.post(SavedGoal(before))
        advanceUntilIdle()

        assertNull(viewModel.stateFlow.value)
        assertEquals(listOf(BlockOfferEvent.ShowLoadFailed), events)
    }

    @Test
    fun `Undo puts back the blocks, the goal and About you`() = runTest(dispatcher) {
        val offer = afterGoal(2450)
        offer.trySendAction(BlockOfferAction.Update)
        advanceUntilIdle()
        var failed = false

        val snackbar = CalculatorSavedViewModel(notices, regimen, users)
        snackbar.undo(requireNotNull(notices.pending.value?.undo)) { failed = true }
        advanceUntilIdle()

        assertEquals(listOf(training, rest, refeed), regimen.storedTargets.value)
        assertEquals(before.user, users.storedUser.value)
        assertFalse(failed)

        users.failWrites = true
        snackbar.undo(requireNotNull(notices.pending.value?.undo)) { failed = true }
        advanceUntilIdle()
        assertTrue(failed)
    }
}
