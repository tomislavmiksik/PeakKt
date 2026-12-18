package dev.tomislavmiksik.peak.ui.profile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * Profile's Tracking dialog (canvas page "Profile", TOM-137): Blocks, or Calories and macros.
 * Picking an option only selects it; OK hands it to [onConfirm], and Cancel, Back or a tap
 * outside call [onDismiss] without saving.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TrackingDialog(
    current: NutritionTracking,
    onConfirm: (NutritionTracking) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .testTag("tracking-dialog"),
        title = { Text(stringResource(R.string.tracking_title)) },
        text = {
            TrackingOptions(selected = selected, onSelect = { selected = it })
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }, modifier = Modifier.testTag("tracking-ok")) {
                Text(stringResource(R.string.tracking_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("tracking-cancel")) {
                Text(stringResource(R.string.tracking_cancel))
            }
        },
    )
}

@Composable
private fun TrackingOptions(selected: NutritionTracking, onSelect: (NutritionTracking) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        Column(modifier = Modifier.selectableGroup()) {
            NutritionTracking.entries.forEach { option ->
                TrackingOption(option = option, selected = option == selected, onClick = { onSelect(option) })
            }
        }
        Text(
            text = stringResource(R.string.tracking_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TrackingOption(option: NutritionTracking, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = PeakSpacing.sm)
            .testTag("tracking-option-${option.tag}"),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(text = option.label(), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = option.description(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val NutritionTracking.tag: String
    get() = when (this) {
        NutritionTracking.Blocks -> "blocks"
        NutritionTracking.Macros -> "macros"
    }

/** The option's name, also the value Profile's Tracking row shows. */
@Composable
fun NutritionTracking.label(): String = stringResource(
    when (this) {
        NutritionTracking.Blocks -> R.string.tracking_blocks
        NutritionTracking.Macros -> R.string.tracking_macros
    },
)

@Composable
private fun NutritionTracking.description(): String = stringResource(
    when (this) {
        NutritionTracking.Blocks -> R.string.tracking_blocks_description
        NutritionTracking.Macros -> R.string.tracking_macros_description
    },
)

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun TrackingDialogBlocksPreview() = PeakPreview {
    TrackingDialog(current = NutritionTracking.Blocks, onConfirm = {}, onDismiss = {})
}

@PreviewLightDark
@Composable
private fun TrackingDialogMacrosPreview() = PeakPreview {
    TrackingDialog(current = NutritionTracking.Macros, onConfirm = {}, onDismiss = {})
}
//endregion
