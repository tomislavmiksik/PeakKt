package dev.tomislavmiksik.peak.core.data.photos

import dev.tomislavmiksik.peak.core.data.local.dao.ProgressPhotoDao
import dev.tomislavmiksik.peak.core.data.local.entity.ProgressPhoto
import dev.tomislavmiksik.peak.core.di.IoDispatcher
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.repository.ProgressPhotoRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps each photo's entry and picture together (TOM-113): one change at a time, the picture first
 * when adding and last when deleting, so what Android interrupts is at most a picture without an
 * entry. Those are deleted on the first read.
 */
@Singleton
class ProgressPhotoRepositoryImpl @Inject constructor(
    private val dao: ProgressPhotoDao,
    private val files: PhotoFiles,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ProgressPhotoRepository {

    private val mutex = Mutex()
    private var isTidy = false

    override val photos: Flow<List<StoredPhoto>> = dao.getAll()
        .onStart { tidy() }
        .map { entries ->
            entries.map { StoredPhoto(it.id, it.date, PhotoAngle.of(it.pose), files.find(it.filename)) }
        }
        .flowOn(ioDispatcher)

    override suspend fun add(source: String, angle: PhotoAngle, date: LocalDate?): Long = change {
        val picture = files.import(source)
        enter(listOf(picture.filename)) { listOf(entry(picture.filename, angle, date ?: picture.takenOn)) }.single()
    }

    override suspend fun addDraft(source: String): File = change { files.importDraft(source) }

    override suspend fun saveDrafts(date: LocalDate, drafts: Map<PhotoAngle, File>): List<Long> = change {
        val copies = mutableListOf<String>()
        enter(copies) {
            drafts.map { (angle, draft) -> entry(files.keepDraft(draft).also(copies::add), angle, date) }
        }
    }

    override suspend fun clearDrafts(except: Collection<File>) = change { files.clearDrafts(except) }

    /** Saves [entries] together, or deletes their [pictures] again. */
    private suspend fun enter(pictures: List<String>, entries: () -> List<ProgressPhoto>): List<Long> {
        var isKept = false
        try {
            return dao.insertAll(entries()).also { isKept = true }
        } finally {
            if (!isKept) pictures.forEach(files::delete)
        }
    }

    /** On [date], never one still to come; without one, today. */
    private fun entry(filename: String, angle: PhotoAngle, date: LocalDate?): ProgressPhoto {
        val today = LocalDate.now(clock)
        return ProgressPhoto(
            date = date?.coerceAtMost(today) ?: today,
            filename = filename,
            pose = angle.pose,
            createdAt = clock.instant(),
        )
    }

    override suspend fun delete(id: Long) = change {
        dao.getById(id).first()?.let { photo ->
            dao.delete(photo)
            files.delete(photo.filename)
        }
        Unit
    }

    override suspend fun setDate(id: Long, date: LocalDate) = change {
        dao.getById(id).first()?.let { dao.update(it.copy(date = date.coerceAtMost(LocalDate.now(clock)))) }
        Unit
    }

    override suspend fun setAngle(id: Long, angle: PhotoAngle) = change {
        dao.getById(id).first()?.let { dao.update(it.copy(pose = angle.pose)) }
        Unit
    }

    override suspend fun newCapture(): String = withContext(ioDispatcher) { files.newCapture() }

    override suspend fun clearCaptures() = withContext(ioDispatcher) { files.clearCaptures() }

    private suspend fun tidy() = mutex.withLock {
        if (!isTidy) {
            files.deleteExcept(dao.getAllSync().mapTo(HashSet()) { it.filename })
            isTidy = true
        }
    }

    private suspend fun <T> change(block: suspend () -> T): T =
        withContext(ioDispatcher) { mutex.withLock { block() } }
}
