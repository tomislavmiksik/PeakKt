package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodMathTest {

    private val chicken = FoodItem(
        id = 2646170,
        name = "Chicken, breast, boneless, skinless, raw",
        nameHr = "Pileća prsa, bez kosti i kože, sirova",
        origin = FoodOrigin.Usda,
        kcalPer100g = 112.0,
        per100g = MacroGrams(protein = 22.5, carb = 0.0, fat = 1.93),
    )
    private val sizes = BlockSizes.DEFAULT

    @Test
    fun `kcal and macros scale with the grams`() {
        assertEquals(112, KcalFormat.whole(FoodMath.kcal(chicken, 100.0)))
        assertEquals(123, KcalFormat.whole(FoodMath.kcal(chicken, 110.0)))
        assertEquals(249, KcalFormat.whole(FoodMath.kcal(chicken, 222.0)))
        assertEquals(224, KcalFormat.whole(FoodMath.kcal(chicken, 200.0)))
        val macros = FoodMath.macros(chicken, 222.0)
        assertEquals(49.95, macros.protein, 1e-9)
        assertEquals(4.2846, macros.fat, 1e-9)
    }

    @Test
    fun `chicken's main macro is protein, one block in 111 g`() {
        assertEquals(Macro.Protein, FoodMath.mainMacro(chicken, sizes))
        assertEquals(111, FoodMath.gramsFor(chicken, Macro.Protein, 1.0, sizes))
        assertEquals(56, FoodMath.gramsFor(chicken, Macro.Protein, 0.5, sizes))
        assertEquals(222, FoodMath.gramsFor(chicken, Macro.Protein, 2.0, sizes))
        assertNull(FoodMath.gramsFor(chicken, Macro.Carb, 1.0, sizes))
    }

    @Test
    fun `a food with almost no macros has no main macro`() {
        val water = chicken.copy(kcalPer100g = 0.0, per100g = MacroGrams(0.0, 0.0, 0.0))
        assertNull(FoodMath.mainMacro(water, sizes))
        val coffee = chicken.copy(per100g = MacroGrams(protein = 0.1, carb = 0.0, fat = 0.02))
        assertNull(FoodMath.mainMacro(coffee, sizes))
    }

    @Test
    fun `olive oil's main macro is fat`() {
        val oil = chicken.copy(kcalPer100g = 884.0, per100g = MacroGrams(0.0, 0.0, 100.0))
        assertEquals(Macro.Fat, FoodMath.mainMacro(oil, sizes))
        assertEquals(10, FoodMath.gramsFor(oil, Macro.Fat, 1.0, sizes))
    }

    @Test
    fun `grams are valid from 1 to 2000`() {
        assertFalse(FoodMath.isValid(null))
        assertFalse(FoodMath.isValid(0))
        assertTrue(FoodMath.isValid(1))
        assertTrue(FoodMath.isValid(2000))
        assertFalse(FoodMath.isValid(2001))
    }

    @Test
    fun `entry kcal is the 4 4 9 kcal plus the hidden share, unrounded`() {
        assertEquals(184.0, BlockCalculator.entryKcal(MacroGrams(protein = 25.0, carb = 15.0, fat = 0.0)), 1e-9)
        assertEquals(166.75, BlockCalculator.entryKcal(MacroGrams(protein = 25.0, carb = 0.0, fat = 5.0)), 1e-9)
    }

    @Test
    fun `kcal round half up`() {
        assertEquals(167, KcalFormat.whole(166.5))
        assertEquals(166, KcalFormat.whole(166.49))
        assertEquals(0, KcalFormat.whole(0.0))
    }
}
