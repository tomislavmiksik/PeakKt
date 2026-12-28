package dev.tomislavmiksik.peak.ui.progress.photos

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.model.BODY_LENGTH_TYPES
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.UnreadablePhotoException
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.ProgressPhotoRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/**
 * Progress's Photos tab (TOM-113), and the camera and the gallery for New measurement (TOM-166). The angles, the
 * picked day and the file the camera writes to are saved state: Android often ends an app while the camera or the
 * gallery is open, and the photo is still saved when it comes back.
 * Logs name only an exception's class, because a file error's message can hold the picture's path.
 */
@HiltViewModel
class ProgressPhotosViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val photos: ProgressPhotoRepository,
    private val measurements: MeasurementRepository,
    private val users: UserRepository,
    private val clock: Clock,
) : BaseViewModel<ProgressPhotosState, ProgressPhotosEvent, ProgressPhotosAction>(
    initialState = ProgressPhotosState(
        today = LocalDate.now(clock),
        angle = savedStateHandle.angle(ANGLE),
        newAngle = savedStateHandle.angle(NEW_ANGLE),
        newDate = savedStateHandle.get<String>(NEW_DATE)?.let(LocalDate::parse),
    ),
) {
    private var loadJob: Job? = null

    /** The file the open camera writes to. */
    private var capture: String?
        get() = savedStateHandle[CAPTURE]
        set(value) = savedStateHandle.set(CAPTURE, value)

    /** The open camera or gallery is for New measurement, not for the tab. */
    private var isForSheet: Boolean
        get() = savedStateHandle[FOR_SHEET] ?: false
        set(value) = savedStateHandle.set(FOR_SHEET, value)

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
                chooseNewDate(null)
                update { copy(isChoosingSource = !isSaving) }
            }
            is ProgressPhotosAction.SelectNewAngle -> chooseNewAngle(action.angle)
            is ProgressPhotosAction.SelectNewDate -> chooseNewDate(action.date.coerceAtMost(state.today))
            ProgressPhotosAction.AddDismiss -> update { copy(isChoosingSource = false) }
            ProgressPhotosAction.TakePhoto -> openCamera(forSheet = false)
            ProgressPhotosAction.ChooseFromGallery -> openGallery(forSheet = false)
            is ProgressPhotosAction.AddToSheet -> if (state.draftingAngle == null) {
                chooseNewAngle(action.angle)
                if (action.fromCamera) openCamera(forSheet = true) else openGallery(forSheet = true)
            }
            is ProgressPhotosAction.CameraClosed -> onCameraClosed(action.hasPhoto)
            ProgressPhotosAction.NoCamera -> {
                capture = null
                clearCaptures()
                sendEvent(
                    if (isForSheet) {
                        ProgressPhotosEvent.DraftFailed(PhotoProblem.NoCamera)
                    } else {
                        ProgressPhotosEvent.ShowNoCamera
                    },
                )
            }
            is ProgressPhotosAction.GalleryClosed -> action.uri?.let(::onPicture)
            ProgressPhotosAction.RetryAdd -> failed?.let(::add)
            ProgressPhotosAction.GiveUpAdd -> if (!state.isSaving) giveUp()
            is ProgressPhotosAction.UndoAdd -> delete(action.id)
            is ProgressPhotosAction.OpenDay -> update { copy(openId = photosOn(action.day).firstOrNull()?.id) }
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
                copy(
                    content = PhotosContent.Loaded(action.photos),
                    today = LocalDate.now(clock),
                    measurements = action.measurements,
                    units = action.units,
                )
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
            is ProgressPhotosAction.Internal.Drafted -> {
                update { copy(draftingAngle = null) }
                sendEvent(action.result)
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

    /** Null for the day the photo was taken. */
    private fun chooseNewDate(date: LocalDate?) {
        savedStateHandle[NEW_DATE] = date?.toString()
        update { copy(newDate = date) }
    }

    /** A failed read is an error with Retry, never "Progress photos" with nothing in it. */
    private fun load() {
        loadJob?.cancel()
        update { copy(content = PhotosContent.Loading) }
        loadJob = combine(
            photos.photos,
            measurements.measurements,
            users.units,
            ProgressPhotosAction.Internal::Loaded,
        )
            .onEach { trySendAction(it) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                log("Loading the photos failed", e)
                trySendAction(ProgressPhotosAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    private fun openGallery(forSheet: Boolean) {
        isForSheet = forSheet
        update { copy(isChoosingSource = false) }
        sendEvent(ProgressPhotosEvent.OpenGallery)
    }

    private fun openCamera(forSheet: Boolean) {
        isForSheet = forSheet
        update { copy(isChoosingSource = false) }
        failed = null
        val problem = if (forSheet) {
            ProgressPhotosEvent.DraftFailed(PhotoProblem.NotSaved)
        } else {
            ProgressPhotosEvent.ShowSaveFailed
        }
        write("Making the camera's file", onFailed = { sendEvent(problem) }) {
            sendAction(ProgressPhotosAction.Internal.CameraReady(photos.newCapture()))
        }
    }

    private fun onCameraClosed(hasPhoto: Boolean) {
        val uri = capture
        capture = null
        if (hasPhoto && uri != null) onPicture(uri) else clearCaptures()
    }

    private fun onPicture(uri: String) {
        if (isForSheet) draft(uri, state.newAngle) else add(NewPhoto(uri, state.newAngle, state.newDate))
    }

    /** Copies the picture for New measurement, which keeps it until Save. */
    private fun draft(source: String, angle: PhotoAngle) {
        update { copy(draftingAngle = angle) }
        viewModelScope.launch {
            val result = try {
                ProgressPhotosEvent.DraftReady(angle, photos.addDraft(source))
            } catch (e: IOException) {
                log("Copying a photo failed", e)
                val isUnreadable = e is UnreadablePhotoException
                ProgressPhotosEvent.DraftFailed(if (isUnreadable) PhotoProblem.Unreadable else PhotoProblem.NotSaved)
            }
            sendAction(ProgressPhotosAction.Internal.Drafted(result))
            clearCaptures()
        }
    }

    private fun add(photo: NewPhoto) {
        if (state.isSaving) return
        failed = null
        showAngle(photo.angle)
        update { copy(isSaving = true) }
        viewModelScope.launch {
            val result = try {
                ProgressPhotosAction.Internal.Added(photos.add(photo.source, photo.angle, photo.date))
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
        private const val NEW_DATE = "photos-new-date"
        private const val FOR_SHEET = "photos-for-sheet"

        private fun SavedStateHandle.angle(key: String): PhotoAngle =
            get<String>(key)?.let(PhotoAngle::valueOf) ?: PhotoAngle.Front
    }
}

/** A picture to save: its `content://` URI, the angle it is for, and its day unless that is the one it was taken. */
data class NewPhoto(val source: String, val angle: PhotoAngle, val date: LocalDate?)

/** Why New measurement has no photo to show. */
enum class PhotoProblem { Unreadable, NotSaved, NoCamera }

data class ProgressPhotosState(
    val today: LocalDate,
    val angle: PhotoAngle = PhotoAngle.Front,
    val content: PhotosContent = PhotosContent.Loading,
    /** The side the photo being added is for: Add photo shows it, the camera and the gallery use it. */
    val newAngle: PhotoAngle = angle,
    /** The day picked for it in Add photo; null for the day it was taken. */
    val newDate: LocalDate? = null,
    /** The side of New measurement's photo that is being copied. */
    val draftingAngle: PhotoAngle? = null,
    /** The Add photo sheet is open. */
    val isChoosingSource: Boolean = false,
    /** A picture is being copied: the grid's first tile says so. */
    val isSaving: Boolean = false,
    /** The photo added or moved last, outlined in the grid. */
    val markedId: Long? = null,
    /** The photo shown large. */
    val openId: Long? = null,
    /** Every measurement, for the day of the open photo. */
    val measurements: List<Measurement> = emptyList(),
    val units: Units = Units(),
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

    /** What was measured on the open photo's day, in kg, % and cm; the date is what links them (TOM-166). */
    val openDayValues: Map<MeasurementType, Double> get() {
        val day = open?.date ?: return emptyMap()
        val onDay = measurements.filter { it.date == day }
        return DAY_TYPES.mapNotNull { type -> WeightTrend.dailyValues(onDay, type)[day]?.let { type to it } }.toMap()
    }

    /** The weigh-in nearest to the open photo's day, with its own day, when that day has none (TOM-174). */
    val openNearestWeight: Map.Entry<LocalDate, Double>? get() {
        val day = open?.date ?: return null
        val weights = WeightTrend.dailyValues(measurements, MeasurementType.WEIGHT)
        return WeightTrend.nearest(weights, day, WeightTrend.NEAREST_WEIGHT_DAYS)?.takeIf { it.key != day }
    }

    /** The other photos of the open one's day. */
    val openDayOthers: List<StoredPhoto> get() = open?.let { photosOn(it.date) - it }.orEmpty()

    /** At least one photo, from any angle and day. */
    val hasPhotos: Boolean get() = all.isNotEmpty()

    /** Days with a photo, for the histories. */
    val photoDays: Set<LocalDate> get() = all.mapTo(HashSet()) { it.date }

    /** Front, Side, Back. */
    fun photosOn(day: LocalDate): List<StoredPhoto> = all.filter { it.date == day }.sortedBy { it.angle }

    /** No photo from any angle, and none on its way. */
    val isEmpty: Boolean get() = content is PhotosContent.Loaded && all.isEmpty() && !isSaving

    /** The tab has its chips and grid, so Add photo floats over it. */
    val hasGrid: Boolean get() = content is PhotosContent.Loaded && !isEmpty
}

private val DAY_TYPES = listOf(MeasurementType.WEIGHT, MeasurementType.BODY_FAT) + BODY_LENGTH_TYPES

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

    /** What became of a picture for New measurement. */
    sealed interface DraftResult : ProgressPhotosEvent
    data class DraftReady(val angle: PhotoAngle, val file: File) : DraftResult
    data class DraftFailed(val problem: PhotoProblem) : DraftResult
}

sealed interface ProgressPhotosAction {
    data object Retry : ProgressPhotosAction
    data class SelectAngle(val angle: PhotoAngle) : ProgressPhotosAction
    data object AddClick : ProgressPhotosAction
    data object AddDismiss : ProgressPhotosAction
    data class SelectNewAngle(val angle: PhotoAngle) : ProgressPhotosAction
    data class SelectNewDate(val date: LocalDate) : ProgressPhotosAction

    /** Takes or chooses a photo of a side for New measurement (TOM-166). */
    data class AddToSheet(val angle: PhotoAngle, val fromCamera: Boolean) : ProgressPhotosAction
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

    /** Opens a day's first photo from a history. */
    data class OpenDay(val day: LocalDate) : ProgressPhotosAction
    data object Close : ProgressPhotosAction
    data class SetDate(val id: Long, val date: LocalDate) : ProgressPhotosAction
    data class SetAngle(val id: Long, val angle: PhotoAngle) : ProgressPhotosAction
    data class Delete(val id: Long) : ProgressPhotosAction

    sealed interface Internal : ProgressPhotosAction {
        data class Loaded(
            val photos: List<StoredPhoto>,
            val measurements: List<Measurement>,
            val units: Units,
        ) : Internal
        data object LoadFailed : Internal
        data class CameraReady(val uri: String) : Internal
        data class Added(val id: Long) : Internal
        data class Drafted(val result: ProgressPhotosEvent.DraftResult) : Internal
        data class Moved(val id: Long, val angle: PhotoAngle) : Internal
        data class AddFailed(val photo: NewPhoto, val isUnreadable: Boolean) : Internal
    }
}
