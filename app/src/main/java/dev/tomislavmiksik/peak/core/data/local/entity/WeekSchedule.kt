package dev.tomislavmiksik.peak.core.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.DayOfWeek

/**
 * Which day type a weekday uses. A weekday without a row is unscheduled; deleting a day type
 * unschedules its weekdays (CASCADE). Nothing is seeded (TOM-98).
 */
@Entity(
    tableName = "week_schedule",
    foreignKeys = [
        ForeignKey(
            entity = DayType::class,
            parentColumns = ["id"],
            childColumns = ["dayTypeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["dayTypeId"])],
)
data class WeekSchedule(
    @PrimaryKey
    val dayOfWeek: DayOfWeek,
    val dayTypeId: String,
)
