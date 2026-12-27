package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant

// Home's Heart rate tile shows the latest reading of the last 24 hours. The detail screen opens on the same
// one (TOM-155), so both read it here.

private val LATEST_WITHIN = Duration.ofHours(24)

internal suspend fun HealthConnectClient.latestHeartRate(now: Instant): HeartRateRecord.Sample? =
    latestHeartRate(now - LATEST_WITHIN, now)

/** The last reading before [to]. Newest first: a watch can write more records a day than one page holds. */
internal suspend fun HealthConnectClient.latestHeartRate(from: Instant, to: Instant): HeartRateRecord.Sample? =
    readRecords(
        ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(from, to), ascendingOrder = false),
    ).records.flatMap { it.samples }.filter { it.time < to }.maxByOrNull { it.time }

/** The newest height any app wrote, in cm. */
internal suspend fun HealthConnectClient.latestHeightCm(): Double? =
    readRecords(
        ReadRecordsRequest(
            HeightRecord::class,
            TimeRangeFilter.after(Instant.EPOCH),
            ascendingOrder = false,
            pageSize = 1,
        ),
    ).records.firstOrNull()?.height?.inMeters?.times(CM_PER_METER)

private const val CM_PER_METER = 100
