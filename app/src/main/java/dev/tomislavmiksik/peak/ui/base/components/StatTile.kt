package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * A label over a value on a soft [tint], for a row of tiles under a chart. The row needs
 * `height(IntrinsicSize.Min)` so its tiles are equally tall. [tag] is the value's test ID; [isLarge] is for two
 * tiles a row; [note] goes under the value.
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    tint: ColorFamily,
    tag: String,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
    note: String? = null,
) {
    val style = if (isLarge) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
        modifier = modifier
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.large)
            .background(tint.soft)
            .padding(PeakSpacing.md),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint.onSoft)
        Text(
            text = value,
            style = style.tabular(),
            color = tint.onSoft,
            modifier = Modifier.testTag(tag),
        )
        note?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = tint.onSoft,
                modifier = Modifier.testTag("$tag-note"),
            )
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun StatTilePreview() = PeakPreview {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier
            .padding(PeakSpacing.lg)
            .height(IntrinsicSize.Min),
    ) {
        val data = PeakTheme.extendedColors.data
        StatTile("Total", "68,880", data.activity, "a", Modifier.weight(1f), isLarge = true)
        StatTile("Average bedtime", "23:35", data.sleep, "b", Modifier.weight(1f))
        StatTile("Weight", "≈ 94.6 kg", data.weight, "c", Modifier.weight(1f), note = "Approximate, from Dec 22")
    }
}
//endregion
