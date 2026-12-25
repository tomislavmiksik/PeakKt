package dev.tomislavmiksik.peak.ui.progress.photos

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.progress.ProgressAction
import kotlinx.coroutines.launch

/**
 * Opens the camera app and Android's photo picker for [viewModel], neither of which needs a
 * permission, and shows its snackbars (TOM-113). Kept by the whole Progress screen, not the tab, so
 * a result that arrives after Android ended Peak finds its way back. [onSheetPhoto] gets what New measurement asked
 * for (TOM-166).
 */
@Composable
fun PhotosEffects(
    viewModel: ProgressPhotosViewModel,
    snackbarHostState: SnackbarHostState,
    onSheetPhoto: (ProgressAction) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) {
        viewModel.trySendAction(ProgressPhotosAction.CameraClosed(hasPhoto = it))
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
        viewModel.trySendAction(ProgressPhotosAction.GalleryClosed(it?.toString()))
    }

    suspend fun show(message: Int, tone: SnackbarTone, action: Int? = null): SnackbarResult {
        snackbarHostState.currentSnackbarData?.dismiss()
        return snackbarHostState.showSnackbar(
            ToneSnackbarVisuals(resources.getString(message), tone, action?.let(resources::getString)),
        )
    }

    EventsEffect(viewModel) { event ->
        when (event) {
            is ProgressPhotosEvent.OpenCamera -> try {
                camera.launch(Uri.parse(event.uri))
            } catch (_: ActivityNotFoundException) {
                viewModel.trySendAction(ProgressPhotosAction.NoCamera)
            }

            ProgressPhotosEvent.OpenGallery ->
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

            is ProgressPhotosEvent.ShowAdded -> scope.launch {
                val result = show(R.string.photos_added, SnackbarTone.Success, R.string.progress_undo)
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.trySendAction(ProgressPhotosAction.UndoAdd(event.id))
                }
            }

            ProgressPhotosEvent.ShowAddFailed -> scope.launch {
                val result = show(R.string.photos_save_failed, SnackbarTone.Error, R.string.common_retry)
                val retry = result == SnackbarResult.ActionPerformed
                viewModel.trySendAction(
                    if (retry) ProgressPhotosAction.RetryAdd else ProgressPhotosAction.GiveUpAdd,
                )
            }

            ProgressPhotosEvent.ShowUnreadable -> scope.launch { show(R.string.photos_unreadable, SnackbarTone.Error) }
            ProgressPhotosEvent.ShowNoCamera -> scope.launch { show(R.string.photos_no_camera, SnackbarTone.Error) }
            ProgressPhotosEvent.ShowSaveFailed -> scope.launch {
                show(R.string.progress_snackbar_save_failed, SnackbarTone.Error)
            }
            ProgressPhotosEvent.ShowDeleteFailed -> scope.launch {
                show(R.string.photos_delete_failed, SnackbarTone.Error)
            }
            is ProgressPhotosEvent.DraftReady -> onSheetPhoto(ProgressAction.SheetPhoto(event.angle, event.file))
            is ProgressPhotosEvent.DraftFailed -> onSheetPhoto(ProgressAction.SheetPhotoFailed(event.problem))
        }
    }
}
