package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant

// Home's Sleep and Heart rate tiles show the latest of the last 24 hours. The detail screens open on the
// same reading (TOM-155), so both read it here.

private val LATEST_WITHIN = Duration.ofHours(24)

internal suspend fun HealthConnectClient.latestSleep(now: Instant): SleepSessionRecord? =
    readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(now - LATEST_WITHIN, now)))
        .records.maxByOrNull { it.endTime }

internal suspend fun HealthConnectClient.latestHeartRate(now: Instant): HeartRateRecord.Sample? =
    latestHeartRate(now - LATEST_WITHIN, now)

/** The last reading before [to]. Newest first: a watch can write more records a day than one page holds. */
internal suspend fun HealthConnectClient.latestHeartRate(from: Instant, to: Instant): HeartRateRecord.Sample? =
    readRecords(
        ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(from, to), ascendingOrder = false),
    ).records.flatMap { it.samples }.filter { it.time < to }.maxByOrNull { it.time }
