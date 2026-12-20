package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.progress.LengthRow
import dev.tomislavmiksik.peak.ui.progress.LengthsSummary
import dev.tomislavmiksik.peak.ui.progress.ProgressFormat
import dev.tomislavmiksik.peak.ui.progress.lengthName
import dev.tomislavmiksik.peak.ui.progress.lengthText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Waist, chest, arms and thighs with their latest value and the change since the entry before
 * (TOM-113). Without any it asks for measurements.
 */
@Composable
fun MeasurementsCard(
    lengths: LengthsSummary,
    unit: LengthUnit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeCard(modifier = modifier) {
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
                        it.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("progress-measurements-last"),
                )
            }
        }
        if (lengths.lastDate == null) {
            Text(
                text = stringResource(R.string.progress_measurements_empty),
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
                    LengthRowItem(row, unit)
                }
            }
        }
    }
}

@Composable
private fun LengthRowItem(row: LengthRow, unit: LengthUnit) {
    val tag = "progress-measurement-${row.type.name.lowercase()}"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = Modifier
            .heightIn(min = PeakSpacing.touchTarget)
            .padding(vertical = PeakSpacing.xs),
    ) {
        Text(lengthName(row.type), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        row.changeCm?.let {
            Text(
                text = ProgressFormat.signed(ProgressFormat.lengthIn(it, unit)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("$tag-change"),
            )
        }
        Text(
            text = row.latestCm?.let { lengthText(it, unit) } ?: stringResource(R.string.progress_no_value),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.testTag("$tag-value"),
        )
    }
}

//region Previews
private val previewLengths = LengthsSummary(
    rows = listOf(
        LengthRow(MeasurementType.WAIST, 94.0, -3.0),
        LengthRow(MeasurementType.CHEST, 108.0, -1.0),
        LengthRow(MeasurementType.ARMS, 38.0, 0.0),
        LengthRow(MeasurementType.THIGHS, null, null),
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
@Composable
private fun MeasurementsCardInchesPreview() = PeakPreview {
    MeasurementsCard(previewLengths, LengthUnit.IN, onAdd = {}, Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementsCardEmptyPreview() = PeakPreview {
    MeasurementsCard(LengthsSummary(emptyList(), null), LengthUnit.CM, onAdd = {}, Modifier.padding(PeakSpacing.lg))
}
//endregion
