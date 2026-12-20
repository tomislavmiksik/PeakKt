package dev.tomislavmiksik.peak.core.data.food

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import dev.tomislavmiksik.peak.core.data.food.catalog.CatalogFood
import dev.tomislavmiksik.peak.core.data.food.catalog.CatalogFoodDao
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodCatalogSeeder
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodSearchText
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class FoodRepositoryImpl @Inject constructor(
    private val dao: CatalogFoodDao,
    private val seeder: FoodCatalogSeeder,
) : FoodRepository {

    override fun search(query: String, croatian: Boolean): Flow<PagingData<FoodItem>> = flow {
        // A first start fills the catalogue in the background; search waits rather than show nothing.
        seeder.ensureSeeded()
        val match = FoodSearchText.matchQuery(query)
        val pager = Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            when {
                match == null && croatian -> dao.browseHr()
                match == null -> dao.browseEn()
                croatian -> dao.searchHr(match)
                else -> dao.searchEn(match)
            }
        }
        emitAll(pager.flow.map { page -> page.map { it.toFoodItem() } })
    }

    private companion object {
        const val PAGE_SIZE = 40
    }
}

internal fun CatalogFood.toFoodItem() = FoodItem(
    id = fdcId,
    name = name,
    nameHr = nameHr,
    origin = FoodOrigin.Usda,
    kcalPer100g = kcal,
    per100g = MacroGrams(protein = protein, carb = carbs, fat = fat),
)
