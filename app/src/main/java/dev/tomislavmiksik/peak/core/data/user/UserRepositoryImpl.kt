package dev.tomislavmiksik.peak.core.data.user

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.dao.UserDao
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.EnergyProfile
import dev.tomislavmiksik.peak.core.domain.model.GoalChoice
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.ProfileDetails
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

/**
 * Weight and height units live on the user row (the existing `weightUnit` and `lengthUnit`
 * columns); the distance unit is a setting in DataStore, so units need no database update.
 */
class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
    private val preferences: PeakPreferencesDataSource,
) : UserRepository {
    override val user: Flow<User> = userDao.getUser().map { it ?: User() }

    override val units: Flow<Units> =
        combine(user, preferences.distanceUnitFlow) { user, distance ->
            Units(weight = user.weightUnit, length = user.lengthUnit, distance = distance)
        }.distinctUntilChanged()

    override suspend fun setWeightUnit(unit: WeightUnit) = userDao.update { it.copy(weightUnit = unit) }

    override suspend fun setLengthUnit(unit: LengthUnit) = userDao.update { it.copy(lengthUnit = unit) }

    override suspend fun setDistanceUnit(unit: DistanceUnit) = preferences.setDistanceUnit(unit)

    override suspend fun saveProfile(details: ProfileDetails) = userDao.update {
        it.copy(
            name = details.name?.trim()?.takeIf(String::isNotEmpty),
            height = details.heightCm,
            birthDate = details.birthYear?.let { year -> LocalDate.of(year, 1, 1) },
            gender = details.sex,
        )
    }

    override suspend fun saveEnergyProfile(profile: EnergyProfile) = userDao.update {
        it.copy(
            gender = profile.sex,
            birthDate = LocalDate.of(profile.birthYear, 1, 1),
            height = profile.heightCm,
            activityLevel = profile.activity,
            bodyFatPercent = profile.bodyFatPercent,
            weightGoal = profile.goal,
            weightGoalPace = profile.pace,
            goalKcal = profile.goalKcal,
            goalKcalIsOwn = profile.isOwnKcal,
        )
    }

    override suspend fun saveGoal(choice: GoalChoice) = userDao.update {
        it.copy(
            weightGoal = choice.goal,
            weightGoalPace = choice.pace,
            goalKcal = choice.kcal,
            goalKcalIsOwn = choice.isOwnKcal,
        )
    }

    override suspend fun setStepGoal(steps: Int) = userDao.update { it.copy(goalSteps = steps) }

    override suspend fun setCardioGoalMinutesWeekly(minutes: Int) =
        userDao.update { it.copy(goalCardioMinutesWeekly = minutes) }

    override suspend fun setGoalWeightKg(kg: Double) = userDao.update { it.copy(goalWeightKg = kg) }

    override suspend fun restore(user: User, units: Units) {
        userDao.upsert(user.copy(weightUnit = units.weight, lengthUnit = units.length))
        preferences.setDistanceUnit(units.distance)
    }
}
