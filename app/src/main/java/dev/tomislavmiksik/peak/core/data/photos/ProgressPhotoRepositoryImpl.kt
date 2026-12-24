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

    override suspend fun add(source: String, angle: PhotoAngle): Long = change {
        val picture = files.import(source)
        var isKept = false
        try {
            val today = LocalDate.now(clock)
            val id = dao.insert(
                ProgressPhoto(
                    date = picture.takenOn?.coerceAtMost(today) ?: today,
                    filename = picture.filename,
                    pose = angle.pose,
                    createdAt = clock.instant(),
                ),
            )
            isKept = true
            id
        } finally {
            if (!isKept) files.delete(picture.filename)
        }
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
