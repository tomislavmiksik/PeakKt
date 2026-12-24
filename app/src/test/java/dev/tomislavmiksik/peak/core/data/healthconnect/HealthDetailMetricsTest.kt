package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.Metadata
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DetailPeriod
import dev.tomislavmiksik.peak.core.domain.model.EnergyTotal
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.HeartRates
import dev.tomislavmiksik.peak.core.domain.model.HeartReading
import dev.tomislavmiksik.peak.core.domain.model.SleepStage
import dev.tomislavmiksik.peak.testing.FakeHealthTotals
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Sleep, heart rate and energy as the detail screens read them (TOM-155). */
class HealthDetailMetricsTest {
    private val zagreb = ZoneId.of("Europe/Zagreb")
    private val today = LocalDate.of(2026, 12, 24)
    private val health = FakeHealthTotals(zagreb).apply {
        granted = listOf(
            SleepSessionRecord::class, HeartRateRecord::class, TotalCaloriesBurnedRecord::class,
            ActiveCaloriesBurnedRecord::class,
        ).map { HealthPermission.getReadPermission(it) }.toSet()
    }
    private var now = Instant.parse("2026-12-24T14:30:00Z")
    private val repository get() = HealthDetailRepositoryImpl(health.wrapper, Clock.fixed(now, zagreb))

    private fun LocalDateTime.instant(): Instant = atZone(zagreb).toInstant()

    private fun sleep(from: LocalDateTime, to: LocalDateTime, vararg stages: Pair<Int, Long>) {
        var at = from.instant()
        health.sleep += SleepSessionRecord(
            startTime = from.instant(),
            startZoneOffset = null,
            endTime = to.instant(),
            endZoneOffset = null,
            metadata = Metadata.manualEntry(),
            stages = stages.map { (type, minutes) ->
                val end = at.plusSeconds(minutes * 60)
                SleepSessionRecord.Stage(at, end, type).also { at = end }
            },
        )
    }

    private fun heart(at: LocalDateTime, vararg beats: Long) {
        val start = at.instant()
        health.heart += HeartRateRecord(
            startTime = start,
            startZoneOffset = null,
            endTime = start.plusSeconds(beats.size * 60L),
            endZoneOffset = null,
            samples = beats.mapIndexed { i, bpm -> HeartRateRecord.Sample(start.plusSeconds(i * 60L), bpm) },
            metadata = Metadata.manualEntry(),
        )
    }

    //region Sleep
    @Test
    fun `a night belongs to the day it ended on, with its stages`() = runTest {
        sleep(
            today.minusDays(1).atTime(23, 40), today.atTime(6, 52),
            SleepSessionRecord.STAGE_TYPE_LIGHT to 236, SleepSessionRecord.STAGE_TYPE_DEEP to 82,
            SleepSessionRecord.STAGE_TYPE_AWAKE to 10, SleepSessionRecord.STAGE_TYPE_REM to 98,
            SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED to 6,
        )

        val night = checkNotNull(repository.sleepOn(today).night)

        assertEquals(416, night.minutes)
        assertEquals(Duration.ofMinutes(432), night.length)
        assertEquals(LocalTime.of(23, 40), night.start.toLocalTime())
        assertEquals(Duration.ofMinutes(16), night.stages[SleepStage.Awake])
        assertTrue(repository.sleepOn(today.minusDays(1)).isEmpty)
    }

    @Test
    fun `without stages a sleep keeps its whole length, less the time recorded awake`() = runTest {
        sleep(today.minusDays(1).atTime(23, 0), today.atTime(6, 0), SleepSessionRecord.STAGE_TYPE_SLEEPING to 400)
        val before = today.minusDays(1)
        sleep(before.minusDays(1).atTime(23, 0), before.atTime(6, 0), SleepSessionRecord.STAGE_TYPE_AWAKE to 5)
        listOf(today to 420L, today.minusDays(1) to 415L).forEach { (day, minutes) ->
            val night = checkNotNull(repository.sleepOn(day).night)
            assertTrue(night.stages.isEmpty())
            assertEquals(minutes, night.minutes)
        }
    }

    @Test
    fun `a nap is listed next to the night, on Day and in the week`() = runTest {
        sleep(today.minusDays(1).atTime(23, 0), today.atTime(6, 0))
        sleep(today.minusDays(1).atTime(23, 5), today.atTime(6, 5)) // the same night again
        sleep(today.atTime(13, 0), today.atTime(13, 40))

        val day = repository.sleepOn(today)
        val week = repository.sleepIn(DetailPeriod.Week.range(today))

        assertEquals(420L, day.night?.minutes)
        assertEquals(listOf(40L), day.naps.map { it.minutes })
        assertEquals(mapOf(today to day), week.days)
        assertEquals(420, week.averageMinutes)
    }

    @Test
    fun `a sleep that goes on after midnight belongs to the next day, in every period`() = runTest {
        val before = today.minusDays(1)
        sleep(before.atTime(21, 0), before.atTime(23, 50))
        sleep(today.atTime(0, 20), today.atTime(6, 0))
        assertTrue(repository.sleepOn(before).isEmpty)
        assertEquals(170L + 340, repository.sleepOn(today).night?.minutes)
        assertEquals(setOf(today), repository.sleepIn(DetailPeriod.Week.range(today)).days.keys)
    }

    @Test
    fun `a week has Monday's night, which started on Sunday, and not the next Monday's`() = runTest {
        val monday = today.minusDays(3)
        sleep(monday.minusDays(1).atTime(23, 30), monday.atTime(6, 30)) // 7 h
        sleep(monday.atTime(23, 30), monday.plusDays(1).atTime(5, 30)) // 6 h
        sleep(monday.minusDays(2).atTime(23, 30), monday.minusDays(1).atTime(9, 30))

        val week = repository.sleepIn(DetailPeriod.Week.range(today))

        assertEquals(setOf(monday, monday.plusDays(1)), week.days.keys)
        assertEquals(390, week.averageMinutes)
        assertEquals(1, week.longNights)
        assertEquals(LocalTime.of(23, 30), week.averageBedtime)
        assertEquals(LocalTime.of(6, 0), week.averageWake)
    }

    @Test
    fun `the night the clocks go back is as long as it lasted`() = runTest {
        now = Instant.parse("2026-10-26T12:00:00Z")
        val day = LocalDate.of(2026, 10, 25)
        sleep(day.minusDays(1).atTime(23, 0), day.atTime(7, 0))
        assertEquals(9 * 60, repository.sleepOn(day).night?.minutes?.toInt())
    }

    @Test
    fun `more nights than one page holds are all read`() = runTest {
        val from = today.minusDays(400)
        repeat(1_100) {
            val start = from.plusDays(it / 3L).atTime(1 + it % 3 * 4, 0)
            sleep(start, start.plusHours(1))
        }
        assertEquals(367, repository.sleepIn(DayRange(from, today)).days.size)
    }
    //endregion

    //region Heart rate
    @Test
    fun `a day has its latest reading, average, lowest and highest`() = runTest {
        heart(today.minusDays(1).atTime(23, 59), 50, 60, 62) // runs into today
        heart(today.atTime(9, 0), 70, 148)
        heart(today.atTime(14, 32), 66)

        val day = repository.heartRateOn(today)

        assertEquals(HeartReading(LocalTime.of(14, 32), 66), day.latest)
        assertEquals(HeartRates(average = 81, lowest = 60, highest = 148), day.rates)
        assertEquals(24, day.hours.size)
        assertEquals(HeartRates(109, 70, 148), day.hours[9].rates)
        assertNull(day.hours[10].rates)
        assertEquals(50L, repository.heartRateOn(today.minusDays(1)).latest?.bpm)
    }

    @Test
    fun `the latest reading comes from the newest records, past one page of them`() = runTest {
        repeat(1_200) { heart(today.atTime(0, 0).plusSeconds(it * 30L), 60) }
        heart(today.atTime(14, 0), 77)
        assertEquals(77L, repository.heartRateOn(today).latest?.bpm)
    }

    @Test
    fun `a week averages its days, not its readings`() = runTest {
        heart(today.minusDays(1).atTime(9, 0), 60)
        heart(today.atTime(9, 0), 80, 80, 80, 80)
        val week = repository.heartRateIn(DetailPeriod.Week.range(today))
        assertEquals(70, week.average)
        assertEquals(60, week.lowest)
        assertEquals(80, week.highest)
    }
    //endregion

    //region Energy
    private fun energy(day: LocalDate, total: Double, active: Double?) {
        health.add(TotalCaloriesBurnedRecord.ENERGY_TOTAL, day.atTime(10, 0), total)
        active?.let { health.add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, day.atTime(10, 0), it) }
    }

    @Test
    fun `a day splits into at rest and active`() = runTest {
        energy(today, 2_140.0, 620.0)
        val day = repository.energyOn(today)
        assertEquals(EnergyTotal(2_140.0, 620.0), day.total)
        assertEquals(1_520.0, day.total?.atRest)
        assertFalse(day.isEstimate)
    }

    @Test
    fun `active calories above the total have no share at rest`() {
        assertNull(EnergyTotal(total = 300.0, active = 620.0).atRest)
        assertNull(EnergyTotal(total = 300.0, active = null).atRest)
    }

    @Test
    fun `Health Connect's guess at rest shows only today, named as one, and never in an average`() = runTest {
        health.energyEstimate = 1_564.0
        energy(today.minusDays(2), 2_000.0, 400.0)

        assertEquals(1_564.0, repository.energyOn(today).total?.total)
        assertTrue(repository.energyOn(today).isEstimate)
        assertTrue(repository.energyOn(today.minusDays(1)).isEmpty)
        val week = repository.energyIn(DetailPeriod.Week.range(today))
        assertEquals(setOf(today.minusDays(2)), week.days.keys)
        assertEquals(2_000.0, week.average, 0.0)
    }

    @Test
    fun `Monday's calories recorded from midnight on count in the week`() = runTest {
        val monday = today.minusDays(3)
        health.add(TotalCaloriesBurnedRecord.ENERGY_TOTAL, monday.atStartOfDay(), 2_300.0)
        health.add(TotalCaloriesBurnedRecord.ENERGY_TOTAL, monday.minusDays(1).atStartOfDay(), 9_000.0)
        val week = repository.energyIn(DetailPeriod.Week.range(today))
        assertEquals(mapOf(monday to EnergyTotal(2_300.0, null)), week.days)
    }

    @Test
    fun `the active average leaves out days without active calories`() = runTest {
        energy(today.minusDays(2), 2_000.0, 400.0)
        energy(today.minusDays(1), 2_400.0, null)
        val week = repository.energyIn(DetailPeriod.Week.range(today))
        assertEquals(400.0, checkNotNull(week.averageActive), 0.0)
        assertEquals(2_200.0, week.average, 0.0)
        assertEquals(2_400.0, week.highest, 0.0)
        assertEquals(4_400.0, week.total, 0.0)
    }
    //endregion

    //region The day Home shows
    @Test
    fun `it opens on the day of Home's sleep and heart rate, yesterday's when today has none`() = runTest {
        now = today.atTime(5, 0).instant()
        sleep(today.minusDays(1).atTime(1, 0), today.minusDays(1).atTime(8, 0))
        heart(today.minusDays(1).atTime(22, 0), 60)
        assertEquals(today.minusDays(1), repository.dayOnHome(HealthMetric.Sleep))
        assertEquals(today.minusDays(1), repository.dayOnHome(HealthMetric.HeartRate))
        assertEquals(today, repository.dayOnHome(HealthMetric.Energy))

        heart(today.atTime(4, 0), 55)
        assertEquals(today, repository.dayOnHome(HealthMetric.HeartRate))
    }

    @Test
    fun `without sleep today or yesterday it opens on today`() = runTest {
        sleep(today.minusDays(2).atTime(1, 0), today.minusDays(2).atTime(8, 0))
        assertEquals(today, repository.dayOnHome(HealthMetric.Sleep))
    }

    @Test
    fun `after only a nap today Home keeps yesterday's main sleep, and Sleep opens on it`() = runTest {
        val yesterday = today.minusDays(1)
        sleep(yesterday.minusDays(1).atTime(23, 0), yesterday.atTime(7, 0))
        sleep(today.atTime(14, 0), today.atTime(15, 0))

        assertEquals(480L, health.wrapper.healthConnectClient.latestMainSleep(today, zagreb)?.minutes)
        assertEquals(yesterday, repository.dayOnHome(HealthMetric.Sleep))
        val day = repository.sleepOn(today)
        assertNull(day.night)
        assertEquals(1, day.naps.size)
        assertFalse(day.isEmpty)
        assertEquals(480, repository.sleepIn(DetailPeriod.Week.range(today)).averageMinutes)

        sleep(yesterday.atTime(23, 30), today.atTime(6, 0)) // the night comes in later
        assertEquals(390L, health.wrapper.healthConnectClient.latestMainSleep(today, zagreb)?.minutes)
        assertEquals(today, repository.dayOnHome(HealthMetric.Sleep))
    }
    //endregion
}
