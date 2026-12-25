package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.io.File
import java.time.LocalDate

/** Add photos in New measurement (TOM-166): a place for each side, for photos that Save puts on [day]. */
@Composable
fun SheetPhotos(
    photos: Map<PhotoAngle, File>,
    day: LocalDate,
    /** The side whose photo is being copied. */
    draftingAngle: PhotoAngle?,
    enabled: Boolean,
    problem: PhotoProblem?,
    onAdd: (PhotoAngle, fromCamera: Boolean) -> Unit,
    onRemove: (PhotoAngle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        Text(
            text = stringResource(R.string.measurement_photos),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            PhotoAngle.entries.forEach { angle ->
                PhotoPlace(
                    angle = angle,
                    photo = photos[angle]?.let { StoredPhoto(id = 0, date = day, angle = angle, file = it) },
                    isBusy = angle == draftingAngle,
                    enabled = enabled && draftingAngle == null,
                    onAdd = { fromCamera -> onAdd(angle, fromCamera) },
                    onRemove = { onRemove(angle) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (problem != null) {
            Text(
                text = stringResource(problem.message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("measurement-photo-error"),
            )
        }
        Text(
            text = stringResource(R.string.measurement_photos_day),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One side: empty, being copied, or its photo. A tap opens the menu with where to get one, and Remove. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PhotoPlace(
    angle: PhotoAngle,
    photo: StoredPhoto?,
    isBusy: Boolean,
    enabled: Boolean,
    onAdd: (fromCamera: Boolean) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val tag = "measurement-photo-${angle.name.lowercase()}"
    val shape = MaterialTheme.shapes.large
    val outline = Modifier.border(PeakSpacing.outline, MaterialTheme.colorScheme.outlineVariant, shape)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(PHOTO_RATIO)
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = if (photo == null) stringResource(R.string.photos_add) else null,
            ) {
                // Else the keyboard comes back over the places after the camera or the gallery.
                focus.clearFocus()
                isMenuOpen = true
            }
            .then(if (photo == null) outline else Modifier)
            .testTag(tag),
    ) {
        when {
            isBusy -> CircularProgressIndicator(Modifier.testTag("measurement-photo-saving"))
            photo != null -> {
                PhotoPicture(photo, "$tag-picture", Modifier.fillMaxSize())
                PhotoDate(stringResource(angle.label), "$tag-label", Modifier.align(Alignment.BottomStart))
            }
            else -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
                modifier = Modifier.padding(PeakSpacing.xs),
            ) {
                Icon(
                    Icons.Outlined.AddAPhoto,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(angle.label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = { isMenuOpen = false },
            // A menu is its own window: Maestro needs the test tags as resource ids here too.
            modifier = Modifier.semantics { testTagsAsResourceId = true },
        ) {
            MenuItem(R.string.photos_take, Icons.Outlined.PhotoCamera, "measurement-photo-take") {
                isMenuOpen = false
                onAdd(true)
            }
            MenuItem(R.string.photos_choose, Icons.Outlined.PhotoLibrary, "measurement-photo-choose") {
                isMenuOpen = false
                onAdd(false)
            }
            if (photo != null) {
                MenuItem(R.string.measurement_photo_remove, Icons.Outlined.Close, "measurement-photo-remove") {
                    isMenuOpen = false
                    onRemove()
                }
            }
        }
    }
}

@Composable
private fun MenuItem(label: Int, icon: ImageVector, tag: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    )
}

private val PhotoProblem.message: Int
    get() = when (this) {
        PhotoProblem.Unreadable -> R.string.photos_unreadable
        PhotoProblem.NotSaved -> R.string.photos_save_failed
        PhotoProblem.NoCamera -> R.string.photos_no_camera
    }

//region Previews
private val previewDay = LocalDate.of(2026, 12, 24)

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "hr", fontScale = 2f)
@Composable
private fun SheetPhotosPreview() = PeakPreview {
    SheetPhotos(emptyMap(), previewDay, null, enabled = true, problem = null, onAdd = { _, _ -> }, onRemove = {})
}

/** Previews can't load a picture: Front shows its frame. */
@PreviewLightDark
@Composable
private fun SheetPhotosFilledPreview() = PeakPreview {
    SheetPhotos(
        photos = mapOf(PhotoAngle.Front to File("preview.jpg")),
        day = previewDay,
        draftingAngle = PhotoAngle.Side,
        enabled = true,
        problem = null,
        onAdd = { _, _ -> },
        onRemove = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SheetPhotosProblemPreview() = PeakPreview {
    SheetPhotos(
        photos = emptyMap(),
        day = previewDay,
        draftingAngle = null,
        enabled = true,
        problem = PhotoProblem.Unreadable,
        onAdd = { _, _ -> },
        onRemove = {},
    )
}
//endregion
