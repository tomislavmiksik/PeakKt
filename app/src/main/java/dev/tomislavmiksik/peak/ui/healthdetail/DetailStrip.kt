@file:Suppress("MatchingDeclarationName") // Named after the composable.

package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.heightOfText
import dev.tomislavmiksik.peak.ui.base.components.squareOfText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** One part of a [DetailStrip]: its share is [amount], its line in the [DetailLegend] is [text]. */
internal data class StripPart(val text: String, val amount: Double, val color: Color)

/**
 * A bar divided by share, such as a night's stages, with each part named under it. TalkBack reads
 * [description], and then each part.
 */
@Composable
internal fun DetailStrip(parts: List<StripPart>, description: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
            modifier = Modifier
                .fillMaxWidth()
                .heightOfText(MaterialTheme.typography.bodyMedium)
                .clip(MaterialTheme.shapes.small)
                .semantics { contentDescription = description }
                .testTag("detail-chart"),
        ) {
            parts.filter { it.amount > 0 }.forEach { part ->
                Box(
                    Modifier
                        .weight(part.amount.toFloat())
                        .heightOfText(MaterialTheme.typography.bodyMedium)
                        .background(part.color),
                )
            }
        }
        DetailLegend(parts)
    }
}

/** What each colour of a strip or a chart stands for. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailLegend(parts: List<StripPart>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        parts.forEachIndexed { index, part ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            ) {
                Box(
                    Modifier
                        .squareOfText(MaterialTheme.typography.labelSmall)
                        .clip(CircleShape)
                        .background(part.color)
                        .clearAndSetSemantics {},
                )
                Text(
                    text = part.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("detail-part-$index"),
                )
            }
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailStripPreview() = PeakPreview {
    val sleep = PeakTheme.extendedColors.data.sleep
    DetailStrip(
        parts = listOf(
            StripPart("Deep · 1 h 22 min", 82.0, sleep.onContainer),
            StripPart("Light · 3 h 56 min", 236.0, sleep.color),
            StripPart("Awake · 16 min", 16.0, sleep.container),
        ),
        description = "",
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailLegendPreview() = PeakPreview {
    val activity = PeakTheme.extendedColors.data.activity
    DetailLegend(
        parts = listOf(StripPart("At rest", 0.0, activity.soft), StripPart("Active", 0.0, activity.color)),
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}
//endregion
