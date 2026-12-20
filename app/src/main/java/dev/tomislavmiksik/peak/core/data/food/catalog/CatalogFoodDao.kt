package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface CatalogFoodDao {

    /** Every typed word as a prefix ([FoodSearchText.matchQuery]); generic, then Foundation, then A–Z. */
    @Query(
        "SELECT catalog_food.* FROM catalog_food JOIN catalog_food_fts " +
            "ON catalog_food.fdcId = catalog_food_fts.rowid " +
            "WHERE catalog_food_fts MATCH :match AND hidden = 0 " +
            "ORDER BY isBrand, isFoundation DESC, sortEn",
    )
    fun searchEn(match: String): PagingSource<Int, CatalogFood>

    @Query(
        "SELECT catalog_food.* FROM catalog_food JOIN catalog_food_fts " +
            "ON catalog_food.fdcId = catalog_food_fts.rowid " +
            "WHERE catalog_food_fts MATCH :match AND hidden = 0 " +
            "ORDER BY isBrand, isFoundation DESC, sortHr",
    )
    fun searchHr(match: String): PagingSource<Int, CatalogFood>

    /** Nothing typed: generic foods A–Z, then restaurant and brand entries. */
    @Query("SELECT * FROM catalog_food WHERE hidden = 0 ORDER BY isBrand, sortEn")
    fun browseEn(): PagingSource<Int, CatalogFood>

    @Query("SELECT * FROM catalog_food WHERE hidden = 0 ORDER BY isBrand, sortHr")
    fun browseHr(): PagingSource<Int, CatalogFood>

    @Query("SELECT * FROM catalog_food WHERE fdcId = :fdcId")
    suspend fun get(fdcId: Long): CatalogFood?

    @Query("SELECT COUNT(*) FROM catalog_food")
    suspend fun count(): Int

    @Query("SELECT * FROM catalog_meta WHERE id = 1")
    suspend fun meta(): CatalogMeta?

    @Query("DELETE FROM catalog_food")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<CatalogFood>)

    @Upsert
    suspend fun setMeta(meta: CatalogMeta)

    /** Replaces the whole catalogue in one transaction, so a search never sees half a list. */
    @Transaction
    suspend fun replaceAll(foods: List<CatalogFood>, meta: CatalogMeta) {
        deleteAll()
        foods.chunked(INSERT_CHUNK).forEach { insertAll(it) }
        setMeta(meta)
    }

    private companion object {
        const val INSERT_CHUNK = 500
    }
}
