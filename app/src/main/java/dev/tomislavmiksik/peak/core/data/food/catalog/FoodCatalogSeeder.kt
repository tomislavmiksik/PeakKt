package dev.tomislavmiksik.peak.core.data.food.catalog

import dev.tomislavmiksik.peak.core.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.decodeFromStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Which file to fill the catalogue from, for the foods and for the Croatian names: the bundled or
 * the downloaded one, whichever has the higher version (TOM-116).
 */
data class FoodCatalogSeedPlan(
    val foods: Pick,
    val namesHr: Pick,
    /** Open Food Facts products (change 0019); null when no manifest names them. */
    val offProducts: Pick? = null,
) {
    data class Pick(val origin: FoodListOrigin, val file: FoodListFile)

    /** Whether a catalogue filled from [meta] is older than this plan (or empty). */
    fun isNewerThan(meta: CatalogMeta?): Boolean =
        meta == null || foods.file.version != meta.foodsVersion ||
            namesHr.file.version != meta.namesHrVersion || (offProducts?.file?.version ?: 0) != meta.offVersion

    val isAllBundled: Boolean
        get() = foods.origin == FoodListOrigin.Bundled && namesHr.origin == FoodListOrigin.Bundled &&
            offProducts?.origin != FoodListOrigin.Downloaded

    companion object {
        fun of(bundled: FoodListManifest, downloaded: FoodListManifest?): FoodCatalogSeedPlan {
            fun pick(bundledFile: FoodListFile, downloadedFile: FoodListFile?) =
                if (downloadedFile != null && downloadedFile.version > bundledFile.version) {
                    Pick(FoodListOrigin.Downloaded, downloadedFile)
                } else {
                    Pick(FoodListOrigin.Bundled, bundledFile)
                }
            val off = when {
                bundled.offProducts != null -> pick(bundled.offProducts, downloaded?.offProducts)
                downloaded?.offProducts != null -> Pick(FoodListOrigin.Downloaded, downloaded.offProducts)
                else -> null
            }
            return FoodCatalogSeedPlan(
                foods = pick(bundled.foods, downloaded?.foods),
                namesHr = pick(bundled.namesHr, downloaded?.namesHr),
                offProducts = off,
            )
        }
    }
}

/**
 * Fills the catalogue database from the newest food list (TOM-116): on the first start, after the
 * catalogue file was lost (a restored backup leaves it out), and when a newer list arrives. Logged
 * foods are copies in Peak's own database, so replacing the catalogue never touches the person's
 * data. Callers wait on the same lock, so a search never starts on a half-filled catalogue.
 */
@Singleton
class FoodCatalogSeeder @Inject constructor(
    private val dao: CatalogFoodDao,
    private val store: FoodCatalogStore,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val lock = Mutex()

    /** Fills the catalogue if it is empty or older than the newest list. Returns whether it wrote. */
    suspend fun ensureSeeded(): Boolean = withContext(io) {
        lock.withLock {
            val plan = FoodCatalogSeedPlan.of(store.bundledManifest(), store.downloadedManifest())
            val meta = dao.meta()
            if (!plan.isNewerThan(meta) && dao.count() > 0) return@withLock false
            try {
                fill(plan)
            } catch (e: SerializationException) {
                // A broken download: fall back to the bundled list rather than an empty catalogue.
                if (plan.isAllBundled) throw e
                fill(FoodCatalogSeedPlan.of(store.bundledManifest(), null))
            }
            true
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    private suspend fun fill(plan: FoodCatalogSeedPlan) {
        val foods = store.open(plan.foods.origin, plan.foods.file.path)
            .use { FoodListJson.decodeFromStream<FoodListDocument>(it) }
        val names = store.open(plan.namesHr.origin, plan.namesHr.file.path)
            .use { FoodListJson.decodeFromStream<FoodNamesDocument>(it) }
        val products = plan.offProducts?.let { pick ->
            store.open(pick.origin, pick.file.path).use { FoodListJson.decodeFromStream<OffProductsDocument>(it) }
        }
        dao.replaceAll(
            foods = foods.foods.values.map { it.toCatalogFood(names.names[it.fdcId.toString()]) },
            products = products?.products?.map { (code, record) -> record.toCatalogProduct(code) }.orEmpty(),
            meta = CatalogMeta(
                foodsVersion = plan.foods.file.version,
                namesHrVersion = plan.namesHr.file.version,
                offVersion = plan.offProducts?.file?.version ?: 0,
            ),
        )
    }
}

internal fun FoodRecord.toCatalogFood(nameHr: String?): CatalogFood {
    val hr = nameHr?.takeIf { it.isNotBlank() }
    return CatalogFood(
        fdcId = fdcId,
        name = name,
        nameHr = hr,
        category = category,
        dataType = dataType,
        kcal = kcal,
        protein = protein,
        carbs = carbs,
        fat = fat,
        isBrand = brand,
        isFoundation = dataType == "Foundation",
        hidden = replacedBy != null,
        searchText = FoodSearchText.index(name, hr),
        sortEn = FoodSearchText.normalize(name),
        sortHr = FoodSearchText.normalize(hr ?: name),
    )
}

internal fun OffProductRecord.toCatalogProduct(code: String): CatalogProduct {
    val brand = brands?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    return CatalogProduct(
        code = code,
        name = name,
        brand = brand,
        quantity = quantity?.takeIf { it.isNotBlank() },
        kcal = kcal,
        protein = protein,
        carbs = carbs,
        fat = fat,
        searchText = FoodSearchText.index(name, brand),
        sort = FoodSearchText.normalize(name),
    )
}
