package dev.tomislavmiksik.peak.testing

import android.content.ContextWrapper
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.time.TimeRangeFilter
import dev.tomislavmiksik.peak.core.data.healthconnect.HealthConnectClientWrapper
import java.lang.reflect.Proxy
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId

/**
 * Health Connect that answers totals, whole or in slices, from amounts at a moment. It has no single
 * records: reading them fails the test, since adding those up would count two apps' records twice.
 */
class FakeHealthTotals(private val zone: ZoneId) {
    private data class Amount(val metric: AggregateMetric<*>, val time: Instant, val value: Number)

    private val amounts = mutableListOf<Amount>()
    var granted: Set<String> = emptySet()
    var sdkStatus = HealthConnectClient.SDK_AVAILABLE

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
            else -> error("Not faked: $name")
        }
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
                .newInstance(result(request.metrics(), it to to), it, to, zone.rules.getOffset(it), false)
                as AggregationResultGroupedByDuration
        }.toList()
    }

    private fun days(request: Any): List<AggregationResultGroupedByPeriod> {
        val filter = request.filter()
        val end = checkNotNull(filter.localEndTime)
        val slice = request.read("getTimeRangeSlicer") as Period
        return generateSequence(checkNotNull(filter.localStartTime)) { it + slice }.takeWhile { it < end }.map {
            val to = minOf(it + slice, end)
            val instants = it.atZone(zone).toInstant() to to.atZone(zone).toInstant()
            AggregationResultGroupedByPeriod::class.java.constructors.first { c -> c.parameterCount == 4 }
                .newInstance(result(request.metrics(), instants), it, to, false) as AggregationResultGroupedByPeriod
        }.toList()
    }

    // The library's constructors and getters are internal, but public in its bytecode.
    private fun result(metrics: Set<AggregateMetric<*>>, time: Pair<Instant, Instant>): AggregationResult {
        val sums = metrics.mapNotNull { metric ->
            amounts.filter { it.metric === metric && it.time >= time.first && it.time < time.second }
                .takeIf { it.isNotEmpty() }
                ?.let { found -> metric.read("getMetricKey") as String to found.map { it.value } }
        }
        return AggregationResult::class.java.constructors.single().newInstance(
            sums.filter { it.second.first() is Long }.associate { (key, v) -> key to v.sumOf { it.toLong() } },
            sums.filter { it.second.first() is Double }.associate { (key, v) -> key to v.sumOf { it.toDouble() } },
            if (sums.isEmpty()) emptySet() else setOf(DataOrigin("test")),
        ) as AggregationResult
    }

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
