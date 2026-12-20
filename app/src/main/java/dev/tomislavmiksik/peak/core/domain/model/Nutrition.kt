package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import java.time.DayOfWeek
import java.time.LocalDate

enum class Macro { Protein, Carb, Fat }

/** Grams of protein, carbs and fat. */
data class MacroGrams(
    val protein: Double = 0.0,
    val carb: Double = 0.0,
    val fat: Double = 0.0,
) {
    operator fun get(macro: Macro): Double = when (macro) {
        Macro.Protein -> protein
        Macro.Carb -> carb
        Macro.Fat -> fat
    }

    fun with(macro: Macro, grams: Double): MacroGrams = when (macro) {
        Macro.Protein -> copy(protein = grams)
        Macro.Carb -> copy(carb = grams)
        Macro.Fat -> copy(fat = grams)
    }

    val isZero: Boolean get() = protein == 0.0 && carb == 0.0 && fat == 0.0

    companion object {
        val ZERO = MacroGrams()
    }
}

/**
 * A day's block targets: whole blocks per macro and the grams in each block, and [kcal], the
 * calories its day type was saved with from the calculator (null when set by hand, TOM-121).
 */
data class BlockTargets(
    val protein: Int,
    val carb: Int,
    val fat: Int,
    val sizes: BlockSizes,
    val kcal: Int? = null,
) {
    /** The blocks' kcal: their calories plus the hidden share (Blocks' target). */
    val blocksKcal: Int get() = BlockCalculator.totalKcal(protein, carb, fat, sizes)

    /** Calories and macros' target: the saved kcal, else the blocks' (Decision 2 of 0018). */
    val macrosKcal: Int get() = kcal ?: blocksKcal

    operator fun get(macro: Macro): Int = when (macro) {
        Macro.Protein -> protein
        Macro.Carb -> carb
        Macro.Fat -> fat
    }

    fun gramsPerBlock(macro: Macro): Int = when (macro) {
        Macro.Protein -> sizes.proteinGrams
        Macro.Carb -> sizes.carbGrams
        Macro.Fat -> sizes.fatGrams
    }
}

/** What the −, +½ and +1 buttons have added today, with the time of their last change. */
data class ButtonEntry(
    val grams: MacroGrams,
    val changedAt: java.time.Instant,
)

/**
 * One date on Nutrition today. [targets] is null when no day type is saved yet (onboarding not
 * finished). [movedFrom] is set when the day is Training only because a missed training moved to
 * it: the weekday it was planned on.
 */
data class NutritionDay(
    val date: LocalDate,
    val dayTypeId: String?,
    val targets: BlockTargets?,
    val eaten: MacroGrams,
    val buttons: ButtonEntry?,
    val movedFrom: DayOfWeek?,
    /** The day's stored kcal: foods' kcal and the buttons' (TOM-116). */
    val eatenKcal: Double = 0.0,
    /** Foods logged on the day, oldest first (TOM-116). */
    val foods: List<LoggedFood> = emptyList(),
)

/** The grams the buttons held before a change, for Undo; null when there was no entry. */
data class ButtonUndo(
    val date: LocalDate,
    val previous: MacroGrams?,
)
