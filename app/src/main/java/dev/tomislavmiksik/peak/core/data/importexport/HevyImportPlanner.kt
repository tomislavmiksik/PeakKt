package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.HEVY_SOURCE
import dev.tomislavmiksik.peak.core.domain.model.HevyColumn
import dev.tomislavmiksik.peak.core.domain.model.HevyFile
import dev.tomislavmiksik.peak.core.domain.model.HevyImportPlan
import dev.tomislavmiksik.peak.core.domain.model.IMPORT_SOURCES
import dev.tomislavmiksik.peak.core.domain.model.ImportAction
import dev.tomislavmiksik.peak.core.domain.model.LimbPick
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.SortedMap
import kotlin.math.roundToInt

/**
 * Works out what importing a Hevy file does, per day and kind, against everything Peak has
 * those days (TOM-150, the saving table in change 0027):
 *
 * | Peak has that day | Keep Peak's | Overwrite with Hevy's |
 * |---|---|---|
 * | Nothing | Insert | Insert |
 * | Peak's own entry, or an earlier Hevy import | Skip | Update its value |
 * | Another app's entry from Health Connect | Skip | Insert, one minute after it |
 */
object HevyImportPlanner {

    private val NOON: LocalTime = LocalTime.NOON
    private val AFTER_OTHER: Duration = Duration.ofMinutes(1)

    /** Each day's values as Peak's types, with arms and thighs taken by the person's picks. */
    fun resolve(file: HevyFile, arms: LimbPick, thighs: LimbPick): SortedMap<LocalDate, Map<MeasurementType, Double>> =
        file.days.mapValues { (_, values) ->
            buildMap {
                values[HevyColumn.WEIGHT]?.let { put(MeasurementType.WEIGHT, it) }
                values[HevyColumn.BODY_FAT]?.let { put(MeasurementType.BODY_FAT, it) }
                values[HevyColumn.WAIST]?.let { put(MeasurementType.WAIST, it) }
                values[HevyColumn.CHEST]?.let { put(MeasurementType.CHEST, it) }
                // A Peak export has one value; Hevy's left and right go by the person's pick.
                val armValue = values[HevyColumn.ARMS]
                    ?: pick(values[HevyColumn.LEFT_BICEP], values[HevyColumn.RIGHT_BICEP], arms)
                armValue?.let { put(MeasurementType.ARMS, it) }
                val thighValue = values[HevyColumn.THIGHS]
                    ?: pick(values[HevyColumn.LEFT_THIGH], values[HevyColumn.RIGHT_THIGH], thighs)
                thighValue?.let { put(MeasurementType.THIGHS, it) }
            }
        }.toSortedMap()

    /** The picked side; when that side is missing that day, the other one. Averages round to 0.1. */
    private fun pick(left: Double?, right: Double?, pick: LimbPick): Double? = when {
        left == null -> right
        right == null -> left
        pick == LimbPick.LEFT -> left
        pick == LimbPick.RIGHT -> right
        else -> ((left + right) / 2 * TENTHS).roundToInt() / TENTHS
    }

    /**
     * The plan for [values] against [existing] (every row Peak has on those days). New entries
     * are Peak's own when [toHealthConnect], so the push writes them there, and [keptSource]'s
     * otherwise (Hevy's, or a Peak export's, TOM-151).
     */
    @Suppress("LongParameterList")
    fun plan(
        values: SortedMap<LocalDate, Map<MeasurementType, Double>>,
        existing: List<Measurement>,
        choice: ExistingChoice,
        toHealthConnect: Boolean,
        zone: ZoneId,
        now: Instant,
        keptSource: String = HEVY_SOURCE,
    ): HevyImportPlan {
        val byDayAndType = existing.groupBy { it.date to it.type }
        val actions = mutableListOf<ImportAction>()
        val changedDays = mutableListOf<LocalDate>()
        var existingDays = 0
        var skippedDays = 0
        values.forEach { (date, dayValues) ->
            if (dayValues.keys.any { byDayAndType[date to it] != null }) existingDays++
            val dayActions = dayValues.mapNotNull { (type, value) ->
                val rows = byDayAndType[date to type].orEmpty()
                action(date, type, value, rows, choice, if (toHealthConnect) null else keptSource, zone, now)
            }
            if (dayActions.isEmpty()) skippedDays++ else changedDays += date
            actions += dayActions
        }
        return HevyImportPlan(
            actions = actions,
            existingDays = existingDays,
            changedDays = changedDays,
            skippedDays = skippedDays,
            savedCounts = actions.groupingBy { it.measurement.type }.eachCount(),
        )
    }

    @Suppress("LongParameterList", "ReturnCount")
    private fun action(
        date: LocalDate,
        type: MeasurementType,
        value: Double,
        rows: List<Measurement>,
        choice: ExistingChoice,
        newSource: String?,
        zone: ZoneId,
        now: Instant,
    ): ImportAction? {
        if (rows.isNotEmpty() && choice == ExistingChoice.KEEP_PEAK) return null
        val (mine, others) = rows.partition { it.sourceApp == null || it.sourceApp in IMPORT_SOURCES }
        val latestOther = others.maxOfOrNull { it.timestamp }
        // Peak's own entry first, then an earlier import: never a second row for the day.
        val current = mine.sortedWith(compareBy<Measurement> { it.sourceApp != null }.thenByDescending { it.timestamp })
            .firstOrNull()
        if (current != null) {
            val time = if (latestOther != null && !current.timestamp.isAfter(latestOther)) {
                latestOther.plus(AFTER_OTHER)
            } else {
                current.timestamp
            }
            if (current.value == value.toFloat() && time == current.timestamp) return null
            // Peak's own entry loses its Health Connect link, so the push writes the new value
            // there; otherwise the next sync would put Health Connect's old value back.
            val healthConnectId = if (current.sourceApp == null) null else current.healthConnectId
            return ImportAction.Update(
                current.copy(value = value.toFloat(), timestamp = time, healthConnectId = healthConnectId),
            )
        }
        val time = latestOther?.plus(AFTER_OTHER) ?: minOf(date.atTime(NOON).atZone(zone).toInstant(), now)
        return ImportAction.Insert(
            Measurement(
                date = date,
                timestamp = time,
                type = type,
                value = value.toFloat(),
                sourceApp = newSource,
                createdAt = now,
            ),
        )
    }

    private const val TENTHS = 10.0
}
