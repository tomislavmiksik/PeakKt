package dev.tomislavmiksik.peak.core.data.measurement

import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.importexport.HevyImportPlanner
import dev.tomislavmiksik.peak.core.data.local.Transactor
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.BodyAccess
import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.HEVY_SOURCE
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementDao
import dev.tomislavmiksik.peak.testing.InMemoryDataStore
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class MeasurementRepositoryImplTest {

    private val dao = FakeMeasurementDao()
    private val healthConnect = FakeHealthConnectRepository()
    private val preferences = PeakPreferencesDataSource(InMemoryDataStore())
    private val clock = MutableClock(Instant.parse("2026-12-19T08:00:00Z"))
    private val today = LocalDate.of(2026, 12, 19)

    private fun TestScope.repository() = MeasurementRepositoryImpl(
        dao,
        healthConnect,
        preferences,
        clock,
        StandardTestDispatcher(testScheduler),
        object : Transactor {
            override suspend fun <T> transaction(block: suspend () -> T): T = block()
        },
    )

    private val weights get() = dao.rows.value.filter { it.type == MeasurementType.WEIGHT }

    @Test
    fun `saving writes to Peak and Health Connect, and a second save that day replaces both`() = runTest {
        val repository = repository()

        val first = repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.2, MeasurementType.WAIST to 98.5))
        clock.now = clock.now.plusSeconds(60)
        repository.saveToday(mapOf(MeasurementType.WEIGHT to 93.9))

        assertEquals(HealthConnectWrite.Written, first.healthConnect)
        assertEquals(1, weights.size)
        assertEquals(93.9f, weights.single().value)
        assertNotNull(weights.single().healthConnectId)
        assertEquals(listOf(93.9), healthConnect.records.map { it.value })
        // Lengths stay in Peak.
        assertNull(dao.rows.value.single { it.type == MeasurementType.WAIST }.healthConnectId)
    }

    @Test
    fun `saving for an earlier day files it on that day at the current time of day (change 0023)`() = runTest {
        val repository = repository()
        val yesterday = today.minusDays(1)

        val result = repository.saveOn(yesterday, mapOf(MeasurementType.WEIGHT to 94.6))

        val entry = weights.single()
        assertEquals(yesterday, entry.date)
        assertEquals(Instant.parse("2026-12-18T08:00:00Z"), entry.timestamp)
        assertEquals(clock.now, entry.createdAt)
        assertEquals(yesterday, result.undo.date)
        assertEquals(Instant.parse("2026-12-18T08:00:00Z"), healthConnect.records.single().time)
    }

    @Test
    fun `saving for an earlier day replaces only that day's entry`() = runTest {
        val repository = repository()
        repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.1))

        repository.saveOn(today.minusDays(1), mapOf(MeasurementType.WEIGHT to 94.6))
        repository.saveOn(today.minusDays(1), mapOf(MeasurementType.WEIGHT to 94.4))

        assertEquals(
            mapOf(today to 94.1f, today.minusDays(1) to 94.4f),
            weights.associate { it.date to it.value },
        )
    }

    @Test
    fun `deleting a body length removes that entry only, and Undo puts it back`() = runTest {
        val repository = repository()
        repository.saveOn(today.minusDays(1), mapOf(MeasurementType.WAIST to 99.0))
        repository.saveToday(mapOf(MeasurementType.WAIST to 98.5, MeasurementType.CHEST to 108.0))
        val before = dao.rows.value.toSet()

        val undo = repository.deleteLength(today, MeasurementType.WAIST)
        assertEquals(before.size - 1, dao.rows.value.size)
        assertEquals(listOf(99.0f), dao.rows.value.filter { it.type == MeasurementType.WAIST }.map { it.value })

        repository.undo(undo)
        assertEquals(before, dao.rows.value.toSet())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a weigh-in can't be deleted as a body length`() = runTest {
        repository().deleteLength(today, MeasurementType.WEIGHT)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `saving for a future day is refused`() = runTest {
        repository().saveOn(today.plusDays(1), mapOf(MeasurementType.WEIGHT to 94.0))
    }

    @Test
    fun `without write access the entry stays in Peak, refused only when connected`() = runTest {
        val repository = repository()
        healthConnect.access = BodyAccess(read = setOf(MeasurementType.WEIGHT))

        val connected = repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.2))
        healthConnect.access = BodyAccess.NONE
        val notConnected = repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.0))

        assertEquals(HealthConnectWrite.Refused, connected.healthConnect)
        assertEquals(HealthConnectWrite.NotNeeded, notConnected.healthConnect)
        assertEquals(94.0f, weights.single().value)
        assertTrue(healthConnect.records.isEmpty())
    }

    @Test
    fun `a failed write is retried by the next sync once Peak may write`() = runTest {
        val repository = repository()
        healthConnect.failWrites = true
        val saved = repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.2))
        assertEquals(HealthConnectWrite.Refused, saved.healthConnect)

        healthConnect.failWrites = false
        repository.sync()

        assertEquals(listOf(94.2), healthConnect.records.map { it.value })
        assertNotNull(weights.single().healthConnectId)
    }

    @Test
    fun `entries saved before connecting go to Health Connect on the first sync after`() = runTest {
        val repository = repository()
        healthConnect.access = BodyAccess.NONE
        repository.saveToday(mapOf(MeasurementType.WEIGHT to 93.5))

        healthConnect.access = BodyAccess(read = setOf(MeasurementType.WEIGHT), write = setOf(MeasurementType.WEIGHT))
        repository.sync()
        repository.sync()

        assertEquals(1, healthConnect.records.size)
        assertEquals(1, weights.size)
    }

    @Test
    fun `an entry logged offline after Peak's record of the day replaces it once connected`() = runTest {
        repository().saveToday(mapOf(MeasurementType.WEIGHT to 93.7))
        dao.rows.value = emptyList()
        val fresh = repository()
        healthConnect.access = BodyAccess.NONE
        clock.now = clock.now.plusSeconds(600)
        fresh.saveToday(mapOf(MeasurementType.WEIGHT to 93.5))

        healthConnect.access = BodyAccess(
            read = setOf(MeasurementType.WEIGHT, MeasurementType.BODY_FAT),
            write = setOf(MeasurementType.WEIGHT, MeasurementType.BODY_FAT),
        )
        fresh.sync()

        assertEquals(listOf(93.5), healthConnect.records.map { it.value })
        assertEquals(93.5f, weights.single().value)
        assertNotNull(weights.single().healthConnectId)
    }

    @Test
    fun `Peak's record of the day that is newer than Peak's entry wins`() = runTest {
        val repository = repository()
        repository.saveToday(mapOf(MeasurementType.WEIGHT to 93.7))
        val id = healthConnect.records.single().id
        healthConnect.records.replaceAll { it.copy(value = 92.0, time = clock.now.plusSeconds(60)) }
        healthConnect.records.single().also { assertEquals(id, it.id) }
        dao.rows.value = dao.rows.value.map { it.copy(healthConnectId = null) }

        repository.sync()

        assertEquals(92.0f, weights.single().value)
        assertEquals(id, weights.single().healthConnectId)
    }

    @Test
    fun `a newer Health Connect weigh-in the same day wins over About you's`() = runTest {
        val repository = repository()
        // About you saves its weight as an ordinary entry of the day (TOM-121).
        repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.1))
        healthConnect.addOtherApp("scale-1", MeasurementType.WEIGHT, 93.6, clock.now.plusSeconds(1800))

        repository.sync()

        assertEquals(2, weights.size)
        assertEquals(93.6f, WeightTrend.latest(weights, MeasurementType.WEIGHT)?.value)
        assertEquals(93.6f, WeightTrend.dailyValues(weights, MeasurementType.WEIGHT)[today]?.toFloat())
    }

    @Test
    fun `About you's weigh-in wins over an older Health Connect one the same day`() = runTest {
        val repository = repository()
        healthConnect.addOtherApp("scale-1", MeasurementType.WEIGHT, 93.6, clock.now.minusSeconds(1800))
        repository.sync()

        repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.1))
        repository.sync()

        assertEquals(94.1f, WeightTrend.latest(weights, MeasurementType.WEIGHT)?.value)
        assertEquals(94.1f, WeightTrend.dailyValues(weights, MeasurementType.WEIGHT)[today]?.toFloat())
    }

    @Test
    fun `other apps' records are copied, followed and removed with Health Connect`() = runTest {
        val repository = repository()
        healthConnect.addOtherApp("scale-1", MeasurementType.WEIGHT, 88.4, clock.now.minusSeconds(3600))
        healthConnect.addOtherApp("scale-2", MeasurementType.WEIGHT, 88.8, clock.now.minus(Duration.ofDays(6)))

        repository.sync()
        assertEquals(setOf(88.4f, 88.8f), weights.map { it.value }.toSet())
        assertTrue(weights.all { it.sourceApp == "com.scale" })

        healthConnect.records.removeAll { it.id == "scale-1" }
        repository.sync()

        assertEquals(listOf(88.8f), weights.map { it.value })
    }

    @Test
    fun `the first sync reads all history, later ones the last 30 days`() = runTest {
        val repository = repository()

        repository.sync()
        assertNull(healthConnect.readSince)
        repository.sync()

        assertEquals(clock.now.minus(Duration.ofDays(30)), healthConnect.readSince)
    }

    @Test
    fun `without the history permission every sync reads all it can, until the permission comes`() = runTest {
        healthConnect.access = healthConnect.access.copy(history = false)
        val repository = repository()

        repository.sync()
        repository.sync()
        assertNull(healthConnect.readSince)

        healthConnect.access = healthConnect.access.copy(history = true)
        repository.sync()
        assertNull(healthConnect.readSince)
        repository.sync()
        assertEquals(clock.now.minus(Duration.ofDays(30)), healthConnect.readSince)
    }

    @Test
    fun `Peak's own record comes back as its entry after its data is cleared, once`() = runTest {
        repository().saveToday(mapOf(MeasurementType.WEIGHT to 93.7))
        dao.rows.value = emptyList()

        val fresh = repository()
        fresh.sync()
        fresh.sync()

        val entry = weights.single()
        assertEquals(93.7f, entry.value)
        assertNull(entry.sourceApp)
        assertEquals(today, entry.date)
    }

    @Test
    fun `undo removes a new entry from Peak and Health Connect`() = runTest {
        val repository = repository()
        val result = repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.2))

        repository.undo(result.undo)

        assertTrue(weights.isEmpty())
        assertTrue(healthConnect.records.isEmpty())
    }

    @Test
    fun `undo puts back the value a save replaced`() = runTest {
        val repository = repository()
        repository.saveToday(mapOf(MeasurementType.WEIGHT to 94.2))
        clock.now = clock.now.plusSeconds(60)
        val second = repository.saveToday(mapOf(MeasurementType.WEIGHT to 99.9))

        repository.undo(second.undo)

        assertEquals(94.2f, weights.single().value)
        assertEquals(listOf(94.2), healthConnect.records.map { it.value })
    }

    @Test(expected = java.io.IOException::class)
    fun `a failed read throws, so the screen can say so`() = runTest {
        healthConnect.failReads = true
        repository().sync()
    }

    //region Hevy import (TOM-150)
    private suspend fun importFile(
        repository: MeasurementRepositoryImpl,
        values: Map<LocalDate, Map<MeasurementType, Double>>,
        choice: ExistingChoice,
        toHealthConnect: Boolean,
    ) = repository.importHevy(
        HevyImportPlanner.plan(
            values.toSortedMap(),
            repository.measurementsBetween(values.keys.min(), values.keys.max()),
            choice,
            toHealthConnect,
            clock.zone,
            clock.instant(),
        ),
    )

    private val hevyDays = mapOf(
        today.minusDays(2) to mapOf(MeasurementType.WEIGHT to 91.0, MeasurementType.WAIST to 88.0),
        today.minusDays(1) to mapOf(MeasurementType.WEIGHT to 90.5, MeasurementType.BODY_FAT to 18.0),
    )

    @Test
    fun `importing the same file twice with Overwrite leaves one entry per day and value`() = runTest {
        val repository = repository()
        healthConnect.access = BodyAccess.NONE

        importFile(repository, hevyDays, ExistingChoice.OVERWRITE, toHealthConnect = false)
        importFile(repository, hevyDays, ExistingChoice.OVERWRITE, toHealthConnect = false)
        importFile(repository, hevyDays, ExistingChoice.OVERWRITE, toHealthConnect = true)

        assertEquals(4, dao.rows.value.size)
        assertEquals(
            dao.rows.value.map { it.date to it.type }.toSet().size,
            dao.rows.value.size,
        )
        assertTrue(dao.rows.value.all { it.sourceApp == HEVY_SOURCE })
    }

    @Test
    fun `with Health Connect on, imported weight and body fat are written there as Peak's`() = runTest {
        val repository = repository()

        val result = importFile(repository, hevyDays, ExistingChoice.KEEP_PEAK, toHealthConnect = true)

        assertEquals(HealthConnectWrite.Written, result.healthConnect)
        val written = healthConnect.records.filter { it.type == MeasurementType.WEIGHT }.map { it.value }
        assertEquals(listOf(90.5, 91.0), written.sorted())
        assertEquals(1, healthConnect.records.count { it.type == MeasurementType.BODY_FAT })
        assertTrue(dao.rows.value.all { it.sourceApp == null })
        assertTrue(dao.rows.value.filter { it.type == MeasurementType.WEIGHT }.all { it.healthConnectId != null })
        // A second import with Overwrite replaces the records instead of adding more.
        importFile(repository, hevyDays, ExistingChoice.OVERWRITE, toHealthConnect = true)
        assertEquals(3, healthConnect.records.size)
    }

    @Test
    fun `with Health Connect off, imports stay in Peak and the sync leaves them`() = runTest {
        val repository = repository()

        val result = importFile(repository, hevyDays, ExistingChoice.KEEP_PEAK, toHealthConnect = false)
        repository.sync()

        assertEquals(HealthConnectWrite.NotNeeded, result.healthConnect)
        assertTrue(healthConnect.records.isEmpty())
        assertEquals(4, dao.rows.value.size)
    }

    @Test
    fun `a refused write keeps the import in Peak, for the next sync`() = runTest {
        val repository = repository()
        healthConnect.failWrites = true

        val result = importFile(repository, hevyDays, ExistingChoice.KEEP_PEAK, toHealthConnect = true)

        assertEquals(HealthConnectWrite.Refused, result.healthConnect)
        assertEquals(4, dao.rows.value.size)
    }

    @Test
    fun `overwriting Peak's own entry with the switch off still updates Health Connect`() = runTest {
        val repository = repository()
        repository.saveOn(today.minusDays(1), mapOf(MeasurementType.WEIGHT to 92.0))

        importFile(repository, hevyDays, ExistingChoice.OVERWRITE, toHealthConnect = false)
        repository.sync()

        val own = weights.single { it.date == today.minusDays(1) }
        assertEquals(90.5f, own.value)
        assertNull(own.sourceApp)
        assertEquals(1, weights.count { it.date == today.minusDays(1) })
        assertTrue(90.5 in healthConnect.records.map { it.value })
        assertTrue(92.0 !in healthConnect.records.map { it.value })
    }
    //endregion
}
