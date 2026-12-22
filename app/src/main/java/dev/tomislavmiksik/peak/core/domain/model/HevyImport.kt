package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import java.time.LocalDate
import java.util.SortedMap

/** `sourceApp` of values imported from Hevy that stay in Peak (TOM-150). */
const val HEVY_SOURCE = "com.hevy"

/**
 * `sourceApp` of measurements imported from a Peak export that stay in Peak (TOM-151); treated
 * like [HEVY_SOURCE].
 */
const val PEAK_FILE_SOURCE = "dev.coralforge.peak.csv"

/** Where imported measurements come from: entries kept in Peak carry one of these as `sourceApp`. */
val IMPORT_SOURCES: Set<String> = setOf(HEVY_SOURCE, PEAK_FILE_SOURCE)

/** Which kind of file the import screen reads (TOM-151). */
enum class ImportSource { HEVY, PEAK }

/**
 * The columns of an imported measurements file that Peak keeps (hips stay out, TOM-150 decision).
 * Hevy has left and right biceps and thighs; a Peak export has one [ARMS] and one [THIGHS] value.
 */
enum class HevyColumn {
    WEIGHT,
    BODY_FAT,
    CHEST,
    WAIST,
    LEFT_BICEP,
    RIGHT_BICEP,
    LEFT_THIGH,
    RIGHT_THIGH,
    ARMS,
    THIGHS,
}

/** Which of Hevy's left and right values becomes Peak's one value. */
enum class LimbPick { LEFT, RIGHT, AVERAGE }

/** What happens on a day and kind that Peak already has. */
enum class ExistingChoice { KEEP_PEAK, OVERWRITE }

/** A Hevy measurements export, read: each day's values in kg, % and cm. */
data class HevyFile(
    val name: String,
    val days: SortedMap<LocalDate, Map<HevyColumn, Double>>,
    /** Rows skipped because their date couldn't be read. */
    val unreadableRows: Int,
) {
    val hasArms: Boolean get() = days.values.any { HevyColumn.LEFT_BICEP in it || HevyColumn.RIGHT_BICEP in it }
    val hasThighs: Boolean get() = days.values.any { HevyColumn.LEFT_THIGH in it || HevyColumn.RIGHT_THIGH in it }
}

/** What reading a picked file found. */
sealed interface HevyReadResult {
    data class Hevy(val file: HevyFile) : HevyReadResult

    /** Hevy's workout export, not its measurements. */
    data object WorkoutExport : HevyReadResult

    /** A file that isn't a Hevy measurements export, or couldn't be opened. */
    data object NotHevy : HevyReadResult

    /** Hevy's measurements header, but no value Peak keeps. */
    data object NothingToImport : HevyReadResult
}

/** One change to Room an import makes. */
sealed interface ImportAction {
    val measurement: Measurement

    data class Insert(override val measurement: Measurement) : ImportAction

    /** [measurement] is the existing row with its new value (and time). */
    data class Update(override val measurement: Measurement) : ImportAction
}

/** What an import will do, worked out before anything is saved, so preview and Done agree. */
data class HevyImportPlan(
    val actions: List<ImportAction>,
    /** Days where the file and Peak both have a value of the same kind. */
    val existingDays: Int,
    /** Days with at least one value saved, oldest first. */
    val changedDays: List<LocalDate>,
    /** Days with values where nothing is saved, because Peak had them. */
    val skippedDays: Int,
    /** Values saved, per kind. */
    val savedCounts: Map<MeasurementType, Int>,
)

data class HevyImportResult(val healthConnect: HealthConnectWrite)
