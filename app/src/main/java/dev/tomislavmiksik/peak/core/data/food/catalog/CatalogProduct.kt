package dev.tomislavmiksik.peak.core.data.food.catalog

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An Open Food Facts product in the catalogue (change 0019), values per 100 g. [code] is its
 * barcode; [rowId] is the row the search table points at.
 */
@Entity(tableName = "catalog_product", indices = [Index(value = ["code"], unique = true)])
data class CatalogProduct(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val code: String,
    val name: String,
    val brand: String?,
    val quantity: String?,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val searchText: String,
    val sort: String,
)

@Fts4(contentEntity = CatalogProduct::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "catalog_product_fts")
data class CatalogProductFts(val searchText: String)

/**
 * One search row from either source (change 0019): [kind] [USDA] with [id] the fdcId, or [OFF]
 * with [code] the barcode.
 */
data class CatalogHit(
    val kind: Int,
    val id: Long,
    val code: String?,
    val name: String,
    val nameHr: String?,
    val brand: String?,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
) {
    companion object {
        const val USDA = 0
        const val OFF = 1
    }
}
