package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import dev.tomislavmiksik.peak.core.data.local.entity.FoodSource
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {

    @Upsert
    suspend fun upsert(food: Food)

    /** Keeps logged entries (their food link is cleared) and removes the food from saved meals. */
    @Delete
    suspend fun delete(food: Food)

    @Insert
    suspend fun insert(food: Food): Long

    /** A catalogue food already copied here, by its source and catalogue ID (TOM-116). */
    @Query("SELECT * FROM food WHERE source = :source AND fdcId = :fdcId ORDER BY id LIMIT 1")
    suspend fun findBySourceId(source: FoodSource, fdcId: String): Food?

    /** A product logged before, by its barcode (change 0019). */
    @Query("SELECT * FROM food WHERE barcode = :barcode ORDER BY id LIMIT 1")
    suspend fun findByBarcode(barcode: String): Food?

    /** A food with exactly [name], for a food log import (TOM-151). */
    @Query("SELECT * FROM food WHERE name = :name ORDER BY id LIMIT 1")
    suspend fun findByName(name: String): Food?

    @Query("SELECT * FROM food WHERE id = :id")
    suspend fun getById(id: Long): Food?

    @Query("SELECT * FROM food WHERE isFavorite = 1 ORDER BY name")
    fun observeFavorites(): Flow<List<Food>>

    @Query("SELECT * FROM food WHERE name LIKE '%' || :query || '%' ORDER BY name")
    fun searchByName(query: String): Flow<List<Food>>
}
