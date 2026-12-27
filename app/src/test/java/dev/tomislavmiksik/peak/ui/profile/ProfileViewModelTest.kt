package dev.tomislavmiksik.peak.ui.profile

import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.AppVersion
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import kotlinx.coroutines.flow.first
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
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

/** Profile's ViewModel over in-memory user settings (change 0010). */
@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val users = FakeUserRepository()
    private val measurements = FakeMeasurementRepository()
    private val healthConnect = FakeHealthConnectRepository()
    private val clock = MutableClock(Instant.parse("2026-12-18T10:00:00Z"))
    private val version = AppVersion("1.0.0", 1)
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.loaded(): ProfileViewModel =
        ProfileViewModel(users, measurements, healthConnect, preferences, clock, version).also {
            it.trySendAction(ProfileAction.Resumed)
            advanceUntilIdle()
        }

    private fun TestScope.events(viewModel: ProfileViewModel): List<ProfileEvent> {
        val events = mutableListOf<ProfileEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        return events
    }

    private fun TestScope.act(viewModel: ProfileViewModel, vararg actions: ProfileAction) {
        actions.forEach(viewModel::trySendAction)
        advanceUntilIdle()
    }

    private val ProfileViewModel.state get() = stateFlow.value
    private val ProfileViewModel.profileEditor get() = state.editor as ProfileEditor.Profile
    private val ProfileViewModel.goalEditor get() = state.editor as ProfileEditor.Goal

    @Test
    fun `Tracking shows Blocks, Cancel keeps it, and OK saves Calories and macros`() = runTest(dispatcher) {
        val viewModel = loaded()
        assertEquals(NutritionTracking.Blocks, viewModel.state.tracking)

        act(viewModel, ProfileAction.TrackingClick)
        assertEquals(ProfileEditor.Tracking, viewModel.state.editor)
        act(viewModel, ProfileAction.TrackingDismiss)
        assertNull(viewModel.state.editor)
        assertEquals(NutritionTracking.Blocks, preferences.trackingFlow.first())

        act(viewModel, ProfileAction.TrackingClick, ProfileAction.TrackingPicked(NutritionTracking.Macros))
        assertNull(viewModel.state.editor)
        assertEquals(NutritionTracking.Macros, viewModel.state.tracking)
        assertEquals(NutritionTracking.Macros, preferences.trackingFlow.first())
    }

    @Test
    fun `a new install shows the default goals, units, version and Health Connect`() = runTest(dispatcher) {
        val state = loaded().state

        assertFalse(state.isLoading)
        assertEquals(10_000, state.user?.goalSteps)
        assertEquals(120, state.user?.goalCardioMinutesWeekly)
        assertNull(state.user?.goalWeightKg)
        assertEquals(Units(), state.units)
        assertEquals(HealthConnectStatus.Connected, state.healthConnect)
        assertEquals(version, state.version)
        assertNull(state.latestWeightKg)
    }

    @Test
    fun `the header's weight is the latest weigh-in`() = runTest(dispatcher) {
        measurements.weights = listOf(
            weighIn(94.1f, "2026-12-17T07:00:00Z"),
            weighIn(95.0f, "2026-12-10T07:00:00Z"),
        )

        assertEquals(94.1, loaded().state.latestWeightKg!!, 1e-4)
    }

    @Test
    fun `saving the profile stores it and offers Undo`() = runTest(dispatcher) {
        val viewModel = loaded()
        val events = events(viewModel)

        act(
            viewModel,
            ProfileAction.EditProfileClick,
            ProfileAction.Edit.NameChanged("Ana"),
            ProfileAction.Edit.HeightCmChanged("168"),
            ProfileAction.Edit.BirthYearChanged("1990"),
            ProfileAction.Edit.SexChanged(Gender.FEMALE),
            ProfileAction.Edit.Save,
        )

        val user = users.storedUser.value
        assertEquals("Ana", user.name)
        assertEquals(168.0, user.height!!, 0.0)
        assertEquals(LocalDate.of(1990, 1, 1), user.birthDate)
        assertEquals(Gender.FEMALE, user.gender)
        assertNull(viewModel.state.editor)
        assertEquals(listOf(ProfileEvent.ShowSaved), events)
    }

    @Test
    fun `Other is saved and shows when the sheet opens again`() = runTest(dispatcher) {
        users.storedUser.value = User(height = 168.0, birthDate = LocalDate.of(1990, 1, 1), gender = Gender.MALE)
        val viewModel = loaded()

        act(
            viewModel,
            ProfileAction.EditProfileClick,
            ProfileAction.Edit.SexChanged(Gender.OTHER),
            ProfileAction.Edit.Save,
        )
        act(viewModel, ProfileAction.EditProfileClick)

        assertEquals(Gender.OTHER, users.storedUser.value.gender)
        assertEquals(Gender.OTHER, viewModel.profileEditor.sex)
    }

    @Test
    fun `cancel leaves the profile as it was`() = runTest(dispatcher) {
        users.storedUser.value = User(name = "Ana")
        val viewModel = loaded()

        act(viewModel, ProfileAction.EditProfileClick, ProfileAction.Edit.NameChanged("Eva"), ProfileAction.Edit.Cancel)

        assertEquals("Ana", users.storedUser.value.name)
        assertNull(viewModel.state.editor)
    }

    @Test
    fun `the profile is changed only while it differs from what the sheet opened with`() = runTest(dispatcher) {
        users.storedUser.value = User(name = "Ana", height = 182.5)
        val viewModel = loaded()
        act(viewModel, ProfileAction.EditProfileClick)
        assertFalse("the rounded height is Peak's own", viewModel.profileEditor.isChanged)

        act(viewModel, ProfileAction.Edit.NameChanged("Eva"))
        assertTrue(viewModel.profileEditor.isChanged)
        act(viewModel, ProfileAction.Edit.NameChanged("Ana"))
        assertFalse(viewModel.profileEditor.isChanged)
        act(viewModel, ProfileAction.Edit.SexChanged(Gender.OTHER))
        assertTrue(viewModel.profileEditor.isChanged)
    }

    @Test
    fun `a goal is changed only away from its start, and the step average doesn't count`() = runTest(dispatcher) {
        val viewModel = loaded()
        val goal = { viewModel.state.editor as ProfileEditor.Goal }
        act(viewModel, ProfileAction.GoalClick(GoalKind.Steps), ProfileAction.Internal.StepAverageLoaded(9_420))
        assertFalse(goal().isChanged)
        act(viewModel, ProfileAction.Edit.GoalAdjust(+1))
        assertTrue(goal().isChanged)
        act(viewModel, ProfileAction.Edit.GoalAdjust(-1))
        assertFalse(goal().isChanged)
    }

    @Test
    fun `a height typed in feet and inches is stored in cm, unrounded`() = runTest(dispatcher) {
        users.storedUnits.value = Units(length = LengthUnit.IN)
        val viewModel = loaded()

        act(
            viewModel,
            ProfileAction.EditProfileClick,
            ProfileAction.Edit.FeetChanged("5"),
            ProfileAction.Edit.InchesChanged("6"),
            ProfileAction.Edit.Save,
        )

        assertEquals(167.64, users.storedUser.value.height!!, 1e-9)
    }

    @Test
    fun `an untouched height keeps its stored value`() = runTest(dispatcher) {
        users.storedUser.value = User(height = 182.5)
        val viewModel = loaded()

        act(viewModel, ProfileAction.EditProfileClick)
        assertEquals("183", viewModel.profileEditor.heightCm)
        act(viewModel, ProfileAction.Edit.NameChanged("Ana"), ProfileAction.Edit.Save)

        assertEquals(182.5, users.storedUser.value.height!!, 0.0)
    }

    @Test
    fun `without a height, Edit profile takes Health Connect's and Save keeps it exact`() = runTest(dispatcher) {
        healthConnect.heightCm = { 182.54 }
        val viewModel = loaded()

        act(viewModel, ProfileAction.EditProfileClick)
        assertEquals("183", viewModel.profileEditor.heightCm)
        assertTrue(viewModel.profileEditor.isHeightFromHealthConnect)
        // Nothing to discard yet.
        assertFalse(viewModel.profileEditor.isChanged)
        act(viewModel, ProfileAction.Edit.Save)
        assertEquals(182.54, users.storedUser.value.height!!, 0.0)

        // Saved, it is Peak's: a newer record doesn't replace it, or mark it.
        healthConnect.heightCm = { 190.0 }
        act(viewModel, ProfileAction.Resumed, ProfileAction.EditProfileClick)
        assertEquals("183", viewModel.profileEditor.heightCm)
        assertFalse(viewModel.profileEditor.isHeightFromHealthConnect)
    }

    @Test
    fun `Health Connect's height shows in feet and inches, and a typed one replaces it`() = runTest(dispatcher) {
        users.storedUser.value = User(lengthUnit = LengthUnit.IN)
        users.storedUnits.value = Units(length = LengthUnit.IN)
        healthConnect.heightCm = { 183.0 }
        val viewModel = loaded()

        act(viewModel, ProfileAction.EditProfileClick)
        assertEquals("6" to "0", viewModel.profileEditor.run { feet to inches })
        assertTrue(viewModel.profileEditor.isHeightFromHealthConnect)

        act(viewModel, ProfileAction.Edit.InchesChanged("1"))
        assertFalse(viewModel.profileEditor.isHeightFromHealthConnect)
        assertTrue(viewModel.profileEditor.isChanged)
        act(viewModel, ProfileAction.Edit.Save)
        assertEquals(185.42, users.storedUser.value.height!!, 1e-9)
    }

    @Test
    fun `a height out of range, a slow read after typing and no height leave the field alone`() = runTest(dispatcher) {
        val viewModel = loaded()
        listOf<Double?>(260.0, 40.0, null).forEach { cm ->
            healthConnect.heightCm = { cm }
            act(viewModel, ProfileAction.EditProfileClick)
            assertEquals("", viewModel.profileEditor.heightCm)
            assertFalse(viewModel.profileEditor.isHeightFromHealthConnect)
            act(viewModel, ProfileAction.Edit.Cancel)
        }

        healthConnect.heightCm = {
            delay(1_000)
            183.0
        }
        act(viewModel, ProfileAction.EditProfileClick, ProfileAction.Edit.HeightCmChanged("186"))
        assertEquals("186", viewModel.profileEditor.heightCm)
        act(viewModel, ProfileAction.Edit.Save)
        assertEquals(186.0, users.storedUser.value.height!!, 0.0)
    }

    @Test
    fun `clearing Health Connect's height saves none`() = runTest(dispatcher) {
        healthConnect.heightCm = { 183.0 }
        val viewModel = loaded()

        act(viewModel, ProfileAction.EditProfileClick)
        act(viewModel, ProfileAction.Edit.HeightCmChanged(""), ProfileAction.Edit.Save)

        assertNull(users.storedUser.value.height)
    }

    @Test
    fun `invalid values block Save and show their errors`() = runTest(dispatcher) {
        val viewModel = loaded()

        act(viewModel, ProfileAction.EditProfileClick, ProfileAction.Edit.HeightCmChanged("30"))
        assertEquals(HeightError.CmRange, viewModel.profileEditor.heightError)
        assertFalse(viewModel.profileEditor.canSave)

        act(viewModel, ProfileAction.Edit.HeightCmChanged("168"), ProfileAction.Edit.BirthYearChanged("1900"))
        assertNull(viewModel.profileEditor.heightError)
        assertTrue(viewModel.profileEditor.birthYearError)
        assertFalse(viewModel.profileEditor.canSave)

        act(viewModel, ProfileAction.Edit.BirthYearChanged("1990"))
        assertFalse(viewModel.profileEditor.birthYearError)
        assertTrue(viewModel.profileEditor.canSave)
    }

    @Test
    fun `twelve inches is refused`() = runTest(dispatcher) {
        users.storedUnits.value = Units(length = LengthUnit.IN)
        val viewModel = loaded()

        act(
            viewModel,
            ProfileAction.EditProfileClick,
            ProfileAction.Edit.FeetChanged("5"),
            ProfileAction.Edit.InchesChanged("12"),
            ProfileAction.Edit.Save,
        )

        assertEquals(HeightError.Inches, viewModel.profileEditor.heightError)
        assertNull(users.storedUser.value.height)
    }

    @Test
    fun `step and cardio goals step by 500 and 10`() = runTest(dispatcher) {
        val viewModel = loaded()

        act(
            viewModel,
            ProfileAction.GoalClick(GoalKind.Steps),
            ProfileAction.Edit.GoalAdjust(+1),
            ProfileAction.Edit.Save,
            ProfileAction.GoalClick(GoalKind.Cardio),
            ProfileAction.Edit.GoalAdjust(+1),
            ProfileAction.Edit.Save,
        )

        assertEquals(10_500, users.storedUser.value.goalSteps)
        assertEquals(130, users.storedUser.value.goalCardioMinutesWeekly)
    }

    @Test
    fun `a step preset sets the goal`() = runTest(dispatcher) {
        val viewModel = loaded()

        act(
            viewModel,
            ProfileAction.GoalClick(GoalKind.Steps),
            ProfileAction.Edit.GoalPreset(8_000),
            ProfileAction.Edit.Save,
        )

        assertEquals(8_000, users.storedUser.value.goalSteps)
    }

    @Test
    fun `a goal weight in lb starts at 70 kg on the 1 lb step and is stored in kg`() = runTest(dispatcher) {
        users.storedUnits.value = Units(weight = WeightUnit.LBS)
        val viewModel = loaded()

        act(viewModel, ProfileAction.GoalClick(GoalKind.GoalWeight))
        assertEquals(154.0, viewModel.goalEditor.value, 0.0)

        act(viewModel, *Array(4) { ProfileAction.Edit.GoalAdjust(-1) }, ProfileAction.Edit.Save)

        assertEquals(68.0388555, users.storedUser.value.goalWeightKg!!, 1e-6)
    }

    @Test
    fun `an unset goal weight starts at the latest weigh-in`() = runTest(dispatcher) {
        measurements.weights = listOf(weighIn(94.1f, "2026-12-17T07:00:00Z"))
        val viewModel = loaded()

        act(viewModel, ProfileAction.GoalClick(GoalKind.GoalWeight))

        assertEquals(94.0, viewModel.goalEditor.value, 0.0)
    }

    @Test
    fun `an untouched goal weight keeps its stored value`() = runTest(dispatcher) {
        users.storedUser.value = User(goalWeightKg = 90.0)
        users.storedUnits.value = Units(weight = WeightUnit.LBS)
        val viewModel = loaded()

        act(viewModel, ProfileAction.GoalClick(GoalKind.GoalWeight), ProfileAction.Edit.Save)

        assertEquals(90.0, users.storedUser.value.goalWeightKg!!, 0.0)
    }

    @Test
    fun `the steps sheet shows the last 4 weeks' average when Health Connect has steps`() = runTest(dispatcher) {
        val today = LocalDate.of(2026, 12, 18)
        healthConnect.stepsByDate = (1..28).associate { today.minusDays(it.toLong()) to 9_420L }
        val viewModel = loaded()

        act(viewModel, ProfileAction.GoalClick(GoalKind.Steps))

        assertEquals(9_420L, viewModel.goalEditor.stepAverage)
    }

    @Test
    fun `the units dialog saves the three units on OK only`() = runTest(dispatcher) {
        val viewModel = loaded()

        act(
            viewModel,
            ProfileAction.UnitsClick,
            ProfileAction.Edit.WeightUnitChanged(WeightUnit.LBS),
            ProfileAction.Edit.Save,
        )
        assertEquals(Units(weight = WeightUnit.LBS), users.storedUnits.value)

        act(
            viewModel,
            ProfileAction.UnitsClick,
            ProfileAction.Edit.DistanceUnitChanged(DistanceUnit.MI),
            ProfileAction.Edit.Cancel,
        )
        assertEquals(Units(weight = WeightUnit.LBS), users.storedUnits.value)
    }

    @Test
    fun `Undo puts back the values from before the save`() = runTest(dispatcher) {
        val viewModel = loaded()

        act(
            viewModel,
            ProfileAction.GoalClick(GoalKind.Steps),
            ProfileAction.Edit.GoalAdjust(+1),
            ProfileAction.Edit.Save,
        )
        assertEquals(10_500, users.storedUser.value.goalSteps)

        act(viewModel, ProfileAction.Undo)

        assertEquals(10_000, users.storedUser.value.goalSteps)
    }

    @Test
    fun `a failed save says so and offers no Undo`() = runTest(dispatcher) {
        val viewModel = loaded()
        val events = events(viewModel)
        users.failWrites = true

        act(
            viewModel,
            ProfileAction.GoalClick(GoalKind.Steps),
            ProfileAction.Edit.GoalAdjust(+1),
            ProfileAction.Edit.Save,
        )

        assertEquals(listOf(ProfileEvent.ShowWriteFailed), events)
    }

    @Test
    fun `not connected, Connect asks for the permissions and the result is checked again`() = runTest(dispatcher) {
        var status = HealthConnectStatus.NoPermission
        healthConnect.status = { status }
        val viewModel = loaded()
        val events = events(viewModel)
        assertEquals(HealthConnectStatus.NoPermission, viewModel.state.healthConnect)

        act(viewModel, ProfileAction.ConnectClick)
        assertEquals(listOf(ProfileEvent.LaunchPermissionRequest(setOf("steps"))), events)

        status = HealthConnectStatus.Connected
        act(viewModel, ProfileAction.PermissionsResult(setOf("steps")))
        assertEquals(HealthConnectStatus.Connected, viewModel.state.healthConnect)
    }

    @Test
    fun `Send feedback opens the email app, and says so when there is none`() = runTest(dispatcher) {
        val viewModel = loaded()
        val events = events(viewModel)

        act(viewModel, ProfileAction.FeedbackClick, ProfileAction.FeedbackAppMissing)

        assertEquals(listOf(ProfileEvent.ComposeFeedback(version), ProfileEvent.ShowNoEmailApp), events)
    }

    private fun weighIn(kg: Float, at: String) = Instant.parse(at).let {
        Measurement(date = LocalDate.of(2026, 12, 1), timestamp = it, type = MeasurementType.WEIGHT, value = kg)
    }
}
