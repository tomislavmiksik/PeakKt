package dev.tomislavmiksik.peak.ui.regimen.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.base.clearFocusOnTap
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.nutrition.components.colors
import dev.tomislavmiksik.peak.ui.nutrition.components.label
import dev.tomislavmiksik.peak.ui.regimen.BlockCounts
import dev.tomislavmiksik.peak.ui.regimen.DayTypeCard
import dev.tomislavmiksik.peak.ui.regimen.DayTypeSheet
import dev.tomislavmiksik.peak.ui.regimen.MyRegimenAction
import dev.tomislavmiksik.peak.ui.regimen.MyRegimenState
import dev.tomislavmiksik.peak.ui.regimen.MyRegimenViewModel
import dev.tomislavmiksik.peak.ui.regimen.NameError
import dev.tomislavmiksik.peak.ui.regimen.tag
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalTime

/** A day type's name: Training and Rest from strings, the person's own as they typed it. */
@Composable
fun DayTypeCard.dayTypeName(): String = dayTypeName(id, name)

@Composable
fun dayTypeName(id: String, name: String?): String = when (id) {
    BuiltInDayType.Training.id -> stringResource(R.string.nutrition_day_training)
    BuiltInDayType.Rest.id -> stringResource(R.string.nutrition_day_rest)
    else -> name.orEmpty()
}

/** The Edit day type sheet and, over it, the Delete dialog, while the state has them open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayTypeSheetHost(state: MyRegimenState, onAction: (MyRegimenAction) -> Unit) {
    val sheet = state.sheet ?: return
    ModalBottomSheet(
        onDismissRequest = { onAction(MyRegimenAction.Sheet.Cancel) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        DayTypeSheetContent(sheet, state.nameError(sheet), state.sizes, onAction)
    }
    if (state.isConfirmingDelete) {
        DeleteDayTypeDialog(
            name = sheet.name,
            onConfirm = { onAction(MyRegimenAction.Sheet.DeleteConfirm) },
            onDismiss = { onAction(MyRegimenAction.Sheet.DeleteCancel) },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DayTypeSheetContent(
    sheet: DayTypeSheet,
    nameError: NameError?,
    sizes: BlockSizes,
    onAction: (MyRegimenAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            // A sheet is its own window: Maestro needs the test tags as resource ids here too.
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            // Tapping outside a field clears its focus (change 0024); the root's doesn't reach a sheet.
            .clearFocusOnTap()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = PeakSpacing.xl)
            .padding(bottom = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    if (sheet.isNew) R.string.daytype_sheet_new_title else R.string.daytype_sheet_edit_title,
                ),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
                    .testTag("daytype-sheet-title"),
            )
            if (!sheet.isBuiltIn && !sheet.isNew) {
                TextButton(
                    onClick = { onAction(MyRegimenAction.Sheet.DeleteClick) },
                    // Muted, not error red: deleting is a choice the dialog confirms, not an error.
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.testTag("daytype-sheet-delete"),
                ) { Text(stringResource(R.string.daytype_sheet_delete)) }
            }
        }
        if (sheet.isBuiltIn) {
            Text(
                text = dayTypeName(sheet.id, null),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("daytype-sheet-builtin-name"),
            )
        } else {
            NameField(sheet.name, nameError, onAction)
        }
        Macro.entries.forEach { macro ->
            StepperRow(macro, sheet.blocks[macro], sheet.blocks[macro] * sizes.gramsOf(macro), onAction)
        }
        Text(
            text = stringResource(R.string.daytype_sheet_kcal, sheet.blocks.kcal(sizes)),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag("daytype-sheet-kcal"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = stringResource(R.string.daytype_sheet_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = { onAction(MyRegimenAction.Sheet.Cancel) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("daytype-sheet-cancel"),
            ) { Text(stringResource(R.string.daytype_sheet_cancel)) }
            Button(
                onClick = { onAction(MyRegimenAction.Sheet.Save) },
                enabled = nameError == null,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("daytype-sheet-save"),
            ) { Text(stringResource(R.string.daytype_sheet_save)) }
        }
    }
}

@Composable
private fun NameField(name: String, error: NameError?, onAction: (MyRegimenAction) -> Unit) {
    // An empty name only shows its message once something was typed and cleared; Save is
    // disabled either way.
    val message = when (error) {
        is NameError.Taken -> stringResource(R.string.daytype_sheet_name_taken, takenName(error))
        NameError.Empty -> stringResource(R.string.daytype_sheet_name_empty).takeIf { name.isNotEmpty() }
        null -> null
    }
    OutlinedTextField(
        value = name,
        onValueChange = { onAction(MyRegimenAction.Sheet.NameChanged(it)) },
        label = { Text(stringResource(R.string.daytype_sheet_name)) },
        isError = message != null,
        supportingText = message?.let { { Text(it, modifier = Modifier.testTag("daytype-sheet-name-error")) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daytype-sheet-name"),
    )
}

/** "Rest" for the built-in, the custom type's name otherwise, as the person reads it in the list. */
@Composable
private fun takenName(error: NameError.Taken): String = when (error.dayTypeId) {
    BuiltInDayType.Training.id -> stringResource(R.string.regimen_training_name)
    BuiltInDayType.Rest.id -> stringResource(R.string.regimen_rest_name)
    else -> error.name.orEmpty()
}

@Composable
private fun StepperRow(macro: Macro, count: Int, grams: Int, onAction: (MyRegimenAction) -> Unit) {
    val colors = macro.colors()
    val tag = "daytype-sheet-${macro.tag}"
    val lower = macro.label().lowercase()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(macro.label(), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.daytype_sheet_grams, grams),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("$tag-grams"),
            )
        }
        FilledTonalIconButton(
            onClick = { onAction(MyRegimenAction.Sheet.Adjust(macro, -1)) },
            enabled = count > MyRegimenViewModel.BLOCKS_RANGE.first,
            modifier = Modifier.testTag("$tag-minus"),
        ) { Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.daytype_sheet_minus, lower)) }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = colors.color,
            modifier = Modifier.testTag("$tag-count"),
        )
        FilledTonalIconButton(
            onClick = { onAction(MyRegimenAction.Sheet.Adjust(macro, +1)) },
            enabled = count < MyRegimenViewModel.BLOCKS_RANGE.last,
            modifier = Modifier.testTag("$tag-plus"),
        ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.daytype_sheet_plus, lower)) }
    }
}

private fun BlockSizes.gramsOf(macro: Macro): Int = when (macro) {
    Macro.Protein -> proteinGrams
    Macro.Carb -> carbGrams
    Macro.Fat -> fatGrams
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteDayTypeDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(
                text = stringResource(R.string.daytype_delete_title, name),
                modifier = Modifier.testTag("daytype-delete-title"),
            )
        },
        text = {
            Text(stringResource(R.string.daytype_delete_body), modifier = Modifier.testTag("daytype-delete-body"))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("daytype-delete-confirm"),
            ) { Text(stringResource(R.string.daytype_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("daytype-delete-cancel")) {
                Text(stringResource(R.string.daytype_delete_cancel))
            }
        },
    )
}

/** Material's time input (typed hours and minutes), in the phone's 12 or 24 hour format. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun LastMealTimeDialog(initial: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val is24Hour = android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current)
    val pickerState = rememberTimePickerState(initial.hour, initial.minute, is24Hour)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.regimen_last_meal)) },
        text = { TimeInput(state = pickerState, modifier = Modifier.testTag("regimen-time-input")) },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(LocalTime.of(pickerState.hour, pickerState.minute)) },
                modifier = Modifier.testTag("regimen-time-ok"),
            ) { Text(stringResource(R.string.regimen_time_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("regimen-time-cancel")) {
                Text(stringResource(R.string.regimen_time_cancel))
            }
        },
    )
}

//region Previews
private val trainingCard = DayTypeCard("training", null, BlockCounts(4, 5, 5), 1670)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DayTypeSheetBuiltInPreview() = PeakPreview {
    DayTypeSheetContent(
        sheet = DayTypeSheet(
            "training", isNew = false, name = "", blocks = BlockCounts(5, 5, 5), original = trainingCard,
        ),
        nameError = null,
        sizes = BlockSizes.DEFAULT,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun DayTypeSheetCustomPreview() = PeakPreview {
    DayTypeSheetContent(
        sheet = DayTypeSheet("refeed", isNew = false, name = "Refeed", blocks = BlockCounts(4, 8, 2), original = null),
        nameError = null,
        sizes = BlockSizes.DEFAULT,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun DayTypeSheetNewPreview() = PeakPreview {
    DayTypeSheetContent(
        sheet = DayTypeSheet("new", isNew = true, name = "", blocks = BlockCounts(0, 0, 0), original = null),
        nameError = NameError.Empty,
        sizes = BlockSizes.DEFAULT,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun DayTypeSheetNameTakenPreview() = PeakPreview {
    DayTypeSheetContent(
        sheet = DayTypeSheet("new", isNew = true, name = "rest", blocks = BlockCounts(4, 4, 4), original = null),
        nameError = NameError.Taken("rest", null),
        sizes = BlockSizes.DEFAULT,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun DeleteDayTypeDialogPreview() = PeakPreview {
    DeleteDayTypeDialog(name = "Refeed", onConfirm = {}, onDismiss = {})
}

@PreviewLightDark
@Composable
private fun LastMealTimeDialogPreview() = PeakPreview {
    LastMealTimeDialog(initial = LocalTime.of(17, 30), onConfirm = {}, onDismiss = {})
}
//endregion
