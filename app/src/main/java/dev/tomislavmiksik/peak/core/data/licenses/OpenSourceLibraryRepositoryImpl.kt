package dev.tomislavmiksik.peak.core.data.licenses

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.di.IoDispatcher
import dev.tomislavmiksik.peak.core.domain.model.LibraryLicense
import dev.tomislavmiksik.peak.core.domain.model.OpenSourceLibrary
import dev.tomislavmiksik.peak.core.domain.repository.OpenSourceLibraryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject

/** Reads the list the AboutLibraries Gradle plugin writes into the build (`app/build.gradle.kts`). */
class OpenSourceLibraryRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val dispatcher: CoroutineDispatcher,
) : OpenSourceLibraryRepository {

    override suspend fun libraries(): List<OpenSourceLibrary> = withContext(dispatcher) {
        parseLibraries(context.resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() })
    }
}

@Serializable
private data class LibrariesFile(val libraries: List<LibraryEntry>, val licenses: Map<String, LicenseEntry>)

@Serializable
private data class LibraryEntry(
    val uniqueId: String,
    val name: String,
    val artifactVersion: String = "",
    val licenses: List<String> = emptyList(),
)

@Serializable
private data class LicenseEntry(val name: String, val url: String? = null, val content: String = "")

private val json = Json { ignoreUnknownKeys = true }

/** The plugin's JSON as Peak's libraries, by name. A list Peak can't read is an [IOException]. */
internal fun parseLibraries(text: String): List<OpenSourceLibrary> {
    val file = try {
        json.decodeFromString<LibrariesFile>(text)
    } catch (e: SerializationException) {
        throw IOException("The list of libraries can't be read", e)
    }
    val licenses = file.licenses.mapValues { (_, entry) ->
        LibraryLicense(entry.name, entry.url, entry.content.lines().filter { it.isNotBlank() })
    }
    return file.libraries
        .map { OpenSourceLibrary(it.uniqueId, it.name, it.artifactVersion, it.licenses.mapNotNull(licenses::get)) }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
}
