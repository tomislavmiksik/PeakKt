package dev.tomislavmiksik.peak.core.data.healthconnect

import android.content.Context
import android.content.pm.PackageManager
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Open so unit tests can put a fake [HealthConnectClient] behind it. */
@Singleton
open class HealthConnectClientWrapper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    open val healthConnectClient: HealthConnectClient by lazy {
        HealthConnectClient.getOrCreate(context)
    }

    fun isAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    open fun getSdkStatus(): Int {
        return HealthConnectClient.getSdkStatus(context)
    }

    /** Peak's own package, to tell its Health Connect records from other apps'. */
    val packageName: String get() = context.packageName

    /** User-facing app name for [packageName], or null if it isn't installed. */
    open fun appLabel(packageName: String): String? {
        val pm = context.packageManager
        return try {
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    companion object {
        /** Without steps there's no climb, so this is what "connected" means for Peak. */
        val STEPS_PERMISSION = HealthPermission.getReadPermission(StepsRecord::class)

        /**
         * What Connect asks for, not what "connected" needs: people who connected before a permission was
         * added here (height, TOM-140) don't have it, and stay connected.
         */
        val PERMISSIONS = setOf(
            // Activity
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(DistanceRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(FloorsClimbedRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            // Sleep
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            // Vitals
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class),
            // Body measurements: read and written (TOM-104 writes them); body fat is optional
            HealthPermission.getWritePermission(WeightRecord::class),
            HealthPermission.getReadPermission(BodyFatRecord::class),
            HealthPermission.getWritePermission(BodyFatRecord::class),
            // Fills in the person's height when Peak has none; never written (TOM-140)
            HealthPermission.getReadPermission(HeightRecord::class),
            // Weight and body fat stay in sync while Peak is closed, and the first sync reads all
            // of the history (TOM-104, Decisions 2 and 3). Declared since TOM-111.
            HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND,
            HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY,
        )
    }
}
