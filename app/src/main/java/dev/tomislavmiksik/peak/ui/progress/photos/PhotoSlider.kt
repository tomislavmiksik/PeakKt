package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * Two photos in one frame: [left] up to the handle, [right] after it (TOM-113). [share] is how much
 * of the frame [left] covers, 0 to 1. Dragging or tapping anywhere on it moves the handle; so do
 * TalkBack's adjust gesture (it is one slider element) and the arrow keys, by 5 %.
 */
@Composable
fun PhotoSlider(
    left: StoredPhoto,
    right: StoredPhoto,
    share: Float,
    onShareChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(share)
    val onChange by rememberUpdatedState(onShareChange)
    val description = stringResource(
        R.string.compare_slider,
        localizedDate(left.date, "MMMMd"),
        percentOf(share),
        localizedDate(right.date, "MMMMd"),
    )
    val line = MaterialTheme.colorScheme.surfaceContainerLowest
    // Shown while a keyboard's focus is on it, so its arrow keys are found.
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(PHOTO_RATIO)
            .clip(MaterialTheme.shapes.large)
            .pointerInput(Unit) { detectTapGestures { onChange(shareAt(it.x, size.width)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onChange(shareAt(change.position.x, size.width))
                }
            }
            .onKeyEvent { event ->
                val step = when (event.key) {
                    Key.DirectionLeft -> -STEP
                    Key.DirectionRight -> STEP
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) onChange((current + step).coerceIn(0f, 1f))
                true
            }
            .focusable(interactionSource = interactions)
            .then(
                if (isFocused) {
                    Modifier.border(
                        PeakSpacing.selectedOutline,
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.shapes.large,
                    )
                } else {
                    Modifier
                },
            )
            .clearAndSetSemantics {
                contentDescription = description
                testTag = "compare-slider"
                progressBarRangeInfo = ProgressBarRangeInfo(share, 0f..1f)
                setProgress { target ->
                    onChange(target.coerceIn(0f, 1f))
                    true
                }
            },
    ) {
        PhotoPicture(right, "compare-slider-right", Modifier.fillMaxSize())
        PhotoPicture(
            photo = left,
            tag = "compare-slider-left",
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * share) { this@drawWithContent.drawContent() }
                },
        )
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    val x = size.width * share
                    drawLine(line, Offset(x, 0f), Offset(x, size.height), PeakSpacing.selectedOutline.toPx())
                },
        )
        Icon(
            Icons.Outlined.SwapHoriz,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .centredAt(share)
                .clip(CircleShape)
                .background(line)
                .padding(PeakSpacing.md),
        )
        PhotoDate(localizedDate(left.date, "MMMd"), "compare-slider-left-date", Modifier.align(Alignment.BottomStart))
        PhotoDate(localizedDate(right.date, "MMMd"), "compare-slider-right-date", Modifier.align(Alignment.BottomEnd))
    }
}

/** Puts the middle of what it is on at [share] of the parent's width. */
private fun Modifier.centredAt(share: Float) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) {
        placeable.place(x = (constraints.maxWidth * share).toInt() - placeable.width / 2, y = 0)
    }
}

private fun shareAt(x: Float, width: Int): Float = if (width == 0) 0f else (x / width).coerceIn(0f, 1f)

internal fun percentOf(share: Float): Int = Math.round(share * PERCENT)

private const val STEP = 0.05f
private const val PERCENT = 100

//region Previews
@PreviewLightDark
@Composable
private fun PhotoSliderPreview() = PeakPreview {
    PhotoSlider(previewPhoto(1, 74), previewPhoto(2, 13), share = 0.5f, onShareChange = {})
}

@PreviewLightDark
@Composable
private fun PhotoSliderAtTheEndPreview() = PeakPreview {
    PhotoSlider(previewPhoto(1, 74), previewPhoto(2, 13), share = 1f, onShareChange = {})
}
//endregion
