package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.FoodLogFile
import dev.tomislavmiksik.peak.core.domain.model.FoodLogRow
import dev.tomislavmiksik.peak.core.domain.model.HevyColumn
import dev.tomislavmiksik.peak.core.domain.model.HevyFile
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.PeakReadResult
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Reads a file Peak exported (TOM-151), either kind, recognised by its header in any column order.
 * Measurements become a [HevyFile], so the import preview and saving work as for Hevy's; empty,
 * unreadable and out-of-range cells mean nothing was logged. A row whose date can't be read is
 * skipped and counted; days after today are left out.
 */
object PeakExportReader {

    /** Hips stay out, as for Hevy (change 0027): Progress doesn't show them. */
    private val KEPT: Map<String, HevyColumn> = mapOf(
        MEASUREMENT_COLUMNS.getValue(MeasurementType.WEIGHT) to HevyColumn.WEIGHT,
        MEASUREMENT_COLUMNS.getValue(MeasurementType.BODY_FAT) to HevyColumn.BODY_FAT,
        MEASUREMENT_COLUMNS.getValue(MeasurementType.WAIST) to HevyColumn.WAIST,
        MEASUREMENT_COLUMNS.getValue(MeasurementType.CHEST) to HevyColumn.CHEST,
        MEASUREMENT_COLUMNS.getValue(MeasurementType.ARMS) to HevyColumn.ARMS,
        MEASUREMENT_COLUMNS.getValue(MeasurementType.THIGHS) to HevyColumn.THIGHS,
    )

    // The same ranges as the New measurement sheet and the Hevy import.
    private val WEIGHT_KG = 30.0..300.0
    private val BODY_FAT = 3.0..60.0
    private val LENGTH_CM = 10.0..250.0
    private val KCAL = 0.0..10_000.0
    private val GRAMS = 0.1..10_000.0
    private val MACRO_G = 0.0..2_000.0

    @Suppress("ReturnCount")
    fun parse(name: String, text: String, today: LocalDate): PeakReadResult {
        val rows = CsvReader.read(text)
        val header = rows.firstOrNull()?.map { it.trim().lowercase(Locale.ROOT) } ?: return PeakReadResult.NotPeak
        val body = rows.drop(1)
        val measurementColumns = PeakExportKind.MEASUREMENTS.columns
        val foodColumns = PeakExportKind.FOOD_LOG.columns
        return when {
            "date" in header && header.size > 1 && header.all { it in measurementColumns } ->
                measurements(name, header, body, today)
            "date" in header && "kcal" in header && header.all { it in foodColumns } ->
                foodLog(name, header, body, today)
            else -> PeakReadResult.NotPeak
        }
    }

    private fun measurements(
        name: String,
        header: List<String>,
        rows: List<List<String>>,
        today: LocalDate,
    ): PeakReadResult {
        val dateIndex = header.indexOf("date")
        val columns = header.mapIndexedNotNull { index, column -> KEPT[column]?.let { index to it } }
        val days = sortedMapOf<LocalDate, Map<HevyColumn, Double>>()
        var unreadable = 0
        rows.forEach { row ->
            val date = date(row.getOrNull(dateIndex))
            if (date == null) {
                unreadable++
                return@forEach
            }
            if (date.isAfter(today)) return@forEach
            val values = columns.mapNotNull { (index, column) ->
                number(row.getOrNull(index), rangeOf(column))?.takeIf { it > 0 }?.let { column to it }
            }.toMap()
            if (values.isNotEmpty()) days[date] = days[date].orEmpty() + values
        }
        if (days.isEmpty()) return PeakReadResult.NothingToImport
        return PeakReadResult.Measurements(HevyFile(name, days, unreadable))
    }

    private fun foodLog(
        name: String,
        header: List<String>,
        rows: List<List<String>>,
        today: LocalDate,
    ): PeakReadResult {
        fun cell(row: List<String>, column: String): String? =
            header.indexOf(column).takeIf { it >= 0 }?.let { row.getOrNull(it) }?.trim()

        val days = sortedMapOf<LocalDate, MutableList<FoodLogRow>>()
        var unreadable = 0
        rows.forEach { row ->
            val date = date(cell(row, "date"))
            val kcal = number(cell(row, "kcal"), KCAL)
            if (date == null || kcal == null) {
                unreadable++
                return@forEach
            }
            if (date.isAfter(today)) return@forEach
            val food = cell(row, "food")?.takeIf { it.isNotEmpty() }
            days.getOrPut(date) { mutableListOf() } += FoodLogRow(
                time = time(cell(row, "time")),
                food = food,
                grams = number(cell(row, "grams"), GRAMS),
                kcal = kcal,
                macros = MacroGrams(
                    protein = number(cell(row, "protein_g"), MACRO_G) ?: 0.0,
                    carb = number(cell(row, "carbs_g"), MACRO_G) ?: 0.0,
                    fat = number(cell(row, "fat_g"), MACRO_G) ?: 0.0,
                ),
            )
        }
        if (days.isEmpty()) return PeakReadResult.NothingToImport
        return PeakReadResult.FoodLog(FoodLogFile(name, days.mapValues { it.value.toList() }.toSortedMap(), unreadable))
    }

    private fun rangeOf(column: HevyColumn): ClosedFloatingPointRange<Double> = when (column) {
        HevyColumn.WEIGHT -> WEIGHT_KG
        HevyColumn.BODY_FAT -> BODY_FAT
        else -> LENGTH_CM
    }

    private fun date(cell: String?): LocalDate? {
        val text = cell?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            LocalDate.parse(text)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /** "08:15"; a missing or unreadable time reads as noon. */
    private fun time(cell: String?): LocalTime {
        val text = cell?.takeIf { it.isNotEmpty() } ?: return LocalTime.NOON
        return try {
            LocalTime.parse(text, TIME_FORMAT)
        } catch (_: DateTimeParseException) {
            LocalTime.NOON
        }
    }

    private fun number(cell: String?, range: ClosedFloatingPointRange<Double>): Double? =
        cell?.trim()?.toDoubleOrNull()?.takeIf { it in range }
}
