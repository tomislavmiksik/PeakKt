package dev.tomislavmiksik.peak.core.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PeakPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        private val DISTANCE_UNIT_KEY = stringPreferencesKey("distance_unit")
    }

    /** Kilometres until the person picks miles; an unknown stored value also reads as km. */
    val distanceUnitFlow: Flow<DistanceUnit> = dataStore.data.map { preferences ->
        DistanceUnit.entries.firstOrNull { it.name == preferences[DISTANCE_UNIT_KEY] } ?: DistanceUnit.KM
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        dataStore.edit { preferences ->
            preferences[DISTANCE_UNIT_KEY] = unit.name
        }
    }

    val onboardingCompletedFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETED_KEY] ?: false
    }

    suspend fun isOnboardingCompleted(): Boolean {
        return onboardingCompletedFlow.firstOrNull() ?: false
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED_KEY] = completed
        }
    }
}
