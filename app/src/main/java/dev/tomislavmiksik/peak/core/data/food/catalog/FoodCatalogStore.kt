package dev.tomislavmiksik.peak.core.data.food.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.decodeFromStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

/** Where a food list file is read from. */
enum class FoodListOrigin { Bundled, Downloaded }

/**
 * Reads the food list files: the bundled ones in `assets/foods/`, and downloaded ones in
 * `files/food-catalog/` (left out of backups). Behind an interface so tests use files in memory.
 */
interface FoodCatalogStore {
    fun bundledManifest(): FoodListManifest

    /** The manifest of what was downloaded, or null when nothing was. */
    fun downloadedManifest(): FoodListManifest?

    fun open(origin: FoodListOrigin, path: String): InputStream

    /** Saves a downloaded file under [path], replacing an older one only once it is complete. */
    fun saveDownloaded(path: String, bytes: ByteArray)

    fun saveDownloadedManifest(manifest: FoodListManifest)
}

@OptIn(ExperimentalSerializationApi::class)
class AndroidFoodCatalogStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : FoodCatalogStore {

    private val downloads: File get() = File(context.filesDir, DOWNLOAD_DIR)

    override fun bundledManifest(): FoodListManifest =
        context.assets.open("$ASSET_DIR/$MANIFEST").use { FoodListJson.decodeFromStream(it) }

    override fun downloadedManifest(): FoodListManifest? {
        val file = File(downloads, MANIFEST)
        if (!file.exists()) return null
        return try {
            file.inputStream().use { FoodListJson.decodeFromStream<FoodListManifest>(it) }
        } catch (_: SerializationException) {
            null
        } catch (_: IOException) {
            null
        }
    }

    override fun open(origin: FoodListOrigin, path: String): InputStream = when (origin) {
        FoodListOrigin.Bundled -> context.assets.open("$ASSET_DIR/${File(path).name}")
        FoodListOrigin.Downloaded -> File(downloads, File(path).name).inputStream()
    }

    override fun saveDownloaded(path: String, bytes: ByteArray) {
        writeAtomically(File(downloads, File(path).name), bytes)
    }

    override fun saveDownloadedManifest(manifest: FoodListManifest) {
        val json = FoodListJson.encodeToString(FoodListManifest.serializer(), manifest)
        writeAtomically(File(downloads, MANIFEST), json.toByteArray())
    }

    private fun writeAtomically(target: File, bytes: ByteArray) {
        target.parentFile?.mkdirs()
        val temporary = File(target.parentFile, "${target.name}.tmp")
        temporary.writeBytes(bytes)
        if (!temporary.renameTo(target)) {
            temporary.delete()
            throw IOException("Couldn't save ${target.name}")
        }
    }

    private companion object {
        const val ASSET_DIR = "foods"
        const val DOWNLOAD_DIR = "food-catalog"
        const val MANIFEST = "manifest.json"
    }
}
