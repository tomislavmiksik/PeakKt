package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * Two-segment switch for a value or a mode (Side by side/Slider); a screen's pages are Material tabs,
 * as on Progress. [selectedIndex] is 0 for [first] and 1 for [second]. Segments get the test IDs
 * `<testTagPrefix>-0` and `<testTagPrefix>-1`.
 */
@Composable
fun PeakTabs(
    first: String,
    second: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "tabs",
) = PeakTabs(listOf(first, second), selectedIndex, onSelect, modifier, testTagPrefix)

/** The same switch with a segment for each of [labels] (Day, Week, Month). */
@Composable
fun PeakTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "tabs",
) {
    // The pill slides from one segment to the other: 0f is under the first, 1f under the second.
    val pillPosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tabs-pill",
    )
    val pillColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val pillInset = PeakSpacing.xs
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .drawBehind {
                val inset = pillInset.toPx()
                val segmentWidth = size.width / labels.size
                val pillHeight = size.height - 2 * inset
                drawRoundRect(
                    color = pillColor,
                    topLeft = Offset(segmentWidth * pillPosition + inset, inset),
                    size = Size(segmentWidth - 2 * inset, pillHeight),
                    cornerRadius = CornerRadius(pillHeight / 2),
                )
            }
            .selectableGroup(),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val labelColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "tabs-label",
            )
            // The whole track height is tappable (48dp); the pill drawn behind it is smaller.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PeakSpacing.touchTarget)
                    .selectable(
                        selected = selected,
                        onClick = { onSelect(index) },
                        role = Role.Tab,
                    )
                    .testTag("$testTagPrefix-$index")
                    .padding(pillInset),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        // The pill is drawn from the track's height (48 dp minimum, less the inset).
                        .fillMaxWidth()
                        .padding(horizontal = PeakSpacing.md, vertical = PeakSpacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakTabsFirstSelectedPreview() = PeakPreview {
    PeakTabs(
        first = "Week",
        second = "Month",
        selectedIndex = 0,
        onSelect = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@Composable
private fun PeakTabsSecondSelectedPreview() = PeakPreview {
    PeakTabs(
        first = "Side by side",
        second = "Slider",
        selectedIndex = 1,
        onSelect = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakTabsThreePreview() = PeakPreview {
    PeakTabs(
        labels = listOf("Day", "Week", "Month"),
        selectedIndex = 1,
        onSelect = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

/** Interactive in the preview's interactive mode. */
@PreviewLightDark
@Composable
private fun PeakTabsInteractivePreview() = PeakPreview {
    var selected by remember { mutableIntStateOf(0) }
    PeakTabs(
        first = "Week",
        second = "Month",
        selectedIndex = selected,
        onSelect = { selected = it },
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}
//endregion
