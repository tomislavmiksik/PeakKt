package dev.tomislavmiksik.peak.core.data.datastore

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PeakPreferencesDataSourceTest {

    private val dataStore = InMemoryDataStore()
    private val preferences = PeakPreferencesDataSource(dataStore)

    @Test
    fun `distance is in km until miles are picked`() = runTest {
        assertEquals(DistanceUnit.KM, preferences.distanceUnitFlow.first())

        preferences.setDistanceUnit(DistanceUnit.MI)
        assertEquals(DistanceUnit.MI, preferences.distanceUnitFlow.first())
        assertEquals(DistanceUnit.MI, PeakPreferencesDataSource(dataStore).distanceUnitFlow.first())

        preferences.setDistanceUnit(DistanceUnit.KM)
        assertEquals(DistanceUnit.KM, preferences.distanceUnitFlow.first())
    }

    @Test
    fun `an unknown stored distance unit reads as km`() = runTest {
        dataStore.edit { it[stringPreferencesKey("distance_unit")] = "FURLONG" }
        assertEquals(DistanceUnit.KM, preferences.distanceUnitFlow.first())
    }
}
