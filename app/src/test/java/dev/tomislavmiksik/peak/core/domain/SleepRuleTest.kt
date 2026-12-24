package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.Sleep
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Which sleep is a day's main one, and which are naps (TOM-168). */
class SleepRuleTest {
    private val day = LocalDate.of(2026, 12, 24)
    private val zone = ZoneId.of("Europe/Zagreb")

    /** A sleep that ended on [day]; one that starts later than it ends began the evening before. */
    private fun sleep(
        from: String,
        to: String,
        app: String = "watch",
        stages: Map<SleepStage, Long> = emptyMap(),
    ): Sleep {
        val start = LocalTime.parse(from)
        val end = LocalTime.parse(to)
        return Sleep(
            start = (if (start < end) day else day.minusDays(1)).atTime(start).atZone(zone),
            end = day.atTime(end).atZone(zone),
            awake = Duration.ofMinutes(stages[SleepStage.Awake] ?: 0),
            stages = stages.mapValues { Duration.ofMinutes(it.value) },
            source = app,
        )
    }

    private fun on(vararg recorded: Sleep): SleepDayReport = SleepRule.days(recorded.toList()).getValue(day)

    private val SleepDayReport.napMinutes get() = naps.map { it.minutes }

    @Test
    fun `an afternoon nap doesn't replace the night`() {
        val night = sleep("23:00", "06:30")
        val nap = sleep("17:00", "17:40")
        assertEquals(SleepDayReport(night, listOf(nap)), on(nap, night))
    }

    @Test
    fun `the longest by time asleep is the main one`() {
        val restless = sleep("23:00", "04:00", stages = mapOf(SleepStage.Light to 180, SleepStage.Awake to 120))
        assertEquals(240L, on(restless, sleep("08:00", "12:00")).night?.minutes)
    }

    //region Two apps
    @Test
    fun `a night two apps recorded counts once, with the stages one of them has`() {
        val watch = sleep("23:10", "06:20", "watch", mapOf(SleepStage.Light to 400, SleepStage.Awake to 30))
        val report = on(sleep("23:00", "06:30", "phone"), watch)
        assertEquals(SleepDayReport(watch), report)
    }

    @Test
    fun `stages don't win when they cover less than half of the night`() {
        val phone = sleep("23:00", "07:00", "phone")
        val report = on(sleep("23:10", "00:30", "watch", mapOf(SleepStage.Light to 80)), phone)
        assertEquals(SleepDayReport(phone), report)
    }

    @Test
    fun `one app's split night and another's whole one are one night, and so is a nap they share`() {
        val report = on(
            sleep("23:00", "02:00", "watch"), sleep("02:30", "07:00", "watch"), sleep("23:05", "06:50", "phone"),
            sleep("13:00", "13:30", "watch"), sleep("13:05", "13:30", "phone"),
        )
        assertEquals(1, listOfNotNull(report.night).size)
        assertEquals(LocalTime.of(7, 0), report.night?.end?.toLocalTime())
        assertEquals(listOf(30L), report.napMinutes)
    }

    @Test
    fun `a night that begins in one app and ends in another is one`() {
        val report = on(sleep("23:00", "02:00", "watch"), sleep("02:30", "07:00", "phone"))
        assertEquals(450L, report.night?.minutes)
        assertTrue(report.naps.isEmpty())
    }
    //endregion

    //region A split night
    @Test
    fun `under an hour awake the night stays one, with the gap as time awake`() {
        val report = on(
            sleep("23:00", "02:00", stages = mapOf(SleepStage.Deep to 170, SleepStage.Awake to 10)),
            sleep("02:59", "07:00", stages = mapOf(SleepStage.Deep to 60, SleepStage.Light to 181)),
        )
        val night = checkNotNull(report.night)
        assertTrue(report.naps.isEmpty())
        assertEquals(Duration.ofHours(8), night.length)
        assertEquals(480L - 10 - 59, night.minutes)
        assertEquals(Duration.ofMinutes(69), night.stages[SleepStage.Awake])
        assertEquals(Duration.ofMinutes(230), night.stages[SleepStage.Deep])
    }

    @Test
    fun `without stages a split night only loses the gap, and shows no stages`() {
        val night = checkNotNull(on(sleep("23:00", "02:00"), sleep("02:20", "07:00")).night)
        assertEquals(460L, night.minutes)
        assertTrue(night.stages.isEmpty())
    }

    @Test
    fun `after an hour awake it is another sleep`() {
        val report = on(sleep("23:00", "05:00"), sleep("06:00", "07:30"))
        assertEquals(360L, report.night?.minutes)
        assertEquals(listOf(90L), report.napMinutes)
    }
    //endregion

    //region A day's only sleep
    @Test
    fun `a short sleep in the daytime is a nap, also alone or with another`() {
        assertNull(on(sleep("14:00", "15:00")).night)
        assertNull(on(sleep("06:00", "08:59")).night)
        assertEquals(listOf(60L, 100L), on(sleep("11:00", "12:00"), sleep("16:00", "17:40")).napMinutes)
    }

    @Test
    fun `a short night is still the main sleep`() {
        assertEquals(120L, on(sleep("03:00", "05:00")).night?.minutes)
        assertEquals(90L, on(sleep("05:30", "07:00")).night?.minutes)
        assertEquals(240L, on(sleep("01:00", "05:00")).night?.minutes)
    }

    @Test
    fun `a longer nap doesn't beat a very short night`() {
        val report = on(sleep("03:30", "05:30"), sleep("14:00", "16:30"))
        assertEquals(120L, report.night?.minutes)
        assertEquals(listOf(150L), report.napMinutes)
    }

    @Test
    fun `someone who works nights has a main sleep in the daytime`() {
        val report = on(sleep("09:00", "15:00"), sleep("19:00", "19:30"))
        assertEquals(360L, report.night?.minutes)
        assertEquals(listOf(30L), report.napMinutes)
        assertEquals(180L, on(sleep("10:00", "13:00")).night?.minutes)
    }
    //endregion

    @Test
    fun `a session with nothing but time awake is no sleep`() {
        val awake = sleep("23:00", "23:30").copy(awake = Duration.ofMinutes(30))
        assertTrue(SleepRule.days(listOf(awake)).isEmpty())
        assertTrue(SleepRule.days(emptyList()).isEmpty())
    }
}
