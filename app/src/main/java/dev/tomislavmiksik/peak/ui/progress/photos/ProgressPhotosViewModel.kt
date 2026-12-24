package dev.tomislavmiksik.peak.ui.progress.photos

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.model.UnreadablePhotoException
import dev.tomislavmiksik.peak.core.domain.repository.ProgressPhotoRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/**
 * Progress's Photos tab (TOM-113). The angles and the file the camera writes to are saved state: Android
 * often ends an app while the camera or the gallery is open, and the photo is still saved when it comes back.
 * Logs name only an exception's class, because a file error's message can hold the picture's path.
 */
@HiltViewModel
class ProgressPhotosViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val photos: ProgressPhotoRepository,
    private val clock: Clock,
) : BaseViewModel<ProgressPhotosState, ProgressPhotosEvent, ProgressPhotosAction>(
    initialState = ProgressPhotosState(
        today = LocalDate.now(clock),
        angle = savedStateHandle.angle(ANGLE),
        newAngle = savedStateHandle.angle(NEW_ANGLE),
    ),
) {
    private var loadJob: Job? = null

    /** The file the open camera writes to. */
    private var capture: String?
        get() = savedStateHandle[CAPTURE]
        set(value) = savedStateHandle.set(CAPTURE, value)

    /** The picture that couldn't be saved, for Retry. */
    private var failed: NewPhoto? = null

    init {
        load()
        // No camera is open, so whatever one left behind isn't wanted.
        if (capture == null) clearCaptures()
    }

    override fun handleAction(action: ProgressPhotosAction) {
        when (action) {
            ProgressPhotosAction.Retry -> load()
            is ProgressPhotosAction.SelectAngle -> showAngle(action.angle)
            ProgressPhotosAction.AddClick -> {
                chooseNewAngle(state.angle)
                update { copy(isChoosingSource = !isSaving) }
            }
            is ProgressPhotosAction.SelectNewAngle -> chooseNewAngle(action.angle)
            ProgressPhotosAction.AddDismiss -> update { copy(isChoosingSource = false) }
            ProgressPhotosAction.TakePhoto -> openCamera()
            ProgressPhotosAction.ChooseFromGallery -> {
                update { copy(isChoosingSource = false) }
                sendEvent(ProgressPhotosEvent.OpenGallery)
            }
            is ProgressPhotosAction.CameraClosed -> onCameraClosed(action.hasPhoto)
            ProgressPhotosAction.NoCamera -> {
                capture = null
                clearCaptures()
                sendEvent(ProgressPhotosEvent.ShowNoCamera)
            }
            is ProgressPhotosAction.GalleryClosed -> action.uri?.let { add(NewPhoto(it, state.newAngle)) }
            ProgressPhotosAction.RetryAdd -> failed?.let(::add)
            ProgressPhotosAction.GiveUpAdd -> if (!state.isSaving) giveUp()
            is ProgressPhotosAction.UndoAdd -> delete(action.id)
            is ProgressPhotosAction.Open -> update { copy(openId = action.id) }
            ProgressPhotosAction.Close -> update { copy(openId = null) }
            is ProgressPhotosAction.SetDate -> setDate(action.id, action.date)
            is ProgressPhotosAction.SetAngle -> if (action.angle != state.open?.angle) setAngle(action.id, action.angle)
            is ProgressPhotosAction.Delete -> {
                update { copy(openId = null) }
                delete(action.id)
            }
            is ProgressPhotosAction.Internal -> onInternal(action)
        }
    }

    private fun onInternal(action: ProgressPhotosAction.Internal) {
        when (action) {
            is ProgressPhotosAction.Internal.Loaded -> update {
                copy(content = PhotosContent.Loaded(action.photos), today = LocalDate.now(clock))
            }
            ProgressPhotosAction.Internal.LoadFailed -> update { copy(content = PhotosContent.Error) }
            is ProgressPhotosAction.Internal.CameraReady -> {
                capture = action.uri
                sendEvent(ProgressPhotosEvent.OpenCamera(action.uri))
            }
            is ProgressPhotosAction.Internal.Added -> {
                update { copy(isSaving = false, markedId = action.id) }
                sendEvent(ProgressPhotosEvent.ShowAdded(action.id))
            }
            is ProgressPhotosAction.Internal.Moved -> {
                showAngle(action.angle)
                update { copy(markedId = action.id) }
            }
            is ProgressPhotosAction.Internal.AddFailed -> {
                update { copy(isSaving = false) }
                if (action.isUnreadable) {
                    giveUp()
                    sendEvent(ProgressPhotosEvent.ShowUnreadable)
                } else {
                    failed = action.photo
                    sendEvent(ProgressPhotosEvent.ShowAddFailed)
                }
            }
        }
    }

    private fun showAngle(angle: PhotoAngle) {
        savedStateHandle[ANGLE] = angle.name
        update { copy(angle = angle) }
    }

    private fun chooseNewAngle(angle: PhotoAngle) {
        savedStateHandle[NEW_ANGLE] = angle.name
        update { copy(newAngle = angle) }
    }

    /** A failed read is an error with Retry, never "Progress photos" with nothing in it. */
    private fun load() {
        loadJob?.cancel()
        update { copy(content = PhotosContent.Loading) }
        loadJob = photos.photos
            .onEach { trySendAction(ProgressPhotosAction.Internal.Loaded(it)) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                log("Loading the photos failed", e)
                trySendAction(ProgressPhotosAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    private fun openCamera() {
        update { copy(isChoosingSource = false) }
        failed = null
        write("Making the camera's file", onFailed = { sendEvent(ProgressPhotosEvent.ShowSaveFailed) }) {
            sendAction(ProgressPhotosAction.Internal.CameraReady(photos.newCapture()))
        }
    }

    private fun onCameraClosed(hasPhoto: Boolean) {
        val uri = capture
        capture = null
        if (hasPhoto && uri != null) add(NewPhoto(uri, state.newAngle)) else clearCaptures()
    }

    private fun add(photo: NewPhoto) {
        if (state.isSaving) return
        failed = null
        showAngle(photo.angle)
        update { copy(isSaving = true) }
        viewModelScope.launch {
            val result = try {
                ProgressPhotosAction.Internal.Added(photos.add(photo.source, photo.angle))
            } catch (e: IOException) {
                log("Saving a photo failed", e)
                ProgressPhotosAction.Internal.AddFailed(photo, isUnreadable = e is UnreadablePhotoException)
            } catch (e: SQLiteException) {
                log("Saving a photo failed", e)
                ProgressPhotosAction.Internal.AddFailed(photo, isUnreadable = false)
            }
            sendAction(result)
            if (result is ProgressPhotosAction.Internal.Added) clearCaptures()
        }
    }

    private fun giveUp() {
        failed = null
        clearCaptures()
    }

    private fun delete(id: Long) = write(
        what = "Deleting a photo",
        onFailed = { sendEvent(ProgressPhotosEvent.ShowDeleteFailed) },
    ) { photos.delete(id) }

    private fun setDate(id: Long, date: LocalDate) = write(
        what = "Changing a photo's date",
        onFailed = { sendEvent(ProgressPhotosEvent.ShowSaveFailed) },
    ) { photos.setDate(id, date) }

    /** The tab follows the photo to its new side, so the person sees where it went. */
    private fun setAngle(id: Long, angle: PhotoAngle) = write(
        what = "Changing a photo's side",
        onFailed = { sendEvent(ProgressPhotosEvent.ShowSaveFailed) },
    ) {
        photos.setAngle(id, angle)
        sendAction(ProgressPhotosAction.Internal.Moved(id, angle))
    }

    /** Not while a camera is open: it still needs its file. */
    private fun clearCaptures() {
        if (capture != null) return
        write("Clearing the camera's file", onFailed = {}) { photos.clearCaptures() }
    }

    private fun write(what: String, onFailed: () -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: SQLiteException) {
                log("$what failed", e)
                onFailed()
            } catch (e: IOException) {
                log("$what failed", e)
                onFailed()
            }
        }
    }

    private fun log(what: String, e: Throwable) {
        Log.w(TAG, "$what: ${e.javaClass.simpleName}")
    }

    private inline fun update(transform: ProgressPhotosState.() -> ProgressPhotosState) {
        mutableStateFlow.value = state.transform()
    }

    companion object {
        private const val TAG = "ProgressPhotos"
        internal const val ANGLE = "photos-angle"
        internal const val CAPTURE = "photos-capture"
        internal const val NEW_ANGLE = "photos-new-angle"

        private fun SavedStateHandle.angle(key: String): PhotoAngle =
            get<String>(key)?.let(PhotoAngle::valueOf) ?: PhotoAngle.Front
    }
}

/** A picture to save: its `content://` URI and the angle it is for. */
data class NewPhoto(val source: String, val angle: PhotoAngle)

data class ProgressPhotosState(
    val today: LocalDate,
    val angle: PhotoAngle = PhotoAngle.Front,
    val content: PhotosContent = PhotosContent.Loading,
    /** The side the photo being added is for: Add photo shows it, the camera and the gallery use it. */
    val newAngle: PhotoAngle = angle,
    /** The Add photo sheet is open. */
    val isChoosingSource: Boolean = false,
    /** A picture is being copied: the grid's first tile says so. */
    val isSaving: Boolean = false,
    /** The photo added or moved last, outlined in the grid. */
    val markedId: Long? = null,
    /** The photo shown large. */
    val openId: Long? = null,
) {
    private val all: List<StoredPhoto> get() = (content as? PhotosContent.Loaded)?.photos.orEmpty()

    /** The chosen angle's photos, newest first. */
    val shown: List<StoredPhoto> get() = all.filter { it.angle == angle }

    /** The marked photo's place in the grid, with a header for each month; null when another angle shows. */
    val markedItem: Int? get() = shown.indexOfFirst { it.id == markedId }.takeIf { it >= 0 }?.let { index ->
        index + shown.take(index + 1).distinctBy { YearMonth.from(it.date) }.size
    }

    /** Two photos of the angle are on this phone. */
    val canCompare: Boolean get() = shown.count { it.file != null } > 1

    val open: StoredPhoto? get() = all.firstOrNull { it.id == openId }

    /** No photo from any angle, and none on its way. */
    val isEmpty: Boolean get() = content is PhotosContent.Loaded && all.isEmpty() && !isSaving

    /** The tab has its chips and grid, so Add photo floats over it. */
    val hasGrid: Boolean get() = content is PhotosContent.Loaded && !isEmpty
}

sealed interface PhotosContent {
    data object Loading : PhotosContent
    data object Error : PhotosContent
    data class Loaded(val photos: List<StoredPhoto>) : PhotosContent
}

sealed interface ProgressPhotosEvent {
    data class OpenCamera(val uri: String) : ProgressPhotosEvent
    data object OpenGallery : ProgressPhotosEvent
    data class ShowAdded(val id: Long) : ProgressPhotosEvent
    data object ShowAddFailed : ProgressPhotosEvent
    data object ShowUnreadable : ProgressPhotosEvent
    data object ShowNoCamera : ProgressPhotosEvent
    data object ShowSaveFailed : ProgressPhotosEvent
    data object ShowDeleteFailed : ProgressPhotosEvent
}

sealed interface ProgressPhotosAction {
    data object Retry : ProgressPhotosAction
    data class SelectAngle(val angle: PhotoAngle) : ProgressPhotosAction
    data object AddClick : ProgressPhotosAction
    data object AddDismiss : ProgressPhotosAction
    data class SelectNewAngle(val angle: PhotoAngle) : ProgressPhotosAction
    data object TakePhoto : ProgressPhotosAction
    data object ChooseFromGallery : ProgressPhotosAction
    data class CameraClosed(val hasPhoto: Boolean) : ProgressPhotosAction
    data object NoCamera : ProgressPhotosAction

    /** The photo picker closed, with nothing chosen when [uri] is null. */
    data class GalleryClosed(val uri: String?) : ProgressPhotosAction
    data object RetryAdd : ProgressPhotosAction

    /** The person let "Couldn't save the photo" go without Retry. */
    data object GiveUpAdd : ProgressPhotosAction
    data class UndoAdd(val id: Long) : ProgressPhotosAction
    data class Open(val id: Long) : ProgressPhotosAction
    data object Close : ProgressPhotosAction
    data class SetDate(val id: Long, val date: LocalDate) : ProgressPhotosAction
    data class SetAngle(val id: Long, val angle: PhotoAngle) : ProgressPhotosAction
    data class Delete(val id: Long) : ProgressPhotosAction

    sealed interface Internal : ProgressPhotosAction {
        data class Loaded(val photos: List<StoredPhoto>) : Internal
        data object LoadFailed : Internal
        data class CameraReady(val uri: String) : Internal
        data class Added(val id: Long) : Internal
        data class Moved(val id: Long, val angle: PhotoAngle) : Internal
        data class AddFailed(val photo: NewPhoto, val isUnreadable: Boolean) : Internal
    }
}
