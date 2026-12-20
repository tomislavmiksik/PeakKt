package dev.tomislavmiksik.peak.core.domain.repository

import androidx.paging.PagingData
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import kotlinx.coroutines.flow.Flow

/**
 * The foods Add food searches (TOM-116). Today that is the built-in USDA catalogue on the phone;
 * remote sources (Open Food Facts, TOM-106) plug in behind this interface without screen changes.
 */
interface FoodRepository {

    /**
     * Foods matching every typed word as the start of a word in either name, generic foods first;
     * all foods A–Z when [query] is blank. Sorted by the name shown: Croatian when [croatian].
     * Waits for the catalogue to be filled on a first start.
     */
    fun search(query: String, croatian: Boolean): Flow<PagingData<FoodItem>>
}
