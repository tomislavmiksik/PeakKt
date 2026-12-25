package dev.tomislavmiksik.peak.ui.nutrition.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.KcalFormat
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.meals.components.SEPARATOR
import dev.tomislavmiksik.peak.ui.meals.components.macroAmounts
import dev.tomislavmiksik.peak.ui.meals.components.previewMeals
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * Quick log (TOM-117): the day's saved [meals], logged with a tap, and the way to all of them. [meals]
 * is null while they aren't read; [hasMeals] tells "none saved" from "none for this day type".
 */
@Composable
fun QuickLogCard(
    meals: List<Meal>?,
    hasMeals: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    onLogMeal: (Meal) -> Unit,
    onAllMeals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PeakCard(modifier = modifier, verticalSpacing = PeakSpacing.sm) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.nutrition_quicklog_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onAllMeals,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("nutrition-all-meals"),
            ) { Text(stringResource(R.string.nutrition_all_meals)) }
        }
        when {
            meals == null -> Unit
            !hasMeals -> Note(stringResource(R.string.nutrition_quicklog_empty), "nutrition-quicklog-empty")
            meals.isEmpty() -> Note(stringResource(R.string.meals_no_match), "nutrition-quicklog-no-match")
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                items(meals, key = { it.id }) { meal ->
                    MealToLog(meal, tracking, sizes, onClick = { onLogMeal(meal) })
                }
            }
        }
    }
}

@Composable
private fun Note(text: String, tag: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag(tag),
    )
}

/** A meal's name, and what logging it adds: "1.8 P · 0.8 C". */
@Composable
private fun MealToLog(meal: Meal, tracking: NutritionTracking, sizes: BlockSizes, onClick: () -> Unit) {
    val tag = "nutrition-quicklog-meal-${meal.id}"
    val action = stringResource(R.string.meals_log)
    Surface(
        onClick = onClick,
        enabled = meal.items.isNotEmpty(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(PeakSpacing.outline, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .testTag(tag)
            .semantics { onClick(label = action) { onClick(); true } },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
        ) {
            Text(
                text = meal.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                modifier = Modifier.testTag("$tag-name"),
            )
            Text(
                text = LocalResources.current.macroAmounts(meal.macros, sizes, tracking)
                    .joinToString(SEPARATOR) { it.second }
                    .ifEmpty { stringResource(R.string.meals_kcal, KcalFormat.whole(meal.kcal)) },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.testTag("$tag-amount"),
            )
        }
    }
}

//region Previews
@Composable
private fun CardPreview(
    meals: List<Meal>?,
    hasMeals: Boolean = true,
    tracking: NutritionTracking = NutritionTracking.Blocks,
) = PeakPreview {
    QuickLogCard(
        meals = meals,
        hasMeals = hasMeals,
        tracking = tracking,
        sizes = BlockSizes.DEFAULT,
        onLogMeal = {},
        onAllMeals = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun QuickLogMealsPreview() = CardPreview(previewMeals)

@PreviewLightDark
@Composable
private fun QuickLogMealsMacrosPreview() = CardPreview(previewMeals, tracking = NutritionTracking.Macros)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun QuickLogNoMealsPreview() = CardPreview(emptyList(), hasMeals = false)

@PreviewLightDark
@Composable
private fun QuickLogNoMatchPreview() = CardPreview(emptyList())
//endregion
