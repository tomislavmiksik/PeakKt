package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.domain.model.HevyColumn
import dev.tomislavmiksik.peak.core.domain.model.HevyFile
import dev.tomislavmiksik.peak.core.domain.model.HevyReadResult
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Reads Hevy's measurements export (`measurement_data.csv`, TOM-150). Weight is in kg and
 * lengths in cm, whatever Peak's units. Empty cells, `0` and values Peak wouldn't accept mean
 * nothing was logged; a row whose date can't be read is skipped and counted.
 */
object HevyMeasurementsParser {

    /** Hevy's 17 columns, in the order Hevy writes them. */
    val HEVY_COLUMNS: List<String> = listOf(
        "date", "weight_kg", "fat_percent", "neck_cm", "shoulder_cm", "chest_cm",
        "left_bicep_cm", "right_bicep_cm", "left_forearm_cm", "right_forearm_cm", "abdomen_cm",
        "waist_cm", "hips_cm", "left_thigh_cm", "right_thigh_cm", "left_calf_cm", "right_calf_cm",
    )

    private val KEPT: Map<String, HevyColumn> = mapOf(
        "weight_kg" to HevyColumn.WEIGHT,
        "fat_percent" to HevyColumn.BODY_FAT,
        "chest_cm" to HevyColumn.CHEST,
        "waist_cm" to HevyColumn.WAIST,
        "left_bicep_cm" to HevyColumn.LEFT_BICEP,
        "right_bicep_cm" to HevyColumn.RIGHT_BICEP,
        "left_thigh_cm" to HevyColumn.LEFT_THIGH,
        "right_thigh_cm" to HevyColumn.RIGHT_THIGH,
    )

    // The same ranges as the New measurement sheet (MeasurementForm).
    private val WEIGHT_KG = 30.0..300.0
    private val BODY_FAT = 3.0..60.0
    private val LENGTH_CM = 10.0..250.0

    /** "28 Mar 2024", the part of Hevy's "28 Mar 2024, 00:00" before the comma. */
    private val DATE: DateTimeFormatter = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("d MMM yyyy")
        .toFormatter(Locale.ENGLISH)

    /** Reads [text], the file named [name]; days after [today] are left out. */
    @Suppress("ReturnCount")
    fun parse(name: String, text: String, today: LocalDate): HevyReadResult {
        val rows = CsvReader.read(text)
        val header = rows.firstOrNull()?.map { it.trim().lowercase(Locale.ROOT) }
            ?: return HevyReadResult.NotHevy
        if ("exercise_title" in header) return HevyReadResult.WorkoutExport
        val isHevy = "date" in header && "weight_kg" in header && header.all { it in HEVY_COLUMNS }
        if (!isHevy) return HevyReadResult.NotHevy

        val dateIndex = header.indexOf("date")
        val columns = header.mapIndexedNotNull { index, name -> KEPT[name]?.let { index to it } }
        val days = sortedMapOf<LocalDate, Map<HevyColumn, Double>>()
        var unreadable = 0
        rows.drop(1).forEach { row ->
            val date = parseDate(row.getOrNull(dateIndex))
            if (date == null) {
                unreadable++
                return@forEach
            }
            if (date.isAfter(today)) return@forEach
            val values = columns.mapNotNull { (index, column) ->
                parseValue(row.getOrNull(index), column)?.let { column to it }
            }.toMap()
            // Several rows for one day: the later row's values win.
            if (values.isNotEmpty()) days[date] = days[date].orEmpty() + values
        }
        if (days.isEmpty()) return HevyReadResult.NothingToImport
        return HevyReadResult.Hevy(HevyFile(name, days, unreadable))
    }

    private fun parseDate(cell: String?): LocalDate? {
        val day = cell?.substringBefore(',')?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            LocalDate.parse(day, DATE)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    private fun parseValue(cell: String?, column: HevyColumn): Double? {
        val value = cell?.trim()?.toDoubleOrNull() ?: return null
        val range = when (column) {
            HevyColumn.WEIGHT -> WEIGHT_KG
            HevyColumn.BODY_FAT -> BODY_FAT
            else -> LENGTH_CM
        }
        return value.takeIf { it in range }
    }
}
