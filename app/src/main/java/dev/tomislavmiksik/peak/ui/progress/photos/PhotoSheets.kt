package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.ui.base.components.DayPicker
import dev.tomislavmiksik.peak.ui.base.components.DeleteDialog
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.dayText
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate

/** The sheets over the Photos tab while the state has them open: Add photo, or one photo (TOM-113). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSheets(state: ProgressPhotosState, onAction: (ProgressPhotosAction) -> Unit) {
    if (state.isChoosingSource) {
        ModalBottomSheet(
            onDismissRequest = { onAction(ProgressPhotosAction.AddDismiss) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) { AddPhotoSheetContent(state.newAngle, state.newDate, state.today, onAction) }
    }
    state.open?.let { photo ->
        var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }
        ModalBottomSheet(
            onDismissRequest = { onAction(ProgressPhotosAction.Close) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            PhotoSheetContent(
                photo = photo,
                today = state.today,
                onSetDate = { onAction(ProgressPhotosAction.SetDate(photo.id, it)) },
                onDelete = { isConfirmingDelete = true },
                onSetAngle = { onAction(ProgressPhotosAction.SetAngle(photo.id, it)) },
                day = {
                    PhotoDay(state.openDayValues, state.openNearestWeight, state.units, state.openDayOthers) {
                        onAction(ProgressPhotosAction.Open(it))
                    }
                },
            )
        }
        if (isConfirmingDelete) {
            DeleteDialog(
                title = stringResource(R.string.photos_delete_title),
                body = stringResource(R.string.photos_delete_body),
                onConfirm = { onAction(ProgressPhotosAction.Delete(photo.id)) },
                onDismiss = { isConfirmingDelete = false },
                tag = "photo-delete",
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AddPhotoSheetContent(
    angle: PhotoAngle,
    /** Null for the day the photo was taken, which is known once there is one. */
    date: LocalDate?,
    today: LocalDate,
    onAction: (ProgressPhotosAction) -> Unit,
) {
    Column(
        modifier = Modifier
            // A sheet is its own window: Maestro needs the test tags as resource ids here too.
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = PeakSpacing.lg),
    ) {
        Text(
            text = stringResource(R.string.photos_add),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(horizontal = PeakSpacing.xl, vertical = PeakSpacing.sm)
                .semantics { heading() }
                .testTag("photos-add-title"),
        )
        val padding = PaddingValues(horizontal = PeakSpacing.xl)
        AngleChoice(
            selected = angle,
            onSelect = { onAction(ProgressPhotosAction.SelectNewAngle(it)) },
            tag = "photos-add-angle",
            contentPadding = padding,
        )
        Labelled(R.string.photos_date, padding, Modifier.padding(vertical = PeakSpacing.sm)) {
            DayPicker(
                day = date ?: today,
                today = today,
                onSelect = { onAction(ProgressPhotosAction.SelectNewDate(it)) },
                tag = "photos-add-date",
                text = if (date == null) stringResource(R.string.photos_date_taken) else dayText(date, today),
                modifier = Modifier.padding(padding),
            )
        }
        SourceRow(Icons.Outlined.PhotoCamera, stringResource(R.string.photos_take), "photos-take") {
            onAction(ProgressPhotosAction.TakePhoto)
        }
        SourceRow(Icons.Outlined.PhotoLibrary, stringResource(R.string.photos_choose), "photos-choose") {
            onAction(ProgressPhotosAction.ChooseFromGallery)
        }
    }
}

/** Which side a photo is of, under the word Angle. */
@Composable
private fun AngleChoice(
    selected: PhotoAngle,
    onSelect: (PhotoAngle) -> Unit,
    tag: String,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Labelled(R.string.photos_angle, contentPadding) {
        AngleChips(selected, onSelect, tag = tag, contentPadding = contentPadding)
    }
}

@Composable
private fun Labelled(
    label: Int,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(contentPadding),
        )
        content()
    }
}

@Composable
private fun SourceRow(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = PeakSpacing.touchTarget)
            .padding(horizontal = PeakSpacing.xl, vertical = PeakSpacing.sm)
            .testTag(tag),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** One photo, large, with its side and its day (tap to change them), Delete photo, and what else is on its [day]. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
private fun PhotoSheetContent(
    photo: StoredPhoto,
    today: LocalDate,
    onSetDate: (LocalDate) -> Unit,
    onDelete: () -> Unit,
    onSetAngle: (PhotoAngle) -> Unit,
    day: @Composable () -> Unit = {},
) {
    val scroll = rememberScrollState()
    // Another photo of the day opens in the same sheet, from under the picture.
    LaunchedEffect(photo.id) { scroll.scrollTo(0) }
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .verticalScroll(scroll)
            .navigationBarsPadding()
            .padding(horizontal = PeakSpacing.xl)
            .padding(bottom = PeakSpacing.lg),
    ) {
        PhotoPicture(
            photo = photo,
            tag = "photo-sheet-picture",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PHOTO_RATIO)
                .clip(MaterialTheme.shapes.large),
        )
        if (photo.file == null) {
            InfoNote(stringResource(R.string.photos_missing_body), tag = "photo-sheet-missing", isBoxed = false)
        }
        AngleChoice(photo.angle, onSetAngle, tag = "photo-sheet-angle")
        // Delete photo goes under the date when both don't fit on a line.
        FlowRow(
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            DayPicker(
                day = photo.date,
                today = today,
                onSelect = onSetDate,
                tag = "photo-sheet-date",
                modifier = Modifier.weight(1f),
                text = localizedDate(photo.date, "yMMMd"),
            )
            TextButton(
                onClick = onDelete,
                // Muted, not error red: deleting is a choice the dialog confirms, not an error.
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("photo-sheet-delete"),
            ) { Text(stringResource(R.string.photos_delete)) }
        }
        day()
    }
}

//region Previews
private val previewToday = LocalDate.of(2026, 12, 24)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AddPhotoSheetPreview() = PeakPreview {
    AddPhotoSheetContent(PhotoAngle.Front, date = null, today = previewToday, onAction = {})
}

@PreviewLightDark
@Composable
private fun AddPhotoSheetPickedDayPreview() = PeakPreview {
    AddPhotoSheetContent(PhotoAngle.Back, date = previewToday.minusDays(9), today = previewToday, onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AngleChoicePreview() = PeakPreview { AngleChoice(PhotoAngle.Side, onSelect = {}, tag = "preview") }

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "hr", fontScale = 2f)
@Composable
private fun PhotoSheetPreview() = PeakPreview {
    PhotoSheetContent(previewPhoto(1, 13), previewToday, {}, {}, {}) { PhotoDayPreviewContent() }
}

@PreviewLightDark
@Composable
private fun PhotoSheetMissingPreview() = PeakPreview {
    PhotoSheetContent(previewPhoto(1, 13, onPhone = false), previewToday, {}, {}, {})
}

//endregion
