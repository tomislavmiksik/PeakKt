package dev.tomislavmiksik.peak.core.data.measurement

import android.util.Log
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.local.Transactor
import dev.tomislavmiksik.peak.core.data.local.dao.MeasurementDao
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.di.IoDispatcher
import dev.tomislavmiksik.peak.core.domain.model.BODY_LENGTH_TYPES
import dev.tomislavmiksik.peak.core.domain.model.BodyAccess
import dev.tomislavmiksik.peak.core.domain.model.HEALTH_CONNECT_TYPES
import dev.tomislavmiksik.peak.core.domain.model.HealthBodyRecord
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.core.domain.model.HevyImportPlan
import dev.tomislavmiksik.peak.core.domain.model.HevyImportResult
import dev.tomislavmiksik.peak.core.domain.model.ImportAction
import dev.tomislavmiksik.peak.core.domain.model.MeasurementSaveResult
import dev.tomislavmiksik.peak.core.domain.model.MeasurementUndo
import dev.tomislavmiksik.peak.core.domain.model.MeasurementValues
import dev.tomislavmiksik.peak.core.domain.model.peakClientRecordId
import dev.tomislavmiksik.peak.core.domain.repository.HealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

/**
 * Peak's measurements and its copies of Health Connect's weight and body fat (TOM-104).
 *
 * - Peak's own entries have `sourceApp` null, one per type and day. Weight and body fat are
 *   written to Health Connect as `peak-<type>-<date>`, so a second save that day replaces the
 *   record, and reading it back (after a reinstall) matches the entry instead of adding one.
 * - Other apps' records are copied with their Health Connect ID and package, and follow
 *   Health Connect: changed or deleted there, changed or deleted here at the next sync.
 * - Saves, Undo and syncs run one at a time, whether a screen or the background job starts them.
 */
@Singleton
class MeasurementRepositoryImpl @Inject constructor(
    private val measurementDao: MeasurementDao,
    private val healthConnect: HealthConnectRepository,
    private val preferences: PeakPreferencesDataSource,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val transactor: Transactor,
) : MeasurementRepository {

    private val mutex = Mutex()

    override val measurements: Flow<List<Measurement>> = measurementDao.observeAll()

    override suspend fun getMeasurementData(type: MeasurementType): List<Measurement> =
        measurementDao.getByTypeSync(type)

    //region Save and Undo
    override suspend fun saveToday(values: MeasurementValues): MeasurementSaveResult =
        saveOn(LocalDate.now(clock), values)

    override suspend fun saveOn(date: LocalDate, values: MeasurementValues): MeasurementSaveResult =
        withContext(ioDispatcher) {
            mutex.withLock {
                val clockNow = clock.instant().atZone(clock.zone)
                require(date <= clockNow.toLocalDate()) { "Can't save measurements for a future day" }
                val now = if (date == clockNow.toLocalDate()) {
                    clockNow.toInstant()
                } else {
                    date.atTime(clockNow.toLocalTime()).atZone(clock.zone).toInstant()
                }
                val previous = values.mapValues { (type, value) ->
                    val old = measurementDao.getOwn(date, type)
                    if (old == null) {
                        measurementDao.insert(
                            Measurement(
                                date = date,
                                timestamp = now,
                                type = type,
                                value = value.toFloat(),
                                createdAt = clockNow.toInstant(),
                            ),
                        )
                    } else {
                        // Unlinked until Health Connect has the new value, so a failed write is
                        // retried by the next sync instead of undone by Health Connect's old copy.
                        measurementDao.update(
                            old.copy(timestamp = now, value = value.toFloat(), healthConnectId = null),
                        )
                    }
                    old
                }
                val written = writeToHealthConnect(date, values.keys.filter { it in HEALTH_CONNECT_TYPES })
                MeasurementSaveResult(MeasurementUndo(date, previous), written)
            }
        }

    override suspend fun deleteLength(date: LocalDate, type: MeasurementType): MeasurementUndo =
        withContext(ioDispatcher) {
            require(type in BODY_LENGTH_TYPES) { "$type may be in Health Connect too" }
            mutex.withLock {
                val old = measurementDao.getOwn(date, type)
                old?.let { measurementDao.delete(it) }
                MeasurementUndo(date, mapOf(type to old))
            }
        }

    override suspend fun undo(undo: MeasurementUndo) = withContext(ioDispatcher) {
        mutex.withLock {
            val removed = mutableListOf<MeasurementType>()
            undo.previous.forEach { (type, old) ->
                val current = measurementDao.getOwn(undo.date, type)
                when {
                    old != null && current == null -> measurementDao.insert(old.copy(healthConnectId = null))
                    old != null -> measurementDao.update(old.copy(healthConnectId = null))
                    current != null -> {
                        measurementDao.delete(current)
                        if (current.healthConnectId != null) removed += type
                    }
                }
            }
            val restored = undo.previous.filter { (type, old) -> old != null && type in HEALTH_CONNECT_TYPES }.keys
            val access = accessOrNone()
            removed.filter { it in access.write }.forEach { type ->
                bestEffort("Undo in Health Connect") {
                    healthConnect.deleteBodyRecord(type, peakClientRecordId(type, undo.date))
                }
            }
            writeToHealthConnect(undo.date, restored.toList(), access)
            Unit
        }
    }

    /**
     * Writes Peak's entries of [date] of [types] to Health Connect when Peak may. A failure keeps
     * the entry in Peak without a Health Connect ID, so the next sync tries again.
     */
    private suspend fun writeToHealthConnect(
        date: LocalDate,
        types: List<MeasurementType>,
        knownAccess: BodyAccess? = null,
    ): HealthConnectWrite {
        val access = if (types.isEmpty()) BodyAccess.NONE else knownAccess ?: accessOrNone()
        var result = when {
            types.isEmpty() -> HealthConnectWrite.NotNeeded
            types.none { it in access.write } ->
                if (access.isConnected) HealthConnectWrite.Refused else HealthConnectWrite.NotNeeded
            else -> HealthConnectWrite.Written
        }
        if (result == HealthConnectWrite.Written) {
            types.forEach { type ->
                val entry = measurementDao.getOwn(date, type) ?: return@forEach
                if (type !in access.write || !push(entry)) result = HealthConnectWrite.Refused
            }
        }
        return result
    }

    /** Writes [entry] to Health Connect and keeps its record ID; false when that failed. */
    private suspend fun push(entry: Measurement): Boolean {
        val id = bestEffort("Writing to Health Connect") {
            healthConnect.writeBodyRecord(
                type = entry.type,
                // Room keeps a Float; its shortest decimal (94.2, not 94.19999694) is what was typed.
                value = entry.value.toString().toDouble(),
                time = entry.timestamp,
                clientRecordId = peakClientRecordId(entry.type, entry.date),
                version = clock.millis(),
            )
        } ?: return false
        if (entry.healthConnectId != id) {
            // A copy of the same record made before Peak knew it as its own would clash.
            measurementDao.getByHealthConnectId(id)
                ?.takeIf { it.id != entry.id }
                ?.let { measurementDao.delete(it) }
            measurementDao.updateHealthConnectId(entry.id, id)
        }
        return true
    }
    //endregion

    //region Import (TOM-150)
    override suspend fun measurementsBetween(from: LocalDate, to: LocalDate): List<Measurement> =
        withContext(ioDispatcher) { measurementDao.getBetween(from, to) }

    override suspend fun importHevy(plan: HevyImportPlan): HevyImportResult = withContext(ioDispatcher) {
        mutex.withLock {
            val saved = transactor.transaction {
                plan.actions.map { action ->
                    when (action) {
                        is ImportAction.Insert ->
                            action.measurement.copy(id = measurementDao.insert(action.measurement))
                        is ImportAction.Update -> action.measurement.also { measurementDao.update(it) }
                    }
                }
            }
            // Peak's own weight and body fat, new or overwritten: these go to Health Connect.
            val toPush = saved.filter { it.sourceApp == null && it.type in HEALTH_CONNECT_TYPES }.map { it.id }.toSet()
            if (toPush.isEmpty()) return@withLock HevyImportResult(HealthConnectWrite.NotNeeded)
            val access = accessOrNone()
            if (access.write.isNotEmpty()) {
                measurementDao.getUnlinked(access.write.toList()).forEach { push(it) }
            }
            val left = measurementDao.getUnlinked(HEALTH_CONNECT_TYPES.toList()).count { it.id in toPush }
            val result = when {
                left == 0 -> HealthConnectWrite.Written
                access.isConnected -> HealthConnectWrite.Refused
                else -> HealthConnectWrite.NotNeeded
            }
            HevyImportResult(result)
        }
    }
    //endregion

    //region Sync
    override suspend fun sync() = withContext(ioDispatcher) {
        mutex.withLock {
            val access = healthConnect.bodyAccess()
            if (access.isConnected) {
                val fullHistoryDone = preferences.isBodyHistorySynced()
                val since = if (fullHistoryDone) clock.instant().minus(SYNC_WINDOW) else null
                access.read.forEach { type -> merge(type, healthConnect.readBodyRecords(type, since), since) }
                // Only a read with the history permission returns everything; without it, the next
                // sync tries the full read again (Health Connect returned only the last 30 days).
                if (!fullHistoryDone && access.history && access.read.containsAll(HEALTH_CONNECT_TYPES)) {
                    preferences.setBodyHistorySynced(true)
                }
            }
            if (access.write.isNotEmpty()) {
                measurementDao.getUnlinked(access.write.toList()).forEach { push(it) }
            }
        }
    }

    /** Makes Peak's copies of [type] measured since [since] (all, when null) match [records]. */
    private suspend fun merge(type: MeasurementType, records: List<HealthBodyRecord>, since: Instant?) {
        val byId = records.associateBy { it.id }
        byId.values.forEach { record ->
            val date = record.time.atZone(clock.zone).toLocalDate()
            val linked = measurementDao.getByHealthConnectId(record.id)
            when {
                linked != null -> {
                    if (linked.value != record.value.toFloat() || linked.timestamp != record.time) {
                        measurementDao.update(
                            linked.copy(value = record.value.toFloat(), timestamp = record.time, date = date),
                        )
                    }
                }

                record.fromPeak -> mergeOwn(record, date)

                else -> measurementDao.insert(record.toMeasurement(date, sourceApp = record.packageName))
            }
        }
        // Deleted in Health Connect, so gone here too: Health Connect wins.
        val gone = measurementDao.getLinkedSince(type, since ?: Instant.EPOCH)
            .filter { it.healthConnectId !in byId }
        if (gone.isNotEmpty()) measurementDao.deleteByIds(gone.map { it.id })
    }

    /** Peak's own record of [date] from Health Connect, against Peak's entry of that day. */
    private suspend fun mergeOwn(record: HealthBodyRecord, date: LocalDate) {
        val own = measurementDao.getOwn(date, record.type)
        when {
            // Peak's data was cleared or reinstalled: the record becomes its entry again.
            own == null -> measurementDao.insert(record.toMeasurement(date, sourceApp = null))
            // Logged in Peak after that record (offline, or the write failed): the later one
            // wins, so the entry stays unlinked and the push after the merge replaces the record.
            own.timestamp.isAfter(record.time) -> Unit
            // Health Connect's is as new or newer, and wins a tie.
            else -> {
                measurementDao.update(own.copy(value = record.value.toFloat(), timestamp = record.time))
                if (own.healthConnectId != record.id) measurementDao.updateHealthConnectId(own.id, record.id)
            }
        }
    }

    private fun HealthBodyRecord.toMeasurement(date: LocalDate, sourceApp: String?) = Measurement(
        date = date,
        timestamp = time,
        type = type,
        value = value.toFloat(),
        healthConnectId = id,
        sourceApp = sourceApp,
        createdAt = time,
    )
    //endregion

    private suspend fun accessOrNone(): BodyAccess =
        bestEffort("Checking Health Connect access") { healthConnect.bodyAccess() } ?: BodyAccess.NONE

    /** Health Connect throws a mix of exception types; a failure here never loses Peak's entry. */
    @Suppress("TooGenericExceptionCaught")
    private suspend fun <T> bestEffort(what: String, block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "$what failed", e)
        null
    }

    private companion object {
        const val TAG = "MeasurementRepository"

        /** Later syncs re-read this far back, to find edits and deletions in other apps. */
        val SYNC_WINDOW: Duration = Duration.ofDays(30)
    }
}
