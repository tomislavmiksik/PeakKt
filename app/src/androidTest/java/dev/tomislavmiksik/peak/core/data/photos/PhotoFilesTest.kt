package dev.tomislavmiksik.peak.core.data.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tomislavmiksik.peak.core.domain.model.UnreadablePhotoException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.LocalDate

/**
 * The private copy of a progress photo (TOM-113, progress-photos spec "Location and camera data are
 * removed, the orientation is applied"), with a drawn picture: red on the left, blue on the right.
 */
@RunWith(AndroidJUnit4::class)
class PhotoFilesTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val files = PrivatePhotoFiles(context, Clock.systemDefaultZone())
    private val source = File(context.cacheDir, "photo-files-test.jpg")
    private val folder = File(context.filesDir, PrivatePhotoFiles.FOLDER)

    @Before
    fun startEmpty() {
        folder.deleteRecursively()
    }

    @After
    fun cleanUp() {
        source.delete()
        folder.deleteRecursively()
        files.clearCaptures()
        files.clearDrafts(emptyList())
    }

    private fun drawPicture(width: Int, height: Int) {
        val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        canvas.drawColor(Color.BLUE)
        canvas.drawRect(0f, 0f, width / 2f, height.toFloat(), Paint().apply { color = Color.RED })
        source.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        ExifInterface(source).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:10:24 08:30:00")
            setAttribute(ExifInterface.TAG_MAKE, "Test camera")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "45/1,48/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "15/1,58/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "E")
            saveAttributes()
        }
    }

    @Test
    fun copyHasNoLocationOrCameraDataAndIsTurnedAndSmaller() {
        drawPicture(3000, 1500)
        assertTrue("the source has a location", ExifInterface(source).getLatLong(FloatArray(2)))

        val copy = files.import(source.toUri().toString())

        assertEquals(LocalDate.of(2026, 10, 24), copy.takenOn)
        val file = requireNotNull(files.find(copy.filename))
        val exif = ExifInterface(file)
        assertFalse(exif.getLatLong(FloatArray(2)))
        listOf(
            ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_GPS_LONGITUDE, ExifInterface.TAG_MAKE,
            ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME,
        ).forEach { assertNull(it, exif.getAttribute(it)) }
        assertFalse("no Exif block at all", file.readBytes().decodeToString().contains("Exif"))

        // Turned by 90 degrees clockwise: the left, red half is on top.
        val picture = BitmapFactory.decodeFile(file.path)
        assertEquals(1024 to 2048, picture.width to picture.height)
        val top = picture.getPixel(512, 200)
        val bottom = picture.getPixel(512, 1800)
        assertTrue(Color.red(top) > 200 && Color.blue(top) < 60)
        assertTrue(Color.blue(bottom) > 200 && Color.red(bottom) < 60)
    }

    @Test
    fun aDamagedPictureLeavesNothing() {
        source.writeText("not a picture")
        val error = runCatching { files.import(source.toUri().toString()) }.exceptionOrNull()
        assertTrue("$error", error is UnreadablePhotoException)
        assertTrue(folder.listFiles().isNullOrEmpty())
    }

    @Test
    fun aDraftWaitsOutsideThePhotosUntilItIsKept() {
        drawPicture(600, 400)
        val draft = files.importDraft(source.toUri().toString())
        files.deleteExcept(emptySet())
        assertTrue("outside the photos, so it survives their tidying", draft.isFile)
        assertFalse(ExifInterface(draft).getLatLong(FloatArray(2)))

        val kept = files.keepDraft(draft)
        files.clearDrafts(listOf(draft))
        assertTrue(draft.isFile)
        files.clearDrafts(emptyList())
        assertFalse(draft.exists())
        assertTrue(files.find(kept)?.isFile == true)
    }

    @Test
    fun theCameraFileIsImportedAndCleared() {
        val capture = files.newCapture()
        drawPicture(600, 400)
        requireNotNull(context.contentResolver.openOutputStream(capture.toUri())).use { out ->
            source.inputStream().use { it.copyTo(out) }
        }
        val copy = files.import(capture)
        files.clearCaptures()

        assertTrue(files.find(copy.filename)?.isFile == true)
        assertFalse(File(context.cacheDir, PrivatePhotoFiles.CAPTURE_FOLDER).exists())
        files.delete(copy.filename)
        assertNull(files.find(copy.filename))
    }
}
