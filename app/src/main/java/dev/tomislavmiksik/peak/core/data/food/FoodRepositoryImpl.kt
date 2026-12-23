package dev.tomislavmiksik.peak.core.data.food

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import dev.tomislavmiksik.peak.core.data.food.catalog.CatalogHit
import dev.tomislavmiksik.peak.core.data.food.catalog.CatalogProduct
import dev.tomislavmiksik.peak.core.data.food.catalog.CatalogSearchQueries
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodCatalogSeeder
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodSearchText
import dev.tomislavmiksik.peak.core.data.food.off.OffProduct
import dev.tomislavmiksik.peak.core.data.food.off.OffResult
import dev.tomislavmiksik.peak.core.data.food.off.OpenFoodFactsClient
import dev.tomislavmiksik.peak.core.data.local.dao.BarcodeLinkDao
import dev.tomislavmiksik.peak.core.data.local.dao.FoodDao
import dev.tomislavmiksik.peak.core.data.local.entity.BarcodeLink
import dev.tomislavmiksik.peak.core.data.local.entity.Food
import dev.tomislavmiksik.peak.core.data.local.entity.FoodSource
import dev.tomislavmiksik.peak.core.domain.model.BarcodeResult
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.FoodSourceFilter
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.OnlineFoods
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

class FoodRepositoryImpl @Inject constructor(
    private val catalog: CatalogSearchQueries,
    private val seeder: FoodCatalogSeeder,
    private val foodDao: FoodDao,
    private val links: BarcodeLinkDao,
    private val off: OpenFoodFactsClient,
    private val clock: Clock,
) : FoodRepository {

    override fun search(query: String, croatian: Boolean, source: FoodSourceFilter): Flow<PagingData<FoodItem>> =
        flow {
            // A first start fills the catalogue in the background; search waits rather than show nothing.
            seeder.ensureSeeded()
            val match = FoodSearchText.matchQuery(query)
            val usda = if (source == FoodSourceFilter.OpenFoodFacts) 0 else 1
            val products = if (source == FoodSourceFilter.Usda) 0 else 1
            // Every keystroke searches (change 0024); the caller's flatMapLatest cancels the older
            // search, and these sources stop its query rather than let it run on.
            val pager = Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
                catalog.pagingSource(match, croatian, usda, products)
            }
            emitAll(pager.flow.map { page -> page.map { it.toFoodItem() } })
        }

    override suspend fun lookupBarcode(code: String): BarcodeResult {
        val onPhone = (links.foodFor(code) ?: foodDao.findByBarcode(code))?.toFoodItem()
            ?: run {
                seeder.ensureSeeded()
                catalog.product(code)?.toFoodItem()
            }
        if (onPhone != null) return BarcodeResult.Found(onPhone)
        return when (val online = off.product(code)) {
            is OffResult.Found -> BarcodeResult.Found(online.value.toFoodItem())
            OffResult.NotFound -> BarcodeResult.NotFound(code)
            OffResult.Unreachable -> BarcodeResult.Unreachable(code)
        }
    }

    override suspend fun searchOnline(terms: String): OnlineFoods = when (val result = off.search(terms)) {
        is OffResult.Found -> OnlineFoods.Found(result.value.map { it.toFoodItem() })
        else -> OnlineFoods.Unreachable
    }

    override suspend fun photoUrl(food: FoodItem): String? {
        if (food.origin != FoodOrigin.OpenFoodFacts) return null
        return food.imageUrl ?: food.barcode?.let { off.photoUrl(it) }
    }

    override suspend fun linkBarcode(code: String, foodId: Long) {
        links.upsert(BarcodeLink(barcode = code, foodId = foodId, createdAt = clock.instant()))
    }

    override suspend fun localFoodId(food: FoodItem): Long = foodDao.localIdOf(food)

    override suspend fun localFoodIdsByName(names: Set<String>): Map<String, Long> {
        if (names.isEmpty()) return emptyMap()
        seeder.ensureSeeded()
        return names.mapNotNull { name ->
            val id = foodDao.findByName(name)?.id ?: catalog.foodByName(name)?.let { built ->
                foodDao.findBySourceId(FoodSource.USDA, built.fdcId.toString())?.id ?: foodDao.insert(
                    Food(
                        name = built.name,
                        nameHr = built.nameHr,
                        kcalPer100g = built.kcal,
                        proteinPer100g = built.protein,
                        carbPer100g = built.carbs,
                        fatPer100g = built.fat,
                        source = FoodSource.USDA,
                        fdcId = built.fdcId.toString(),
                    ),
                )
            }
            id?.let { name to it }
        }.toMap()
    }

    private companion object {
        const val PAGE_SIZE = 40
    }
}

internal fun CatalogHit.toFoodItem() = FoodItem(
    id = id,
    name = name,
    nameHr = nameHr,
    origin = if (kind == CatalogHit.OFF) FoodOrigin.OpenFoodFacts else FoodOrigin.Usda,
    kcalPer100g = kcal,
    per100g = MacroGrams(protein = protein, carb = carbs, fat = fat),
    barcode = code,
    brand = brand,
)

internal fun CatalogProduct.toFoodItem() = FoodItem(
    id = rowId,
    name = name,
    nameHr = null,
    origin = FoodOrigin.OpenFoodFacts,
    kcalPer100g = kcal,
    per100g = MacroGrams(protein = protein, carb = carbs, fat = fat),
    barcode = code,
    brand = brand,
)

internal fun OffProduct.toFoodItem() = FoodItem(
    id = 0,
    name = name,
    nameHr = nameHr,
    origin = FoodOrigin.OpenFoodFacts,
    kcalPer100g = kcal,
    per100g = MacroGrams(protein = protein, carb = carbs, fat = fat),
    barcode = code,
    brand = brand,
    imageUrl = imageUrl,
)

/**
 * A food from Peak's own database, as Add food shows it: a USDA food by its fdcId and an Open Food
 * Facts product by its barcode, so logging it finds the same row again; anything else by its
 * local ID.
 */
internal fun Food.toFoodItem() = FoodItem(
    id = when {
        source == FoodSource.USDA && fdcId != null -> fdcId.toLongOrNull() ?: id
        else -> id
    },
    name = name,
    nameHr = nameHr,
    origin = when {
        source == FoodSource.USDA && fdcId?.toLongOrNull() != null -> FoodOrigin.Usda
        source == FoodSource.OFF && barcode != null -> FoodOrigin.OpenFoodFacts
        else -> FoodOrigin.Custom
    },
    kcalPer100g = kcalPer100g,
    per100g = MacroGrams(protein = proteinPer100g, carb = carbPer100g, fat = fatPer100g),
    barcode = barcode,
    brand = null,
)
