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
@Suppress("TooManyFunctions") // One query per use; the catalogue has no other DAO.
interface CatalogFoodDao {

    @Query(CatalogSql.SEARCH_EN)
    fun searchEn(match: String, usda: Int, off: Int): PagingSource<Int, CatalogHit>

    @Query(CatalogSql.SEARCH_HR)
    fun searchHr(match: String, usda: Int, off: Int): PagingSource<Int, CatalogHit>

    /** Nothing typed: everything A–Z in the same groups. */
    @Query(CatalogSql.BROWSE_EN)
    fun browseEn(usda: Int, off: Int): PagingSource<Int, CatalogHit>

    @Query(CatalogSql.BROWSE_HR)
    fun browseHr(usda: Int, off: Int): PagingSource<Int, CatalogHit>

    @Query("SELECT * FROM catalog_food WHERE fdcId = :fdcId")
    suspend fun get(fdcId: Long): CatalogFood?

    /** A built-in food with exactly [name] in English, shown ones first (TOM-151's food log import). */
    @Query("SELECT * FROM catalog_food WHERE name = :name ORDER BY hidden, fdcId LIMIT 1")
    suspend fun findByName(name: String): CatalogFood?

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
