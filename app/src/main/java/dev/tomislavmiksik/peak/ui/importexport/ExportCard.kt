package dev.tomislavmiksik.peak.ui.importexport

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.importexport.PeakExportKind
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.TintedIcon
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/**
 * The Export card (TOM-151, mock-ups 07 and 08): a tile per kind to tick, Export N files, and the
 * share note. A kind with nothing logged shows a muted tile that can't be ticked.
 */
@Composable
internal fun ExportCard(state: ExportState, onAction: (ExportAction) -> Unit) {
    val data = PeakTheme.extendedColors.data
    PeakCard(modifier = sidePadding, verticalSpacing = PeakSpacing.sm) {
        ImportCardTitle(
            text = stringResource(R.string.export_title),
            trailing = state.lastExport?.let {
                stringResource(R.string.export_last, localizedDate(it, IMPORT_DATE_SKELETON))
            },
            trailingTag = "import-export-last-export",
        )
        Text(
            text = stringResource(R.string.export_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("import-export-export-body"),
        )
        ExportTile(
            icon = Icons.Outlined.Straighten,
            family = data.measurements,
            title = stringResource(R.string.export_measurements),
            about = stringResource(R.string.export_measurements_sub),
            days = state.measurementDays,
            ticked = state.measurementsTicked,
            tag = "import-export-tile-measurements",
            onToggle = { onAction(ExportAction.ToggleMeasurements) },
        )
        ExportTile(
            icon = Icons.Outlined.Restaurant,
            family = data.carbs,
            title = stringResource(R.string.export_food),
            about = stringResource(R.string.export_food_sub),
            days = state.foodDays,
            ticked = state.foodTicked,
            tag = "import-export-tile-food",
            onToggle = { onAction(ExportAction.ToggleFood) },
        )
        val count = state.kinds.size
        Box(Modifier.padding(top = PeakSpacing.sm)) {
            Button(
                onClick = { onAction(ExportAction.Export) },
                enabled = count > 0 && !state.exporting,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import-export-export"),
            ) {
                Text(
                    if (count == 0) {
                        stringResource(R.string.export_button_none)
                    } else {
                        pluralStringResource(R.plurals.export_files_button, count, count)
                    },
                )
            }
        }
        if (state.failed) {
            // A real error (AGENTS.md, 2026-12-10): the files weren't written.
            Text(
                text = stringResource(R.string.export_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("import-export-export-error"),
            )
        }
        Text(
            text = stringResource(R.string.export_share_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A kind to export: soft tint and a filled check when ticked, outline and empty circle when not. */
@Composable
@Suppress("LongParameterList")
private fun ExportTile(
    icon: ImageVector,
    family: ColorFamily,
    title: String,
    about: String,
    days: Int?,
    ticked: Boolean,
    tag: String,
    onToggle: () -> Unit,
) {
    val empty = days == 0
    val selected = ticked && !empty && days != null
    val shape = MaterialTheme.shapes.extraLarge
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = shape,
        color = when {
            empty -> colors.surfaceContainerLow
            selected -> family.soft
            else -> Color.Transparent
        },
        contentColor = when {
            empty -> colors.onSurfaceVariant
            selected -> family.onSoft
            else -> colors.onSurface
        },
        border = if (selected || empty) null else BorderStroke(PeakSpacing.outline, colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .toggleable(
                value = selected,
                enabled = !empty && days != null,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            .testTag(tag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            modifier = Modifier
                .heightIn(min = PeakSpacing.touchTarget)
                .padding(PeakSpacing.md),
        ) {
            Icon(icon, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = when {
                        days == null -> about
                        empty -> stringResource(R.string.export_nothing)
                        else -> stringResource(
                            R.string.export_tile_line,
                            about,
                            pluralStringResource(R.plurals.hevy_days, days, days),
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        empty -> colors.onSurfaceVariant
                        selected -> family.onSoft
                        else -> colors.onSurfaceVariant
                    },
                    modifier = Modifier.testTag("$tag-sub"),
                )
            }
            if (!empty) {
                Icon(
                    imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = null,
                    tint = if (selected) family.onSoft else colors.outline,
                )
            }
        }
    }
}

/** What's in the files: each file's name for [today], its columns and a note. */
@Composable
internal fun FilesCard(today: LocalDate) {
    val data = PeakTheme.extendedColors.data
    PeakCard(modifier = sidePadding.testTag("import-export-files"), verticalSpacing = PeakSpacing.sm) {
        ImportCardTitle(stringResource(R.string.export_files_title))
        FileLine(
            kind = PeakExportKind.MEASUREMENTS,
            today = today,
            family = data.measurements,
            note = stringResource(R.string.export_files_measurements_note),
        )
        FileLine(
            kind = PeakExportKind.FOOD_LOG,
            today = today,
            family = data.carbs,
            note = stringResource(R.string.export_files_food_note),
        )
    }
}

@Composable
private fun FileLine(kind: PeakExportKind, today: LocalDate, family: ColorFamily, note: String) {
    val tag = "import-export-file-${kind.name.lowercase().replace('_', '-')}"
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = Modifier.padding(vertical = PeakSpacing.xs),
    ) {
        TintedIcon(Icons.Outlined.Description, family)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(
                text = kind.fileName(today),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("$tag-name"),
            )
            Text(
                text = kind.columns.joinToString(", "),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("$tag-columns"),
            )
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

//region Previews
private val previewToday = LocalDate.of(2026, 12, 22)
private val bothTicked = ExportState(
    measurementDays = 205,
    foodDays = 48,
    lastExport = LocalDate.of(2026, 12, 3),
    today = previewToday,
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ExportCardBothPreview() = PeakPreview { ExportCard(bothTicked) {} }

@PreviewLightDark
@Composable
private fun ExportCardOneUntickedPreview() = PeakPreview { ExportCard(bothTicked.copy(
    foodTicked = false,
    lastExport = null,
)) {} }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ExportCardNothingPreview() = PeakPreview {
    ExportCard(ExportState(measurementDays = 0, foodDays = 0, today = previewToday)) {}
}

@PreviewLightDark
@Composable
private fun ExportCardFailedPreview() = PeakPreview { ExportCard(bothTicked.copy(failed = true)) {} }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun FilesCardPreview() = PeakPreview { FilesCard(previewToday) }

@Preview(locale = "hr", name = "In Croatian")
@Composable
private fun ExportCardCroatianPreview() = PeakPreview {
    Column {
        ExportCard(bothTicked) {}
        FilesCard(previewToday)
    }
}
//endregion
