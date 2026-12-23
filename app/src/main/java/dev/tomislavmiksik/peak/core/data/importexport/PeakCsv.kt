package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogWithFood
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The two files Peak exports (TOM-151): their names and columns, which stay English everywhere. */
enum class PeakExportKind(val prefix: String, val columns: List<String>) {
    MEASUREMENTS(
        "peak-measurements",
        listOf("date", "weight_kg", "body_fat_percent", "waist_cm", "chest_cm", "hips_cm", "arms_cm", "thighs_cm"),
    ),
    FOOD_LOG(
        "peak-food-log",
        listOf("date", "time", "food", "grams", "kcal", "protein_g", "carbs_g", "fat_g"),
    ),
    ;

    /** "peak-measurements-2026-12-22.csv". */
    fun fileName(day: LocalDate): String = "$prefix-${day.format(DateTimeFormatter.ISO_LOCAL_DATE)}.csv"
}

/** The measurements file's value columns, by Peak's type. */
internal val MEASUREMENT_COLUMNS: Map<MeasurementType, String> = mapOf(
    MeasurementType.WEIGHT to "weight_kg",
    MeasurementType.BODY_FAT to "body_fat_percent",
    MeasurementType.WAIST to "waist_cm",
    MeasurementType.CHEST to "chest_cm",
    MeasurementType.HIPS to "hips_cm",
    MeasurementType.ARMS to "arms_cm",
    MeasurementType.THIGHS to "thighs_cm",
)

internal val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

/**
 * Writes Peak's export files (TOM-151): `Locale.ROOT` numbers, ISO dates, kg and cm whatever
 * Peak's units, fields with a comma, quote or line break in quotes. UTF-8 text with LF line ends.
 */
object PeakCsvWriter {

    /**
     * One row per day with any measurement, oldest first; per day and kind the value that counts
     * on Progress, the day's latest entry from any source ([WeightTrend.dailyValues]).
     */
    fun measurements(rows: List<Measurement>): String {
        val byType = MEASUREMENT_COLUMNS.keys.associateWith { WeightTrend.dailyValues(rows, it) }
        val days = byType.values.flatMap { it.keys }.toSortedSet()
        return buildCsv(PeakExportKind.MEASUREMENTS.columns) {
            days.map { day ->
                listOf(day.toString()) + MEASUREMENT_COLUMNS.keys.map { type ->
                    byType.getValue(type)[day]?.let(::measurement).orEmpty()
                }
            }
        }
    }

    /**
     * One row per entry, oldest first, with its time in [zone]. A quick add (no food) leaves food
     * and grams empty; an entry whose food was deleted keeps its grams.
     */
    fun foodLog(entries: List<BlockLogWithFood>, zone: ZoneId): String =
        buildCsv(PeakExportKind.FOOD_LOG.columns) {
            entries.sortedWith(compareBy({ it.entry.date }, { it.entry.timestamp }, { it.entry.id })).map { row ->
                val entry = row.entry
                val isFood = !entry.quickAdd && entry.foodGrams != null
                listOf(
                    entry.date.toString(),
                    entry.timestamp.atZone(zone).toLocalTime().format(TIME_FORMAT),
                    if (isFood) row.foodName.orEmpty() else "",
                    entry.foodGrams.takeIf { isFood }?.let(::food).orEmpty(),
                    food(entry.kcal),
                    food(entry.proteinG),
                    food(entry.carbG),
                    food(entry.fatG),
                )
            }
        }

    private fun buildCsv(header: List<String>, rows: () -> List<List<String>>): String = buildString {
        append(header.joinToString(",")).append('\n')
        rows().forEach { append(it.joinToString(",", transform = ::quote)).append('\n') }
    }

    /** RFC 4180: quotes around a field with a comma, quote or line break; quotes doubled. */
    internal fun quote(field: String): String =
        if (field.any { it in NEEDS_QUOTES }) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else {
            field
        }

    private const val NEEDS_QUOTES = ",\"\n\r"

    // DecimalFormat isn't thread-safe: a new one per call.
    private fun measurement(value: Double): String =
        DecimalFormat("0.0#", DecimalFormatSymbols(Locale.ROOT)).format(value)

    private fun food(value: Double): String = DecimalFormat("0.##", DecimalFormatSymbols(Locale.ROOT)).format(value)
}
