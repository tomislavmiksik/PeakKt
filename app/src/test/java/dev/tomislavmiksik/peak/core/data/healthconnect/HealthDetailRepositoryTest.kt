package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.StepsRecord
import dev.tomislavmiksik.peak.core.domain.model.DetailAccess
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.StepsTotal
import dev.tomislavmiksik.peak.testing.FakeHealthTotals
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Steps in days and hours, from Health Connect's own totals (TOM-155). */
class HealthDetailRepositoryTest {
    private val zagreb = ZoneId.of("Europe/Zagreb")
    private val health = FakeHealthTotals(zagreb).apply { granted = setOf(READ_STEPS, READ_DISTANCE) }
    private val today = LocalDate.of(2026, 12, 24)

    private fun repository(now: Instant = Instant.parse("2026-12-24T14:30:00Z")) =
        HealthDetailRepositoryImpl(health.wrapper, Clock.fixed(now, zagreb))

    private fun steps(day: LocalDate, time: String, count: Long) =
        health.add(StepsRecord.COUNT_TOTAL, day.atTime(LocalTime.parse(time)), count)

    private suspend fun weekOf(day: LocalDate): Map<LocalDate, Long> =
        repository().stepsIn(week(day)).days.mapValues { it.value.steps }

    @Test
    fun `a day has its total, its distance and every hour`() = runTest {
        steps(today, "08:10", 1_200)
        steps(today, "08:50", 800)
        steps(today, "12:00", 500)
        health.add(DistanceRecord.DISTANCE_TOTAL, today.atTime(8, 10), 1_750.0)

        val report = repository().stepsOn(today)

        assertEquals(StepsTotal(2_500, 1_750.0), report.total)
        assertEquals(24, report.hours.size)
        assertEquals(2_000.0, report.hours[8].value)
        assertNull(report.hours[9].value)
        assertEquals(LocalTime.of(8, 0), report.busiestHour)
    }

    @Test
    fun `a day without data isn't zero steps`() = runTest {
        val report = repository().stepsOn(today)
        assertNull(report.total)
        assertTrue(report.isEmpty)
        assertNull(report.busiestHour)
    }

    @Test
    fun `a day with zero steps recorded is zero, not empty`() = runTest {
        steps(today, "08:10", 0)
        assertEquals(StepsTotal(0, null), repository().stepsOn(today).total)
    }

    @Test
    fun `without the distance permission steps still load`() = runTest {
        health.granted = setOf(READ_STEPS)
        steps(today, "08:10", 1_200)
        assertEquals(StepsTotal(1_200, null), repository().stepsOn(today).total)
    }

    @Test
    fun `a week keeps only the days with data, and averages over them`() = runTest {
        steps(today.minusDays(3), "10:00", 12_400) // Monday
        steps(today.minusDays(2), "10:00", 6_100)
        steps(today, "10:00", 3_500)
        steps(today.minusDays(4), "23:59", 9_999) // the Sunday before

        val report = repository().stepsIn(week(today))

        assertEquals(setOf(today.minusDays(3), today.minusDays(2), today), report.days.keys)
        assertEquals(22_000, report.total)
        assertEquals(7_333, report.average)
        assertEquals(12_400, report.best)
        assertEquals(1, report.goalDays(10_000))
        assertEquals(2, report.goalDays(6_100))
    }

    @Test
    fun `a week still to come has nothing to read`() = runTest {
        assertTrue(repository().stepsIn(week(today.plusWeeks(1))).isEmpty)
    }

    @Test
    fun `the day the clocks go back has 25 hours`() = runTest {
        val day = LocalDate.of(2026, 10, 25)
        // 02:30 comes twice: in summer time (00:30 UTC) and in winter time (01:30 UTC).
        health.add(StepsRecord.COUNT_TOTAL, Instant.parse("2026-10-25T00:30:00Z"), 100L)
        health.add(StepsRecord.COUNT_TOTAL, Instant.parse("2026-10-25T01:30:00Z"), 200L)
        steps(day, "23:30", 300)

        val report = repository().stepsOn(day)

        assertEquals(StepsTotal(600, null), report.total)
        assertEquals(25, report.hours.size)
        assertEquals(listOf(100.0, 200.0), report.hours.filter { it.start == LocalTime.of(2, 0) }.map { it.value })
        assertEquals(300.0, report.hours.last().value)
        assertEquals(LocalTime.of(23, 0), report.hours.last().start)
        assertEquals(mapOf(day to 600L), weekOf(day))
    }

    @Test
    fun `the day the clocks go forward has 23 hours`() = runTest {
        val day = LocalDate.of(2026, 3, 29)
        steps(day, "23:30", 300)

        val report = repository().stepsOn(day)

        assertEquals(23, report.hours.size)
        assertEquals(300.0, report.hours.last().value)
        assertEquals(mapOf(day to 300L), weekOf(day))
    }

    @Test
    fun `access tells no app, no permission and past data apart`() = runTest {
        val repository = repository()
        assertEquals(DetailAccess.Granted(history = false), repository.access(HealthMetric.Steps))
        health.granted += HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
        assertEquals(DetailAccess.Granted(history = true), repository.access(HealthMetric.Steps))
        health.granted = setOf(READ_DISTANCE)
        assertEquals(DetailAccess.NoPermission, repository.access(HealthMetric.Steps))
        health.sdkStatus = HealthConnectClient.SDK_UNAVAILABLE
        assertEquals(DetailAccess.NotInstalled, repository.access(HealthMetric.Steps))
    }

    @Test
    fun `it asks only for permissions Peak already declares`() {
        val asked = HealthMetric.entries.flatMap { repository().permissions(it) }.toSet()
        assertEquals(emptySet<String>(), asked - HealthConnectClientWrapper.PERMISSIONS)
    }

    private companion object {
        val READ_STEPS = HealthPermission.getReadPermission(StepsRecord::class)
        val READ_DISTANCE = HealthPermission.getReadPermission(DistanceRecord::class)
    }

    private fun week(day: LocalDate) = PeriodSelection(Period.Week, day).range()
}
