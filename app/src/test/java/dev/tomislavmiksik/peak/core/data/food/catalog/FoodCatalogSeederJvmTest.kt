package dev.tomislavmiksik.peak.core.data.food.catalog

import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.food
import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.foods
import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.names
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Filling the catalogue (TOM-116): which list wins, and the bundled file parses as the app reads it. */
class FoodCatalogSeederJvmTest {

    private val dispatcher = StandardTestDispatcher()
    private val dao = FakeCatalogFoodDao()

    @Test
    fun `the seed plan takes the downloaded file only when its version is higher`() {
        val bundled = FoodListManifest(FoodListFile(3, "a.json"), FoodListFile(2, "b.json"))
        assertEquals(
            FoodCatalogSeedPlan(
                FoodCatalogSeedPlan.Pick(FoodListOrigin.Bundled, FoodListFile(3, "a.json")),
                FoodCatalogSeedPlan.Pick(FoodListOrigin.Bundled, FoodListFile(2, "b.json")),
            ),
            FoodCatalogSeedPlan.of(bundled, null),
        )
        // An app update can bundle a newer list than an old download.
        val downloaded = FoodListManifest(FoodListFile(2, "a.json"), FoodListFile(4, "b.json"))
        val plan = FoodCatalogSeedPlan.of(bundled, downloaded)
        assertEquals(FoodListOrigin.Bundled, plan.foods.origin)
        assertEquals(FoodListOrigin.Downloaded, plan.namesHr.origin)
        assertEquals(4, plan.namesHr.file.version)

        assertTrue(plan.isNewerThan(null))
        assertTrue(plan.isNewerThan(CatalogMeta(foodsVersion = 3, namesHrVersion = 2)))
        assertFalse(plan.isNewerThan(CatalogMeta(foodsVersion = 3, namesHrVersion = 4)))
    }

    @Test
    fun `fills once, hides replaced rows and links Croatian names`() = runTest(dispatcher) {
        val store = FakeFoodCatalogStore(
            bundledFiles = mutableMapOf(
                "usda-foods.json" to foods(
                    1,
                    food(1, "Chicken, breast, raw"),
                    food(2, "Chicken, breast, old", extra = ""","replacedBy":1"""),
                    food(3, "KFC, Fried Chicken", extra = ""","brand":true"""),
                ),
                "usda-foods-hr.json" to names(1, 1L to "Pileća prsa, sirova"),
            ),
        )
        val seeder = FoodCatalogSeeder(dao, store, dispatcher)

        assertTrue(seeder.ensureSeeded())
        assertFalse(seeder.ensureSeeded())
        assertEquals(1, dao.replaceCount)

        val chicken = dao.foods.getValue(1)
        assertEquals("Pileća prsa, sirova", chicken.nameHr)
        assertEquals("chicken breast raw pileca prsa sirova", chicken.searchText)
        assertEquals("pileca prsa sirova", chicken.sortHr)
        assertTrue(chicken.isFoundation)
        assertFalse(chicken.hidden)
        assertTrue(dao.foods.getValue(2).hidden)
        assertTrue(dao.foods.getValue(3).isBrand)
        assertEquals("kfc fried chicken", dao.foods.getValue(3).sortHr)
    }

    @Test
    fun `a broken download falls back to the bundled list`() = runTest(dispatcher) {
        val store = FakeFoodCatalogStore(
            bundledFiles = mutableMapOf(
                "usda-foods.json" to foods(1, food(1, "Chicken, breast, raw")),
                "usda-foods-hr.json" to names(1),
            ),
        )
        store.downloaded = FoodListManifest(FoodListFile(2, "usda-foods.json"), FoodListFile(1, "usda-foods-hr.json"))
        store.downloadedFiles["usda-foods.json"] = "{not json"

        assertTrue(FoodCatalogSeeder(dao, store, dispatcher).ensureSeeded())
        assertEquals(setOf(1L), dao.foods.keys)
        assertEquals(CatalogMeta(foodsVersion = 1, namesHrVersion = 1), dao.meta)
    }

    @Test
    fun `the bundled list parses with every food and the test chicken`() = runTest(dispatcher) {
        val assets = File("src/main/assets/foods")
        val store = FakeFoodCatalogStore(
            bundledFiles = mutableMapOf(
                "usda-foods.json" to File(assets, "usda-foods.json").readText(),
                "usda-foods-hr.json" to File(assets, "usda-foods-hr.json").readText(),
            ),
        )
        FoodCatalogSeeder(dao, store, dispatcher).ensureSeeded()

        assertEquals(8202, dao.foods.size)
        assertEquals(8000, dao.foods.values.count { !it.hidden })
        val chicken = dao.foods.getValue(2646170)
        assertEquals("Chicken, breast, boneless, skinless, raw", chicken.name)
        assertEquals("Pileća prsa, bez kosti i kože, sirova", chicken.nameHr)
        assertEquals(112.0, chicken.kcal, 1e-9)
        assertEquals(22.5, chicken.protein, 1e-9)
        assertEquals(0.0, chicken.carbs, 1e-9)
        assertEquals(1.93, chicken.fat, 1e-9)
        // Browse order: generic foods A–Z first.
        val browse = dao.foods.values.filter { !it.hidden }.sortedWith(compareBy({ it.isBrand }, { it.sortEn }))
        assertEquals(listOf("Abiyuch, raw", "Acerola juice, raw"), browse.take(2).map { it.name })

        // The manifest the app reads first names these files and versions.
        val manifest = FoodListJson.decodeFromString<FoodListManifest>(File(assets, "manifest.json").readText())
        assertEquals(
            FoodListManifest(
                FoodListFile(1, "usda-foods.json"),
                FoodListFile(1, "usda-foods-hr.json"),
                FoodListFile(1, "off-products.json"),
            ),
            manifest,
        )

        // The offline Open Food Facts products (change 0019), with the flows' Skyr.
        val products = FoodListJson.decodeFromString<OffProductsDocument>(File(assets, "off-products.json").readText())
        assertEquals(14273, products.products.size)
        val skyr = products.products.getValue("3850108031454").toCatalogProduct("3850108031454")
        assertEquals("Skyr natur", skyr.name)
        assertEquals("z bregov", skyr.brand)
        assertEquals(62.0, skyr.kcal, 1e-9)
        assertTrue(products.products.keys.all { it.all(Char::isDigit) })
    }
}
