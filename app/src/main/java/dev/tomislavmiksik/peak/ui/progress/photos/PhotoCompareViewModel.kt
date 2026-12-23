package dev.tomislavmiksik.peak.ui.progress.photos

import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.ProgressPhotoRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import dev.tomislavmiksik.peak.ui.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.io.IOException
import javax.inject.Inject

/** Two progress photos next to each other (TOM-113). The choices are saved state. */
@HiltViewModel
class PhotoCompareViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val photos: ProgressPhotoRepository,
    private val measurements: MeasurementRepository,
    private val users: UserRepository,
) : BaseViewModel<PhotoCompareState, Unit, PhotoCompareAction>(
    initialState = PhotoCompareState(
        angle = savedStateHandle.get<String>(ANGLE)?.let(PhotoAngle::valueOf) ?: PhotoAngle.Front,
        mode = savedStateHandle.get<String>(MODE)?.let(CompareMode::valueOf) ?: CompareMode.SideBySide,
        leftId = savedStateHandle[LEFT],
        rightId = savedStateHandle[RIGHT],
    ),
) {
    private var loadJob: Job? = null

    init {
        load()
    }

    override fun handleAction(action: PhotoCompareAction) {
        when (action) {
            PhotoCompareAction.Retry -> load()
            is PhotoCompareAction.SelectAngle -> update { copy(angle = action.angle, leftId = null, rightId = null) }
            is PhotoCompareAction.SelectMode -> update { copy(mode = action.mode) }
            PhotoCompareAction.Swap -> state.comparison?.let { shown ->
                update { copy(leftId = shown.right.id, rightId = shown.left.id) }
            }
            is PhotoCompareAction.PickClick -> update { copy(picking = action.side) }
            PhotoCompareAction.PickDismiss -> update { copy(picking = null) }
            is PhotoCompareAction.Pick -> pick(action.id)
            is PhotoCompareAction.Internal.Loaded -> update {
                copy(
                    isLoading = false,
                    isError = false,
                    photos = action.photos,
                    measurements = action.measurements,
                    units = action.units,
                )
            }
            PhotoCompareAction.Internal.LoadFailed -> update { copy(isLoading = false, isError = true) }
        }
    }

    /** Both sides are kept, so changing one never moves the other. */
    private fun pick(id: Long) {
        val shown = state.comparison ?: return
        update {
            when (picking) {
                CompareSide.Left -> copy(picking = null, leftId = id, rightId = shown.right.id)
                CompareSide.Right -> copy(picking = null, leftId = shown.left.id, rightId = id)
                null -> this
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        update { copy(isLoading = true, isError = false) }
        loadJob = combine(
            photos.photos,
            measurements.measurements,
            users.units,
            PhotoCompareAction.Internal::Loaded,
        )
            .onEach { trySendAction(it) }
            .catch { e ->
                if (e !is SQLiteException && e !is IOException) throw e
                Log.w(TAG, "Loading the photos failed: ${e.javaClass.simpleName}")
                trySendAction(PhotoCompareAction.Internal.LoadFailed)
            }
            .launchIn(viewModelScope)
    }

    private inline fun update(transform: PhotoCompareState.() -> PhotoCompareState) {
        val new = state.transform()
        savedStateHandle[ANGLE] = new.angle.name
        savedStateHandle[MODE] = new.mode.name
        savedStateHandle[LEFT] = new.leftId
        savedStateHandle[RIGHT] = new.rightId
        // Worked out once per change, not on every recomposition.
        mutableStateFlow.value = new.copy(
            comparison = PhotoComparison.of(new.choices, new.measurements, new.leftId, new.rightId),
        )
    }

    companion object {
        /** The route's argument (see `PhotoCompareRoute`). */
        const val ANGLE = "angle"
        private const val MODE = "compare-mode"
        private const val LEFT = "compare-left"
        private const val RIGHT = "compare-right"
        private const val TAG = "PhotoCompare"
    }
}

enum class CompareMode { SideBySide, Slider }

enum class CompareSide { Left, Right }

data class PhotoCompareState(
    val angle: PhotoAngle = PhotoAngle.Front,
    val mode: CompareMode = CompareMode.SideBySide,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val photos: List<StoredPhoto> = emptyList(),
    val measurements: List<Measurement> = emptyList(),
    val units: Units = Units(),
    /** The photos the person chose; null for the first and the latest. */
    val leftId: Long? = null,
    val rightId: Long? = null,
    /** Null with fewer than two photos of the angle. */
    val comparison: PhotoComparison? = null,
    /** The side whose photo is being chosen. */
    val picking: CompareSide? = null,
) {
    /** The angle's photos that are on this phone, newest first. */
    val choices: List<StoredPhoto> get() = photos.filter { it.angle == angle && it.file != null }
}

sealed interface PhotoCompareAction {
    data object Retry : PhotoCompareAction
    data class SelectAngle(val angle: PhotoAngle) : PhotoCompareAction
    data class SelectMode(val mode: CompareMode) : PhotoCompareAction
    data object Swap : PhotoCompareAction
    data class PickClick(val side: CompareSide) : PhotoCompareAction
    data object PickDismiss : PhotoCompareAction
    data class Pick(val id: Long) : PhotoCompareAction

    sealed interface Internal : PhotoCompareAction {
        data class Loaded(
            val photos: List<StoredPhoto>,
            val measurements: List<Measurement>,
            val units: Units,
        ) : Internal

        data object LoadFailed : Internal
    }
}
