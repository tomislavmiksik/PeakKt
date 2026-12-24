package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Progress photos: an entry in Room and a picture in Peak's private storage for each (TOM-113). */
interface ProgressPhotoRepository {
    /** Every photo, newest first; one whose picture is missing has no file. */
    val photos: Flow<List<StoredPhoto>>

    /**
     * Copies the picture at [source] (a `content://` URI) into Peak without its camera data, on the
     * day it was taken when it says so, else today. Returns the photo's ID. Throws
     * `UnreadablePhotoException`, another `IOException` or `SQLiteException`; nothing is kept then.
     */
    suspend fun add(source: String, angle: PhotoAngle): Long

    /** Removes the entry and its picture. */
    suspend fun delete(id: Long)

    suspend fun setDate(id: Long, date: LocalDate)

    /** Moves the photo to another side (TOM-170). */
    suspend fun setAngle(id: Long, angle: PhotoAngle)

    /** An empty file the camera app may write to, as a `content://` URI for [add]. */
    suspend fun newCapture(): String

    /** Deletes what the camera wrote, once it is saved or no longer wanted. */
    suspend fun clearCaptures()
}
