package dev.tomislavmiksik.peak.testing

import android.database.sqlite.SQLiteException
import dev.tomislavmiksik.peak.core.data.local.dao.ProgressPhotoDao
import dev.tomislavmiksik.peak.core.data.local.entity.ProgressPhoto
import dev.tomislavmiksik.peak.core.data.photos.ImportedPhoto
import dev.tomislavmiksik.peak.core.data.photos.PhotoFiles
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.repository.ProgressPhotoRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.IOException
import java.time.LocalDate

/** The photo table in memory. */
class FakeProgressPhotoDao : ProgressPhotoDao {
    val rows = MutableStateFlow<List<ProgressPhoto>>(emptyList())
    var failInsert = false

    private val newestFirst get() = rows.value.sortedWith(compareBy({ it.date }, { it.id })).reversed()

    override fun getAll(): Flow<List<ProgressPhoto>> = rows.map { newestFirst }
    override suspend fun getAllSync() = newestFirst
    override fun getFirst() = rows.map { newestFirst.lastOrNull() }
    override suspend fun getFirstSync() = newestFirst.lastOrNull()
    override fun getLatest() = rows.map { newestFirst.firstOrNull() }
    override suspend fun getLatestSync() = newestFirst.firstOrNull()
    override fun getById(id: Long) = rows.map { all -> all.firstOrNull { it.id == id } }
    override suspend fun getByDate(date: LocalDate) = rows.value.firstOrNull { it.date == date }
    override suspend fun getByFilename(filename: String) = rows.value.firstOrNull { it.filename == filename }
    override fun getCount() = rows.map { it.size }
    override suspend fun getCountSync() = rows.value.size

    suspend fun insert(photo: ProgressPhoto): Long {
        if (failInsert) throw SQLiteException("disk full")
        val id = (rows.value.maxOfOrNull { it.id } ?: 0) + 1
        rows.value += photo.copy(id = id)
        return id
    }

    override suspend fun insertAll(photos: List<ProgressPhoto>) = photos.map { insert(it) }

    override suspend fun update(photo: ProgressPhoto) {
        rows.value = rows.value.map { if (it.id == photo.id) photo else it }
    }

    override suspend fun delete(photo: ProgressPhoto) {
        rows.value = rows.value.filter { it.id != photo.id }
    }
}

/** Picture files as a set of names. */
class FakePhotoFiles : PhotoFiles {
    val names = mutableSetOf<String>()
    var takenOn: LocalDate? = null
    var importError: IOException? = null

    override fun import(source: String): ImportedPhoto {
        importError?.let { throw it }
        val name = "photo-${names.size + 1}.jpg"
        names += name
        return ImportedPhoto(name, takenOn)
    }

    val drafts = mutableSetOf<File>()

    override fun importDraft(source: String): File {
        importError?.let { throw it }
        return File("draft-${drafts.size + 1}.jpg").also { drafts += it }
    }

    override fun keepDraft(draft: File): String {
        if (draft !in drafts) throw IOException("gone")
        return import("draft").filename
    }

    override fun clearDrafts(except: Collection<File>) {
        drafts.retainAll(except.toSet())
    }

    override fun find(filename: String): File? = File(filename).takeIf { filename in names }
    override fun delete(filename: String) {
        names -= filename
    }

    override fun deleteExcept(filenames: Set<String>) {
        names.retainAll(filenames)
    }

    override fun newCapture() = "content://capture"
    override fun clearCaptures() = Unit
}

/** Photos the test sets, and what the screen asked for. */
class FakeProgressPhotoRepository : ProgressPhotoRepository {
    val stored = MutableStateFlow<List<StoredPhoto>>(emptyList())
    var failLoad = false
    var addError: Exception? = null
    var angleError: Exception? = null

    /** Holds [add] until completed, to look at the screen while it saves. */
    var addGate: CompletableDeferred<Unit>? = null
    val added = mutableListOf<Pair<String, PhotoAngle>>()

    /** The day given for each of [added]; null for the day it was taken. */
    val addedOn = mutableListOf<LocalDate?>()

    /** Pictures waiting in New measurement. */
    val drafts = mutableSetOf<File>()
    var saveDraftsError: Exception? = null
    val deleted = mutableListOf<Long>()
    var clears = 0

    override val photos: Flow<List<StoredPhoto>> = flow {
        if (failLoad) throw SQLiteException("can't read")
        stored.collect { emit(it) }
    }

    override suspend fun add(source: String, angle: PhotoAngle, date: LocalDate?): Long {
        addGate?.await()
        added += source to angle
        addedOn += date
        addError?.let { throw it }
        val id = added.size.toLong()
        val photo = StoredPhoto(id, date ?: LocalDate.of(2026, 12, 19), angle, File("p$id.jpg"))
        stored.value = listOf(photo) + stored.value
        return id
    }

    override suspend fun addDraft(source: String): File {
        addGate?.await()
        addError?.let { throw it }
        return File("draft-$source").also { drafts += it }
    }

    override suspend fun saveDrafts(date: LocalDate, drafts: Map<PhotoAngle, File>): List<Long> {
        saveDraftsError?.let { throw it }
        val first = (stored.value.maxOfOrNull { it.id } ?: 0) + 1
        val new = drafts.entries.mapIndexed { index, (angle, file) -> StoredPhoto(first + index, date, angle, file) }
        stored.value = new + stored.value
        return new.map { it.id }
    }

    override suspend fun clearDrafts(except: Collection<File>) {
        drafts.retainAll(except.toSet())
    }

    override suspend fun delete(id: Long) {
        deleted += id
        stored.value = stored.value.filter { it.id != id }
    }

    override suspend fun setDate(id: Long, date: LocalDate) {
        stored.value = stored.value.map { if (it.id == id) it.copy(date = date) else it }
    }

    override suspend fun setAngle(id: Long, angle: PhotoAngle) {
        angleError?.let { throw it }
        stored.value = stored.value.map { if (it.id == id) it.copy(angle = angle) else it }
    }

    override suspend fun newCapture() = "content://capture"

    override suspend fun clearCaptures() {
        clears++
    }
}
