package dev.tomislavmiksik.peak.ui.importexport

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.ScreenHeader
import dev.tomislavmiksik.peak.ui.base.components.TintedIcon
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** Back and the screen's title, as Profile has them. */
@Composable
internal fun BackAndTitle(title: String, tagPrefix: String, onBack: () -> Unit, backEnabled: Boolean = true) {
    IconButton(
        onClick = onBack,
        enabled = backEnabled,
        modifier = Modifier
            .padding(start = PeakSpacing.sm, top = PeakSpacing.sm)
            .testTag("$tagPrefix-back"),
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
    }
    ScreenHeader(title = title, modifier = Modifier.testTag("$tagPrefix-title"))
}

/** A card's title, with an optional value on the right. */
@Composable
internal fun ImportCardTitle(text: String, trailing: String? = null, trailingTag: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        trailing?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = trailingTag?.let { tag -> Modifier.testTag(tag) } ?: Modifier,
            )
        }
    }
}

/** A tappable row: tinted circle, title and subtitle, and a chevron. */
@Composable
internal fun ImportNavRow(
    icon: ImageVector,
    family: ColorFamily,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .padding(vertical = PeakSpacing.sm),
    ) {
        TintedIcon(icon, family)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A muted note (AGENTS.md, 2026-12-10): info icon in onSurfaceVariant, text in onSurface. */
@Composable
internal fun ImportNote(text: String, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(PeakSpacing.md),
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** One kind of data: a tinted pill with its name, and its count on the right. */
@Composable
internal fun KindRow(name: String, family: ColorFamily?, value: String, tag: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PeakSpacing.xs),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = family?.onSoft ?: MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clip(CircleShape)
                .background(family?.soft ?: MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = PeakSpacing.md, vertical = PeakSpacing.xs)
                .testTag(tag),
        )
        Box(Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.run { if (family == null) onSurfaceVariant else onSurface },
            modifier = Modifier.testTag("$tag-count"),
        )
    }
}

/** A choice of a few options; the selected one in the family's soft fill. */
@Composable
internal fun <T> Segments(
    options: List<Pair<T, String>>,
    selected: T,
    family: ColorFamily,
    tagPrefix: String,
    onSelect: (T) -> Unit,
    enabled: Boolean = true,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = family.soft,
                    activeContentColor = family.onSoft,
                    activeBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.testTag("$tagPrefix-${value.toString().lowercase().replace('_', '-')}"),
            ) { Text(label) }
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun ImportComponentsPreview() = PeakPreview {
    val data = PeakTheme.extendedColors.data
    Column(modifier = Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        ImportCardTitle("Days Peak already has", trailing = "6 days")
        ImportNavRow(Icons.Outlined.FitnessCenter, data.weight, "From Hevy", "Weight, body fat and more", "p") {}
        KindRow("Weight", data.weight, "64 weigh-ins", "w")
        KindRow("Body fat", data.bodyFat, "12 days", "b")
        KindRow("Measurements", null, "none", "m")
        Segments(listOf(1 to "Left", 2 to "Right", 3 to "Average"), 3, data.measurements, "s", {})
        ImportNote("Days imported from Hevy show up on Progress like any weigh-in or measurement.")
    }
}
//endregion
