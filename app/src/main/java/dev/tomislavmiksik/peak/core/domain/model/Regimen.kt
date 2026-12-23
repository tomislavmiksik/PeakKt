package dev.tomislavmiksik.peak.core.domain.model

import java.time.LocalDate

/** Grams of each macro in one block. */
data class BlockSizes(
    val proteinGrams: Int,
    val carbGrams: Int,
    val fatGrams: Int,
) {
    /** The grams in one block of [macro]. */
    operator fun get(macro: Macro): Int = when (macro) {
        Macro.Protein -> proteinGrams
        Macro.Carb -> carbGrams
        Macro.Fat -> fatGrams
    }

    companion object {
        /** Until the person changes them in My regimen. */
        val DEFAULT = BlockSizes(proteinGrams = 25, carbGrams = 30, fatGrams = 10)
    }
}

/** The two day types every regimen starts with; the person can add their own (TOM-105). */
enum class BuiltInDayType(val id: String) {
    Training("training"),
    Rest("rest"),
}

/**
 * The block calculator's state when saved: the calories field, the protein the blocks hold, and
 * [carbShare], the carbs' percent of the calories in the split it started from (40, of the
 * 30 / 40 / 30 split).
 */
data class CalculatorInputs(
    val kcal: Int,
    val proteinGrams: Int,
    val carbShare: Int,
)

/**
 * Daily block targets for one day type, with the calculator inputs that produced them, if any.
 * [name] is the person's name for a custom day type; built-in ones have none (the UI names them).
 */
data class DayTargets(
    val dayTypeId: String,
    val proteinBlocks: Int,
    val carbBlocks: Int,
    val fatBlocks: Int,
    val inputs: CalculatorInputs?,
    val name: String? = null,
) {
    val isBuiltIn: Boolean get() = BuiltInDayType.entries.any { it.id == dayTypeId }
}

/** What Undo puts back after new targets (TOM-125): the day types and when they last changed before. */
data class TargetsUndo(val targets: List<DayTargets>, val changedOn: LocalDate?)
