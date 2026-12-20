package dev.tomislavmiksik.peak.core.data.food.catalog

import dev.tomislavmiksik.peak.core.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named

/** Fetches a file of the food list server; null when the server says it isn't there. */
fun interface FoodListRemote {
    @Throws(IOException::class)
    suspend fun fetch(path: String): ByteArray?
}

/**
 * Checks the food list server for newer foods or Croatian names at start, downloads what is newer
 * and fills the catalogue from it (TOM-116, F1). Off while the build has no address
 * ([baseUrl] empty). A failed check changes nothing: the catalogue keeps what it has.
 */
class FoodCatalogUpdater @Inject constructor(
    @Named(FOOD_CATALOG_URL) private val baseUrl: String,
    private val remote: FoodListRemote,
    private val store: FoodCatalogStore,
    private val seeder: FoodCatalogSeeder,
    @IoDispatcher private val io: CoroutineDispatcher,
) {

    /** What a check did, for logs and tests. */
    enum class Result { Off, UpToDate, Updated, Failed }

    suspend fun update(): Result = withContext(io) {
        if (baseUrl.isBlank()) return@withContext Result.Off
        try {
            val manifestBytes = remote.fetch(MANIFEST) ?: return@withContext Result.Failed
            val offered = FoodListJson.decodeFromString<FoodListManifest>(manifestBytes.decodeToString())
            if (downloadNewer(offered)) {
                seeder.ensureSeeded()
                Result.Updated
            } else {
                Result.UpToDate
            }
        } catch (_: IOException) {
            Result.Failed
        } catch (_: SerializationException) {
            Result.Failed
        } catch (_: IllegalArgumentException) {
            Result.Failed
        }
    }

    /** Downloads the files [offered] has newer than the phone's; false when there are none. */
    private suspend fun downloadNewer(offered: FoodListManifest): Boolean {
        val plan = FoodCatalogSeedPlan.of(store.bundledManifest(), store.downloadedManifest())
        val newFoods = offered.foods.takeIf { it.version > plan.foods.file.version }
        val newNames = offered.namesHr.takeIf { it.version > plan.namesHr.file.version }
        val newProducts = offered.offProducts?.takeIf { it.version > (plan.offProducts?.file?.version ?: 0) }
        if (newFoods == null && newNames == null && newProducts == null) return false

        newFoods?.let { download(it) { bytes -> FoodListJson.decodeFromString<FoodListDocument>(bytes).version } }
        newNames?.let { download(it) { bytes -> FoodListJson.decodeFromString<FoodNamesDocument>(bytes).version } }
        newProducts?.let { download(it) { bytes -> FoodListJson.decodeFromString<OffProductsDocument>(bytes).version } }
        val current = store.downloadedManifest()
        store.saveDownloadedManifest(
            FoodListManifest(
                foods = newFoods ?: current?.foods ?: plan.foods.file,
                namesHr = newNames ?: current?.namesHr ?: plan.namesHr.file,
                offProducts = newProducts ?: current?.offProducts ?: plan.offProducts?.file,
            ),
        )
        return true
    }

    /** Downloads [file] and keeps it only if it parses and says the version the manifest promised. */
    private suspend fun download(file: FoodListFile, versionOf: (String) -> Int) {
        val bytes = remote.fetch(file.path) ?: throw IOException("${file.path} is missing on the server")
        if (versionOf(bytes.decodeToString()) != file.version) throw IOException("${file.path} has another version")
        store.saveDownloaded(file.path, bytes)
    }

    companion object {
        const val FOOD_CATALOG_URL = "foodCatalogUrl"
        private const val MANIFEST = "manifest.json"
    }
}
