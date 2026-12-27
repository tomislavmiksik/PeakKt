package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.OpenSourceLibrary

/** The libraries in this build with their licences (TOM-139). */
fun interface OpenSourceLibraryRepository {
    /** By name. Throws an IOException when the list can't be read. */
    suspend fun libraries(): List<OpenSourceLibrary>
}
