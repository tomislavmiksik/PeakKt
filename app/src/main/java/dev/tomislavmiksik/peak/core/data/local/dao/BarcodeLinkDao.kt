package dev.tomislavmiksik.peak.core.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.tomislavmiksik.peak.core.data.local.entity.BarcodeLink
import dev.tomislavmiksik.peak.core.data.local.entity.Food

@Dao
interface BarcodeLinkDao {

    /** Links [link]'s barcode to its food, replacing an older link for the same barcode. */
    @Upsert
    suspend fun upsert(link: BarcodeLink)

    /** The food a barcode was linked to, or null. */
    @Query(
        "SELECT food.* FROM barcode_link JOIN food ON food.id = barcode_link.foodId " +
            "WHERE barcode_link.barcode = :barcode",
    )
    suspend fun foodFor(barcode: String): Food?
}
