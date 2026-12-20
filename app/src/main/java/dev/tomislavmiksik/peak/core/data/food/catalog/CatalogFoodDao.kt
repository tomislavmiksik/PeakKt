package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

/**
 * The catalogue's queries. Search and browse return USDA foods and Open Food Facts products in
 * one list (change 0019), ordered: generic USDA foods (Foundation first when searching), Open
 * Food Facts products, then USDA brand and restaurant entries; A–Z by the shown name within
 * each. [usda] and [off] switch each source on (1) or off (0) for the source chips.
 */
@Dao
interface CatalogFoodDao {

    @Query(
        "SELECT * FROM (" +
            "SELECT 0 AS kind, f.fdcId AS id, NULL AS code, f.name, f.nameHr, NULL AS brand, " +
            "f.kcal, f.protein, f.carbs, f.fat, " +
            "CASE WHEN f.isBrand THEN 2 ELSE 0 END AS grp, f.isFoundation AS foundation, f.sortEn AS sort " +
            "FROM catalog_food f JOIN catalog_food_fts ON f.fdcId = catalog_food_fts.rowid " +
            "WHERE catalog_food_fts MATCH :match AND f.hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, p.rowId, p.code, p.name, NULL, p.brand, p.kcal, p.protein, p.carbs, p.fat, " +
            "1, 0, p.sort " +
            "FROM catalog_product p JOIN catalog_product_fts ON p.rowId = catalog_product_fts.rowid " +
            "WHERE catalog_product_fts MATCH :match AND :off = 1" +
            ") ORDER BY grp, foundation DESC, sort",
    )
    fun searchEn(match: String, usda: Int, off: Int): PagingSource<Int, CatalogHit>

    @Query(
        "SELECT * FROM (" +
            "SELECT 0 AS kind, f.fdcId AS id, NULL AS code, f.name, f.nameHr, NULL AS brand, " +
            "f.kcal, f.protein, f.carbs, f.fat, " +
            "CASE WHEN f.isBrand THEN 2 ELSE 0 END AS grp, f.isFoundation AS foundation, f.sortHr AS sort " +
            "FROM catalog_food f JOIN catalog_food_fts ON f.fdcId = catalog_food_fts.rowid " +
            "WHERE catalog_food_fts MATCH :match AND f.hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, p.rowId, p.code, p.name, NULL, p.brand, p.kcal, p.protein, p.carbs, p.fat, " +
            "1, 0, p.sort " +
            "FROM catalog_product p JOIN catalog_product_fts ON p.rowId = catalog_product_fts.rowid " +
            "WHERE catalog_product_fts MATCH :match AND :off = 1" +
            ") ORDER BY grp, foundation DESC, sort",
    )
    fun searchHr(match: String, usda: Int, off: Int): PagingSource<Int, CatalogHit>

    /** Nothing typed: everything A–Z in the same groups. */
    @Query(
        "SELECT * FROM (" +
            "SELECT 0 AS kind, fdcId AS id, NULL AS code, name, nameHr, NULL AS brand, " +
            "kcal, protein, carbs, fat, CASE WHEN isBrand THEN 2 ELSE 0 END AS grp, sortEn AS sort " +
            "FROM catalog_food WHERE hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, rowId, code, name, NULL, brand, kcal, protein, carbs, fat, 1, sort " +
            "FROM catalog_product WHERE :off = 1" +
            ") ORDER BY grp, sort",
    )
    fun browseEn(usda: Int, off: Int): PagingSource<Int, CatalogHit>

    @Query(
        "SELECT * FROM (" +
            "SELECT 0 AS kind, fdcId AS id, NULL AS code, name, nameHr, NULL AS brand, " +
            "kcal, protein, carbs, fat, CASE WHEN isBrand THEN 2 ELSE 0 END AS grp, sortHr AS sort " +
            "FROM catalog_food WHERE hidden = 0 AND :usda = 1 " +
            "UNION ALL " +
            "SELECT 1, rowId, code, name, NULL, brand, kcal, protein, carbs, fat, 1, sort " +
            "FROM catalog_product WHERE :off = 1" +
            ") ORDER BY grp, sort",
    )
    fun browseHr(usda: Int, off: Int): PagingSource<Int, CatalogHit>

    @Query("SELECT * FROM catalog_food WHERE fdcId = :fdcId")
    suspend fun get(fdcId: Long): CatalogFood?

    /** An Open Food Facts product by barcode (change 0019). */
    @Query("SELECT * FROM catalog_product WHERE code = :code")
    suspend fun product(code: String): CatalogProduct?

    @Query("SELECT COUNT(*) FROM catalog_food")
    suspend fun count(): Int

    @Query("SELECT * FROM catalog_meta WHERE id = 1")
    suspend fun meta(): CatalogMeta?

    @Query("DELETE FROM catalog_food")
    suspend fun deleteAll()

    @Query("DELETE FROM catalog_product")
    suspend fun deleteAllProducts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<CatalogFood>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<CatalogProduct>)

    @Upsert
    suspend fun setMeta(meta: CatalogMeta)

    /** Replaces the whole catalogue in one transaction, so a search never sees half a list. */
    @Transaction
    suspend fun replaceAll(foods: List<CatalogFood>, products: List<CatalogProduct>, meta: CatalogMeta) {
        deleteAll()
        deleteAllProducts()
        foods.chunked(INSERT_CHUNK).forEach { insertAll(it) }
        products.chunked(INSERT_CHUNK).forEach { insertProducts(it) }
        setMeta(meta)
    }

    private companion object {
        const val INSERT_CHUNK = 500
    }
}
