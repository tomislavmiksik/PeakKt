package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import kotlin.math.roundToInt

/**
 * Turns daily calories into protein, carb and fat blocks, and blocks back into calories (TOM-111).
 *
 * A share of the calories is set aside for hidden macros (fat in meat, protein in grains); the
 * rest is split 30 / 40 / 30 between protein, carbs and fat, and each count rounds to the
 * nearest whole block. Going the other way, the blocks' calories plus the hidden share give the
 * day's total, to the nearest 10 kcal.
 */
object BlockCalculator {

    const val HIDDEN_MACRO_SHARE = 0.15
    const val PROTEIN_PERCENT = 30
    const val CARB_PERCENT = 40
    const val FAT_PERCENT = 30
    const val MAX_KCAL = 9999

    private const val KCAL_PER_GRAM_PROTEIN = 4
    private const val KCAL_PER_GRAM_CARBS = 4
    private const val KCAL_PER_GRAM_FAT = 9
    private const val PERCENT = 100.0
    private const val TOTAL_ROUNDING_KCAL = 10

    // Possible, but more likely a typo: the screen asks the person to check.
    private const val LIKELY_MIN_KCAL = 1200
    private const val LIKELY_MAX_KCAL = 5000
    private const val LIKELY_MAX_BLOCKS = 15

    /** The suggested blocks for [kcal], or why there are none. */
    fun suggest(kcal: Int?, sizes: BlockSizes): BlockSuggestion {
        if (kcal == null || kcal <= 0) return BlockSuggestion.Invalid(InvalidInput.MissingCalories)
        val forBlocks = kcal / (1 + HIDDEN_MACRO_SHARE)
        val proteinGrams = forBlocks * PROTEIN_PERCENT / PERCENT / KCAL_PER_GRAM_PROTEIN
        val carbGrams = forBlocks * CARB_PERCENT / PERCENT / KCAL_PER_GRAM_CARBS
        val fatGrams = forBlocks * FAT_PERCENT / PERCENT / KCAL_PER_GRAM_FAT
        return withBlocks(
            proteinBlocks = (proteinGrams / sizes.proteinGrams).roundToInt(),
            carbBlocks = (carbGrams / sizes.carbGrams).roundToInt(),
            fatBlocks = (fatGrams / sizes.fatGrams).roundToInt(),
            sizes = sizes,
        )
    }

    /** Grams, the day's total and the unusual-values check for these block counts. */
    fun withBlocks(proteinBlocks: Int, carbBlocks: Int, fatBlocks: Int, sizes: BlockSizes): BlockSuggestion.Valid {
        val totalKcal = totalKcal(proteinBlocks, carbBlocks, fatBlocks, sizes)
        val unlikely = totalKcal !in LIKELY_MIN_KCAL..LIKELY_MAX_KCAL ||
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

    /**
     * Grams as blocks of [blockGrams] each, for display only; blocks are never stored. The
     * exact value (40 g at 25 g per block is 1.6). A block size of 0 or less gives no value
     * instead of a division by zero.
     */
    fun toBlocks(grams: Double, blockGrams: Int): Double? =
        if (blockGrams <= 0) null else grams / blockGrams

    /**
     * The day's estimate from logged grams: their calories plus the hidden share, to the nearest
     * 10 kcal, as [totalKcal] does for target blocks.
     */
    /**
     * The kcal stored for an entry without a food (the −, +½ and +1 buttons): 4 / 4 / 9 kcal per
     * gram plus the hidden share, unrounded, so a day logged to exactly its blocks reaches its
     * kcal target (TOM-116).
     */
    fun entryKcal(grams: MacroGrams): Double {
        val kcal = grams.protein * KCAL_PER_GRAM_PROTEIN + grams.carb * KCAL_PER_GRAM_CARBS +
            grams.fat * KCAL_PER_GRAM_FAT
        return kcal * (PERCENT + HIDDEN_MACRO_SHARE * PERCENT) / PERCENT
    }

    fun estimateKcal(grams: MacroGrams): Int {
        val kcal = grams.protein * KCAL_PER_GRAM_PROTEIN + grams.carb * KCAL_PER_GRAM_CARBS +
            grams.fat * KCAL_PER_GRAM_FAT
        // In whole percent, so 100 kcal is exactly 115 and rounds up, not 114.999… down.
        val withHidden = kcal * (PERCENT + HIDDEN_MACRO_SHARE * PERCENT) / PERCENT
        return (withHidden / TOTAL_ROUNDING_KCAL).roundToInt() * TOTAL_ROUNDING_KCAL
    }

    /** The blocks' calories plus the hidden share, to the nearest 10 kcal. */
    fun totalKcal(proteinBlocks: Int, carbBlocks: Int, fatBlocks: Int, sizes: BlockSizes): Int {
        val blockKcal = proteinBlocks * sizes.proteinGrams * KCAL_PER_GRAM_PROTEIN +
            carbBlocks * sizes.carbGrams * KCAL_PER_GRAM_CARBS +
            fatBlocks * sizes.fatGrams * KCAL_PER_GRAM_FAT
        return (blockKcal * (1 + HIDDEN_MACRO_SHARE) / TOTAL_ROUNDING_KCAL).roundToInt() * TOTAL_ROUNDING_KCAL
    }
}

sealed interface BlockSuggestion {
    /** [proteinGrams], [carbGrams] and [fatGrams] are what the blocks hold. */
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

enum class InvalidInput { MissingCalories }
