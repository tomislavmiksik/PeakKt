package dev.tomislavmiksik.peak.ui.meals.components

import android.content.res.Resources
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockFormat
import dev.tomislavmiksik.peak.core.domain.GramFormat
import dev.tomislavmiksik.peak.core.domain.KcalFormat
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.core.domain.model.MealLogUndo
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.food.components.previewFoods
import dev.tomislavmiksik.peak.ui.food.components.previewSkyr
import dev.tomislavmiksik.peak.ui.nutrition.components.colors
import dev.tomislavmiksik.peak.ui.nutrition.components.tagName
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * The macros worth showing, each as "1.8 P", or "46 g P" in Calories and macros; what would read as
 * zero is left out.
 */
fun Resources.macroAmounts(
    macros: MacroGrams,
    sizes: BlockSizes,
    tracking: NutritionTracking,
): List<Pair<Macro, String>> = Macro.entries.mapNotNull { macro ->
    val short = getString(
        when (macro) {
            Macro.Protein -> R.string.nutrition_macro_protein_short
            Macro.Carb -> R.string.nutrition_macro_carb_short
            Macro.Fat -> R.string.nutrition_macro_fat_short
        },
    )
    val text = if (tracking == NutritionTracking.Macros) {
        GramFormat.format(macros[macro])
            .takeIf { it != ZERO }
            ?.let { getString(R.string.nutrition_logged_grams, it, short) }
    } else {
        BlockFormat.format(BlockCalculator.toBlocks(macros[macro], sizes[macro]) ?: 0.0)
            .takeIf { it != ZERO }
            ?.let { getString(R.string.nutrition_logged_block, it, short) }
    }
    text?.let { macro to it }
}

/** "Logged: Skyr bowl · 2 P · 1 C", or "Logged: Skyr bowl · 380 kcal" in Calories and macros. */
fun Resources.mealLoggedText(undo: MealLogUndo, tracking: NutritionTracking): String {
    val blocks = macroAmounts(undo.macros, undo.sizes, tracking).takeIf { tracking == NutritionTracking.Blocks }
    val amount = blocks.orEmpty().joinToString(SEPARATOR) { it.second }
        .ifEmpty { getString(R.string.meals_kcal, KcalFormat.whole(undo.kcal)) }
    return getString(R.string.nutrition_snackbar_meal_logged, undo.name, amount)
}

/** A saved meal: tapping the card edits it, Log logs it. */
@Composable
fun MealCard(
    meal: Meal,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    canLog: Boolean,
    onEdit: () -> Unit,
    onLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tag = "meal-${meal.id}"
    val logDescription = stringResource(R.string.meals_log_description, meal.name)
    PeakCard(
        modifier = modifier.testTag(tag),
        onClick = onEdit,
        clickLabel = stringResource(R.string.meals_edit_action),
        verticalSpacing = PeakSpacing.sm,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
                Text(meal.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("$tag-name"))
                Text(
                    text = meal.infoText(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("$tag-info"),
                )
            }
            FilledTonalButton(
                onClick = onLog,
                enabled = canLog && meal.items.isNotEmpty(),
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("$tag-log")
                    .semantics { contentDescription = logDescription },
            ) { Text(stringResource(R.string.meals_log)) }
        }
        Text(
            text = meal.items.map { item ->
                stringResource(R.string.meals_food, item.food.displayName(croatian), GramFormat.format(item.grams))
            }.joinToString(SEPARATOR),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = FOOD_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("$tag-foods"),
        )
        MacroChips(meal.macros, sizes, tracking, tag)
    }
}

/** "Breakfast · both day types · 380 kcal"; without a slot it starts with the day types. */
@Composable
private fun Meal.infoText(): String {
    val days = when {
        onTraining && onRest -> stringResource(R.string.meals_days_both)
        onTraining -> stringResource(R.string.meals_days_training)
        onRest -> stringResource(R.string.meals_days_rest)
        else -> null
    }
    return listOfNotNull(slot, days, stringResource(R.string.meals_kcal, KcalFormat.whole(kcal)))
        .joinToString(SEPARATOR)
        .replaceFirstChar { it.titlecase() }
}

/** A soft pill per macro (AGENTS.md, 2026-12-20): blocks, or grams in Calories and macros. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MacroChips(
    macros: MacroGrams,
    sizes: BlockSizes,
    tracking: NutritionTracking,
    tag: String,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
    ) {
        LocalResources.current.macroAmounts(macros, sizes, tracking).forEach { (macro, text) ->
            val colors = macro.colors()
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSoft,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.soft)
                    .padding(horizontal = PeakSpacing.sm, vertical = PeakSpacing.xs)
                    .testTag("$tag-${macro.tagName}"),
            )
        }
    }
}

internal const val SEPARATOR = " · "
private const val ZERO = "0"
private const val FOOD_LINES = 3

//region Previews
internal val previewMeals = listOf(
    Meal(1, "Chicken lunch", "Lunch", items = previewFoods.take(1).map { MealItem.of(it, 200.0) }),
    Meal(2, "Skyr bowl", null, onRest = false, items = listOf(MealItem.of(previewSkyr, 250.0))),
    Meal(
        3,
        "Sunday lunch at grandma's with everything on the table",
        "Last meal",
        onTraining = false,
        items = (previewFoods + previewFoods).map { MealItem.of(it, 120.0) },
    ),
)

@Composable
private fun CardPreview(meal: Meal, tracking: NutritionTracking = NutritionTracking.Blocks) = PeakPreview {
    MealCard(
        meal = meal,
        croatian = false,
        tracking = tracking,
        sizes = BlockSizes.DEFAULT,
        canLog = true,
        onEdit = {},
        onLog = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MealCardPreview() = CardPreview(previewMeals[0])

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MealCardLongPreview() = CardPreview(previewMeals[2])

@PreviewLightDark
@Composable
private fun MealCardMacrosPreview() = CardPreview(previewMeals[1], NutritionTracking.Macros)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MacroChipsPreview() = PeakPreview {
    MacroChips(MacroGrams(46.0, 23.0, 4.2), BlockSizes.DEFAULT, NutritionTracking.Blocks, "preview")
}
//endregion
