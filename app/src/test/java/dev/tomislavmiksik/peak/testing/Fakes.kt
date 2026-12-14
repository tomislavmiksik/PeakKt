package dev.tomislavmiksik.peak.testing

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import dev.tomislavmiksik.peak.core.data.local.entity.HealthSnapshot
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Health Connect whose answers each test sets; "steps" stands in for the steps permission. */
class FakeHealthConnectRepository : HealthConnectRepository {
    var available = true
    var status: suspend () -> HealthConnectStatus = { HealthConnectStatus.Connected }
    var snapshot: suspend () -> HealthSnapshot = { HealthSnapshot() }
    var sessions: suspend () -> List<ExerciseSession> = { emptyList() }
    var snapshotCalls = 0

    override suspend fun isAvailable() = available
    override suspend fun hasAllPermissions() = true
    override fun getRequiredPermissions() = setOf("steps")
    override suspend fun getStatus() = status()
    override fun isConnected(granted: Set<String>) = "steps" in granted
    override suspend fun getTodaySnapshot(): HealthSnapshot {
        snapshotCalls++
        return snapshot()
    }

    override suspend fun getStepsForDate(date: LocalDate) = 0L
    override suspend fun getStepsForDateRange(startDate: LocalDate, endDate: LocalDate) =
        emptyMap<LocalDate, Long>()

    override suspend fun getExerciseSessions(startDate: LocalDate, endDate: LocalDate) = sessions()
    override suspend fun getActiveCaloriesForDate(date: LocalDate) = 0L
    override suspend fun getActiveCaloriesForDateRange(startDate: LocalDate, endDate: LocalDate) =
        emptyMap<LocalDate, Long>()
}

class FakeMeasurementRepository : MeasurementRepository {
    var weights: List<Measurement> = emptyList()
    override suspend fun getMeasurementData(type: MeasurementType) =
        weights.filter { it.type == type }
}

/** Regimen kept in memory; set [failSaves] to make saving throw as a broken database would. */
class FakeRegimenRepository(sizes: BlockSizes = BlockSizes.DEFAULT) : RegimenRepository {
    private val storedSizes = MutableStateFlow(sizes)
    private val storedTargets = MutableStateFlow<List<DayTargets>>(emptyList())
    var failSaves = false

    override val blockSizes: Flow<BlockSizes> = storedSizes
    override val dayTargets: Flow<List<DayTargets>> = storedTargets

    override suspend fun save(blockSizes: BlockSizes, targets: List<DayTargets>) {
        if (failSaves) throw android.database.sqlite.SQLiteException("disk I/O error")
        storedSizes.value = blockSizes
        storedTargets.value = targets
    }
}

class FakeUserRepository : UserRepository {
    override val user: Flow<User> = flowOf(User())
}

/** A clock that only moves when a test sets [now]. */
class MutableClock(var now: Instant, private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = MutableClock(now, zone)
    override fun instant(): Instant = now
}

class InMemoryDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())
    override val data: Flow<Preferences> = state
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        transform(state.value).also { state.value = it }
}

/** Today's nutrition as a test sets it; no midnight timer, so runTest can finish. */
class FakeNutritionRepository : dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository {
    val day = MutableStateFlow<dev.tomislavmiksik.peak.core.domain.model.NutritionDay?>(null)
    override val today = day.filterNotNull()
    override suspend fun adjustButtons(
        date: LocalDate,
        macro: dev.tomislavmiksik.peak.core.domain.model.Macro,
        blocks: Double,
    ): dev.tomislavmiksik.peak.core.domain.model.ButtonUndo? = null

    override suspend fun undo(undo: dev.tomislavmiksik.peak.core.domain.model.ButtonUndo) = Unit
    override suspend fun setDayType(date: LocalDate, dayTypeId: String) = Unit
}
