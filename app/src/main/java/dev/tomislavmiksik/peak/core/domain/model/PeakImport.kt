package dev.tomislavmiksik.peak.core.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.util.SortedMap

/**
 * One row of a Peak food log export (TOM-151). [food] and [grams] are null for a quick add; a row
 * with a food name links to the food with exactly that name when Peak has one.
 */
data class FoodLogRow(
    val time: LocalTime,
    val food: String?,
    val grams: Double?,
    val kcal: Double,
    val macros: MacroGrams,
) {
    /** Logged from a food, with its grams; otherwise a quick add. */
    val isFood: Boolean get() = food != null && grams != null
}

/** A Peak food log export, read: each day's rows in the file's order. */
data class FoodLogFile(
    val name: String,
    val days: SortedMap<LocalDate, List<FoodLogRow>>,
    /** Rows skipped because their date or kcal couldn't be read. */
    val unreadableRows: Int,
)

/** What reading a file picked from a Peak export found. */
sealed interface PeakReadResult {
    /** A Peak measurements export, in the model a Hevy file uses (one value for arms and thighs). */
    data class Measurements(val file: HevyFile) : PeakReadResult

    data class FoodLog(val file: FoodLogFile) : PeakReadResult

    /** Not a file Peak exported, or it couldn't be opened. */
    data object NotPeak : PeakReadResult

    /** Peak's header, but nothing Peak can import. */
    data object NothingToImport : PeakReadResult
}

/** What importing a food log will do, worked out before anything is saved. */
data class FoodLogImportPlan(
    /** The days to save, oldest first, with their rows. */
    val days: SortedMap<LocalDate, List<FoodLogRow>>,
    /** Peak's entries on these days are deleted first (Overwrite with the file's). */
    val replace: Boolean,
    /** Days in the file where Peak has any entry. */
    val existingDays: Int,
    /** Days skipped because Peak had them (Keep Peak's). */
    val skippedDays: Int,
) {
    val changedDays: List<LocalDate> get() = days.keys.toList()
    val foods: Int get() = days.values.sumOf { rows -> rows.count { it.isFood } }
    val quickAdds: Int get() = days.values.sumOf { rows -> rows.count { !it.isFood } }
}
