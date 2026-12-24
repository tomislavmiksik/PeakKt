package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.meals.components.MealChip
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Progress's Photos tab (TOM-113): one angle's photos by month, or how to start when there are none. */
@Composable
fun PhotosTab(
    state: ProgressPhotosState,
    onAction: (ProgressPhotosAction) -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    onCompare: () -> Unit = {},
) {
    when {
        state.content is PhotosContent.Loading -> Unit
        state.content is PhotosContent.Error -> EmptyState(
            title = stringResource(R.string.photos_error_title),
            body = stringResource(R.string.photos_error_body),
            primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                onAction(ProgressPhotosAction.Retry)
            },
            modifier = modifier,
        )

        state.isEmpty -> EmptyState(
            title = stringResource(R.string.photos_empty_title),
            body = stringResource(R.string.photos_empty_body),
            primaryAction = EmptyStateAction(stringResource(R.string.photos_add)) {
                onAction(ProgressPhotosAction.AddClick)
            },
            modifier = modifier,
        )

        else -> Column(modifier) {
            AngleChips(state.angle, onSelect = { onAction(ProgressPhotosAction.SelectAngle(it)) })
            if (state.canCompare) CompareButton(onCompare)
            PhotoGrid(state, onAction, gridState)
        }
    }
}

/** Front, Side and Back: which photos show, or which side one photo is of. */
@Composable
internal fun AngleChips(
    selected: PhotoAngle,
    onSelect: (PhotoAngle) -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "photos-angle",
    contentPadding: PaddingValues = PaddingValues(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm),
) {
    val scroll = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            // Chips that all fit leave a sideways flick to Progress's pages.
            .horizontalScroll(scroll, enabled = scroll.canScrollForward || scroll.canScrollBackward)
            .padding(contentPadding),
    ) {
        PhotoAngle.entries.forEach { angle ->
            MealChip(
                label = stringResource(angle.label),
                selected = angle == selected,
                onClick = { onSelect(angle) },
                tag = "$tag-${angle.name.lowercase()}",
            )
        }
    }
}

@Composable
private fun CompareButton(onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PeakSpacing.lg)
            .heightIn(min = PeakSpacing.touchTarget)
            .testTag("photos-compare"),
    ) {
        Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
        Text(stringResource(R.string.photos_compare), modifier = Modifier.padding(start = PeakSpacing.sm))
    }
}

@Composable
private fun PhotoGrid(
    state: ProgressPhotosState,
    onAction: (ProgressPhotosAction) -> Unit,
    gridState: LazyGridState,
) {
    ScrollToMarked(state, gridState)
    val byMonth = state.shown.groupBy { YearMonth.from(it.date) }
    val thisMonth = YearMonth.from(state.today)
    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        state = gridState,
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        // Room under the last row for the Add photo button.
        contentPadding = PaddingValues(
            start = PeakSpacing.lg,
            end = PeakSpacing.lg,
            bottom = PeakSpacing.xxxl * 2,
        ),
    ) {
        // A new photo is almost always the newest, so its place is held at the start.
        if (state.isSaving && thisMonth !in byMonth) {
            monthHeader(thisMonth, thisMonth)
            item(key = "saving") { SavingTile() }
        }
        byMonth.forEach { (month, photos) ->
            monthHeader(month, thisMonth)
            if (state.isSaving && month == thisMonth) item(key = "saving") { SavingTile() }
            items(photos, key = { it.id }) { photo ->
                PhotoTile(photo, isNew = photo.id == state.markedId) { onAction(ProgressPhotosAction.Open(photo.id)) }
            }
        }
        if (byMonth.isEmpty() && !state.isSaving) {
            item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.photos_angle_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(vertical = PeakSpacing.sm)
                        .testTag("photos-angle-empty"),
                )
            }
        }
    }
}

/** Brings the photo just added or moved into view, once: it may be months down the grid. */
@Composable
private fun ScrollToMarked(state: ProgressPhotosState, gridState: LazyGridState) {
    val item = state.markedItem
    val mark = "${state.markedId} ${state.angle}"
    var scrolledTo by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(mark, item) {
        if (item != null && mark != scrolledTo) {
            scrolledTo = mark
            // A little below the top, so the month above it shows too.
            gridState.scrollToItem(item, -gridState.layoutInfo.viewportSize.height / 3)
        }
    }
}

private fun LazyGridScope.monthHeader(month: YearMonth, thisMonth: YearMonth) {
    item(key = "month-$month", span = { GridItemSpan(maxLineSpan) }) {
        Text(
            text = localizedDate(month.atDay(1), if (month.year == thisMonth.year) "LLLL" else "LLLLy"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = PeakSpacing.sm)
                .semantics { heading() }
                .testTag("photos-month"),
        )
    }
}

@Composable
private fun PhotoTile(photo: StoredPhoto, isNew: Boolean, onOpen: () -> Unit) {
    val tag = "photos-tile-${photo.id}"
    val shape = MaterialTheme.shapes.large
    val outline = if (isNew) {
        Modifier.border(PeakSpacing.selectedOutline, MaterialTheme.colorScheme.primary, shape)
    } else {
        Modifier
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(PHOTO_RATIO)
            .clip(shape)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.photos_open), onClick = onOpen)
            .then(outline),
    ) {
        PhotoPicture(photo, tag, Modifier.fillMaxSize())
        PhotoDate(
            text = localizedDate(photo.date, "MMMd"),
            tag = "$tag-date",
            modifier = Modifier.align(Alignment.BottomStart),
        )
    }
}

/** A photo's day over its corner, readable on any picture. */
@Composable
internal fun PhotoDate(text: String, tag: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.inverseOnSurface,
        modifier = modifier
            .padding(PeakSpacing.sm)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = DATE_ALPHA))
            .padding(horizontal = PeakSpacing.sm, vertical = PeakSpacing.xxs)
            .testTag(tag),
    )
}

@Composable
private fun SavingTile() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(PHOTO_RATIO)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .testTag("photos-saving"),
    ) {
        CircularProgressIndicator()
        Text(
            text = stringResource(R.string.photos_saving),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val COLUMNS = 3
private const val DATE_ALPHA = 0.72f

//region Previews
private val previewToday = LocalDate.of(2026, 12, 19)

internal fun previewPhoto(id: Long, daysAgo: Long, onPhone: Boolean = true) = StoredPhoto(
    id = id,
    date = previewToday.minusDays(daysAgo),
    angle = PhotoAngle.Front,
    file = File("preview.jpg").takeIf { onPhone },
)

private val previewState = ProgressPhotosState(
    today = previewToday,
    content = PhotosContent.Loaded(listOf(previewPhoto(4, 13), previewPhoto(3, 20), previewPhoto(2, 34))),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PhotosTabPreview() = PeakPreview { PhotosTab(previewState.copy(markedId = 4), onAction = {}) }

@PreviewLightDark
@Composable
private fun PhotosTabSavingPreview() = PeakPreview { PhotosTab(previewState.copy(isSaving = true), onAction = {}) }

@PreviewLightDark
@Composable
private fun PhotosTabMissingFilesPreview() = PeakPreview {
    PhotosTab(
        previewState.copy(content = PhotosContent.Loaded(listOf(previewPhoto(1, 13, onPhone = false)))),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun PhotosTabOtherAnglePreview() = PeakPreview {
    PhotosTab(previewState.copy(angle = PhotoAngle.Side), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PhotosTabEmptyPreview() = PeakPreview {
    PhotosTab(previewState.copy(content = PhotosContent.Loaded(emptyList())), onAction = {})
}

@PreviewLightDark
@Composable
private fun PhotosTabErrorPreview() = PeakPreview {
    PhotosTab(previewState.copy(content = PhotosContent.Error), onAction = {})
}
//endregion
