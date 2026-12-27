package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.ui.base.components.BackHeader
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakTabs
import dev.tomislavmiksik.peak.ui.base.components.StatTile
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.progress.signedLengthText
import dev.tomislavmiksik.peak.ui.progress.signedWeightText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/** Compare (TOM-113), from the Photos tab: two photos of one angle side by side or under a slider. */
@Composable
fun PhotoCompareScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PhotoCompareViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    PhotoCompareContent(state, viewModel::trySendAction, onBack, modifier)
}

@Composable
private fun PhotoCompareContent(
    state: PhotoCompareState,
    onAction: (PhotoCompareAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val comparison = state.comparison
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        BackHeader(stringResource(R.string.compare_title), onBack, tag = "compare") {
            if (comparison != null) {
                IconButton(
                    onClick = { onAction(PhotoCompareAction.Swap) },
                    modifier = Modifier.testTag("compare-swap"),
                ) {
                    Icon(
                        Icons.Outlined.SwapHoriz,
                        contentDescription = stringResource(R.string.compare_swap),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        when {
            state.isLoading -> Unit
            state.isError -> EmptyState(
                title = stringResource(R.string.photos_error_title),
                body = stringResource(R.string.photos_error_body),
                primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                    onAction(PhotoCompareAction.Retry)
                },
            )

            else -> Column(Modifier.verticalScroll(rememberScrollState())) {
                AngleChips(state.angle, onSelect = { onAction(PhotoCompareAction.SelectAngle(it)) })
                if (comparison == null) {
                    Text(
                        text = stringResource(R.string.compare_needs_two),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm)
                            .testTag("compare-needs-two"),
                    )
                } else {
                    Comparison(state, comparison, onAction)
                }
            }
        }
    }
    val side = state.picking
    if (side != null && comparison != null) {
        ChoosePhotoSheet(
            photos = state.choices,
            chosen = if (side == CompareSide.Left) comparison.left else comparison.right,
            other = if (side == CompareSide.Left) comparison.right else comparison.left,
            onChoose = { onAction(PhotoCompareAction.Pick(it.id)) },
            onDismiss = { onAction(PhotoCompareAction.PickDismiss) },
        )
    }
}

@Composable
private fun Comparison(
    state: PhotoCompareState,
    comparison: PhotoComparison,
    onAction: (PhotoCompareAction) -> Unit,
) {
    // The handle stays where it was while the person switches modes or photos.
    var share by rememberSaveable { mutableFloatStateOf(HALF) }
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
        modifier = Modifier.padding(start = PeakSpacing.lg, end = PeakSpacing.lg, bottom = PeakSpacing.xl),
    ) {
        PeakTabs(
            first = stringResource(R.string.compare_side_by_side),
            second = stringResource(R.string.compare_slider_mode),
            selectedIndex = state.mode.ordinal,
            onSelect = { onAction(PhotoCompareAction.SelectMode(CompareMode.entries[it])) },
            testTagPrefix = "compare-mode",
        )
        when (state.mode) {
            CompareMode.SideBySide -> Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                SidePhoto(comparison.left, "compare-left", Modifier.weight(1f))
                SidePhoto(comparison.right, "compare-right", Modifier.weight(1f))
            }

            CompareMode.Slider -> PhotoSlider(comparison.left, comparison.right, share, onShareChange = { share = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            PickButton(comparison.left, "compare-pick-left", Modifier.weight(1f)) {
                onAction(PhotoCompareAction.PickClick(CompareSide.Left))
            }
            PickButton(comparison.right, "compare-pick-right", Modifier.weight(1f)) {
                onAction(PhotoCompareAction.PickClick(CompareSide.Right))
            }
        }
        Changes(comparison, state.units)
        Text(
            text = stringResource(R.string.compare_private),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SidePhoto(photo: StoredPhoto, tag: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .aspectRatio(PHOTO_RATIO)
            .clip(MaterialTheme.shapes.large),
    ) {
        PhotoPicture(photo, tag, Modifier.fillMaxSize())
        PhotoDate(localizedDate(photo.date, "MMMd"), "$tag-date", Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun PickButton(photo: StoredPhoto, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = PeakSpacing.touchTarget)
            .testTag(tag),
    ) {
        Icon(Icons.Outlined.CalendarMonth, contentDescription = stringResource(R.string.compare_choose))
        Text(
            text = localizedDate(photo.date, "yMMMd"),
            modifier = Modifier
                .padding(start = PeakSpacing.sm)
                .testTag("$tag-date"),
        )
    }
}

/** Weight, waist and time between the two photos, each in its data tint, and under them what the first two rest on. */
@Composable
private fun Changes(comparison: PhotoComparison, units: Units) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        ChangeTiles(comparison, units)
        weightNote(comparison)?.let { InfoNote(it, tag = "compare-weight-note", isBoxed = false) }
        waistNote(comparison)?.let { InfoNote(it, tag = "compare-waist-note", isBoxed = false) }
    }
}

@Composable
private fun ChangeTiles(comparison: PhotoComparison, units: Units) {
    val data = PeakTheme.extendedColors.data
    val none = stringResource(R.string.progress_no_value)
    val weeks = (comparison.days / DAYS_IN_WEEK).toInt()
    val time = if (weeks >= 2) {
        pluralStringResource(R.plurals.compare_weeks, weeks, weeks)
    } else {
        pluralStringResource(R.plurals.hevy_days, comparison.days.toInt(), comparison.days.toInt())
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier.height(IntrinsicSize.Min),
    ) {
        StatTile(
            label = stringResource(R.string.progress_weight_title),
            value = comparison.weight.value?.let {
                val text = signedWeightText(it, units.weight)
                if (comparison.weight.nearest.isEmpty()) text else stringResource(R.string.photos_approximate, text)
            } ?: none,
            tint = data.weight,
            tag = "compare-weight",
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.progress_waist),
            value = comparison.waist.value?.let { signedLengthText(it, units.length) } ?: none,
            tint = data.measurements,
            tag = "compare-waist",
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.compare_time),
            value = time,
            tint = data.goal,
            tag = "compare-time",
            modifier = Modifier.weight(1f),
        )
    }
}

/** That the change is approximate, or why there is none; null for an exact one. */
@Composable
private fun weightNote(comparison: PhotoComparison): String? {
    val change = comparison.weight
    return when {
        change.missing.isNotEmpty() -> stringResource(R.string.compare_weight_missing, comparison.dates(change.missing))
        change.value == null -> stringResource(R.string.compare_weight_same)
        change.nearest.isEmpty() -> null
        else -> {
            val from = change.nearest.map { (photo, entry) ->
                stringResource(R.string.compare_weight_nearest, comparison.date(photo), comparison.date(entry))
            }
            (listOf(stringResource(R.string.compare_weight_approximate)) + from).joinToString(" ")
        }
    }
}

@Composable
private fun waistNote(comparison: PhotoComparison): String? {
    val change = comparison.waist
    return when {
        change.missing.isNotEmpty() -> stringResource(R.string.compare_waist_missing, comparison.dates(change.missing))
        change.value == null -> stringResource(R.string.compare_waist_same)
        else -> null
    }
}

/** "Aug 4", with the year when the photos are from two. */
@Composable
private fun PhotoComparison.date(day: LocalDate): String =
    localizedDate(day, if (left.date.year == right.date.year) "MMMd" else "yMMMd")

@Composable
private fun PhotoComparison.dates(days: Set<LocalDate>): String = if (days.size > 1) {
    stringResource(R.string.compare_days_neither, date(days.first()), date(days.last()))
} else {
    date(days.first())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoosePhotoSheet(
    photos: List<StoredPhoto>,
    chosen: StoredPhoto,
    other: StoredPhoto,
    onChoose: (StoredPhoto) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) { ChoosePhotoContent(photos, chosen, other, onChoose) }
}

/** The angle's photos by day; the one on the other side can't be picked twice. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ChoosePhotoContent(
    photos: List<StoredPhoto>,
    chosen: StoredPhoto,
    other: StoredPhoto,
    onChoose: (StoredPhoto) -> Unit,
) {
    Column(
        modifier = Modifier
            // A sheet is its own window: Maestro needs the test tags as resource ids here too.
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(bottom = PeakSpacing.lg)
            .selectableGroup(),
    ) {
        Text(
            text = stringResource(R.string.compare_choose),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(horizontal = PeakSpacing.xl, vertical = PeakSpacing.sm)
                .semantics { heading() }
                .testTag("compare-choose-title"),
        )
        photos.forEach { photo ->
            val enabled = photo.id != other.id
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = photo.id == chosen.id,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onChoose(photo) },
                    )
                    .heightIn(min = PeakSpacing.touchTarget)
                    .padding(horizontal = PeakSpacing.xl)
                    .testTag("compare-choice-${photo.id}"),
            ) {
                RadioButton(selected = photo.id == chosen.id, onClick = null, enabled = enabled)
                Text(
                    text = localizedDate(photo.date, "EEEMMMdy"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

private const val HALF = 0.5f
private const val DAYS_IN_WEEK = 7L

//region Previews
private val previewPhotos = listOf(previewPhoto(3, 13), previewPhoto(2, 41), previewPhoto(1, 74))

private val previewState = PhotoCompareState(
    isLoading = false,
    photos = previewPhotos,
    comparison = PhotoComparison(
        left = previewPhotos.last(),
        right = previewPhotos.first(),
        weight = PhotoChange(-3.2),
        waist = PhotoChange(-4.0),
        days = 61,
    ),
)

@Composable
private fun ComparePreview(state: PhotoCompareState) = PeakPreview {
    PhotoCompareContent(state, onAction = {}, onBack = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CompareSideBySidePreview() = ComparePreview(previewState)

@PreviewLightDark
@Composable
private fun CompareSliderPreview() = ComparePreview(previewState.copy(mode = CompareMode.Slider))

@PreviewLightDark
@Composable
private fun CompareWithoutMeasurementsPreview() = ComparePreview(
    previewState.copy(
        comparison = previewState.comparison?.copy(weight = PhotoChange(), waist = PhotoChange(), days = 6),
    ),
)

/** Without the photos, which would push the tiles off the preview. */
@PreviewLightDark
@PreviewFontScale
@Preview(locale = "hr", fontScale = 2f)
@Composable
private fun ChangesApproximatePreview() = PeakPreview {
    val (older, newer) = previewPhotos.last().date to previewPhotos.first().date
    Changes(
        previewState.comparison!!.copy(
            weight = PhotoChange(-3.2, nearest = mapOf(newer to newer.plusDays(4))),
            waist = PhotoChange(missing = setOf(older, newer)),
        ),
        Units(),
    )
}

@PreviewLightDark
@Composable
private fun CompareNeedsTwoPreview() = ComparePreview(previewState.copy(comparison = null))

@PreviewLightDark
@Composable
private fun CompareErrorPreview() = ComparePreview(previewState.copy(isError = true))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ChoosePhotoPreview() = PeakPreview {
    ChoosePhotoContent(previewPhotos, previewPhotos.last(), previewPhotos.first(), onChoose = {})
}
//endregion
