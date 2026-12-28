package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.base.localizedDateFormat
import dev.tomislavmiksik.peak.ui.progress.LengthRow
import dev.tomislavmiksik.peak.ui.progress.LengthsSummary
import dev.tomislavmiksik.peak.ui.progress.ProgressFormat
import dev.tomislavmiksik.peak.ui.progress.lengthName
import dev.tomislavmiksik.peak.ui.progress.lengthText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/**
 * Waist, chest, arms and thighs with a tinted name, the latest value and the change over the date bar's
 * period; tapping a row opens a chart of its entries with every value written out (TOM-113,
 * change 0023). Without any it asks for measurements, or says that only the period has none; Measurement history
 * then shows only with photos ([hasPhotos]).
 */
@Composable
fun MeasurementsCard(
    lengths: LengthsSummary,
    unit: LengthUnit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenHistory: () -> Unit = {},
    hasPhotos: Boolean = false,
    initiallyExpanded: MeasurementType? = null,
) {
    // One body part's chart open at a time; tapping its row opens or closes it.
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    PeakCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.progress_measurements_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            lengths.lastDate?.let {
                Text(
                    text = stringResource(
                        R.string.progress_measurements_last,
                        localizedDate(it, "yMMMd"),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("progress-measurements-last"),
                )
            }
        }
        if (lengths.lastDate == null) {
            Text(
                text = stringResource(
                    if (lengths.startsLater) {
                        R.string.progress_measurements_empty_period
                    } else {
                        R.string.progress_measurements_empty
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("progress-measurements-empty"),
            )
            OutlinedButton(
                onClick = onAdd,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("progress-measurements-add"),
            ) { Text(stringResource(R.string.progress_add_measurements)) }
        } else {
            Column {
                lengths.rows.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    LengthRowItem(row, unit, expanded = expanded == row.type) {
                        expanded = if (expanded == row.type) null else row.type
                    }
                }
            }
        }
        if (lengths.hasHistory(hasPhotos)) {
            TextButton(
                onClick = onOpenHistory,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("progress-measurements-history"),
            ) { Text(stringResource(R.string.history_open_measurements)) }
        }
    }
}

@Composable
private fun LengthRowItem(row: LengthRow, unit: LengthUnit, expanded: Boolean, onToggle: () -> Unit) {
    val tag = "progress-measurement-${row.type.name.lowercase()}"
    val tint = PeakTheme.extendedColors.data.measurements
    val canExpand = row.history.size > 1
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            modifier = Modifier
                .heightIn(min = PeakSpacing.touchTarget)
                .then(if (canExpand) Modifier.clickable(role = Role.Button, onClick = onToggle) else Modifier)
                .padding(vertical = PeakSpacing.xs)
                .testTag(tag),
        ) {
            Text(
                text = lengthName(row.type),
                style = MaterialTheme.typography.labelLarge,
                color = tint.onSoft,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tint.soft)
                    .padding(horizontal = PeakSpacing.sm, vertical = PeakSpacing.xs),
            )
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = row.latestCm?.let { lengthText(it, unit) } ?: stringResource(R.string.progress_no_value),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    modifier = Modifier.testTag("$tag-value"),
                )
                row.changeCm?.let {
                    Text(
                        text = ProgressFormat.signed(ProgressFormat.lengthIn(it, unit)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("$tag-change"),
                    )
                }
            }
            if (canExpand) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) {
                            R.string.progress_measurement_hide_chart
                        } else {
                            R.string.progress_measurement_show_chart
                        },
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (expanded && canExpand) {
            val dayFormat = localizedDateFormat("MMMd")
            val first = row.history.entries.first()
            val last = row.history.entries.last()
            MeasurementChart(
                history = row.history,
                unit = unit,
                description = stringResource(
                    R.string.progress_measurement_chart_summary,
                    lengthName(row.type),
                    lengthText(first.value, unit),
                    first.key.format(dayFormat),
                    lengthText(last.value, unit),
                    last.key.format(dayFormat),
                ),
                modifier = Modifier.padding(bottom = PeakSpacing.sm),
            )
        }
    }
}

//region Previews
private fun previewDays(vararg cm: Double): Map<LocalDate, Double> =
    cm.withIndex().associate { (i, v) -> LocalDate.of(2026, 11, 23).minusWeeks((cm.size - 1 - i) * 2L) to v }

private val previewLengths = LengthsSummary(
    rows = listOf(
        LengthRow(MeasurementType.WAIST, 94.0, -1.5, previewDays(99.0, 98.0, 97.5, 96.5, 95.5, 94.0)),
        LengthRow(MeasurementType.CHEST, 108.0, -1.0, previewDays(110.0, 109.5, 109.0, 108.0)),
        LengthRow(MeasurementType.ARMS, 38.0, 0.5, previewDays(37.0, 37.0, 37.5, 38.0)),
        LengthRow(MeasurementType.THIGHS, 61.0, null, previewDays(61.0)),
    ),
    lastDate = LocalDate.of(2026, 11, 23),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementsCardPreview() = PeakPreview {
    MeasurementsCard(previewLengths, LengthUnit.CM, onAdd = {}, Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementsCardOpenPreview() = PeakPreview {
    MeasurementsCard(
        previewLengths, LengthUnit.CM, onAdd = {}, Modifier.padding(PeakSpacing.lg),
        initiallyExpanded = MeasurementType.WAIST,
    )
}

@PreviewLightDark
@Composable
private fun MeasurementsCardInchesPreview() = PeakPreview {
    MeasurementsCard(previewLengths, LengthUnit.IN, onAdd = {}, Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementsCardEmptyPreview() = EmptyCardPreview(startsLater = false)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementsCardEmptyPeriodPreview() = EmptyCardPreview(startsLater = true)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementsCardOnlyPhotosPreview() = EmptyCardPreview(startsLater = false, hasPhotos = true)

@Composable
private fun EmptyCardPreview(startsLater: Boolean, hasPhotos: Boolean = false) = PeakPreview {
    MeasurementsCard(
        LengthsSummary(emptyList(), null, startsLater),
        LengthUnit.CM,
        onAdd = {},
        Modifier.padding(PeakSpacing.lg),
        hasPhotos = hasPhotos,
    )
}
//endregion
