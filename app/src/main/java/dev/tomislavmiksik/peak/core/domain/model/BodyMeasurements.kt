package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import java.time.Instant
import java.time.LocalDate

/** The measurement types Health Connect has a record for; the body lengths stay in Peak. */
val HEALTH_CONNECT_TYPES: Set<MeasurementType> = setOf(MeasurementType.WEIGHT, MeasurementType.BODY_FAT)

/** Peak's own Health Connect records carry `peak-<type>-<date>` as their client record ID. */
const val PEAK_CLIENT_RECORD_PREFIX = "peak-"

/** One Peak record per type and day, so saving again that day replaces it in Health Connect. */
fun peakClientRecordId(type: MeasurementType, date: LocalDate): String =
    "$PEAK_CLIENT_RECORD_PREFIX${type.name.lowercase()}-$date"

/** The body lengths on Progress, in the order the card and the sheet show them. */
val BODY_LENGTH_TYPES: List<MeasurementType> = listOf(
    MeasurementType.WAIST,
    MeasurementType.CHEST,
    MeasurementType.ARMS,
    MeasurementType.THIGHS,
)

/** A weight or body fat record read from Health Connect: kilograms or percent. */
data class HealthBodyRecord(
    val id: String,
    val type: MeasurementType,
    val value: Double,
    val time: Instant,
    /** The app that wrote it. */
    val packageName: String,
    /** True when Peak itself wrote it (its own package and a `peak-` client record ID). */
    val fromPeak: Boolean,
)

/** Which of weight and body fat Peak may read and write in Health Connect right now. */
data class BodyAccess(
    val read: Set<MeasurementType> = emptySet(),
    val write: Set<MeasurementType> = emptySet(),
    /**
     * Health Connect lets Peak read records older than 30 days before it was connected. Without
     * it, a "full" read only returns the last 30 days.
     */
    val history: Boolean = false,
) {
    val isConnected: Boolean get() = read.isNotEmpty()

    companion object {
        val NONE = BodyAccess()
    }
}

/** What happened to the Health Connect side of a save. */
enum class HealthConnectWrite {
    /** Saved to Health Connect too. */
    Written,

    /** Nothing to write (only body lengths), or Peak isn't connected: saved in Peak, as expected. */
    NotNeeded,

    /** Connected, but Health Connect refused or failed the write: saved in Peak only. */
    Refused,
}

/** Today's values to save, in metric (kg, %, cm), keyed by type. */
typealias MeasurementValues = Map<MeasurementType, Double>

/** What Undo puts back: Peak's own entries of [date] before the save (null where there was none). */
data class MeasurementUndo(
    val date: LocalDate,
    val previous: Map<MeasurementType, Measurement?>,
)

data class MeasurementSaveResult(
    val undo: MeasurementUndo,
    val healthConnect: HealthConnectWrite,
)
