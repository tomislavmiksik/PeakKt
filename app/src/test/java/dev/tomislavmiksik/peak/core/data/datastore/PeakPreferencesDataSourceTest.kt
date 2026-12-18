package dev.tomislavmiksik.peak.core.data.datastore

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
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

    @Test
    fun `tracking is Blocks until the person picks another`() = runTest {
        assertEquals(NutritionTracking.Blocks, preferences.trackingFlow.first())
    }

    @Test
    fun `the picked tracking is kept`() = runTest {
        preferences.setTracking(NutritionTracking.Macros)
        assertEquals(NutritionTracking.Macros, preferences.trackingFlow.first())

        preferences.setTracking(NutritionTracking.Blocks)
        assertEquals(NutritionTracking.Blocks, preferences.trackingFlow.first())
    }

    @Test
    fun `an unknown stored value reads as Blocks`() = runTest {
        dataStore.edit { it[stringPreferencesKey("nutrition_tracking")] = "Kilojoules" }
        assertEquals(NutritionTracking.Blocks, preferences.trackingFlow.first())
    }
}
