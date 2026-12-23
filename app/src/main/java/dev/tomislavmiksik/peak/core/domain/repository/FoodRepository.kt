package dev.tomislavmiksik.peak.core.domain.repository

import androidx.paging.PagingData
import dev.tomislavmiksik.peak.core.domain.model.BarcodeResult
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodSourceFilter
import dev.tomislavmiksik.peak.core.domain.model.OnlineFoods
import kotlinx.coroutines.flow.Flow

/**
 * The foods Add food searches (TOM-116): the built-in USDA foods and the offline Open Food Facts
 * products on the phone, Open Food Facts online for anything missing, and barcodes
 * (change 0019).
 */
interface FoodRepository {

    /**
     * Foods matching every typed word as the start of a word in either name, generic USDA foods
     * first, then Open Food Facts products, then USDA brand entries; everything A–Z when
     * [query] is blank. Sorted by the name shown: Croatian when [croatian]. Waits for the
     * catalogue to be filled on a first start.
     */
    fun search(
        query: String,
        croatian: Boolean,
        source: FoodSourceFilter = FoodSourceFilter.All,
    ): Flow<PagingData<FoodItem>>

    /** A barcode: linked on this phone, logged before, offline products, then online. */
    suspend fun lookupBarcode(code: String): BarcodeResult

    /** Open Food Facts' online search for [terms]; one request. */
    suspend fun searchOnline(terms: String): OnlineFoods

    /**
     * The photo of an Open Food Facts product for its sheet (change 0024): the one its online
     * answer carried, else read from Open Food Facts by barcode. Null for other foods, a product
     * without a photo, or when Open Food Facts can't be reached.
     */
    suspend fun photoUrl(food: FoodItem): String?

    /**
     * Peak's own food IDs for the [names] a food log import has (TOM-151): a food in Peak's
     * database with exactly that name, else a built-in USDA food with exactly that English name,
     * copied into Peak's database as logging it would. Names without a match are left out.
     */
    suspend fun localFoodIdsByName(names: Set<String>): Map<String, Long>

    /** [food]'s ID in Peak's own database, copying a catalogue food there as logging it would (TOM-117). */
    suspend fun localFoodId(food: FoodItem): Long

    /** Remembers that [code] is the food [foodId] in Peak's own database. */
    suspend fun linkBarcode(code: String, foodId: Long)
}
