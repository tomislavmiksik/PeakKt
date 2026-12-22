package dev.tomislavmiksik.peak.core.data.importexport

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tomislavmiksik.peak.core.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** A file the person picked: its name and its text. */
data class PickedDocument(val name: String, val text: String)

/** Reads a file picked with Android's file picker (TOM-150); null when it can't be read. */
interface DocumentReader {
    suspend fun read(uri: String): PickedDocument?
}

/**
 * Reads the picked file through the content resolver: the picker's grant covers this one file,
 * so Peak needs no storage permission. Files over [MAX_BYTES] aren't read.
 */
class ContentDocumentReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DocumentReader {

    override suspend fun read(uri: String): PickedDocument? = withContext(ioDispatcher) {
        val parsed = Uri.parse(uri)
        try {
            val name = displayName(parsed) ?: parsed.lastPathSegment.orEmpty()
            val bytes = context.contentResolver.openInputStream(parsed)?.use { it.readAtMost(MAX_BYTES) }
                ?: return@withContext null
            PickedDocument(name, bytes.toString(Charsets.UTF_8))
        } catch (e: IOException) {
            Log.w(TAG, "Reading the picked file failed", e)
            null
        } catch (e: SecurityException) {
            // The picker's grant is gone (Peak was restarted): the person picks the file again.
            Log.w(TAG, "No access to the picked file", e)
            null
        }
    }

    /** The whole stream, or null when it is longer than [limit] bytes. */
    private fun java.io.InputStream.readAtMost(limit: Int): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)
        while (true) {
            val read = read(buffer)
            if (read < 0) return out.toByteArray()
            out.write(buffer, 0, read)
            if (out.size() > limit) return null
        }
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private companion object {
        const val TAG = "DocumentReader"

        /** Years of daily rows are well under a megabyte; anything this big isn't a Hevy export. */
        const val MAX_BYTES = 5 * 1024 * 1024
        const val BUFFER_BYTES = 8 * 1024
    }
}
