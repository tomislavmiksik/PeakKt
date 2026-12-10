package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {

    @Upsert
    suspend fun upsert(food: Food)

    /** Keeps logged entries (their food link is cleared) and removes the food from saved meals. */
    @Delete
    suspend fun delete(food: Food)

    @Query("SELECT * FROM food WHERE id = :id")
    suspend fun getById(id: Long): Food?

    @Query("SELECT * FROM food WHERE isFavorite = 1 ORDER BY name")
    fun observeFavorites(): Flow<List<Food>>

    @Query("SELECT * FROM food WHERE name LIKE '%' || :query || '%' ORDER BY name")
    fun searchByName(query: String): Flow<List<Food>>
}
