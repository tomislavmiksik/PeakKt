package dev.tomislavmiksik.peak.core.data.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tomislavmiksik.peak.core.domain.model.UnreadablePhotoException
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID
import javax.inject.Inject

/** A picture copied into Peak: its file name, and the day it was taken when it said so. */
data class ImportedPhoto(val filename: String, val takenOn: LocalDate?)

/** The picture files behind the progress photos. Call off the main thread. */
interface PhotoFiles {
    /** Copies the picture at [source]; throws `IOException` and leaves nothing behind when it can't. */
    fun import(source: String): ImportedPhoto

    /** The picture named [filename], or null when it isn't on this phone. */
    fun find(filename: String): File?

    fun delete(filename: String)

    /** Deletes every picture not in [filenames], and copies that were never finished. */
    fun deleteExcept(filenames: Set<String>)

    fun newCapture(): String

    fun clearCaptures()
}

/**
 * Keeps the pictures in `files/progress-photos/`, which only Peak can read and the cloud backup
 * leaves out, and the camera's own file in `cache/photo-capture/` until it is copied. A copy holds
 * only the pixels, turned the right way up: no location, time or camera data (TOM-113).
 */
class PrivatePhotoFiles @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: Clock,
) : PhotoFiles {

    private val folder get() = File(context.filesDir, FOLDER)
    private val captures get() = File(context.cacheDir, CAPTURE_FOLDER)

    override fun import(source: String): ImportedPhoto {
        val uri = Uri.parse(source)
        val takenOn = takenOn(uri)
        val picture = decode(uri)
        val filename = "${UUID.randomUUID()}.jpg"
        val unfinished = File(folder.made(), filename + UNFINISHED)
        try {
            FileOutputStream(unfinished).use { out ->
                if (!picture.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)) throw IOException("Not written")
                out.fd.sync()
            }
            if (!unfinished.renameTo(File(folder, filename))) throw IOException("Not renamed")
        } finally {
            unfinished.delete()
            picture.recycle()
        }
        return ImportedPhoto(filename, takenOn)
    }

    override fun find(filename: String): File? = File(folder, filename).takeIf { it.isFile }

    override fun delete(filename: String) {
        File(folder, filename).delete()
    }

    override fun deleteExcept(filenames: Set<String>) {
        folder.listFiles()?.filter { it.name !in filenames }?.forEach { it.delete() }
    }

    override fun newCapture(): String {
        clearCaptures()
        val file = File(captures.made(), "${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file).toString()
    }

    override fun clearCaptures() {
        captures.deleteRecursively()
    }

    /** The pixels, turned as the picture's camera data says and at most [MAX_EDGE] on the longer side. */
    private fun decode(uri: Uri): Bitmap = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val target = fitted(info.size.width, info.size.height)
            decoder.setTargetSize(target.first, target.second)
        }
    } catch (e: IOException) {
        throw UnreadablePhotoException(e)
    } catch (e: SecurityException) {
        // The picker's access to the picture has ended.
        throw UnreadablePhotoException(e)
    }

    /**
     * The day the picture says it was taken, else the one Android's gallery has for it: the photo
     * picker hands some pictures over without their camera data.
     */
    private fun takenOn(uri: Uri): LocalDate? = try {
        val fromPicture = context.contentResolver.openInputStream(uri)?.use { stream ->
            photoDay(ExifInterface(stream).getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        }
        fromPicture ?: galleryDay(uri)
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    private fun galleryDay(uri: Uri): LocalDate? =
        context.contentResolver.query(uri, null, null, null, null)?.use { row ->
            val column = row.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
            if (column < 0 || !row.moveToFirst() || row.isNull(column)) return null
            val millis = row.getLong(column).takeIf { it > 0 } ?: return null
            Instant.ofEpochMilli(millis).atZone(clock.zone).toLocalDate()
        }

    private fun File.made(): File = apply { if (!isDirectory && !mkdirs()) throw IOException("No folder") }

    companion object {
        const val FOLDER = "progress-photos"
        const val CAPTURE_FOLDER = "photo-capture"
        const val MAX_EDGE = 2048
        private const val UNFINISHED = ".tmp"
        private const val QUALITY = 88
        private const val AUTHORITY_SUFFIX = ".export"
    }
}

/** [width] and [height] scaled down so the longer is at most [PrivatePhotoFiles.MAX_EDGE]; never up. */
internal fun fitted(width: Int, height: Int): Pair<Int, Int> {
    val scale = minOf(1.0, PrivatePhotoFiles.MAX_EDGE.toDouble() / maxOf(width, height))
    return maxOf(1, Math.round(width * scale).toInt()) to maxOf(1, Math.round(height * scale).toInt())
}

/** The day in a picture's "2026:12:06 08:30:00"; null without one or when the camera's clock wasn't set. */
internal fun photoDay(exifDateTime: String?): LocalDate? = try {
    exifDateTime?.substringBefore(' ')?.let { LocalDate.parse(it, EXIF_DAY) }
} catch (_: DateTimeParseException) {
    null
}

private val EXIF_DAY = DateTimeFormatter.ofPattern("uuuu:MM:dd")
