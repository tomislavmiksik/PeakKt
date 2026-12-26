package dev.tomislavmiksik.peak.core.data.photos

import android.database.sqlite.SQLiteException
import dev.tomislavmiksik.peak.core.data.local.entity.PhotoPose
import dev.tomislavmiksik.peak.core.data.local.entity.ProgressPhoto
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.testing.FakePhotoFiles
import dev.tomislavmiksik.peak.testing.FakeProgressPhotoDao
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

class ProgressPhotoRepositoryImplTest {

    private val dao = FakeProgressPhotoDao()
    private val files = FakePhotoFiles()
    private val today = LocalDate.of(2026, 12, 19)
    private val repository = ProgressPhotoRepositoryImpl(
        dao, files, MutableClock(Instant.parse("2026-12-19T08:00:00Z")), Dispatchers.Unconfined,
    )

    @Test
    fun `a photo is saved on the day it was taken`() = runTest {
        files.takenOn = LocalDate.of(2026, 10, 24)
        repository.add("content://a", PhotoAngle.Side)

        val photo = repository.photos.first().single()
        assertEquals(LocalDate.of(2026, 10, 24), photo.date)
        assertEquals(PhotoAngle.Side, photo.angle)
        assertNotNull(photo.file)
    }

    @Test
    fun `without a day, or with one still to come, it is today`() = runTest {
        repository.add("content://a", PhotoAngle.Front)
        files.takenOn = today.plusDays(3)
        repository.add("content://b", PhotoAngle.Front)

        assertEquals(listOf(today, today), repository.photos.first().map { it.date })
    }

    @Test
    fun `a picked day wins over the photo's own, but is never one still to come`() = runTest {
        files.takenOn = LocalDate.of(2026, 10, 24)
        repository.add("content://a", PhotoAngle.Front, today.minusDays(1))
        repository.add("content://b", PhotoAngle.Front, today.plusDays(1))

        assertEquals(listOf(today, today.minusDays(1)), repository.photos.first().map { it.date })
    }

    @Test
    fun `drafts become photos of their side on the day, next to the ones it has`() = runTest {
        repository.add("content://a", PhotoAngle.Front, today.minusDays(1))
        val drafts = mapOf(
            PhotoAngle.Front to repository.addDraft("content://b"),
            PhotoAngle.Back to repository.addDraft("content://c"),
        )
        assertEquals("a draft isn't a photo", 1, repository.photos.first().size)

        val ids = repository.saveDrafts(today.minusDays(1), drafts)
        val photos = repository.photos.first()
        assertEquals(3, photos.size)
        assertTrue(photos.all { it.date == today.minusDays(1) && it.file != null })
        assertEquals(setOf(PhotoAngle.Front, PhotoAngle.Back), photos.filter { it.id in ids }.map { it.angle }.toSet())

        repository.clearDrafts()
        assertTrue(files.drafts.isEmpty())
        assertEquals(3, files.names.size)
    }

    @Test
    fun `when one draft can't be saved none is, and the drafts stay`() = runTest {
        val draft = repository.addDraft("content://a")
        val gone = mapOf(PhotoAngle.Front to draft, PhotoAngle.Side to File("gone.jpg"))
        assertTrue(runCatching { repository.saveDrafts(today, gone) }.exceptionOrNull() is IOException)
        dao.failInsert = true
        val error = runCatching { repository.saveDrafts(today, mapOf(PhotoAngle.Front to draft)) }.exceptionOrNull()

        assertTrue(error is SQLiteException)
        assertTrue(dao.rows.value.isEmpty())
        assertTrue(files.names.isEmpty())
        assertEquals(setOf(draft), files.drafts)
    }

    @Test
    fun `a failed copy leaves no entry and no file`() = runTest {
        files.importError = IOException("disk full")
        val error = runCatching { repository.add("content://a", PhotoAngle.Front) }.exceptionOrNull()

        assertTrue(error is IOException)
        assertTrue(dao.rows.value.isEmpty())
        assertTrue(files.names.isEmpty())
    }

    @Test
    fun `a failed entry deletes its file`() = runTest {
        dao.failInsert = true
        val error = runCatching { repository.add("content://a", PhotoAngle.Front) }.exceptionOrNull()

        assertTrue(error is SQLiteException)
        assertTrue(files.names.isEmpty())
    }

    @Test
    fun `deleting removes the entry and its file only`() = runTest {
        val first = repository.add("content://a", PhotoAngle.Front)
        repository.add("content://b", PhotoAngle.Front)
        repository.delete(first)

        assertEquals(1, dao.rows.value.size)
        assertEquals(setOf(dao.rows.value.single().filename), files.names)
    }

    @Test
    fun `an entry restored without its file has none, and can be deleted`() = runTest {
        val id = dao.insert(ProgressPhoto(date = today, filename = "gone.jpg", pose = PhotoPose.BACK))

        assertNull(repository.photos.first().single().file)
        repository.delete(id)
        assertTrue(repository.photos.first().isEmpty())
    }

    @Test
    fun `the first read deletes files without an entry and keeps the others`() = runTest {
        dao.insert(ProgressPhoto(date = today, filename = "kept.jpg"))
        files.names += listOf("kept.jpg", "stray.jpg", "stray.jpg.tmp")
        repository.photos.first()

        assertEquals(setOf("kept.jpg"), files.names)
    }

    @Test
    fun `a date can be changed, but not to one still to come`() = runTest {
        val id = repository.add("content://a", PhotoAngle.Front)
        repository.setDate(id, today.minusDays(56))
        assertEquals(today.minusDays(56), repository.photos.first().single().date)
        repository.setDate(id, today.plusDays(1))
        assertEquals(today, repository.photos.first().single().date)
    }

    @Test
    fun `a photo can be moved to another side, keeping its day and its file`() = runTest {
        files.takenOn = today.minusDays(56)
        val id = repository.add("content://a", PhotoAngle.Front)
        val before = repository.photos.first().single()
        repository.setAngle(id, PhotoAngle.Side)

        assertEquals(before.copy(angle = PhotoAngle.Side), repository.photos.first().single())
        assertEquals(1, files.names.size)
    }

    @Test
    fun `the day comes from the camera's time, when it was set`() {
        assertEquals(LocalDate.of(2026, 12, 6), photoDay("2026:12:06 08:30:00"))
        assertNull(photoDay(null))
        assertNull(photoDay("0000:00:00 00:00:00"))
        assertNull(photoDay("yesterday"))
    }

    @Test
    fun `pictures are only ever made smaller, keeping their shape`() {
        assertEquals(2048 to 1536, fitted(4000, 3000))
        assertEquals(1024 to 2048, fitted(3000, 6000))
        assertEquals(800 to 600, fitted(800, 600))
    }
}
