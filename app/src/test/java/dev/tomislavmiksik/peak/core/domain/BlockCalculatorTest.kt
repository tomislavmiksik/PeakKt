package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockCalculatorTest {

    private val sizes = BlockSizes.DEFAULT

    private fun valid(kcal: Int?, protein: Int?, carbShare: Int = 75, blockSizes: BlockSizes = sizes) =
        BlockCalculator.suggest(kcal, protein, carbShare, blockSizes) as BlockSuggestion.Valid

    @Test
    fun `canvas values give 7, 5 and 2 blocks, about 1700 kcal`() {
        val s = valid(1700, 170)
        assertEquals(listOf(7, 5, 2), listOf(s.proteinBlocks, s.carbBlocks, s.fatBlocks))
        assertEquals(listOf(175, 150, 20), listOf(s.proteinGrams, s.carbGrams, s.fatGrams))
        assertEquals(1700, s.totalKcal)
        assertFalse(s.isUnlikely)
    }

    @Test
    fun `protein 200 gives 8, 5 and 2 blocks, about 1800 kcal`() {
        val s = valid(1700, 200)
        assertEquals(listOf(8, 5, 2), listOf(s.proteinBlocks, s.carbBlocks, s.fatBlocks))
        assertEquals(1800, s.totalKcal)
    }

    @Test
    fun `rest day at 1500 kcal gives 7, 4 and 2 blocks, about 1600 kcal`() {
        val s = valid(1500, 170)
        assertEquals(listOf(7, 4, 2), listOf(s.proteinBlocks, s.carbBlocks, s.fatBlocks))
        assertEquals(1600, s.totalKcal)
    }

    @Test
    fun `9000 kcal is suggested but flagged as unlikely`() {
        val s = valid(9000, 170)
        assertEquals(listOf(7, 44, 20), listOf(s.proteinBlocks, s.carbBlocks, s.fatBlocks))
        assertTrue(s.isUnlikely)
    }

    @Test
    fun `low calories or protein are flagged as unlikely`() {
        assertTrue(valid(1000, 100).isUnlikely)
        assertTrue(valid(1700, 40).isUnlikely)
        assertTrue(valid(1700, 350).isUnlikely)
    }

    @Test
    fun `block sizes come from the regimen`() {
        val s = valid(1700, 170, blockSizes = BlockSizes(proteinGrams = 20, carbGrams = 25, fatGrams = 5))
        // 170 / 20 = 8.5 rounds up; 162.6 g carbs / 25 = 6.5 rounds up; 24.1 g fat / 5 = 4.8 rounds up
        assertEquals(listOf(9, 7, 5), listOf(s.proteinBlocks, s.carbBlocks, s.fatBlocks))
    }

    @Test
    fun `the split moves calories between carbs and fat`() {
        val moreFat = valid(1700, 170, carbShare = 40)
        assertEquals(listOf(3, 6), listOf(moreFat.carbBlocks, moreFat.fatBlocks))
    }

    @Test
    fun `protein worth more than the calories is invalid`() {
        assertEquals(
            BlockSuggestion.Invalid(InvalidInput.ProteinOverCalories),
            BlockCalculator.suggest(1700, 450, 75, sizes),
        )
    }

    @Test
    fun `empty or zero inputs are invalid`() {
        fun reason(kcal: Int?, protein: Int?) =
            (BlockCalculator.suggest(kcal, protein, 75, sizes) as BlockSuggestion.Invalid).reason
        assertEquals(InvalidInput.MissingCalories, reason(null, 170))
        assertEquals(InvalidInput.MissingCalories, reason(0, 170))
        assertEquals(InvalidInput.MissingProtein, reason(1700, null))
        assertEquals(InvalidInput.MissingProtein, reason(1700, 0))
    }
}
