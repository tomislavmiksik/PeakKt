package dev.tomislavmiksik.peak.ui.food.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import dev.tomislavmiksik.peak.ui.base.clearFocusOnTap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockFormat
import dev.tomislavmiksik.peak.core.domain.FoodMath
import dev.tomislavmiksik.peak.core.domain.GramFormat
import dev.tomislavmiksik.peak.core.domain.KcalFormat
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodOrigin
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.keepSheetOpenOnScroll
import dev.tomislavmiksik.peak.ui.food.AddFoodAction
import dev.tomislavmiksik.peak.ui.food.FoodBlocks
import dev.tomislavmiksik.peak.ui.food.FoodSheet
import dev.tomislavmiksik.peak.ui.food.blocks
import dev.tomislavmiksik.peak.ui.nutrition.components.label
import dev.tomislavmiksik.peak.ui.nutrition.components.shortName
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate

/** Whether foods show their Croatian names: the app's language decides (`food_names_language`). */
@Composable
fun rememberCroatianNames(): Boolean = stringResource(R.string.food_names_language) == "hr"

/** "23 g P · 0 g C · 2 g F": a food's macros in whole grams. */
@Composable
private fun macroGramsText(macros: MacroGrams): String = Macro.entries.map { macro ->
    stringResource(R.string.nutrition_logged_grams, GramFormat.format(macros[macro]), macro.shortName())
}.joinToString(" · ")

/** "112 kcal · 23 g P · 0 g C · 2 g F per 100 g". */
@Composable
fun per100gText(food: FoodItem): String =
    stringResource(R.string.add_food_per_100g, KcalFormat.whole(food.kcalPer100g), macroGramsText(food.per100g))

/** Where a food comes from: "USDA", or "z bregov · Open Food Facts" with the brand (change 0019). */
@Composable
fun sourceText(food: FoodItem): String {
    val source = stringResource(
        when (food.origin) {
            FoodOrigin.Usda -> R.string.add_food_source_usda
            FoodOrigin.OpenFoodFacts -> R.string.add_food_source_off
            FoodOrigin.Custom -> R.string.add_food_source_custom
        },
    )
    return food.brand?.let { stringResource(R.string.add_food_source_line, it, source) } ?: source
}

/** "1 P = 111 g": the grams of the food that hold one block of its main macro. */
@Composable
fun blockChipText(blocks: FoodBlocks): String =
    stringResource(R.string.add_food_block_chip, blocks.macro.shortName(), blocks.gramsPerBlock)

/**
 * The selected food (TOM-116): its values per 100 g, the grams with − and +, block shortcuts in
 * Blocks, a preview of kcal and macros for the grams, and "Add to today".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectedFoodSheet(
    sheet: FoodSheet,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    isAdding: Boolean,
    onAction: (AddFoodAction) -> Unit,
    pastDay: LocalDate? = null,
    isForMeal: Boolean = false,
) {
    ModalBottomSheet(
        onDismissRequest = { onAction(AddFoodAction.SheetDismiss) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        SelectedFoodContent(
            sheet = sheet,
            croatian = croatian,
            tracking = tracking,
            sizes = sizes,
            isAdding = isAdding,
            onAction = onAction,
            pastDay = pastDay,
            isForMeal = isForMeal,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedFoodContent(
    sheet: FoodSheet,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    isAdding: Boolean,
    onAction: (AddFoodAction) -> Unit,
    pastDay: LocalDate? = null,
    isForMeal: Boolean = false,
) {
    val food = sheet.food
    val inBlocks = tracking == NutritionTracking.Blocks
    val blocks = if (inBlocks) food.blocks(sizes) else null
    Column(
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .clearFocusOnTap()
            .imePadding()
            .keepSheetOpenOnScroll()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PeakSpacing.xl)
            .padding(bottom = PeakSpacing.lg)
            .testTag("food-sheet"),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(PHOTO_TEXT_WEIGHT),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            ) {
                Text(
                    text = food.displayName(croatian),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .semantics { heading() }
                        .testTag("food-sheet-name"),
                )
                Text(
                    text = stringResource(
                        R.string.add_food_sheet_values,
                        sourceText(food),
                        KcalFormat.whole(food.kcalPer100g),
                        macroGramsText(food.per100g),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("food-sheet-values"),
                )
            }
            sheet.photoUrl?.let { url ->
                ProductPhoto(url = url, modifier = Modifier.weight(1f))
            }
        }
        blocks?.let {
            Text(
                text = blockChipText(it),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("food-sheet-chip"),
            )
        }
        GramsStepper(sheet = sheet, onAction = onAction)
        if (blocks != null && blocks.shortcuts.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
            ) {
                blocks.shortcuts.forEach { shortcut ->
                    SuggestionChip(
                        onClick = { onAction(AddFoodAction.Shortcut(shortcut.grams)) },
                        label = {
                            Text(
                                stringResource(
                                    R.string.add_food_shortcut,
                                    BlockFormat.format(shortcut.blocks),
                                    blocks.macro.shortName(),
                                    shortcut.grams,
                                ),
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = PeakSpacing.touchTarget)
                            .testTag("food-shortcut-${shortcutName(shortcut.blocks)}"),
                    )
                }
            }
        }
        if (sheet.isValid) {
            Preview(sheet = sheet, inBlocks = inBlocks, sizes = sizes)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = stringResource(R.string.add_food_exact_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Button(
            onClick = { onAction(AddFoodAction.Add) },
            enabled = sheet.isValid && !isAdding,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PeakSpacing.touchTarget)
                .testTag("food-add"),
        ) {
            // "Add to today", "Add to Sat, 19 Dec" for a past day from Nutrition (TOM-152), or "Add to
            // meal" from the meal editor (TOM-117).
            Text(
                when {
                    isForMeal -> stringResource(R.string.add_food_add_meal)
                    pastDay != null -> stringResource(R.string.add_food_add_day, shortDate(pastDay))
                    else -> stringResource(R.string.add_food_add)
                },
            )
        }
    }
}

/** "Sat, 19 Dec", with the year when it isn't this one. */
@Composable
internal fun shortDate(day: LocalDate): String =
    localizedDate(day, if (day.year == LocalDate.now().year) "EEEMMMd" else "EEEMMMdy")

/**
 * An Open Food Facts product's photo (change 0024): a square that scales with the sheet's width,
 * on a neutral fill while it loads. A photo that fails to load is left out, as if there were none.
 */
@Composable
private fun ProductPhoto(url: String, modifier: Modifier = Modifier) {
    var failed by remember(url) { mutableStateOf(false) }
    if (failed) return
    AsyncImage(
        model = url,
        contentDescription = stringResource(R.string.add_food_sheet_photo),
        contentScale = ContentScale.Fit,
        onError = { failed = true },
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .testTag("food-sheet-photo"),
    )
}

@Composable
private fun GramsStepper(sheet: FoodSheet, onAction: (AddFoodAction) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier.fillMaxWidth(),
    ) {
        FilledTonalIconButton(
            onClick = { onAction(AddFoodAction.Minus) },
            enabled = sheet.canDecrease,
            modifier = Modifier.testTag("food-grams-minus"),
        ) {
            Icon(
                Icons.Filled.Remove,
                contentDescription = stringResource(R.string.add_food_grams_minus, FoodMath.STEP_GRAMS),
            )
        }
        OutlinedTextField(
            value = sheet.gramsText,
            onValueChange = { onAction(AddFoodAction.GramsChange(it)) },
            label = { Text(stringResource(R.string.add_food_grams)) },
            suffix = { Text(stringResource(R.string.add_food_grams_unit)) },
            singleLine = true,
            isError = !sheet.isValid,
            supportingText = if (sheet.isValid) {
                null
            } else {
                {
                    Text(
                        text = stringResource(R.string.add_food_grams_range, FoodMath.MIN_GRAMS, FoodMath.MAX_GRAMS),
                        modifier = Modifier.testTag("food-grams-range"),
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .testTag("food-grams"),
        )
        FilledTonalIconButton(
            onClick = { onAction(AddFoodAction.Plus) },
            enabled = sheet.canIncrease,
            modifier = Modifier.testTag("food-grams-plus"),
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = stringResource(R.string.add_food_grams_plus, FoodMath.STEP_GRAMS),
            )
        }
    }
}

/** "222 g is 249 kcal", then each macro: "50 g · 2 P" in Blocks, "50 g" in Calories and macros. */
@Composable
private fun Preview(sheet: FoodSheet, inBlocks: Boolean, sizes: BlockSizes) {
    val grams = sheet.grams ?: return
    val macros = sheet.macros
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        Text(
            text = stringResource(R.string.add_food_preview_kcal, grams, KcalFormat.whole(sheet.kcal)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("food-preview-kcal"),
        )
        Macro.entries.forEach { macro ->
            val value = if (inBlocks) {
                val blocks = BlockCalculator.toBlocks(macros[macro], sizes.gramsOf(macro)) ?: 0.0
                stringResource(
                    R.string.add_food_preview_blocks,
                    GramFormat.format(macros[macro]),
                    BlockFormat.format(blocks),
                    macro.shortName(),
                )
            } else {
                stringResource(R.string.add_food_preview_grams, GramFormat.format(macros[macro]))
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = macro.label(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("food-preview-${macro.previewTag}"),
                )
            }
        }
    }
}

private val Macro.previewTag: String
    get() = when (this) {
        Macro.Protein -> "protein"
        Macro.Carb -> "carb"
        Macro.Fat -> "fat"
    }

private fun BlockSizes.gramsOf(macro: Macro): Int = when (macro) {
    Macro.Protein -> proteinGrams
    Macro.Carb -> carbGrams
    Macro.Fat -> fatGrams
}

private fun shortcutName(blocks: Double): String = when (blocks) {
    HALF -> "half"
    ONE -> "one"
    else -> "two"
}

/** The name and values take three quarters of the sheet's width beside a photo, the photo one. */
private const val PHOTO_TEXT_WEIGHT = 3f
private const val HALF = 0.5
private const val ONE = 1.0

//region Previews
internal val previewChicken = FoodItem(
    id = 2646170,
    name = "Chicken, breast, boneless, skinless, raw",
    nameHr = "Pileća prsa, bez kosti i kože, sirova",
    origin = FoodOrigin.Usda,
    kcalPer100g = 112.0,
    per100g = MacroGrams(protein = 22.5, carb = 0.0, fat = 1.93),
)

internal val previewFoods = listOf(
    previewChicken,
    FoodItem(
        171477,
        "Chicken, broilers or fryers, breast, meat only, cooked, roasted",
        null,
        FoodOrigin.Usda,
        165.0,
        MacroGrams(31.0, 0.0, 3.6),
    ),
    FoodItem(173944, "Bananas, raw", "Banane, sirove", FoodOrigin.Usda, 89.0, MacroGrams(1.09, 22.84, 0.33)),
    FoodItem(171413, "Oil, olive, salad or cooking", null, FoodOrigin.Usda, 884.0, MacroGrams(0.0, 0.0, 100.0)),
    FoodItem(171881, "Beverages, water, tap, drinking", null, FoodOrigin.Usda, 0.0, MacroGrams(0.0, 0.0, 0.0)),
)

internal val previewSkyr = FoodItem(
    id = 1,
    name = "Skyr natur",
    nameHr = null,
    origin = FoodOrigin.OpenFoodFacts,
    kcalPer100g = 62.0,
    per100g = MacroGrams(protein = 11.0, carb = 4.0, fat = 0.2),
    barcode = "3850108031454",
    brand = "z bregov",
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SelectedFoodBlocksPreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewChicken, "222"),
        croatian = false,
        tracking = NutritionTracking.Blocks,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SelectedFoodMacrosPreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewChicken, "200"),
        croatian = true,
        tracking = NutritionTracking.Macros,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
    )
}

/** Opened from Nutrition on a past day: the button names the day (TOM-152). */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun SelectedFoodPastDayPreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewChicken, "222"),
        croatian = false,
        tracking = NutritionTracking.Blocks,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
        pastDay = LocalDate.of(2026, 12, 19),
    )
}

/** Opened from the meal editor (TOM-117). */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun SelectedFoodForMealPreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewChicken, "200"),
        croatian = false,
        tracking = NutritionTracking.Blocks,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
        isForMeal = true,
    )
}

@PreviewLightDark
@Composable
private fun SelectedFoodOutOfRangePreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewChicken, "2500"),
        croatian = false,
        tracking = NutritionTracking.Blocks,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SelectedFoodOpenFoodFactsPreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewSkyr, "227"),
        croatian = false,
        tracking = NutritionTracking.Blocks,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SelectedFoodPhotoPreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewSkyr, "227", photoUrl = "https://images.openfoodfacts.org/preview.jpg"),
        croatian = false,
        tracking = NutritionTracking.Blocks,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun SelectedFoodNoMainMacroPreview() = PeakPreview {
    SelectedFoodContent(
        sheet = FoodSheet(previewFoods.last(), "250"),
        croatian = false,
        tracking = NutritionTracking.Blocks,
        sizes = BlockSizes.DEFAULT,
        isAdding = false,
        onAction = {},
    )
}
//endregion
