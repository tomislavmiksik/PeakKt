package dev.tomislavmiksik.peak.core.data.user

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.dao.UserDao
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
}
