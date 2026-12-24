package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DetailAccess
import dev.tomislavmiksik.peak.core.domain.model.EnergyDayReport
import dev.tomislavmiksik.peak.core.domain.model.EnergyRangeReport
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.HeartDayReport
import dev.tomislavmiksik.peak.core.domain.model.HeartRangeReport
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepRangeReport
import dev.tomislavmiksik.peak.core.domain.model.StepsDayReport
import dev.tomislavmiksik.peak.core.domain.model.StepsRangeReport
import dev.tomislavmiksik.peak.core.domain.model.StepsTotal
import dev.tomislavmiksik.peak.core.domain.repository.HealthDetailRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HealthDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val health = FakeHealthDetailRepository()
    private val users = FakeUserRepository()
    private val clock = MutableClock(Instant.parse("2026-12-24T20:00:00Z"))
    private val today = LocalDate.of(2026, 12, 24)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(saved: SavedStateHandle = handle()): HealthDetailViewModel =
        HealthDetailViewModel(saved, health, users, clock).also {
            it.trySendAction(HealthDetailAction.Resume)
            advanceUntilIdle()
        }

    private fun handle(vararg more: Pair<String, String?>) =
        SavedStateHandle(mapOf("metric" to HealthMetric.Steps.name, *more))

    private fun TestScope.send(viewModel: HealthDetailViewModel, action: HealthDetailAction) {
        viewModel.trySendAction(action)
        advanceUntilIdle()
    }

    private fun pick(viewModel: HealthDetailViewModel, period: Period) =
        HealthDetailAction.SelectPeriod(viewModel.state.selection.copy(period = period))

    private fun earlier(viewModel: HealthDetailViewModel) =
        HealthDetailAction.SelectPeriod(viewModel.state.selection.earlier()!!)

    private val HealthDetailViewModel.state get() = stateFlow.value
    private val HealthDetailViewModel.loaded get() = state.content as DetailContent.Loaded

    @Test
    fun `it opens on today with today's steps`() = runTest(dispatcher) {
        health.days[today] = StepsTotal(4_200, 3_000.0)
        val viewModel = open()
        assertEquals(Period.Day, viewModel.state.period)
        assertEquals(StepsTotal(4_200, 3_000.0), (viewModel.loaded.report as StepsDayReport).total)
        assertNull(viewModel.state.selection.later(today))
    }

    @Test
    fun `a day tapped in a week opens on that day`() = runTest(dispatcher) {
        val viewModel = open(handle("day" to "2026-12-15"))
        assertEquals(LocalDate.of(2026, 12, 15), viewModel.state.day)
        assertNotNull(viewModel.state.selection.later(today))
    }

    @Test
    fun `the arrows move by the period, and stop at the current one`() = runTest(dispatcher) {
        val viewModel = open()
        send(viewModel, pick(viewModel, Period.Week))
        send(viewModel, earlier(viewModel))
        assertEquals(DayRange(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20)), viewModel.state.range)
        send(viewModel, pick(viewModel, Period.Month))
        assertNull(viewModel.state.selection.later(today))
    }

    @Test
    fun `a slow week never shows under Month`() = runTest(dispatcher) {
        val viewModel = open()
        val slow = CompletableDeferred<Unit>()
        // Doesn't stop when cancelled, as a call into another process may not.
        health.beforeRange = { if (it.days.size == 7) withContext(NonCancellable) { slow.await() } }
        send(viewModel, pick(viewModel, Period.Week))
        assertEquals(DetailContent.Loading, viewModel.state.content)
        send(viewModel, pick(viewModel, Period.Month))
        assertEquals(31, (viewModel.loaded.report as StepsRangeReport).range.days.size)

        slow.complete(Unit)
        advanceUntilIdle()

        assertEquals(31, (viewModel.loaded.report as StepsRangeReport).range.days.size)
    }

    @Test
    fun `a failed read is an error, and Retry reads again`() = runTest(dispatcher) {
        health.failure = IOException("Health Connect unreachable")
        val viewModel = open()
        assertEquals(DetailContent.Failed, viewModel.state.content)

        health.failure = null
        health.days[today] = StepsTotal(4_200, null)
        send(viewModel, HealthDetailAction.Retry)
        assertEquals(4_200L, (viewModel.loaded.report as StepsDayReport).total?.steps)
    }

    @Test
    fun `a failure after a load doesn't leave old numbers looking new`() = runTest(dispatcher) {
        health.days[today] = StepsTotal(4_200, null)
        val viewModel = open()
        health.failure = IOException("Health Connect unreachable")
        send(viewModel, HealthDetailAction.Resume)
        assertEquals(DetailContent.Failed, viewModel.state.content)
    }

    @Test
    fun `no permission asks once, then opens the settings`() = runTest(dispatcher) {
        health.access = DetailAccess.NoPermission
        val viewModel = open()
        val events = mutableListOf<HealthDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        assertEquals(DetailContent.NoAccess, viewModel.state.content)

        send(viewModel, HealthDetailAction.Allow)
        send(viewModel, HealthDetailAction.PermissionsAnswered)
        assertEquals(DetailContent.NoAccess, viewModel.state.content)
        send(viewModel, HealthDetailAction.Allow)

        assertEquals(
            listOf(HealthDetailEvent.RequestPermissions(setOf("steps")), HealthDetailEvent.OpenHealthConnectSettings),
            events,
        )
    }

    @Test
    fun `allowing it loads the steps, and no Health Connect says so`() = runTest(dispatcher) {
        health.access = DetailAccess.NotInstalled
        val viewModel = open()
        assertEquals(DetailContent.NotInstalled, viewModel.state.content)
        health.access = DetailAccess.Granted(history = true)
        send(viewModel, HealthDetailAction.PermissionsAnswered)
        assertTrue(viewModel.state.content is DetailContent.Loaded)
    }

    @Test
    fun `without past data a period from over 30 days ago says it may miss days`() = runTest(dispatcher) {
        health.access = DetailAccess.Granted(history = false)
        val last = open(handle("day" to today.minusDays(30).toString()))
        assertFalse(last.loaded.mayMissHistory)
        val older = open(handle("day" to today.minusDays(31).toString()))
        assertTrue(older.loaded.mayMissHistory)

        health.access = DetailAccess.Granted(history = true)
        send(older, HealthDetailAction.PermissionsAnswered)
        assertFalse(older.loaded.mayMissHistory)
    }

    @Test
    fun `after midnight a screen left on today moves to the new day`() = runTest(dispatcher) {
        val viewModel = open()
        val pastDay = open(handle("day" to "2026-12-20"))
        clock.now = Instant.parse("2026-12-25T07:00:00Z")
        health.home = LocalDate.of(2026, 12, 25)
        send(viewModel, HealthDetailAction.Resume)
        send(pastDay, HealthDetailAction.Resume)
        assertEquals(LocalDate.of(2026, 12, 25), viewModel.state.day)
        assertEquals(LocalDate.of(2026, 12, 20), pastDay.state.day)
    }

    @Test
    fun `sleep opens on the night Home shows, yesterday's before today has one`() = runTest(dispatcher) {
        health.home = today.minusDays(1)
        val saved = SavedStateHandle(mapOf("metric" to HealthMetric.Sleep.name))
        val viewModel = open(saved)
        assertEquals(today.minusDays(1), viewModel.state.day)
        assertNotNull(viewModel.state.selection.later(today))

        // Tonight's sleep arrives while the screen is still as it opened.
        health.home = today
        send(viewModel, HealthDetailAction.Resume)
        assertEquals(today, viewModel.state.day)

        // A day the person chose stays.
        send(viewModel, earlier(viewModel))
        send(viewModel, HealthDetailAction.Resume)
        assertEquals(today.minusDays(1), viewModel.state.day)
    }

    @Test
    fun `the period and the day survive the app being closed in the background`() = runTest(dispatcher) {
        val saved = handle()
        val viewModel = open(saved)
        send(viewModel, pick(viewModel, Period.Week))
        send(viewModel, earlier(viewModel))
        val again = open(saved)
        assertEquals(Period.Week, again.state.period)
        assertEquals(LocalDate.of(2026, 12, 17), again.state.day)
    }
}

private class FakeHealthDetailRepository : HealthDetailRepository {
    var access: DetailAccess = DetailAccess.Granted(history = true)
    var failure: Exception? = null
    val days = mutableMapOf<LocalDate, StepsTotal>()
    var beforeRange: suspend (DayRange) -> Unit = {}

    var home: LocalDate? = null

    override suspend fun dayOnHome(metric: HealthMetric) = home ?: LocalDate.of(2026, 12, 24)
    override suspend fun sleepOn(day: LocalDate) = SleepDayReport(night = null)
    override suspend fun sleepIn(range: DayRange) = SleepRangeReport(range, emptyMap())
    override suspend fun heartRateOn(day: LocalDate) = HeartDayReport(rates = null, latest = null, hours = emptyList())
    override suspend fun heartRateIn(range: DayRange) = HeartRangeReport(range, emptyMap())
    override suspend fun energyOn(day: LocalDate) = EnergyDayReport(total = null)
    override suspend fun energyIn(range: DayRange) = EnergyRangeReport(range, emptyMap())

    override suspend fun access(metric: HealthMetric) = access
    override fun permissions(metric: HealthMetric) = setOf("steps")

    override suspend fun stepsOn(day: LocalDate): StepsDayReport {
        failure?.let { throw it }
        return StepsDayReport(days[day], emptyList())
    }

    override suspend fun stepsIn(range: DayRange): StepsRangeReport {
        beforeRange(range)
        failure?.let { throw it }
        return StepsRangeReport(range, days.filterKeys { it in range })
    }
}
