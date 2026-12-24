package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity
data class HealthSnapshot(
    @PrimaryKey(autoGenerate = true)
    val id: Long? = null,
    val date: LocalDate = LocalDate.now(),

    // Activity
    val steps: Long = 0,
    val distanceMeters: Double = 0.0,
    val activeCalories: Double = 0.0,
    val totalCalories: Double = 0.0,
    val floorsClimbed: Long = 0,
    val exerciseCount: Int = 0,
    val exerciseDurationMinutes: Long = 0,

    // Sleep
    val sleepDurationMinutes: Long = 0,
    val sleepStartTime: String? = null,
    val sleepEndTime: String? = null,

    // Vitals
    val heartRate: Long = 0,
) {
    /** The day the sleep ended, which can be the day before [date]. Not stored, so the table stays as it is. */
    @Ignore
    var sleepDate: LocalDate? = null
}
