package dev.tomislavmiksik.peak.core.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject

class PeakPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    companion object {
        private val ONBOARDING_COMPLETED_KEY = booleanPreferencesKey("onboarding_completed")
        private val DISTANCE_UNIT_KEY = stringPreferencesKey("distance_unit")
        private val NUTRITION_TRACKING_KEY = stringPreferencesKey("nutrition_tracking")
        // Renamed so installs that marked the history read without the history permission read it once more.
        private val LAST_EXPORT_DATE_KEY = stringPreferencesKey("last_export_date")
        private val BODY_HISTORY_SYNCED_KEY = booleanPreferencesKey("body_history_synced_with_history")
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

    /**
     * Blocks until the person picks Calories and macros (TOM-137). A missing or unknown value, or
     * a failed read, shows Blocks: it's how Peak displays nutrition, not data that can be lost.
     */
    val trackingFlow: Flow<NutritionTracking> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { preferences ->
            NutritionTracking.entries.firstOrNull { it.name == preferences[NUTRITION_TRACKING_KEY] }
                ?: NutritionTracking.Blocks
        }

    suspend fun setTracking(tracking: NutritionTracking) {
        dataStore.edit { preferences ->
            preferences[NUTRITION_TRACKING_KEY] = tracking.name
        }
    }

    /**
     * True once weight and body fat were read from Health Connect with all of their history
     * (TOM-104); later syncs read the last 30 days.
     */
    suspend fun isBodyHistorySynced(): Boolean =
        dataStore.data.firstOrNull()?.get(BODY_HISTORY_SYNCED_KEY) ?: false

    suspend fun setBodyHistorySynced(synced: Boolean) {
        dataStore.edit { preferences ->
            preferences[BODY_HISTORY_SYNCED_KEY] = synced
        }
    }

    /** The day of the latest CSV export (TOM-151), or null before the first; unreadable reads as null. */
    val lastExportDateFlow: Flow<LocalDate?> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { preferences ->
            preferences[LAST_EXPORT_DATE_KEY]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        }

    suspend fun setLastExportDate(date: LocalDate) {
        dataStore.edit { preferences ->
            preferences[LAST_EXPORT_DATE_KEY] = date.toString()
        }
    }
}
