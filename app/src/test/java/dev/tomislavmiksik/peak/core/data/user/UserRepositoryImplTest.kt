package dev.tomislavmiksik.peak.core.data.user

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.EnergyProfile
import dev.tomislavmiksik.peak.core.domain.model.GoalChoice
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.ProfileDetails
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.testing.FakeUserDao
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UserRepositoryImplTest {

    private val dao = FakeUserDao()
    private val dataStore = InMemoryDataStore()

    /** A new repository over the same stored data, as after the app restarts. */
    private fun repository() = UserRepositoryImpl(dao, PeakPreferencesDataSource(dataStore))

    @Test
    fun `a new install uses kg, cm and km`() = runTest {
        assertEquals(Units(WeightUnit.KG, LengthUnit.CM, DistanceUnit.KM), repository().units.first())
    }

    @Test
    fun `each unit is chosen on its own and survives a restart`() = runTest {
        val repository = repository()

        repository.setWeightUnit(WeightUnit.LBS)
        assertEquals(Units(WeightUnit.LBS, LengthUnit.CM, DistanceUnit.KM), repository.units.first())

        repository.setDistanceUnit(DistanceUnit.MI)
        assertEquals(Units(WeightUnit.LBS, LengthUnit.CM, DistanceUnit.MI), repository.units.first())

        repository.setLengthUnit(LengthUnit.IN)
        assertEquals(Units(WeightUnit.LBS, LengthUnit.IN, DistanceUnit.MI), repository.units.first())
        repository.setLengthUnit(LengthUnit.CM)
        assertEquals(Units(WeightUnit.LBS, LengthUnit.CM, DistanceUnit.MI), repository.units.first())

        assertEquals(Units(WeightUnit.LBS, LengthUnit.CM, DistanceUnit.MI), repository().units.first())
    }

    @Test
    fun `changing a unit keeps the rest of the saved user`() = runTest {
        val saved = User(name = "Ana", goalSteps = 8_000, height = 186.0)
        dao.stored.value = saved

        repository().setWeightUnit(WeightUnit.LBS)

        assertEquals(saved.copy(weightUnit = WeightUnit.LBS), dao.stored.value)
    }

    @Test
    fun `saving the profile keeps goals and units, and stores the birth year as 1 January`() = runTest {
        dao.stored.value = User(goalSteps = 12_000, weightUnit = WeightUnit.LBS)

        repository().saveProfile(ProfileDetails(" Ana ", 167.64, 1990, Gender.FEMALE))

        val user = repository().user.first()
        assertEquals("Ana", user.name)
        assertEquals(167.64, user.height!!, 0.0)
        assertEquals(LocalDate.of(1990, 1, 1), user.birthDate)
        assertEquals(Gender.FEMALE, user.gender)
        assertEquals(12_000, user.goalSteps)
        assertEquals(WeightUnit.LBS, user.weightUnit)
    }

    @Test
    fun `an empty name and missing fields are cleared`() = runTest {
        dao.stored.value = User(name = "Ana", height = 168.0)

        repository().saveProfile(ProfileDetails("  ", null, null, null))

        val user = repository().user.first()
        assertEquals(null, user.name)
        assertEquals(null, user.height)
    }

    @Test
    fun `goals are saved and the cardio goal starts at 120 minutes`() = runTest {
        val repository = repository()
        assertEquals(120, repository.user.first().goalCardioMinutesWeekly)
        assertEquals(null, repository.user.first().goalWeightKg)

        repository.setStepGoal(10_500)
        repository.setCardioGoalMinutesWeekly(130)
        repository.setGoalWeightKg(68.0388555)

        val user = repository().user.first()
        assertEquals(10_500, user.goalSteps)
        assertEquals(130, user.goalCardioMinutesWeekly)
        assertEquals(68.0388555, user.goalWeightKg!!, 0.0)
    }

    @Test
    fun `restore puts back the user and all three units`() = runTest {
        val before = User(name = "Ana", goalSteps = 10_000)
        dao.stored.value = before
        val repository = repository()
        repository.setStepGoal(10_500)
        repository.setWeightUnit(WeightUnit.LBS)
        repository.setDistanceUnit(DistanceUnit.MI)

        repository.restore(before, Units())

        assertEquals(before, repository().user.first())
        assertEquals(Units(), repository().units.first())
    }

    @Test
    fun `the energy profile keeps the name, goals and units, and stores the goal and its kcal`() = runTest {
        dao.stored.value = User(name = "Ana", goalSteps = 12_000, weightUnit = WeightUnit.LBS)

        repository().saveEnergyProfile(
            EnergyProfile(
                sex = Gender.MALE,
                birthYear = 2001,
                heightCm = 186.0,
                activity = ActivityLevel.ON_FEET,
                bodyFatPercent = 21.8,
                goal = WeightGoal.LOSE,
                pace = GoalPace.KG_0_5,
                goalKcal = 2180,
            )
        )

        val user = repository().user.first()
        assertEquals("Ana", user.name)
        assertEquals(12_000, user.goalSteps)
        assertEquals(WeightUnit.LBS, user.weightUnit)
        assertEquals(Gender.MALE, user.gender)
        assertEquals(LocalDate.of(2001, 1, 1), user.birthDate)
        assertEquals(186.0, user.height!!, 0.0)
        assertEquals(ActivityLevel.ON_FEET, user.activityLevel)
        assertEquals(21.8, user.bodyFatPercent!!, 0.0)
        assertEquals(WeightGoal.LOSE, user.weightGoal)
        assertEquals(GoalPace.KG_0_5, user.weightGoalPace)
        assertEquals(2180, user.goalKcal)
    }

    @Test
    fun `the goal alone keeps About you's answers`() = runTest {
        val before = User(name = "Ana", height = 182.54, bodyFatPercent = 21.8, weightGoal = WeightGoal.LOSE)
        dao.stored.value = before

        repository().saveGoal(GoalChoice(WeightGoal.MAINTAIN, pace = null, kcal = 2700, isOwnKcal = true))

        assertEquals(
            before.copy(weightGoal = WeightGoal.MAINTAIN, goalKcal = 2700, goalKcalIsOwn = true),
            repository().user.first(),
        )
    }
}
