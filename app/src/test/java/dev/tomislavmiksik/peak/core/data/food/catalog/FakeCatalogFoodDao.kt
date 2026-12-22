package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.paging.PagingSource

/** The catalogue table in memory, for what the seeder and updater use; search needs SQLite (instrumented tests). */
class FakeCatalogFoodDao : CatalogFoodDao {
    val foods = mutableMapOf<Long, CatalogFood>()
    val products = mutableMapOf<String, CatalogProduct>()
    var meta: CatalogMeta? = null
    var replaceCount = 0

    override fun searchEn(match: String, usda: Int, off: Int): PagingSource<Int, CatalogHit> = error("Needs SQLite")
    override fun searchHr(match: String, usda: Int, off: Int): PagingSource<Int, CatalogHit> = error("Needs SQLite")
    override fun browseEn(usda: Int, off: Int): PagingSource<Int, CatalogHit> = error("Needs SQLite")
    override fun browseHr(usda: Int, off: Int): PagingSource<Int, CatalogHit> = error("Needs SQLite")
    override suspend fun get(fdcId: Long): CatalogFood? = foods[fdcId]
    override suspend fun findByName(name: String): CatalogFood? =
        foods.values.filter { it.name == name }.sortedWith(compareBy({ it.hidden }, { it.fdcId })).firstOrNull()
    override suspend fun product(code: String): CatalogProduct? = products[code]
    override suspend fun count(): Int = foods.size
    override suspend fun meta(): CatalogMeta? = meta
    override suspend fun deleteAll() = foods.clear()
    override suspend fun deleteAllProducts() = products.clear()
    override suspend fun insertProducts(products: List<CatalogProduct>) {
        products.forEach { this.products[it.code] = it }
    }
    override suspend fun insertAll(foods: List<CatalogFood>) {
        foods.forEach { this.foods[it.fdcId] = it }
    }

    override suspend fun setMeta(meta: CatalogMeta) {
        this.meta = meta
    }

    override suspend fun replaceAll(foods: List<CatalogFood>, products: List<CatalogProduct>, meta: CatalogMeta) {
        replaceCount++
        deleteAll()
        deleteAllProducts()
        insertAll(foods)
        insertProducts(products)
        setMeta(meta)
    }
}

/** Bundled files from `src/main/assets/foods` (or given text), and downloaded ones in memory. */
class FakeFoodCatalogStore(
    private val bundled: FoodListManifest = FoodListManifest(
        foods = FoodListFile(1, "usda-foods.json"),
        namesHr = FoodListFile(1, "usda-foods-hr.json"),
    ),
    val bundledFiles: MutableMap<String, String> = mutableMapOf(),
) : FoodCatalogStore {
    var downloaded: FoodListManifest? = null
    val downloadedFiles = mutableMapOf<String, String>()

    override fun bundledManifest() = bundled
    override fun downloadedManifest() = downloaded
    override fun open(origin: FoodListOrigin, path: String) = when (origin) {
        FoodListOrigin.Bundled -> bundledFiles.getValue(path).byteInputStream()
        FoodListOrigin.Downloaded -> downloadedFiles.getValue(path).byteInputStream()
    }

    override fun saveDownloaded(path: String, bytes: ByteArray) {
        downloadedFiles[path] = bytes.decodeToString()
    }

    override fun saveDownloadedManifest(manifest: FoodListManifest) {
        downloaded = manifest
    }

    companion object {
        fun foods(version: Int, vararg records: String) =
            """{"version":$version,"foods":{${records.joinToString(",")}}}"""

        fun food(fdcId: Long, name: String, kcal: Double = 100.0, extra: String = "") =
            """"$fdcId":{"fdcId":$fdcId,"dataType":"Foundation","name":"$name",""" +
                """"kcal":$kcal,"protein":10,"carbs":5,"fat":2$extra}"""

        fun offProducts(version: Int, vararg records: String) =
            """{"version":$version,"products":{${records.joinToString(",")}}}"""

        fun offProduct(code: String, name: String, kcal: Double = 62.0) =
            """"$code":{"name":"$name","brands":"z bregov, Ljubljanske","kcal":$kcal,""" +
                """"protein":11,"carbs":4,"fat":0.2}"""

        fun names(version: Int, vararg pairs: Pair<Long, String>) =
            """{"version":$version,"names":{${pairs.joinToString(",") { (id, name) -> "\"$id\":\"$name\"" }}}}"""
    }
}
