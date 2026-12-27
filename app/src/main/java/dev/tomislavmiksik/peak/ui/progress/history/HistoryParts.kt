package dev.tomislavmiksik.peak.ui.progress.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.progress.photos.PhotoSheets
import dev.tomislavmiksik.peak.ui.progress.photos.PhotosEffects
import dev.tomislavmiksik.peak.ui.progress.photos.ProgressPhotosAction
import dev.tomislavmiksik.peak.ui.progress.photos.ProgressPhotosViewModel
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate

/** The card's number and, under it, how far it moved in the range: "−3.2 kg since Oct 6". */
@Composable
internal fun HistoryHeadline(value: String, change: String?, valueTag: String, changeTag: String) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.tabular(),
            modifier = Modifier.testTag(valueTag),
        )
        change?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(changeTag),
            )
        }
    }
}

/** The days with progress photos, and what opens a day's; see [rememberDayPhotos]. */
@Immutable
data class DayPhotos(val days: Set<LocalDate> = emptySet(), val onOpen: (LocalDate) -> Unit = {})

/** Progress photos for a history (TOM-166): draws the opened one over it, as the Photos tab does. */
@Composable
fun rememberDayPhotos(
    snackbarHostState: SnackbarHostState,
    viewModel: ProgressPhotosViewModel = hiltViewModel(),
): DayPhotos {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    PhotosEffects(viewModel, snackbarHostState, onSheetPhoto = {})
    PhotoSheets(state, viewModel::trySendAction)
    val days = remember(state.content) { state.photoDays }
    return remember(days, viewModel) {
        DayPhotos(days) { viewModel.trySendAction(ProgressPhotosAction.OpenDay(it)) }
    }
}

/** Opens the photos of [day], on a day that has them. */
@Composable
internal fun DayPhotosButton(day: LocalDate, photos: DayPhotos) {
    if (day !in photos.days) return
    IconButton(onClick = { photos.onOpen(day) }, modifier = Modifier.testTag("history-photos-$day")) {
        DayPhotosIcon(day)
    }
}

/** The mark alone, for a row that opens the photos of [day] itself. */
@Composable
internal fun DayPhotosIcon(day: LocalDate, modifier: Modifier = Modifier) {
    Icon(
        Icons.Outlined.PhotoLibrary,
        contentDescription = stringResource(R.string.history_photos, localizedDate(day, "MMMMd")),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

//region Previews
@PreviewLightDark
@Composable
private fun DayPhotosButtonPreview() = PeakPreview {
    val day = LocalDate.of(2026, 12, 24)
    DayPhotosButton(day, DayPhotos(setOf(day)))
}

@PreviewLightDark
@Composable
private fun HistoryHeadlinePreview() = PeakPreview {
    HistoryHeadline("94.1 kg", "−3.2 kg since Oct 6", valueTag = "value", changeTag = "change")
}
//endregion
