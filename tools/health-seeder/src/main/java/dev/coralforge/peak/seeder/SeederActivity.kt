package dev.coralforge.peak.seeder

import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.TextView
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Puts made-up records into the test phone's Health Connect, for Peak's flows. A flow starts it with the
 * records in the `data` argument (see [SeedParser]); it first deletes what it wrote before, so without
 * `data` it only cleans up. The screen says "Seeded 3 records" when it is done, or what went wrong.
 */
class SeederActivity : Activity() {
    private val scope: CoroutineScope = MainScope()
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply {
            textSize = 24f
            setPadding(48, 240, 48, 48)
            text = "Seeding"
        }
        setContentView(status)
        val missing = PERMISSIONS.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) start() else requestPermissions(missing.toTypedArray(), 1)
    }

    /**
     * Health Connect's own permission screen, not `pm grant`: only that also makes this app a data source
     * whose steps, distance and calories count in Health Connect's totals.
     */
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        start()
    }

    private fun start() {
        val data = intent.getStringExtra("data").orEmpty()
        scope.launch {
            status.text = try {
                "Seeded ${withContext(Dispatchers.IO) { seed(data) }} records"
            } catch (e: Exception) {
                "Failed: $e"
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun seed(data: String): Int {
        val records = SeedParser().parse(data)
        val client = HealthConnectClient.getOrCreate(this)
        TYPES.forEach { client.deleteRecords(it, TimeRangeFilter.after(Instant.EPOCH)) }
        if (records.isNotEmpty()) client.insertRecords(records)
        return records.size
    }

    private companion object {
        val TYPES = listOf<kotlin.reflect.KClass<out Record>>(
            StepsRecord::class,
            DistanceRecord::class,
            ActiveCaloriesBurnedRecord::class,
            TotalCaloriesBurnedRecord::class,
            SleepSessionRecord::class,
            HeartRateRecord::class,
            WeightRecord::class,
            HeightRecord::class,
        )
        val PERMISSIONS = TYPES.map { HealthPermission.getWritePermission(it) }
    }
}
