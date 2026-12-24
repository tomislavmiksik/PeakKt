package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dev.tomislavmiksik.peak.core.domain.SleepRule
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.Sleep
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepStage
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

/** Home's sleep: today's main one, or yesterday's while today has none, such as after only a nap (TOM-168). */
internal suspend fun HealthConnectClient.latestMainSleep(today: LocalDate, zone: ZoneId): Sleep? =
    sleepDays(DayRange(today.minusDays(1), today), zone).values.mapNotNull { it.night }.maxByOrNull { it.end }

/** Each day's main sleep and naps by [SleepRule]. Days without sleep are missing. */
internal suspend fun HealthConnectClient.sleepDays(range: DayRange, zone: ZoneId): Map<LocalDate, SleepDayReport> {
    // Health Connect finds sessions by their start: a night starts the day before, and a sleep that ended
    // before midnight may go on after it.
    val filter = TimeRangeFilter.between(
        range.start.minusDays(1).atStartOfDay(zone).toInstant(),
        range.end.plusDays(2).atStartOfDay(zone).toInstant(),
    )
    val sessions = mutableListOf<SleepSessionRecord>()
    var pageToken: String? = null
    do {
        val page = readRecords(ReadRecordsRequest(SleepSessionRecord::class, filter, pageToken = pageToken))
        sessions += page.records
        pageToken = page.pageToken
    } while (pageToken != null)
    return SleepRule.days(sessions.map { it.toSleep(zone) }).filterKeys { it in range }
}

private fun SleepSessionRecord.toSleep(zone: ZoneId): Sleep {
    val stages = stages.mapNotNull { stage ->
        SLEEP_STAGES[stage.stage]?.let { it to Duration.between(stage.startTime, stage.endTime) }
    }.groupBy({ it.first }, { it.second }).mapValues { (_, lengths) -> lengths.fold(Duration.ZERO, Duration::plus) }
    return Sleep(
        start = startTime.atZone(zone),
        end = endTime.atZone(zone),
        awake = stages[SleepStage.Awake] ?: Duration.ZERO,
        // Only "awake" says when the person got up, not how they slept.
        stages = stages.takeIf { found -> found.keys.any { it != SleepStage.Awake } }.orEmpty(),
        source = metadata.dataOrigin.packageName,
    )
}

private val SLEEP_STAGES = mapOf(
    SleepSessionRecord.STAGE_TYPE_DEEP to SleepStage.Deep,
    SleepSessionRecord.STAGE_TYPE_LIGHT to SleepStage.Light,
    SleepSessionRecord.STAGE_TYPE_REM to SleepStage.Rem,
    SleepSessionRecord.STAGE_TYPE_AWAKE to SleepStage.Awake,
    SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED to SleepStage.Awake,
    SleepSessionRecord.STAGE_TYPE_OUT_OF_BED to SleepStage.Awake,
)
