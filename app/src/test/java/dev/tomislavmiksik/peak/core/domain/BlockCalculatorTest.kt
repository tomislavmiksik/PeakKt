package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockCalculatorTest {

    private val sizes = BlockSizes.DEFAULT

    private fun valid(kcal: Int?, blockSizes: BlockSizes = sizes) =
        BlockCalculator.suggest(kcal, blockSizes) as BlockSuggestion.Valid

    private fun BlockSuggestion.Valid.counts() = listOf(proteinBlocks, carbBlocks, fatBlocks)

    @Test
    fun `1700 kcal splits 30 40 30 into 4, 5 and 5 blocks, 1670 kcal`() {
        // 1700 / 1.15 = 1478 kcal for blocks: 443 protein, 591 carbs, 443 fat.
        val s = valid(1700)
        assertEquals(listOf(4, 5, 5), s.counts())
        assertEquals(listOf(100, 150, 50), listOf(s.proteinGrams, s.carbGrams, s.fatGrams))
        // (400 + 600 + 450) kcal plus 15 %, to the nearest 10.
        assertEquals(1670, s.totalKcal)
        assertFalse(s.isUnlikely)
    }

    @Test
    fun `2000 kcal gives 5, 6 and 6 blocks, 2020 kcal`() {
        val s = valid(2000)
        assertEquals(listOf(5, 6, 6), s.counts())
        assertEquals(2020, s.totalKcal)
    }

    @Test
    fun `1500 kcal gives 4, 4 and 4 blocks, 1430 kcal`() {
        val s = valid(1500)
        assertEquals(listOf(4, 4, 4), s.counts())
        assertEquals(1430, s.totalKcal)
    }

    @Test
    fun `each block changes the total by its calories plus the hidden share`() {
        assertEquals(1780, BlockCalculator.totalKcal(5, 5, 5, sizes))
        assertEquals(1920, BlockCalculator.totalKcal(5, 6, 5, sizes))
        assertEquals(1820, BlockCalculator.totalKcal(5, 6, 4, sizes))
        assertEquals(0, BlockCalculator.totalKcal(0, 0, 0, sizes))
    }

    @Test
    fun `very high or low calories and big counts are flagged as unlikely`() {
        val high = valid(9000)
        assertEquals(listOf(23, 26, 26), high.counts())
        assertTrue(high.isUnlikely)
        assertTrue(valid(1000).isUnlikely)
        assertTrue(BlockCalculator.withBlocks(16, 5, 5, sizes).isUnlikely)
        assertFalse(BlockCalculator.withBlocks(15, 5, 5, sizes).isUnlikely)
    }

    @Test
    fun `block sizes come from the regimen`() {
        // 110.9 g protein / 20 = 5.5; 147.8 g carbs / 25 = 5.9; 49.3 g fat / 5 = 9.9
        val s = valid(1700, BlockSizes(proteinGrams = 20, carbGrams = 25, fatGrams = 5))
        assertEquals(listOf(6, 6, 10), s.counts())
    }

    @Test
    fun `empty or zero calories are invalid`() {
        val missing = BlockSuggestion.Invalid(InvalidInput.MissingCalories)
        assertEquals(missing, BlockCalculator.suggest(null, sizes))
        assertEquals(missing, BlockCalculator.suggest(0, sizes))
    }

    @Test
    fun `grams become blocks with the current block size`() {
        assertEquals(2.0, BlockCalculator.toBlocks(50.0, sizes.proteinGrams)!!, 1e-9)
        assertEquals(1.5, BlockCalculator.toBlocks(45.0, sizes.carbGrams)!!, 1e-9)
        assertEquals(0.4, BlockCalculator.toBlocks(4.0, sizes.fatGrams)!!, 1e-9)
        // After the protein block size changes to 20 g, the same 50 g shows as 2.5 blocks.
        assertEquals(2.5, BlockCalculator.toBlocks(50.0, 20)!!, 1e-9)
        // A 0 g block size gives no value instead of a division by zero.
        assertNull(BlockCalculator.toBlocks(50.0, 0))
    }

    @Test
    fun `the day's estimate adds the hidden share to logged grams`() {
        val sizes = BlockSizes.DEFAULT
        assertEquals(0, BlockCalculator.estimateKcal(MacroGrams.ZERO))
        // 25 g protein and 15 g carbs: 160 kcal, 184 with the hidden share.
        assertEquals(180, BlockCalculator.estimateKcal(MacroGrams(protein = 25.0, carb = 15.0)))
        assertEquals(120, BlockCalculator.estimateKcal(MacroGrams(protein = 25.0)))
        // The targets used by the Nutrition flows: Training 4 / 5 / 5, Rest 4 / 4 / 4.
        assertEquals(1670, BlockCalculator.totalKcal(4, 5, 5, sizes))
        assertEquals(1430, BlockCalculator.totalKcal(4, 4, 4, sizes))
    }
}
