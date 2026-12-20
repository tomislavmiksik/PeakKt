package dev.tomislavmiksik.peak.core.data.food.catalog

import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.food
import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.foods
import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.names
import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.offProduct
import dev.tomislavmiksik.peak.core.data.food.catalog.FakeFoodCatalogStore.Companion.offProducts
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

/** Food list updates without an app release (TOM-116, F1), against a fake server. */
class FoodCatalogUpdaterTest {

    private val dispatcher = StandardTestDispatcher()
    private val dao = FakeCatalogFoodDao()
    private val store = FakeFoodCatalogStore(
        bundledFiles = mutableMapOf(
            "usda-foods.json" to foods(1, food(2646170, "Chicken, breast, boneless, skinless, raw", kcal = 112.0)),
            "usda-foods-hr.json" to names(1, 2646170L to "Pileća prsa"),
        ),
    )
    private val seeder = FoodCatalogSeeder(dao, store, dispatcher)

    /** The server's files; a missing one is a 404. */
    private val server = mutableMapOf<String, String>()
    private val fetched = mutableListOf<String>()
    private var unreachable = false
    private val remote = FoodListRemote { path ->
        fetched += path
        if (unreachable) throw IOException("Unable to resolve host")
        server[path]?.toByteArray()
    }

    private fun updater(url: String = "https://food.example") =
        FoodCatalogUpdater(url, remote, store, seeder, dispatcher)

    private fun manifest(foods: Int, foodsPath: String, names: Int, namesPath: String) =
        """{"foods":{"version":$foods,"path":"$foodsPath"},"namesHr":{"version":$names,"path":"$namesPath"}}"""

    @Test
    fun `a newer food list on the server replaces the bundled one, names stay`() = runTest(dispatcher) {
        seeder.ensureSeeded()
        server["manifest.json"] = manifest(2, "foods-2.json", 1, "names-1.json")
        server["foods-2.json"] = foods(2, food(2646170, "Chicken, breast, boneless, skinless, raw", kcal = 120.0))

        assertEquals(FoodCatalogUpdater.Result.Updated, updater().update())

        assertEquals(listOf("manifest.json", "foods-2.json"), fetched)
        assertEquals(120.0, dao.foods.getValue(2646170).kcal, 1e-9)
        assertEquals("Pileća prsa", dao.foods.getValue(2646170).nameHr)
        assertEquals(CatalogMeta(foodsVersion = 2, namesHrVersion = 1), dao.meta)

        // The next start finds nothing newer.
        fetched.clear()
        assertEquals(FoodCatalogUpdater.Result.UpToDate, updater().update())
        assertEquals(listOf("manifest.json"), fetched)
    }

    @Test
    fun `newer Croatian names alone download only the names`() = runTest(dispatcher) {
        server["manifest.json"] = manifest(1, "foods-1.json", 2, "names-2.json")
        server["names-2.json"] = names(2, 2646170L to "Pileća prsa, bez kosti i kože, sirova")

        assertEquals(FoodCatalogUpdater.Result.Updated, updater().update())

        assertEquals(listOf("manifest.json", "names-2.json"), fetched)
        assertEquals("Pileća prsa, bez kosti i kože, sirova", dao.foods.getValue(2646170).nameHr)
        assertEquals(CatalogMeta(foodsVersion = 1, namesHrVersion = 2), dao.meta)
    }

    @Test
    fun `without an address nothing is fetched`() = runTest(dispatcher) {
        seeder.ensureSeeded()
        assertEquals(FoodCatalogUpdater.Result.Off, updater(url = "").update())
        assertEquals(emptyList<String>(), fetched)
        assertEquals(CatalogMeta(foodsVersion = 1, namesHrVersion = 1), dao.meta)
    }

    @Test
    fun `an unreachable server or a bad file keeps the list`() = runTest(dispatcher) {
        seeder.ensureSeeded()
        unreachable = true
        assertEquals(FoodCatalogUpdater.Result.Failed, updater().update())

        unreachable = false
        server["manifest.json"] = manifest(2, "foods-2.json", 1, "n.json")
        server["foods-2.json"] = foods(3, food(1, "Wrong version"))
        assertEquals(FoodCatalogUpdater.Result.Failed, updater().update())
        server["foods-2.json"] = "<html>Not the file</html>"
        assertEquals(FoodCatalogUpdater.Result.Failed, updater().update())
        server.remove("foods-2.json")
        assertEquals(FoodCatalogUpdater.Result.Failed, updater().update())

        assertNull(store.downloaded)
        assertEquals(CatalogMeta(foodsVersion = 1, namesHrVersion = 1), dao.meta)
        assertEquals(112.0, dao.foods.getValue(2646170).kcal, 1e-9)
    }

    @Test
    fun `newer offline Open Food Facts products download without a release (change 0019)`() = runTest(dispatcher) {
        val withProducts = FakeFoodCatalogStore(
            bundled = FoodListManifest(
                foods = FoodListFile(1, "usda-foods.json"),
                namesHr = FoodListFile(1, "usda-foods-hr.json"),
                offProducts = FoodListFile(1, "off-products.json"),
            ),
            bundledFiles = mutableMapOf(
                "usda-foods.json" to foods(1, food(2646170, "Chicken, breast, boneless, skinless, raw")),
                "usda-foods-hr.json" to names(1),
                "off-products.json" to offProducts(1, offProduct("3850108031454", "Skyr natur")),
            ),
        )
        val seeder = FoodCatalogSeeder(dao, withProducts, dispatcher)
        seeder.ensureSeeded()
        assertEquals("z bregov", dao.products.getValue("3850108031454").brand)
        assertEquals(CatalogMeta(foodsVersion = 1, namesHrVersion = 1, offVersion = 1), dao.meta)

        server["manifest.json"] = """{"foods":{"version":1,"path":"usda-foods.json"},""" +
            """"namesHr":{"version":1,"path":"usda-foods-hr.json"},"offProducts":{"version":2,"path":"off-2.json"}}"""
        server["off-2.json"] = offProducts(
            2,
            offProduct("3850108031454", "Skyr natur", kcal = 63.0),
            offProduct("3858881234567", "Jogurt"),
        )

        val result = FoodCatalogUpdater("https://food.example", remote, withProducts, seeder, dispatcher).update()

        assertEquals(FoodCatalogUpdater.Result.Updated, result)
        assertEquals(listOf("manifest.json", "off-2.json"), fetched)
        assertEquals(63.0, dao.products.getValue("3850108031454").kcal, 1e-9)
        assertEquals(2, dao.products.size)
        assertEquals(1, dao.foods.size)
        assertEquals(CatalogMeta(foodsVersion = 1, namesHrVersion = 1, offVersion = 2), dao.meta)
    }
}
