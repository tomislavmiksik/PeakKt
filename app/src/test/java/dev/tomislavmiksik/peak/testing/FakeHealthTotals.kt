package dev.tomislavmiksik.peak.testing

import android.content.ContextWrapper
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.time.TimeRangeFilter
import dev.tomislavmiksik.peak.core.data.healthconnect.HealthConnectClientWrapper
import java.lang.reflect.Proxy
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId

/**
 * Health Connect that answers totals, whole or in slices, from amounts at a moment. Single records are only
 * [sleep], [heart] and [heights]: reading others fails the test, since adding those up would count two apps' twice.
 */
class FakeHealthTotals(private val zone: ZoneId) {
    private data class Amount(val metric: AggregateMetric<*>, val time: Instant, val value: Number)

    private val amounts = mutableListOf<Amount>()
    var granted: Set<String> = emptySet()
    var sdkStatus = HealthConnectClient.SDK_AVAILABLE
    val sleep = mutableListOf<SleepSessionRecord>()
    val heart = mutableListOf<HeartRateRecord>()
    val heights = mutableListOf<HeightRecord>()

    /** Makes reads of single records throw, as an unreachable Health Connect would. */
    var failReads = false

    /** What Health Connect answers for calories burned when no app recorded any; it names no source then. */
    var energyEstimate: Double? = null

    fun add(metric: AggregateMetric<*>, time: LocalDateTime, value: Number) =
        add(metric, time.atZone(zone).toInstant(), value)

    fun add(metric: AggregateMetric<*>, time: Instant, value: Number) {
        amounts += Amount(metric, time, value)
    }

    private val permissions = proxy<PermissionController> { name, _ ->
        check(name == "getGrantedPermissions") { "Not faked: $name" }
        granted
    }

    private val client = proxy<HealthConnectClient> { name, args ->
        when (name) {
            "getPermissionController" -> permissions
            "aggregate" -> args[0].filter().let { result(args[0].metrics(), it.instants()) }
            "aggregateGroupByDuration" -> hours(checkNotNull(args[0]))
            "aggregateGroupByPeriod" -> days(checkNotNull(args[0]))
            "readRecords" -> page(args[0] as ReadRecordsRequest<*>)
            else -> error("Not faked: $name")
        }
    }

    /** As Health Connect does: by when a record started, in pages. */
    private fun page(request: ReadRecordsRequest<*>): ReadRecordsResponse<*> {
        if (failReads) throw java.io.IOException("Health Connect unreachable")
        val start = checkNotNull(request.timeRangeFilter.startTime)
        val end = request.timeRangeFilter.endTime ?: Instant.MAX
        val found: List<Pair<Instant, Record>> = when (request.recordType) {
            SleepSessionRecord::class -> sleep.map { it.startTime to it }
            HeartRateRecord::class -> heart.map { it.startTime to it }
            HeightRecord::class -> heights.map { it.time to it }
            else -> error("Single records read: ${request.recordType}")
        }.filter { it.first >= start && it.first < end }.sortedBy { it.first }
        val ordered = if (request.ascendingOrder) found else found.reversed()
        val from = request.pageToken?.toInt() ?: 0
        val next = from + request.pageSize
        return ReadRecordsResponse(
            ordered.drop(from).take(request.pageSize).map { it.second },
            next.toString().takeIf { next < ordered.size },
        )
    }

    val wrapper: HealthConnectClientWrapper = object : HealthConnectClientWrapper(ContextWrapper(null)) {
        override val healthConnectClient = client
        override fun getSdkStatus() = sdkStatus
    }

    private fun hours(request: Any): List<AggregationResultGroupedByDuration> {
        val (start, end) = request.filter().instants()
        val slice = request.read("getTimeRangeSlicer") as Duration
        return generateSequence(start) { it + slice }.takeWhile { it < end }.map {
            val to = minOf(it + slice, end)
            AggregationResultGroupedByDuration::class.java.constructors.first { c -> c.parameterCount == 5 }
                .newInstance(result(request.metrics(), it to to, start to end), it, to, zone.rules.getOffset(it), false)
                as AggregationResultGroupedByDuration
        }.toList()
    }

    private fun days(request: Any): List<AggregationResultGroupedByPeriod> {
        val filter = request.filter()
        val end = checkNotNull(filter.localEndTime)
        val start = checkNotNull(filter.localStartTime)
        val range = start.atZone(zone).toInstant() to end.atZone(zone).toInstant()
        val slice = request.read("getTimeRangeSlicer") as Period
        return generateSequence(start) { it + slice }.takeWhile { it < end }.map {
            val to = minOf(it + slice, end)
            val instants = it.atZone(zone).toInstant() to to.atZone(zone).toInstant()
            AggregationResultGroupedByPeriod::class.java.constructors.first { c -> c.parameterCount == 4 }
                .newInstance(result(request.metrics(), instants, range), it, to, false)
                as AggregationResultGroupedByPeriod
        }.toList()
    }

    // The library's constructors and getters are internal, but public in its bytecode.
    private fun result(
        metrics: Set<AggregateMetric<*>>,
        time: Pair<Instant, Instant>,
        /** A slice names the sources of the whole range, as Health Connect's do. */
        range: Pair<Instant, Instant> = time,
    ): AggregationResult {
        val beats = heart.flatMap { it.samples }.filter { it.time >= time.first && it.time < time.second }
            .map { it.beatsPerMinute }
        val rates = if (beats.isEmpty()) emptyMap() else mapOf(
            HeartRateRecord.BPM_AVG to beats.average().toLong(),
            HeartRateRecord.BPM_MIN to beats.min(),
            HeartRateRecord.BPM_MAX to beats.max(),
        ).filterKeys { it in metrics }.mapKeys { (metric, _) -> metric.metricKey }
        val hasSource = rates.isNotEmpty() ||
            amounts.any { it.metric in metrics && it.time >= range.first && it.time < range.second }
        val sums = metrics.mapNotNull { metric ->
            amounts.filter { it.metric === metric && it.time >= time.first && it.time < time.second }
                // Seen on Android 16: sliced by day, calories from the very start of the range are left out.
                .filterNot {
                    time != range && it.time == range.first && metric === TotalCaloriesBurnedRecord.ENERGY_TOTAL
                }
                .takeIf { it.isNotEmpty() }
                ?.let { found -> metric.metricKey to found.map { it.value } }
        }
        return AggregationResult::class.java.constructors.single().newInstance(
            sums.filter { it.second.first() is Long }.associate { (key, v) -> key to v.sumOf { it.toLong() } } + rates,
            sums.filter { it.second.first() is Double }.associate { (key, v) -> key to v.sumOf { it.toDouble() } }
                .let { found -> estimate(metrics, found) + found },
            if (hasSource) setOf(DataOrigin("test")) else emptySet(),
        ) as AggregationResult
    }

    private fun estimate(metrics: Set<AggregateMetric<*>>, found: Map<String, Double>): Map<String, Double> {
        val total = TotalCaloriesBurnedRecord.ENERGY_TOTAL
        val estimate = energyEstimate?.takeIf { total in metrics && total.metricKey !in found }
        return if (estimate == null) emptyMap() else mapOf(total.metricKey to estimate)
    }

    private val AggregateMetric<*>.metricKey: String get() = read("getMetricKey") as String

    private fun Any?.filter() = read("getTimeRangeFilter") as TimeRangeFilter

    @Suppress("UNCHECKED_CAST")
    private fun Any?.metrics() = read("getMetrics") as Set<AggregateMetric<*>>

    private fun TimeRangeFilter.instants(): Pair<Instant, Instant> = checkNotNull(startTime) to checkNotNull(endTime)

    private fun Any?.read(getter: String): Any? = checkNotNull(this).javaClass.methods
        .first { it.name.substringBefore('$') == getter && it.parameterCount == 0 }.invoke(this)

    private inline fun <reified T> proxy(crossinline answer: (String, Array<Any?>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            answer(method.name, args ?: emptyArray())
        } as T
}
