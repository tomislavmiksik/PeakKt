package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import coil.compose.AsyncImage
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate

/** Width to height of a photo in the grid and in its sheet, as the boards draw it. */
internal const val PHOTO_RATIO = 3f / 4f

/**
 * A progress photo, loaded at the size it is shown (TOM-113). One that isn't on this phone (a
 * restored backup has no pictures) or can't be opened says so instead of staying blank.
 * TalkBack reads "Front photo, December 6". [tag] is the picture's test ID; the message's is
 * `<tag>-unavailable`.
 */
@Composable
fun PhotoPicture(
    photo: StoredPhoto,
    tag: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    var failed by remember(photo.file) { mutableStateOf(false) }
    val description = photoDescription(photo)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics { contentDescription = description }
            .testTag(tag),
    ) {
        if (photo.file != null && !failed) {
            AsyncImage(
                model = photo.file,
                contentDescription = null,
                contentScale = contentScale,
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
                modifier = Modifier.padding(PeakSpacing.sm),
            ) {
                Icon(
                    Icons.Outlined.HideImage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(if (photo.file == null) R.string.photos_missing else R.string.photos_broken),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("$tag-unavailable"),
                )
            }
        }
    }
}

/** "Front photo, December 6", with the year for one from another year. */
@Composable
internal fun photoDescription(photo: StoredPhoto): String {
    val skeleton = if (photo.date.year == LocalDate.now().year) "MMMMd" else "yMMMMd"
    return stringResource(photo.angle.photoName, localizedDate(photo.date, skeleton))
}

internal val PhotoAngle.label: Int
    get() = when (this) {
        PhotoAngle.Front -> R.string.photos_front
        PhotoAngle.Side -> R.string.photos_side
        PhotoAngle.Back -> R.string.photos_back
    }

private val PhotoAngle.photoName: Int
    get() = when (this) {
        PhotoAngle.Front -> R.string.photos_front_photo
        PhotoAngle.Side -> R.string.photos_side_photo
        PhotoAngle.Back -> R.string.photos_back_photo
    }

//region Previews
/** Previews can't load a picture, so this shows the empty frame; the other state is a missing one. */
@PreviewLightDark
@Composable
private fun PhotoPicturePreview() = PeakPreview {
    PhotoPicture(
        photo = StoredPhoto(1, LocalDate.of(2026, 12, 6), PhotoAngle.Front, java.io.File("preview.jpg")),
        tag = "preview",
        modifier = Modifier
            .padding(PeakSpacing.lg)
            .fillMaxWidth()
            .aspectRatio(PHOTO_RATIO)
            .clip(MaterialTheme.shapes.large),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PhotoPictureMissingPreview() = PeakPreview {
    PhotoPicture(
        photo = StoredPhoto(1, LocalDate.of(2026, 12, 6), PhotoAngle.Side, file = null),
        tag = "preview",
        modifier = Modifier
            .padding(PeakSpacing.lg)
            .fillMaxWidth()
            .aspectRatio(PHOTO_RATIO)
            .clip(MaterialTheme.shapes.large),
    )
}
//endregion
