package dev.tomislavmiksik.peak.ui.progress

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview

@Composable
fun ProgressScreen(
    modifier: Modifier = Modifier,
) {
    // TODO(TOM-104): wire the photo picker to progress photos
    @Suppress("UnusedPrivateProperty", "unused")
    val pickMedia =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
            uris ->
            // Callback is invoked after the user selects media items or closes the
            // photo picker.
            if (uris != null) {
                Log.d("PhotoPicker", "Number of items selected: ${uris}")
            } else {
                Log.d("PhotoPicker", "No media selected")
            }
        }

    ProgressContent(modifier = modifier)
}

@Composable
private fun ProgressContent(modifier: Modifier = Modifier) {
    EmptyState(
        title = stringResource(R.string.progress_title),
        body = stringResource(R.string.common_coming_soon),
        modifier = modifier,
    )
}

//region Previews
// Previews the content: the photo picker launcher needs an activity, which previews don't have.
@PreviewLightDark
@Composable
private fun ProgressScreenPreview() = PeakPreview { ProgressContent() }
//endregion
