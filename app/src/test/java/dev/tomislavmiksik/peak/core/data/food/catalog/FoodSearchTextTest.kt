package dev.tomislavmiksik.peak.core.data.food.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodSearchTextTest {

    @Test
    fun `names lose case, accents and punctuation`() {
        assertEquals(
            "pileca prsa bez kosti i koze sirova",
            FoodSearchText.normalize("Pileća prsa, bez kosti i kože, sirova"),
        )
        assertEquals("dumbir svjezi", FoodSearchText.normalize("Đumbir, svježi"))
        assertEquals("kfc fried chicken", FoodSearchText.normalize("KFC, Fried Chicken"))
        assertEquals("creme brulee", FoodSearchText.normalize("Crème brûlée"))
    }

    @Test
    fun `the index holds both names`() {
        assertEquals(
            "chicken breast raw pileca prsa",
            FoodSearchText.index("Chicken, breast, raw", "Pileća prsa"),
        )
        assertEquals("abiyuch raw", FoodSearchText.index("Abiyuch, raw", null))
    }

    @Test
    fun `every typed word becomes a prefix`() {
        assertEquals("pile* prsa*", FoodSearchText.matchQuery("  Pile prsa "))
        assertEquals("pileca* sirova*", FoodSearchText.matchQuery("pileća, sirova"))
        // Quotes and operators can't break the FTS query.
        assertEquals("a* b*", FoodSearchText.matchQuery("\"a\" -b*"))
        assertNull(FoodSearchText.matchQuery(""))
        assertNull(FoodSearchText.matchQuery(" ,. "))
    }
}
