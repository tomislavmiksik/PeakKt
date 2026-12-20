package dev.tomislavmiksik.peak.core.data.food.catalog

import android.content.Context
import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * The catalogue filled from the bundled food list (TOM-116), then searched and paged as Add food
 * does, on a real SQLite with FTS4.
 */
@RunWith(AndroidJUnit4::class)
class FoodCatalogSeederTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: FoodCatalogDatabase
    private lateinit var dao: CatalogFoodDao

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(context, FoodCatalogDatabase::class.java).build()
        dao = database.catalogFoodDao()
    }

    @After
    fun close() = database.close()

    @Test
    fun fillsOnce_fromTheBundledList_andAgainWhenANewerOneArrives() = runBlocking {
        val store = MemoryStore(AndroidFoodCatalogStore(context))
        val seeder = FoodCatalogSeeder(dao, store, Dispatchers.IO)

        assertTrue(seeder.ensureSeeded())
        assertEquals(8202, dao.count())
        val chicken = dao.get(2646170)!!
        assertEquals("Chicken, breast, boneless, skinless, raw", chicken.name)
        assertEquals("Pileća prsa, bez kosti i kože, sirova", chicken.nameHr)
        assertEquals(112.0, chicken.kcal, 1e-9)
        assertEquals(22.5, chicken.protein, 1e-9)
        assertEquals(CatalogMeta(foodsVersion = 1, namesHrVersion = 1, offVersion = 1), dao.meta())

        // Starting again writes nothing.
        assertFalse(seeder.ensureSeeded())

        // A downloaded list with a higher version replaces the catalogue.
        store.downloaded = FoodListManifest(
            FoodListFile(2, "usda-foods.json"),
            FoodListFile(1, "usda-foods-hr.json"),
            FoodListFile(1, "off-products.json"),
        )
        store.files["usda-foods.json"] = """
            {"version":2,"foods":{"1":{"fdcId":1,"dataType":"Foundation","name":"Test food, raw","kcal":50,"protein":1,"carbs":10,"fat":0}}}
        """.trimIndent()
        assertTrue(seeder.ensureSeeded())
        assertEquals(1, dao.count())
        assertEquals(CatalogMeta(foodsVersion = 2, namesHrVersion = 1, offVersion = 1), dao.meta())
    }

    @Test
    fun searchMatchesWordsInAnyOrder_inBothLanguages_andPagesThroughEverything() = runBlocking {
        FoodCatalogSeeder(dao, AndroidFoodCatalogStore(context), Dispatchers.IO).ensureSeeded()

        val reordered =
            firstPage(dao.searchEn(FoodSearchText.matchQuery("raw breast chicken")!!, usda = 1, off = 0), 40)
        assertTrue(reordered.any { it.id == 2646170L })
        val croatian = firstPage(dao.searchHr(FoodSearchText.matchQuery("pileca prsa sirova")!!, usda = 1, off = 0), 40)
        assertEquals(2646170L, croatian.first().id)
        assertTrue(firstPage(dao.searchEn(FoodSearchText.matchQuery("xyzzy")!!, usda = 1, off = 1), 40).isEmpty())

        // Generic foods before restaurant and brand entries.
        val fried = firstPage(dao.searchEn(FoodSearchText.matchQuery("fried chicken")!!, usda = 1, off = 0), 200)
            .map { dao.get(it.id)!!.isBrand }
        val firstBrand = fried.indexOfFirst { it }
        assertTrue(firstBrand > 0)
        assertTrue(fried.drop(firstBrand).all { it })

        // Open Food Facts products (change 0019): found by name and brand, after generic USDA foods,
        // and left out by the USDA chip.
        val skyr = firstPage(dao.searchEn(FoodSearchText.matchQuery("skyr natur")!!, usda = 1, off = 1), 200)
        val bregov = skyr.single { it.code == "3850108031454" }
        assertEquals(CatalogHit.OFF, bregov.kind)
        assertEquals(62.0, bregov.kcal, 0.001)
        assertTrue(skyr.takeWhile { it.kind == CatalogHit.USDA }.none { dao.get(it.id)!!.isBrand })
        assertTrue(firstPage(dao.searchEn(FoodSearchText.matchQuery("bregov")!!, usda = 1, off = 0), 40).isEmpty())
        assertEquals("Skyr natur", dao.product("3850108031454")?.name)

        // Browse: A–Z, generic first; every visible food comes through the pages.
        val browse = dao.browseEn(usda = 1, off = 0)
        var key: Int? = null
        val all = mutableListOf<CatalogHit>()
        do {
            val page = browse.load(PagingSource.LoadParams.Append(key ?: 0, 500, false)) as PagingSource.LoadResult.Page
            all += page.data
            key = page.nextKey
        } while (key != null)
        assertEquals(listOf("Abiyuch, raw", "Acerola juice, raw"), all.take(2).map { it.name })
        assertEquals(8000, all.size)
        assertEquals(all.size, all.map { it.id }.toSet().size)
    }

    private suspend fun firstPage(source: PagingSource<Int, CatalogHit>, size: Int): List<CatalogHit> =
        (source.load(PagingSource.LoadParams.Refresh(null, size, false)) as PagingSource.LoadResult.Page).data

    /** The bundled files, plus downloaded ones held in memory. */
    private class MemoryStore(private val bundled: FoodCatalogStore) : FoodCatalogStore {
        var downloaded: FoodListManifest? = null
        val files = mutableMapOf<String, String>()

        override fun bundledManifest() = bundled.bundledManifest()
        override fun downloadedManifest() = downloaded
        override fun open(origin: FoodListOrigin, path: String): InputStream = when (origin) {
            FoodListOrigin.Bundled -> bundled.open(origin, path)
            FoodListOrigin.Downloaded -> ByteArrayInputStream(files.getValue(path).toByteArray())
        }

        override fun saveDownloaded(path: String, bytes: ByteArray) {
            files[path] = bytes.decodeToString()
        }

        override fun saveDownloadedManifest(manifest: FoodListManifest) {
            downloaded = manifest
        }
    }
}
