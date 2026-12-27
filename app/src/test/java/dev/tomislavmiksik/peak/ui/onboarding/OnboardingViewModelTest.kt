package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.InvalidInput
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.energy.RestingFormula
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.MutableClock
import dev.tomislavmiksik.peak.testing.FakeRegimenRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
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
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val healthConnect = FakeHealthConnectRepository()
    private val regimen = FakeRegimenRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val users = FakeUserRepository()
    private val measurements = FakeMeasurementRepository()
    private val clock = MutableClock(Instant.parse("2026-12-19T10:00:00Z"))
    private val year = 2026

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private var handle = SavedStateHandle()

    private fun TestScope.createViewModel(): Pair<OnboardingViewModel, List<OnboardingEvent>> {
        val viewModel = OnboardingViewModel(healthConnect, regimen, preferences, users, measurements, handle, clock)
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
        assertEquals(OnboardingStep.AboutYou, viewModel.state.step)

        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.HealthConnect, viewModel.state.step)
        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.Welcome, viewModel.state.step)
        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.Welcome, viewModel.state.step)
    }

    @Test
    fun `Connect asks Health Connect once, and any answer goes on to About you`() = runTest(dispatcher) {
        val (viewModel, events) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Connect, OnboardingAction.Connect)
        assertEquals(listOf(OnboardingEvent.LaunchPermissionRequest(setOf("steps"))), events)
        assertTrue(viewModel.state.isRequestingPermissions)

        send(viewModel, OnboardingAction.PermissionsResult(granted = emptySet()))
        assertEquals(OnboardingStep.AboutYou, viewModel.state.step)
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
        assertEquals(OnboardingStep.AboutYou, viewModel.state.step)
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
        val viewModel = OnboardingViewModel(
            healthConnect,
            custom,
            preferences,
            users,
            measurements,
            SavedStateHandle(),
            clock,
        )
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

    // region About you, Your goal and the calculator from the goal (TOM-121 to TOM-124)

    private fun fromScale(type: MeasurementType, value: Float, at: String) = Measurement(
        date = LocalDate.of(2026, 12, 18),
        timestamp = Instant.parse(at),
        type = type,
        value = value,
        healthConnectId = "hc-$type-$at",
        sourceApp = "com.scale",
    )

    private fun TestScope.fillSample(
        viewModel: OnboardingViewModel,
        activity: ActivityLevel = ActivityLevel.ON_FEET,
    ) = send(
        viewModel,
        OnboardingAction.AboutYou.Sex(Gender.MALE),
        OnboardingAction.AboutYou.Text(AboutYouField.Age, "25"),
        OnboardingAction.AboutYou.Text(AboutYouField.Height, "186"),
        OnboardingAction.AboutYou.Text(AboutYouField.Weight, "94.1"),
        OnboardingAction.AboutYou.Activity(activity),
    )

    @Test
    fun `after Allow, About you takes weight and body fat from Health Connect`() = runTest(dispatcher) {
        // Copies of a scale app's records, as Progress's sync keeps them in Peak (TOM-104).
        measurements.weights = listOf(
            fromScale(MeasurementType.WEIGHT, 93.0f, "2026-12-01T08:00:00Z"),
            fromScale(MeasurementType.WEIGHT, 94.1f, "2026-12-18T08:00:00Z"),
            fromScale(MeasurementType.BODY_FAT, 21.8f, "2026-12-18T08:00:00Z"),
        )
        val (viewModel, _) = createViewModel()

        send(
            viewModel,
            OnboardingAction.Next,
            OnboardingAction.Connect,
            OnboardingAction.PermissionsResult(setOf("steps")),
        )

        val about = viewModel.state.aboutYou
        assertEquals("94.1", about.weight)
        assertEquals("21.8", about.bodyFat)
        assertTrue(about.hasHealthConnect)
        assertTrue(about.isWeightFromHealthConnect)
        assertTrue(about.isBodyFatFromHealthConnect)
        assertEquals(1, measurements.syncCalls)
        send(viewModel, OnboardingAction.AboutYou.Text(AboutYouField.Weight, "94"))
        assertFalse(viewModel.state.aboutYou.isWeightFromHealthConnect)
    }

    @Test
    fun `About you takes height from Health Connect until it is changed`() = runTest(dispatcher) {
        healthConnect.heightCm = { 182.54 }
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        assertEquals("182.5", viewModel.state.aboutYou.height)
        assertTrue(viewModel.state.aboutYou.isHeightFromHealthConnect)

        send(viewModel, OnboardingAction.AboutYou.Text(AboutYouField.Height, "186"))
        assertEquals("186", viewModel.state.aboutYou.height)
        assertFalse(viewModel.state.aboutYou.isHeightFromHealthConnect)
    }

    @Test
    fun `a height typed while Health Connect is read stays`() = runTest(dispatcher) {
        healthConnect.heightCm = {
            delay(1_000)
            183.0
        }
        val (viewModel, _) = createViewModel()
        listOf(
            OnboardingAction.Next,
            OnboardingAction.Later,
            OnboardingAction.AboutYou.Text(AboutYouField.Height, "186"),
        ).forEach(viewModel::trySendAction)
        advanceUntilIdle()

        assertTrue(viewModel.state.isAboutYouLoaded)
        assertEquals("186", viewModel.state.aboutYou.height)
        assertFalse(viewModel.state.aboutYou.isHeightFromHealthConnect)
    }

    @Test
    fun `About you ignores Health Connect's height out of range, or when Peak has one`() = runTest(dispatcher) {
        healthConnect.heightCm = { 240.0 }
        val (outOfRange, _) = createViewModel()
        send(outOfRange, OnboardingAction.Next, OnboardingAction.Later)
        assertEquals("", outOfRange.state.aboutYou.height)

        healthConnect.heightCm = { 183.0 }
        users.storedUser.value = User(height = 168.0)
        val (saved, _) = createViewModel()
        send(saved, OnboardingAction.Next, OnboardingAction.Later)
        assertEquals("168", saved.state.aboutYou.height)
        assertFalse(saved.state.aboutYou.isHeightFromHealthConnect)
    }

    @Test
    fun `a Health Connect that doesn't answer about height doesn't hold About you up`() = runTest(dispatcher) {
        healthConnect.heightCm = { awaitCancellation() }
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)

        assertTrue(viewModel.state.isAboutYouLoaded)
        assertEquals("", viewModel.state.aboutYou.height)
    }

    @Test
    fun `after Later, About you is empty with the note, and Next waits for every answer`() = runTest(dispatcher) {
        healthConnect.status = { HealthConnectStatus.NoPermission }
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        assertTrue(viewModel.state.isAboutYouLoaded)
        assertFalse(viewModel.state.aboutYou.hasHealthConnect)
        assertEquals("", viewModel.state.aboutYou.weight)

        fillSample(viewModel, activity = ActivityLevel.ON_FEET)
        assertTrue(viewModel.state.aboutYou.canGoOn)
        send(viewModel, OnboardingAction.AboutYou.Text(AboutYouField.Weight, "940"))
        assertFalse(viewModel.state.aboutYou.canGoOn)
        assertTrue(viewModel.state.aboutYou.isError(AboutYouField.Weight))
        assertFalse(viewModel.state.aboutYou.isError(AboutYouField.Age))
        send(viewModel, OnboardingAction.AboutYouNext)
        assertEquals(OnboardingStep.AboutYou, viewModel.state.step)
    }

    @Test
    fun `a failed Health Connect sync leaves About you empty and goes on`() = runTest(dispatcher) {
        measurements.failSync = true
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)

        assertEquals(OnboardingStep.AboutYou, viewModel.state.step)
        assertTrue(viewModel.state.isAboutYouLoaded)
        assertEquals("", viewModel.state.aboutYou.weight)
    }

    @Test
    fun `About you starts from the saved profile and Peak's latest weigh-in`() = runTest(dispatcher) {
        healthConnect.status = { HealthConnectStatus.NoPermission }
        users.storedUser.value = User(height = 168.0, birthDate = LocalDate.of(1990, 1, 1), gender = Gender.FEMALE)
        measurements.weights = listOf(
            Measurement(
                date = LocalDate.of(2026, 12, 1),
                timestamp = Instant.EPOCH,
                type = MeasurementType.WEIGHT,
                value = 61.5f,
            ),
        )
        val (viewModel, _) = createViewModel()

        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)

        with(viewModel.state.aboutYou) {
            assertEquals(Gender.FEMALE, sex)
            assertEquals("36", age)
            assertEquals("168", height)
            assertEquals("61.5", weight)
            assertFalse(isWeightFromHealthConnect)
        }
    }

    @Test
    fun `Your goal shows the sample person's numbers, and Continue needs a goal`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(viewModel, OnboardingAction.AboutYouNext)

        assertEquals(OnboardingStep.Goal, viewModel.state.step)
        assertEquals(null, viewModel.state.goalResult)
        send(viewModel, OnboardingAction.GoalContinue)
        assertEquals(OnboardingStep.Goal, viewModel.state.step)

        val results = viewModel.state.goalResults
        assertEquals(2180, results.getValue(WeightGoal.LOSE).targetKcal)
        assertEquals(2730, results.getValue(WeightGoal.MAINTAIN).targetKcal)
        assertEquals(3000, results.getValue(WeightGoal.GAIN).targetKcal)
        send(viewModel, OnboardingAction.PickPace(WeightGoal.LOSE, GoalPace.KG_0_25))
        assertEquals(2450, viewModel.state.goalResults.getValue(WeightGoal.LOSE).targetKcal)
        assertEquals(RestingFormula.MIFFLIN_ST_JEOR, viewModel.state.goalResults.getValue(WeightGoal.LOSE).formula)
    }

    @Test
    fun `Continue starts both day types at the goal's kcal, and a new goal starts them over`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(
            viewModel,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.LOSE),
            OnboardingAction.GoalContinue,
        )

        assertEquals(OnboardingStep.Calculator, viewModel.state.step)
        assertEquals("2180", viewModel.state.inputs.getValue(BuiltInDayType.Training).kcal)
        assertEquals("2180", viewModel.state.inputs.getValue(BuiltInDayType.Rest).kcal)
        assertEquals(listOf(6, 6, 6), viewModel.counts())

        // Back and Continue with the same goal keep what was done on the calculator.
        send(
            viewModel,
            OnboardingAction.AdjustBlocks(Macro.Protein, 1),
            OnboardingAction.Back,
            OnboardingAction.GoalContinue,
        )
        assertEquals(listOf(7, 6, 6), viewModel.counts())

        send(
            viewModel,
            OnboardingAction.ChangeGoal,
            OnboardingAction.PickGoal(WeightGoal.MAINTAIN),
            OnboardingAction.GoalContinue,
        )
        assertEquals("2730", viewModel.state.currentInputs.kcal)
        assertEquals(listOf(7, 8, 8), viewModel.counts())
    }

    @Test
    fun `Back keeps About you and Your goal`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(
            viewModel,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.LOSE),
            OnboardingAction.PickPace(WeightGoal.LOSE, GoalPace.KG_0_25),
            OnboardingAction.GoalContinue,
            OnboardingAction.Back,
        )
        assertEquals(OnboardingStep.Goal, viewModel.state.step)
        assertEquals(2450, viewModel.state.goalResult?.targetKcal)
        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.AboutYou, viewModel.state.step)
        assertEquals("94.1", viewModel.state.aboutYou.weight)
        assertEquals(ActivityLevel.ON_FEET, viewModel.state.aboutYou.activity)
    }

    @Test
    fun `Save and start stores the profile and goal, and a typed weight as a weigh-in`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(
            viewModel,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.LOSE),
            OnboardingAction.GoalContinue,
        )
        send(viewModel, OnboardingAction.Save)

        with(users.storedUser.value) {
            assertEquals(Gender.MALE, gender)
            assertEquals(LocalDate.of(year - 25, 1, 1), birthDate)
            assertEquals(186.0, height!!, 0.0)
            assertEquals(ActivityLevel.ON_FEET, activityLevel)
            assertEquals(WeightGoal.LOSE, weightGoal)
            assertEquals(GoalPace.KG_0_5, weightGoalPace)
            assertEquals(2180, goalKcal)
            assertEquals(null, bodyFatPercent)
        }
        assertEquals(listOf(mapOf(MeasurementType.WEIGHT to 94.1)), measurements.saved)
        assertEquals(
            listOf(
                DayTargets("training", 6, 6, 6, CalculatorInputs(2180, 150, 40)),
                DayTargets("rest", 6, 6, 6, CalculatorInputs(2180, 150, 40)),
            ),
            regimen.dayTargets.first(),
        )
    }

    @Test
    fun `a weight left as Health Connect gave it isn't saved again, and Maintain has no pace`() = runTest(dispatcher) {
        measurements.weights = listOf(fromScale(MeasurementType.WEIGHT, 94.1f, "2026-12-18T08:00:00Z"))
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(
            viewModel,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.MAINTAIN),
            OnboardingAction.GoalContinue,
        )
        send(viewModel, OnboardingAction.Save)

        assertTrue(measurements.saved.isEmpty())
        assertEquals(null, users.storedUser.value.weightGoalPace)
        assertEquals(2730, users.storedUser.value.goalKcal)
    }

    @Test
    fun `Done on My regimen also stores the profile`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(
            viewModel,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.GAIN),
            OnboardingAction.GoalContinue,
        )
        send(viewModel, OnboardingAction.Manual, OnboardingAction.ManualDone)

        assertEquals(3000, users.storedUser.value.goalKcal)
        assertTrue(preferences.isOnboardingCompleted())
    }

    @Test
    fun `an own number becomes the target down to the calculator and the profile`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(
            viewModel,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.LOSE),
            OnboardingAction.UseOwnKcal(true),
        )
        // The field starts at Peak's estimate.
        assertEquals("2180", viewModel.state.goal.ownKcal)

        send(viewModel, OnboardingAction.OwnKcalChanged("1800"))
        assertEquals(1800, viewModel.state.goalResult?.targetKcal)
        assertEquals(2180, viewModel.state.goalEstimate?.targetKcal)

        send(viewModel, OnboardingAction.GoalContinue)
        assertEquals("1800", viewModel.state.inputs.getValue(BuiltInDayType.Training).kcal)
        assertEquals("1800", viewModel.state.inputs.getValue(BuiltInDayType.Rest).kcal)

        send(viewModel, OnboardingAction.Save)
        assertEquals(1800, users.storedUser.value.goalKcal)
    }

    @Test
    fun `an own number is floored at 1,200, and empty or above 6,000 blocks Continue`() = runTest(dispatcher) {
        val (viewModel, _) = createViewModel()
        send(viewModel, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(viewModel)
        send(
            viewModel,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.LOSE),
            OnboardingAction.UseOwnKcal(true),
            OnboardingAction.OwnKcalChanged("1000"),
        )
        assertEquals(1200, viewModel.state.goalResult?.targetKcal)
        assertTrue(viewModel.state.goalResult!!.raisedToFloor)

        send(viewModel, OnboardingAction.OwnKcalChanged("7000"))
        assertEquals(OwnKcalError.TooHigh, viewModel.state.goal.ownKcalError)
        assertEquals(null, viewModel.state.goalResult)
        send(viewModel, OnboardingAction.GoalContinue)
        assertEquals(OnboardingStep.Goal, viewModel.state.step)

        send(viewModel, OnboardingAction.OwnKcalChanged(""))
        assertEquals(OwnKcalError.Empty, viewModel.state.goal.ownKcalError)
        assertEquals(null, viewModel.state.goalResult)

        // Use Peak's estimate goes back to it.
        send(viewModel, OnboardingAction.UseOwnKcal(false))
        assertEquals(null, viewModel.state.goal.ownKcal)
        assertEquals(2180, viewModel.state.goalResult?.targetKcal)
    }

    @Test
    fun `an own number comes back after the process is stopped`() = runTest(dispatcher) {
        val (first, _) = createViewModel()
        send(first, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(first)
        send(
            first,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.LOSE),
            OnboardingAction.UseOwnKcal(true),
            OnboardingAction.OwnKcalChanged("1800"),
        )
        val (restored, _) = createViewModel()
        assertEquals("1800", restored.state.goal.ownKcal)
        assertEquals(1800, restored.state.goalResult?.targetKcal)
    }

    @Test
    fun `About you and Your goal come back after the process is stopped`() = runTest(dispatcher) {
        val (first, _) = createViewModel()
        send(first, OnboardingAction.Next, OnboardingAction.Later)
        fillSample(first)
        send(
            first,
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.LOSE),
            OnboardingAction.PickPace(WeightGoal.LOSE, GoalPace.KG_0_25),
        )

        val (restored, _) = createViewModel() // same SavedStateHandle
        assertEquals(OnboardingStep.Goal, restored.state.step)
        assertEquals("94.1", restored.state.aboutYou.weight)
        assertEquals(2450, restored.state.goalResult?.targetKcal)
    }

    // endregion
}
