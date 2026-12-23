package dev.tomislavmiksik.peak.testing

import android.content.ContextWrapper
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ReadRecordsResponse
import dev.tomislavmiksik.peak.core.data.healthconnect.HealthConnectClientWrapper
import java.lang.reflect.Proxy
import java.time.Duration
import java.time.Instant

/**
 * Health Connect holding exercise sessions and today's step and distance totals, behind the real
 * repository. Any other call fails the test.
 */
class FakeHealthConnectClient {
    val sessions = mutableListOf<ExerciseSessionRecord>()
    var steps = 0L
    var distanceMeters = 0.0

    private val permissions = proxy<PermissionController> { name, _ ->
        check(name == "getGrantedPermissions") { "Not faked: $name" }
        setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        )
    }

    private val client = proxy<HealthConnectClient> { name, args ->
        when (name) {
            "getPermissionController" -> permissions
            "readRecords" -> {
                check((args[0] as ReadRecordsRequest<*>).recordType == ExerciseSessionRecord::class)
                ReadRecordsResponse(sessions.toList(), null)
            }
            "aggregate" -> totals()
            "aggregateGroupByPeriod" -> emptyList<Any>()
            else -> error("Not faked: $name")
        }
    }

    val wrapper: HealthConnectClientWrapper = object : HealthConnectClientWrapper(ContextWrapper(null)) {
        override val healthConnectClient = client
        override fun getSdkStatus() = HealthConnectClient.SDK_AVAILABLE
        override fun appLabel(packageName: String): String? = null
    }

    fun addSession(
        title: String,
        start: Instant,
        length: Duration,
        metadata: Metadata,
        type: Int = ExerciseSessionRecord.EXERCISE_TYPE_WALKING,
    ) {
        sessions += ExerciseSessionRecord(
            startTime = start,
            startZoneOffset = null,
            endTime = start + length,
            endZoneOffset = null,
            metadata = metadata,
            exerciseType = type,
            title = title,
        )
    }

    // AggregationResult's constructor is internal to the library, but public in its bytecode.
    private fun totals() = AggregationResult::class.java.constructors.single().newInstance(
        mapOf("Steps_count_total" to steps),
        mapOf("Distance_distance_total" to distanceMeters),
        emptySet<Any>(),
    )

    private inline fun <reified T> proxy(crossinline answer: (String, Array<Any?>) -> Any?): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args ->
            answer(method.name, args ?: emptyArray())
        } as T
}
