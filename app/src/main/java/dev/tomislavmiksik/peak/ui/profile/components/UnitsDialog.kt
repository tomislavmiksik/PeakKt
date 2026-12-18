package dev.tomislavmiksik.peak.ui.profile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakTabs
import dev.tomislavmiksik.peak.ui.profile.ProfileAction
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * TOM-136's three unit settings, each set on its own (Decision 5): OK saves them, Cancel keeps
 * what was there. Switches: `units-weight-0` (kg) and `-1` (lb), likewise height and distance.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun UnitsDialog(units: Units, onAction: (ProfileAction) -> Unit) {
    AlertDialog(
        onDismissRequest = { onAction(ProfileAction.Edit.Cancel) },
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.units_title), modifier = Modifier.testTag("units-title")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
                UnitChoice(
                    label = stringResource(R.string.units_weight),
                    first = stringResource(R.string.units_kg),
                    second = stringResource(R.string.units_lb),
                    secondSelected = units.weight == WeightUnit.LBS,
                    tag = "units-weight",
                    onSelect = {
                        onAction(ProfileAction.Edit.WeightUnitChanged(if (it) WeightUnit.LBS else WeightUnit.KG))
                    },
                )
                UnitChoice(
                    label = stringResource(R.string.units_height),
                    first = stringResource(R.string.units_cm),
                    second = stringResource(R.string.units_ft_in),
                    secondSelected = units.length == LengthUnit.IN,
                    tag = "units-height",
                    onSelect = {
                        onAction(ProfileAction.Edit.LengthUnitChanged(if (it) LengthUnit.IN else LengthUnit.CM))
                    },
                )
                UnitChoice(
                    label = stringResource(R.string.units_distance),
                    first = stringResource(R.string.units_km),
                    second = stringResource(R.string.units_mi),
                    secondSelected = units.distance == DistanceUnit.MI,
                    tag = "units-distance",
                    onSelect = {
                        onAction(ProfileAction.Edit.DistanceUnitChanged(if (it) DistanceUnit.MI else DistanceUnit.KM))
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onAction(ProfileAction.Edit.Save) }, modifier = Modifier.testTag("units-ok")) {
                Text(stringResource(R.string.units_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(ProfileAction.Edit.Cancel) }, modifier = Modifier.testTag("units-cancel")) {
                Text(stringResource(R.string.units_cancel))
            }
        },
    )
}

@Composable
private fun UnitChoice(
    label: String,
    first: String,
    second: String,
    secondSelected: Boolean,
    tag: String,
    onSelect: (second: Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PeakTabs(
            first = first,
            second = second,
            selectedIndex = if (secondSelected) 1 else 0,
            onSelect = { onSelect(it == 1) },
            testTagPrefix = tag,
        )
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun UnitsDialogMetricPreview() = PeakPreview { UnitsDialog(Units(), onAction = {}) }

@PreviewLightDark
@Composable
private fun UnitsDialogMixedPreview() =
    PeakPreview { UnitsDialog(Units(WeightUnit.LBS, LengthUnit.CM, DistanceUnit.MI), onAction = {}) }
//endregion
