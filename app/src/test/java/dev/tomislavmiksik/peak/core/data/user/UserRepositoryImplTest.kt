package dev.tomislavmiksik.peak.core.data.user

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.testing.FakeUserDao
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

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
}
