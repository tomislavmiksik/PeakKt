package dev.tomislavmiksik.peak.testing

import dev.tomislavmiksik.peak.core.data.local.dao.MeasurementDao
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

/** The measurement table in memory, behaving like Room for what the repository uses. */
class FakeMeasurementDao : MeasurementDao {
    val rows = MutableStateFlow<List<Measurement>>(emptyList())
    private var nextId = 1L

    private val newestFirst get() = rows.value.sortedByDescending { it.timestamp }

    override fun getByType(type: MeasurementType): Flow<List<Measurement>> =
        rows.map { all -> all.filter { it.type == type }.sortedByDescending { it.timestamp } }

    override suspend fun getByTypeSync(type: MeasurementType) = newestFirst.filter { it.type == type }
    override fun getLatest(type: MeasurementType): Flow<Measurement?> = getByType(type).map { it.firstOrNull() }
    override suspend fun getLatestSync(type: MeasurementType) = getByTypeSync(type).firstOrNull()
    override fun getFirst(type: MeasurementType): Flow<Measurement?> = getByType(type).map { it.lastOrNull() }
    override suspend fun getFirstSync(type: MeasurementType) = getByTypeSync(type).lastOrNull()
    override fun getByDate(date: LocalDate): Flow<List<Measurement>> =
        rows.map { all -> all.filter { it.date == date } }
    override suspend fun getByDateAndType(date: LocalDate, type: MeasurementType) =
        rows.value.firstOrNull { it.date == date && it.type == type }

    override suspend fun getByHealthConnectId(hcId: String) = rows.value.firstOrNull { it.healthConnectId == hcId }
    override suspend fun updateHealthConnectId(id: Long, hcId: String) {
        check(rows.value.none { it.healthConnectId == hcId && it.id != id }) { "UNIQUE constraint failed" }
        rows.value = rows.value.map { if (it.id == id) it.copy(healthConnectId = hcId) else it }
    }

    override fun observeAll(): Flow<List<Measurement>> = rows.map { all -> all.sortedByDescending { it.timestamp } }
    override suspend fun getOwn(date: LocalDate, type: MeasurementType) =
        rows.value.firstOrNull { it.date == date && it.type == type && it.sourceApp == null }

    override suspend fun getLinkedSince(type: MeasurementType, since: Instant) =
        rows.value.filter { it.type == type && it.healthConnectId != null && !it.timestamp.isBefore(since) }

    override suspend fun getUnlinked(types: List<MeasurementType>) =
        rows.value.filter { it.sourceApp == null && it.healthConnectId == null && it.type in types }

    override suspend fun getBetween(from: LocalDate, to: LocalDate) = rows.value.filter { it.date in from..to }

    override suspend fun deleteByIds(ids: List<Long>) {
        rows.value = rows.value.filterNot { it.id in ids }
    }

    override suspend fun getAllSync() = newestFirst

    override suspend fun insert(measurement: Measurement): Long {
        val hcId = measurement.healthConnectId
        check(hcId == null || rows.value.none { it.healthConnectId == hcId }) { "UNIQUE constraint failed" }
        val id = measurement.id.takeIf { it != 0L } ?: nextId++
        rows.value = rows.value + measurement.copy(id = id)
        return id
    }

    override suspend fun update(measurement: Measurement) {
        rows.value = rows.value.map { if (it.id == measurement.id) measurement else it }
    }

    override suspend fun delete(measurement: Measurement) {
        rows.value = rows.value.filterNot { it.id == measurement.id }
    }
}
