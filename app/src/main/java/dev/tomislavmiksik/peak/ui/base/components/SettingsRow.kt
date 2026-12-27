package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * A row in a card of settings or links: title and optional subtitle, a value on the right, and the whole row
 * tappable when [onClick] is set. Test IDs: [tag] on the row, `<tag>-value` on the value.
 */
@Composable
fun SettingsRow(
    title: String,
    tag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    icon: RowIcon? = null,
    onClick: (() -> Unit)? = null,
) {
    SettingsRowFrame(title, subtitle, tag, modifier, icon = icon, onClick = onClick) {
        value?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.End,
                modifier = Modifier.testTag("$tag-value"),
            )
        }
    }
}

/**
 * What every row looks like, for a row with something other than a value at its end ([trailing]). [muted] is for a
 * row that can't be used yet; [subtitleTag] is the subtitle's test ID.
 */
@Composable
fun SettingsRowFrame(
    title: String,
    subtitle: String?,
    tag: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    subtitleTag: String? = null,
    icon: RowIcon? = null,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    trailing: @Composable RowScope.() -> Unit,
) {
    val titleColor = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .testTag(tag)
            .padding(vertical = PeakSpacing.sm),
    ) {
        icon?.let { TintedIcon(it.icon, it.family) }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = subtitleTag?.let { t -> Modifier.testTag(t) } ?: Modifier,
                )
            }
        }
        trailing()
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun SettingsRowPreview() = PeakPreview {
    Column(modifier = Modifier.padding(PeakSpacing.lg)) {
        SettingsRow(title = "Steps", subtitle = "daily goal for the climb", value = "10,000", tag = "p", onClick = {})
        SettingsRow(title = "Version", value = "1.0.0 (build 42)", tag = "v")
        val units = "lb · ft, in · km"
        SettingsRow(title = "Units", value = units, tag = "u", onClick = {})
        SettingsRow(
            title = "Units",
            value = units,
            tag = "ui",
            icon = RowIcon(Icons.Outlined.Straighten, PeakTheme.extendedColors.data.weight),
            onClick = {},
        )
    }
}
//endregion
