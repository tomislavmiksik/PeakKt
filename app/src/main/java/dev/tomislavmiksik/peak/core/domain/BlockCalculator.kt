package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.CalculatorInputs
import kotlin.math.roundToInt

/**
 * Turns calories, protein and a carbs/fat split into blocks (TOM-111, the canvas's method).
 *
 * Protein blocks come straight from the protein. The calories left after protein, minus a share
 * for hidden macros (fat in meat, protein in grains), are split into carbs and fat. Each count
 * rounds to the nearest whole block. The total is what the blocks add up to, plus the hidden share.
 */
object BlockCalculator {

    const val HIDDEN_MACRO_SHARE = 0.15
    private const val KCAL_PER_GRAM_PROTEIN = 4
    private const val KCAL_PER_GRAM_CARBS = 4
    private const val KCAL_PER_GRAM_FAT = 9
    private const val PERCENT = 100.0
    private const val TOTAL_ROUNDING_KCAL = 100

    // Possible, but more likely a typo: the screen asks the person to check.
    private const val LIKELY_MIN_KCAL = 1200
    private const val LIKELY_MAX_KCAL = 5000
    private const val LIKELY_MIN_PROTEIN_GRAMS = 50
    private const val LIKELY_MAX_PROTEIN_GRAMS = 300
    private const val LIKELY_MAX_BLOCKS = 15

    fun suggest(kcal: Int?, proteinGrams: Int?, carbShare: Int, sizes: BlockSizes): BlockSuggestion {
        val invalid = validate(kcal, proteinGrams)
        // validate() returns null only when both are set.
        return if (invalid != null) {
            BlockSuggestion.Invalid(invalid)
        } else {
            blocksFor(requireNotNull(kcal), requireNotNull(proteinGrams), carbShare, sizes)
        }
    }

    private fun validate(kcal: Int?, proteinGrams: Int?): InvalidInput? = when {
        kcal == null || kcal <= 0 -> InvalidInput.MissingCalories
        proteinGrams == null || proteinGrams <= 0 -> InvalidInput.MissingProtein
        kcal - proteinGrams * KCAL_PER_GRAM_PROTEIN <= 0 -> InvalidInput.ProteinOverCalories
        else -> null
    }

    private fun blocksFor(kcal: Int, proteinGrams: Int, carbShare: Int, sizes: BlockSizes): BlockSuggestion.Valid {
        val leftAfterProtein = kcal - proteinGrams * KCAL_PER_GRAM_PROTEIN
        val remainder = leftAfterProtein * (1 - HIDDEN_MACRO_SHARE)
        val carbGrams = remainder * carbShare / PERCENT / KCAL_PER_GRAM_CARBS
        val fatGrams = remainder * (PERCENT - carbShare) / PERCENT / KCAL_PER_GRAM_FAT

        val proteinBlocks = (proteinGrams.toDouble() / sizes.proteinGrams).roundToInt()
        val carbBlocks = (carbGrams / sizes.carbGrams).roundToInt()
        val fatBlocks = (fatGrams / sizes.fatGrams).roundToInt()
        return withBlocks(CalculatorInputs(kcal, proteinGrams, carbShare), proteinBlocks, carbBlocks, fatBlocks, sizes)
    }

    /**
     * Grams, total and the unusual-values check for given block counts: the suggestion's own, or
     * carb and fat counts the person adjusted by hand. [entered] is what was typed, for the check.
     */
    fun withBlocks(
        entered: CalculatorInputs,
        proteinBlocks: Int,
        carbBlocks: Int,
        fatBlocks: Int,
        sizes: BlockSizes,
    ): BlockSuggestion.Valid {
        val blockKcal = proteinBlocks * sizes.proteinGrams * KCAL_PER_GRAM_PROTEIN +
            carbBlocks * sizes.carbGrams * KCAL_PER_GRAM_CARBS +
            fatBlocks * sizes.fatGrams * KCAL_PER_GRAM_FAT
        val totalKcal = (blockKcal * (1 + HIDDEN_MACRO_SHARE) / TOTAL_ROUNDING_KCAL).roundToInt() *
            TOTAL_ROUNDING_KCAL

        val unlikely = entered.kcal !in LIKELY_MIN_KCAL..LIKELY_MAX_KCAL ||
            entered.proteinGrams !in LIKELY_MIN_PROTEIN_GRAMS..LIKELY_MAX_PROTEIN_GRAMS ||
            maxOf(proteinBlocks, carbBlocks, fatBlocks) > LIKELY_MAX_BLOCKS

        return BlockSuggestion.Valid(
            proteinBlocks = proteinBlocks,
            carbBlocks = carbBlocks,
            fatBlocks = fatBlocks,
            proteinGrams = proteinBlocks * sizes.proteinGrams,
            carbGrams = carbBlocks * sizes.carbGrams,
            fatGrams = fatBlocks * sizes.fatGrams,
            totalKcal = totalKcal,
            isUnlikely = unlikely,
        )
    }
}

sealed interface BlockSuggestion {
    /** [proteinGrams], [carbGrams] and [fatGrams] are what the blocks hold, not what was entered. */
    data class Valid(
        val proteinBlocks: Int,
        val carbBlocks: Int,
        val fatBlocks: Int,
        val proteinGrams: Int,
        val carbGrams: Int,
        val fatGrams: Int,
        val totalKcal: Int,
        val isUnlikely: Boolean,
    ) : BlockSuggestion

    data class Invalid(val reason: InvalidInput) : BlockSuggestion
}

enum class InvalidInput { MissingCalories, MissingProtein, ProteinOverCalories }
