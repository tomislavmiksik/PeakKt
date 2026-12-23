package dev.tomislavmiksik.peak.ui.meals.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.FoodMath
import dev.tomislavmiksik.peak.core.domain.GramFormat
import dev.tomislavmiksik.peak.core.domain.KcalFormat
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.clearFocusOnTap
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.meals.MealEditor
import dev.tomislavmiksik.peak.ui.meals.SavedMealsAction
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** The meal editor (TOM-117) and, over it, the Delete dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealEditorSheet(
    editor: MealEditor,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    onAction: (SavedMealsAction) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { onAction(SavedMealsAction.Editor.Cancel) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        MealEditorContent(editor, croatian, tracking, sizes, onAction)
    }
    if (editor.isConfirmingDelete) {
        DeleteMealDialog(
            name = editor.name,
            onConfirm = { onAction(SavedMealsAction.Editor.DeleteConfirm) },
            onDismiss = { onAction(SavedMealsAction.Editor.DeleteCancel) },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun MealEditorContent(
    editor: MealEditor,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    onAction: (SavedMealsAction) -> Unit,
) {
    var gramsOf by rememberSaveable { mutableStateOf<Int?>(null) }
    Column(
        modifier = Modifier
            // A sheet is its own window: Maestro needs the test tags as resource ids here too.
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .clearFocusOnTap()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = PeakSpacing.xl)
            .padding(bottom = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        EditorHeader(editor, onAction)
        OutlinedTextField(
            value = editor.name,
            onValueChange = { onAction(SavedMealsAction.Editor.NameChange(it)) },
            label = { Text(stringResource(R.string.meals_editor_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("meal-editor-name"),
        )
        OutlinedTextField(
            value = editor.slot,
            onValueChange = { onAction(SavedMealsAction.Editor.SlotChange(it)) },
            label = { Text(stringResource(R.string.meals_editor_slot)) },
            placeholder = { Text(stringResource(R.string.meals_editor_slot_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("meal-editor-slot"),
        )
        DayTypeChips(editor, onAction)
        Column {
            editor.items.forEachIndexed { index, item ->
                ItemRow(
                    index = index,
                    item = item,
                    croatian = croatian,
                    tracking = tracking,
                    sizes = sizes,
                    onGrams = { gramsOf = index },
                    onRemove = { onAction(SavedMealsAction.Editor.Remove(index)) },
                )
                HorizontalDivider()
            }
            TextButton(
                onClick = { onAction(SavedMealsAction.Editor.AddFood) },
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("meal-editor-add-food"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(stringResource(R.string.nutrition_add_food), modifier = Modifier.padding(start = PeakSpacing.sm))
            }
        }
        if (editor.items.isNotEmpty()) Total(editor, tracking, sizes)
        if (editor.hasFailed) SaveError()
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            OutlinedButton(
                onClick = { onAction(SavedMealsAction.Editor.Cancel) },
                enabled = !editor.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("meal-editor-cancel"),
            ) { Text(stringResource(R.string.daytype_sheet_cancel)) }
            Button(
                onClick = { onAction(SavedMealsAction.Editor.Save) },
                enabled = editor.canSave,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("meal-editor-save"),
            ) { Text(stringResource(R.string.daytype_sheet_save)) }
        }
    }
    gramsOf?.let { index ->
        editor.items.getOrNull(index)?.let { item ->
            GramsDialog(
                name = item.food.displayName(croatian),
                initial = GramFormat.format(item.grams),
                onConfirm = {
                    gramsOf = null
                    onAction(SavedMealsAction.Editor.GramsChange(index, it))
                },
                onDismiss = { gramsOf = null },
            )
        }
    }
}

@Composable
private fun EditorHeader(editor: MealEditor, onAction: (SavedMealsAction) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(if (editor.isNew) R.string.meals_new else R.string.meals_editor_edit),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
                .testTag("meal-editor-title"),
        )
        if (!editor.isNew) {
            TextButton(
                onClick = { onAction(SavedMealsAction.Editor.DeleteClick) },
                enabled = !editor.isBusy,
                // Muted, not error red: deleting is a choice the dialog confirms, not an error.
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.testTag("meal-editor-delete"),
            ) { Text(stringResource(R.string.daytype_sheet_delete)) }
        }
    }
}

/** Which day types the meal is for; both, one or neither. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayTypeChips(editor: MealEditor, onAction: (SavedMealsAction) -> Unit) {
    Column {
        Text(
            text = stringResource(R.string.regimen_day_types),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            MealChip(
                label = stringResource(R.string.nutrition_day_training),
                selected = editor.onTraining,
                onClick = { onAction(SavedMealsAction.Editor.ToggleTraining) },
                tag = "meal-editor-training",
            )
            MealChip(
                label = stringResource(R.string.nutrition_day_rest),
                selected = editor.onRest,
                onClick = { onAction(SavedMealsAction.Editor.ToggleRest) },
                tag = "meal-editor-rest",
            )
        }
    }
}

/** A round chip, as Add food's source chips. */
@Composable
internal fun MealChip(label: String, selected: Boolean, onClick: () -> Unit, tag: String) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, modifier = Modifier.padding(horizontal = PeakSpacing.sm)) },
        shape = CircleShape,
        modifier = Modifier
            .heightIn(min = PeakSpacing.touchTarget)
            .testTag(tag),
    )
}

@Composable
private fun ItemRow(
    index: Int,
    item: MealItem,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    onGrams: () -> Unit,
    onRemove: () -> Unit,
) {
    val tag = "meal-editor-item-$index"
    val name = item.food.displayName(croatian)
    val grams = GramFormat.format(item.grams)
    val gramsDescription = stringResource(R.string.meals_editor_grams, name, grams)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PeakSpacing.xs)
            .testTag(tag),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("$tag-name"))
            Text(
                text = LocalResources.current.macroAmounts(item.macros, sizes, tracking)
                    .joinToString(SEPARATOR) { it.second }
                    .ifEmpty { stringResource(R.string.meals_kcal, KcalFormat.whole(item.kcal)) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("$tag-amount"),
            )
        }
        SuggestionChip(
            onClick = onGrams,
            label = { Text(stringResource(R.string.nutrition_logged_food_grams, grams)) },
            shape = CircleShape,
            modifier = Modifier
                .heightIn(min = PeakSpacing.touchTarget)
                .testTag("$tag-grams")
                .semantics { contentDescription = gramsDescription },
        )
        IconButton(onClick = onRemove, modifier = Modifier.testTag("$tag-remove")) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(R.string.nutrition_logged_food_remove, name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Total(editor: MealEditor, tracking: NutritionTracking, sizes: BlockSizes) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(PeakSpacing.md),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.meals_editor_total, KcalFormat.whole(editor.kcal)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("meal-editor-total-kcal"),
            )
            MacroChips(editor.macros, sizes, tracking, "meal-editor-total")
        }
    }
}

@Composable
private fun SaveError() {
    Surface(color = PeakTheme.extendedColors.errorSoft, shape = MaterialTheme.shapes.large) {
        Text(
            text = stringResource(R.string.nutrition_snackbar_failed),
            style = MaterialTheme.typography.bodyMedium,
            color = PeakTheme.extendedColors.onErrorSoft,
            modifier = Modifier
                .fillMaxWidth()
                .padding(PeakSpacing.md)
                .testTag("meal-editor-error"),
        )
    }
}

/** Changes a food's grams, in Add food's range. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GramsDialog(name: String, initial: String, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val grams = text.toIntOrNull()
    val isValid = FoodMath.isValid(grams)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(name) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { typed -> text = typed.filter(Char::isDigit).take(GRAMS_DIGITS) },
                label = { Text(stringResource(R.string.add_food_grams)) },
                suffix = { Text(stringResource(R.string.add_food_grams_unit)) },
                singleLine = true,
                isError = !isValid,
                supportingText = if (isValid) {
                    null
                } else {
                    { Text(stringResource(R.string.add_food_grams_range, FoodMath.MIN_GRAMS, FoodMath.MAX_GRAMS)) }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal-grams-field"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { grams?.let(onConfirm) },
                enabled = isValid,
                modifier = Modifier.testTag("meal-grams-ok"),
            ) { Text(stringResource(R.string.regimen_time_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("meal-grams-cancel")) {
                Text(stringResource(R.string.regimen_time_cancel))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteMealDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(stringResource(R.string.meals_delete_title, name), modifier = Modifier.testTag("meal-delete-title"))
        },
        text = { Text(stringResource(R.string.meals_delete_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("meal-delete-confirm")) {
                Text(stringResource(R.string.daytype_delete_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("meal-delete-cancel")) {
                Text(stringResource(R.string.daytype_delete_cancel))
            }
        },
    )
}

private const val GRAMS_DIGITS = 4

//region Previews
@Composable
private fun EditorPreview(
    editor: MealEditor,
    tracking: NutritionTracking = NutritionTracking.Blocks,
    croatian: Boolean = false,
) = PeakPreview {
    MealEditorContent(editor, croatian, tracking, BlockSizes.DEFAULT, onAction = {})
}

private val previewEditor =
    previewMeals[2].let { MealEditor(it.id, it.name, it.slot.orEmpty(), it.onTraining, it.onRest, it.items.take(3)) }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MealEditorPreview() = EditorPreview(previewEditor)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MealEditorNewPreview() = EditorPreview(MealEditor())

@PreviewLightDark
@Composable
private fun MealEditorMacrosPreview() = EditorPreview(previewEditor, NutritionTracking.Macros, croatian = true)

@PreviewLightDark
@Composable
private fun MealEditorFailedPreview() = EditorPreview(previewEditor.copy(hasFailed = true))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GramsDialogPreview() = PeakPreview {
    GramsDialog("Chicken, breast, boneless, skinless, raw", "200", onConfirm = {}, onDismiss = {})
}

@PreviewLightDark
@Composable
private fun GramsDialogOutOfRangePreview() = PeakPreview {
    GramsDialog("Bananas, raw", "0", onConfirm = {}, onDismiss = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DeleteMealDialogPreview() = PeakPreview { DeleteMealDialog("Skyr bowl", onConfirm = {}, onDismiss = {}) }
//endregion
