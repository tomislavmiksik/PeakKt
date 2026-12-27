package dev.tomislavmiksik.peak.ui.calculator

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.data.nutrition.MaintenanceHistoryReader
import dev.tomislavmiksik.peak.core.domain.BlockChange
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionRepository
import dev.tomislavmiksik.peak.testing.FakeRegimenRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import dev.tomislavmiksik.peak.ui.onboarding.AboutYouField
import dev.tomislavmiksik.peak.ui.onboarding.AboutYouPrefill
import dev.tomislavmiksik.peak.ui.onboarding.Macro
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingAction
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingState
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingStep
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
import java.time.Instant
import java.time.LocalDate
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
    private val healthConnect = FakeHealthConnectRepository()
    private val measurements = FakeMeasurementRepository()
    private val nutrition = FakeNutritionRepository()
    private val clock = MutableClock(Instant.parse("2026-12-23T10:00:00Z"))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.open(
        handle: SavedStateHandle = SavedStateHandle(),
    ): Pair<CalculatorViewModel, List<CalculatorEvent>> {
        val prefill = AboutYouPrefill(healthConnect, measurements, clock)
        val history = MaintenanceHistoryReader(nutrition, measurements, regimen, clock)
        val viewModel =
            CalculatorViewModel(regimen, users, preferences, notices, prefill, history, measurements, clock, handle)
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
        assertEquals(
            SavedBlocks(BlocksUndo(TargetsUndo(listOf(training), null)), inGrams = false),
            notices.pending.value,
        )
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

    //region From Profile: Recalculate from my goal, and Goal and pace
    private val today = LocalDate.of(2026, 12, 23)

    /** The sample person: Lose weight at 0.5 kg a week from 94.1 kg is 2,180 kcal. */
    private val person = User(
        name = "Ana",
        gender = Gender.MALE,
        birthDate = LocalDate.of(2001, 1, 1),
        height = 186.0,
        activityLevel = ActivityLevel.ON_FEET,
        weightGoal = WeightGoal.LOSE,
        weightGoalPace = GoalPace.KG_0_5,
        goalKcal = 2220,
    )

    private fun weighIn(kg: Float, daysAgo: Long = 0, sourceApp: String? = null) = Measurement(
        date = today.minusDays(daysAgo),
        timestamp = Instant.parse("2026-12-23T07:00:00Z").minusSeconds(daysAgo * 86_400),
        type = MeasurementType.WEIGHT,
        value = kg,
        sourceApp = sourceApp,
    )

    private fun fromProfile(mode: CalculatorMode) = SavedStateHandle(mapOf("mode" to mode))

    private fun withPerson(user: User = person) {
        users.storedUser.value = user
        measurements.weights = listOf(weighIn(95.0f, daysAgo = 5), weighIn(94.1f, sourceApp = "com.scale"))
    }

    @Test
    fun `Recalculate works with Other as the saved sex`() = runTest(dispatcher) {
        withPerson(person.copy(gender = Gender.OTHER))
        val (viewModel, _) = open(fromProfile(CalculatorMode.Recalculate))

        assertEquals(Gender.OTHER, viewModel.steps.aboutYou.sex)
        assertEquals(2060, viewModel.steps.goalResult?.targetKcal)
    }

    @Test
    fun `Recalculate starts on About you with the saved answers and the latest weight`() = runTest(dispatcher) {
        withPerson()
        val (viewModel, _) = open(fromProfile(CalculatorMode.Recalculate))

        val steps = viewModel.steps
        assertEquals(OnboardingStep.AboutYou, steps.step)
        with(steps.aboutYou) {
            assertEquals(listOf("25", "186", "94.1"), listOf(age, height, weight))
            assertEquals(Gender.MALE, sex)
            assertEquals(ActivityLevel.ON_FEET, activity)
            assertTrue(isWeightFromHealthConnect)
        }
        assertEquals(WeightGoal.LOSE, steps.goal.goal)
        // Today's weight, not the 2,220 saved earlier.
        assertEquals(2180, steps.goalResult?.targetKcal)
    }

    @Test
    fun `Recalculate goes through the steps, and Save stores the profile, a typed weight and both day types`() =
        runTest(dispatcher) {
            withPerson()
            val (viewModel, events) = open(fromProfile(CalculatorMode.Recalculate))

            send(
                viewModel,
                OnboardingAction.AboutYou.Text(AboutYouField.Weight, "92"),
                OnboardingAction.AboutYouNext,
                OnboardingAction.PickPace(WeightGoal.LOSE, GoalPace.KG_0_25),
                OnboardingAction.GoalContinue,
            )
            assertEquals(OnboardingStep.Calculator, viewModel.steps.step)
            assertEquals("2420", viewModel.steps.currentInputs.kcal)
            assertEquals(person, users.storedUser.value)
            assertTrue(measurements.saved.isEmpty())

            send(viewModel, OnboardingAction.Save)
            assertEquals(
                person.copy(weightGoalPace = GoalPace.KG_0_25, goalKcal = 2420),
                users.storedUser.value,
            )
            assertEquals(listOf(mapOf(MeasurementType.WEIGHT to 92.0)), measurements.saved)
            assertEquals(listOf("training", "rest"), regimen.savedTargets.single().map { it.dayTypeId })
            assertEquals(refeed, regimen.storedTargets.value.last())
            assertEquals(
                BlocksUndo(TargetsUndo(listOf(training, rest), null), ProfileBefore(person, Units())),
                notices.pending.value?.undo,
            )
            assertEquals(listOf(CalculatorEvent.Close), events)
        }

    @Test
    fun `Back goes one step back, and out from the first step, storing nothing`() = runTest(dispatcher) {
        withPerson()
        val (viewModel, events) = open(fromProfile(CalculatorMode.Recalculate))
        send(viewModel, OnboardingAction.AboutYouNext, OnboardingAction.GoalContinue)

        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.Goal, viewModel.steps.step)
        send(viewModel, OnboardingAction.ShowWhy(true), OnboardingAction.Back)
        assertEquals(OnboardingStep.Goal, viewModel.steps.step)
        send(viewModel, OnboardingAction.Back)
        assertEquals(OnboardingStep.AboutYou, viewModel.steps.step)
        assertTrue(events.isEmpty())

        send(viewModel, OnboardingAction.Back)
        assertEquals(listOf(CalculatorEvent.Close), events)
        assertEquals(person, users.storedUser.value)
        assertTrue(regimen.savedTargets.isEmpty())
    }

    @Test
    fun `an own number stays the person's own`() = runTest(dispatcher) {
        withPerson(person.copy(goalKcal = 1800, goalKcalIsOwn = true))
        val (viewModel, _) = open(fromProfile(CalculatorMode.Recalculate))

        assertEquals("1800", viewModel.steps.goal.ownKcal)
        send(viewModel, OnboardingAction.AboutYouNext, OnboardingAction.GoalContinue)
        assertEquals("1800", viewModel.steps.currentInputs.kcal)
        send(viewModel, OnboardingAction.Save)
        assertEquals(1800, users.storedUser.value.goalKcal)
        assertTrue(users.storedUser.value.goalKcalIsOwn)
    }

    @Test
    fun `Goal and pace opens Your goal, and Save stores only the goal`() = runTest(dispatcher) {
        // 182.54 cm would be rounded if About you were saved too.
        withPerson(person.copy(height = 182.54))
        val (viewModel, events) = open(fromProfile(CalculatorMode.Goal))
        assertEquals(OnboardingStep.Goal, viewModel.steps.step)
        assertTrue(viewModel.steps.reopened?.endsAtGoal == true)

        send(viewModel, OnboardingAction.PickGoal(WeightGoal.MAINTAIN), OnboardingAction.GoalContinue)

        val saved = users.storedUser.value
        assertEquals(WeightGoal.MAINTAIN, saved.weightGoal)
        assertNull(saved.weightGoalPace)
        assertEquals(182.54, saved.height)
        assertTrue(regimen.savedTargets.isEmpty())
        assertEquals(SavedGoal(ProfileBefore(person.copy(height = 182.54), Units())), notices.goal.value)
        assertNull(notices.pending.value)
        assertEquals(listOf(CalculatorEvent.Close), events)
    }

    @Test
    fun `saving the same goal closes without an offer`() = runTest(dispatcher) {
        withPerson(person.copy(goalKcal = 2180))
        val (viewModel, events) = open(fromProfile(CalculatorMode.Goal))

        send(viewModel, OnboardingAction.GoalContinue)

        assertNull(notices.goal.value)
        assertEquals(listOf(CalculatorEvent.Close), events)
    }

    @Test
    fun `without a goal, Goal and pace asks About you first and saves both`() = runTest(dispatcher) {
        withPerson(User())
        val (viewModel, _) = open(fromProfile(CalculatorMode.Goal))
        assertEquals(OnboardingStep.AboutYou, viewModel.steps.step)
        assertNull(viewModel.steps.goal.goal)

        send(
            viewModel,
            OnboardingAction.AboutYou.Sex(Gender.FEMALE),
            OnboardingAction.AboutYou.Text(AboutYouField.Age, "30"),
            OnboardingAction.AboutYou.Text(AboutYouField.Height, "170"),
            OnboardingAction.AboutYou.Activity(ActivityLevel.SITTING),
            OnboardingAction.AboutYouNext,
            OnboardingAction.PickGoal(WeightGoal.MAINTAIN),
            OnboardingAction.GoalContinue,
        )

        with(users.storedUser.value) {
            assertEquals(Gender.FEMALE, gender)
            assertEquals(170.0, height)
            assertEquals(WeightGoal.MAINTAIN, weightGoal)
        }
        // The weight was already in Peak.
        assertTrue(measurements.saved.isEmpty())
        assertNull(notices.goal.value?.before?.user?.weightGoal)
    }

    @Test
    fun `with an answer missing, Goal and pace asks About you first`() = runTest(dispatcher) {
        withPerson(person.copy(height = null))
        val (viewModel, _) = open(fromProfile(CalculatorMode.Goal))

        assertEquals(OnboardingStep.AboutYou, viewModel.steps.step)
        assertEquals(WeightGoal.LOSE, viewModel.steps.goal.goal)
    }

    @Test
    fun `a height only Health Connect knows is shown on About you before the goal's numbers`() = runTest(dispatcher) {
        healthConnect.heightCm = { 183.0 }
        withPerson(person.copy(height = null))
        val (viewModel, _) = open(fromProfile(CalculatorMode.Goal))

        assertEquals(OnboardingStep.AboutYou, viewModel.steps.step)
        assertEquals("183", viewModel.steps.aboutYou.height)
        assertTrue(viewModel.steps.aboutYou.isHeightFromHealthConnect)
    }

    @Test
    fun `the step and the answers from Profile come back after Android stopped the app`() = runTest(dispatcher) {
        withPerson()
        val handle = fromProfile(CalculatorMode.Recalculate)
        val (first, _) = open(handle)
        send(
            first,
            OnboardingAction.AboutYou.Text(AboutYouField.Weight, "92"),
            OnboardingAction.AboutYouNext,
            OnboardingAction.GoalContinue,
            OnboardingAction.AdjustBlocks(Macro.Protein, 1),
        )
        val typed = first.steps

        val (viewModel, _) = open(handle)

        assertEquals(OnboardingStep.Calculator, viewModel.steps.step)
        assertEquals("92", viewModel.steps.aboutYou.weight)
        assertEquals(typed.inputs, viewModel.steps.inputs)
        // The same goal keeps the adjusted blocks.
        send(viewModel, OnboardingAction.Back, OnboardingAction.GoalContinue)
        assertEquals(typed.inputs, viewModel.steps.inputs)
    }

    @Test
    fun `a failed profile save can be tried again, and Undo still goes back to the first blocks`() =
        runTest(dispatcher) {
            withPerson()
            val (viewModel, events) = open(fromProfile(CalculatorMode.Recalculate))
            users.failWrites = true
            send(viewModel, OnboardingAction.AboutYouNext, OnboardingAction.GoalContinue, OnboardingAction.Save)
            assertTrue(viewModel.steps.saveFailed)
            assertNull(notices.pending.value)
            assertTrue(events.isEmpty())

            users.failWrites = false
            send(viewModel, OnboardingAction.AdjustBlocks(Macro.Fat, 1), OnboardingAction.Save)

            assertEquals(listOf(training, rest), notices.pending.value?.undo?.targets?.targets)
            assertEquals(listOf(CalculatorEvent.Close), events)
        }

    /** 2,000 kcal on each of the last 35 days while losing 0.5 kg a week, to 94.1 kg this week. */
    private fun withFourMeasuredWeeks() {
        withPerson()
        measurements.weights = measurements.weights.filter { it.date == today } +
            (1L..35L).map { weighIn(94.1f + (it - 1) / 7 * 0.5f, daysAgo = it) }
        nutrition.kcalByDay = (0L..35L).associate { today.minusDays(it) to 2000.0 }
    }

    @Test
    fun `from Profile, the goal's calories are measured from the food log and weigh-ins`() = runTest(dispatcher) {
        withFourMeasuredWeeks()
        val (viewModel, events) = open(fromProfile(CalculatorMode.Goal))

        // 80 % of 2,550 measured and 20 % of the formula's 2,727, minus 550.
        assertEquals(2040, viewModel.steps.goalResult?.targetKcal)
        assertEquals(28, viewModel.steps.goalEstimate?.measured?.days)
        assertEquals(person, users.storedUser.value)

        send(viewModel, OnboardingAction.GoalContinue)
        assertEquals(2040, users.storedUser.value.goalKcal)
        assertTrue(regimen.savedTargets.isEmpty())
        assertEquals(listOf(CalculatorEvent.Close), events)
    }

    @Test
    fun `an own number wins over the measured estimate`() = runTest(dispatcher) {
        withFourMeasuredWeeks()
        users.storedUser.value = person.copy(goalKcal = 1800, goalKcalIsOwn = true)
        val (viewModel, _) = open(fromProfile(CalculatorMode.Goal))

        assertEquals(1800, viewModel.steps.goalResult?.targetKcal)
        assertEquals(2040, viewModel.steps.goalEstimate?.targetKcal)
    }

    @Test
    fun `a food log that can't be read is an error, not the formula's number`() = runTest(dispatcher) {
        withFourMeasuredWeeks()
        nutrition.failReads = true
        val (viewModel, _) = open(fromProfile(CalculatorMode.Goal))
        assertTrue(viewModel.stateFlow.value.isError)

        nutrition.failReads = false
        viewModel.trySendAction(CalculatorAction.Retry)
        advanceUntilIdle()
        assertFalse(viewModel.stateFlow.value.isError)
        assertEquals(2040, viewModel.steps.goalResult?.targetKcal)
    }

    @Test
    fun `an unreachable Health Connect still opens with Peak's own weight`() = runTest(dispatcher) {
        withPerson()
        measurements.failSync = true
        val (viewModel, _) = open(fromProfile(CalculatorMode.Recalculate))

        assertFalse(viewModel.stateFlow.value.isError)
        assertEquals("94.1", viewModel.steps.aboutYou.weight)
    }
    //endregion
}
