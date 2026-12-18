package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.nutrition.components.colors
import dev.tomislavmiksik.peak.ui.nutrition.components.Pips
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.ui.nutrition.components.label
import dev.tomislavmiksik.peak.ui.nutrition.DayKind
import dev.tomislavmiksik.peak.core.domain.BlockFormat
import dev.tomislavmiksik.peak.core.domain.GramFormat
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.nutrition.components.ProgressBar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.home.model.MacroBlocks
import dev.tomislavmiksik.peak.ui.home.model.NutritionToday
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * Nutrition today. [nutrition] is null until there's a nutrition data layer, and empty before
 * the first meal; both show the "Log first meal" state.
 */
@Composable
fun NutritionCard(
    nutrition: NutritionToday?,
    onClick: () -> Unit,
    onLogFirstMealClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (nutrition == null || nutrition.isEmpty) {
        // Tappable like the filled card, so Nutrition today opens before the first meal too.
        HomeCard(
            modifier = modifier,
            onClick = onClick,
            verticalSpacing = PeakSpacing.md,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.home_nutrition_title), style = MaterialTheme.typography.titleMedium)
                nutrition?.let {
                    Text(
                        text = it.dayKind.label(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("home-nutrition-day"),
                    )
                }
            }
            Text(
                text = stringResource(R.string.home_nutrition_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = onLogFirstMealClick,
                // A minimum, not a fixed height, so large text grows the button instead of clipping.
                modifier = Modifier
                    .heightIn(min = dimensionResource(R.dimen.home_button_height_small))
                    .testTag("home-nutrition-log-first"),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(dimensionResource(R.dimen.home_tile_icon)),
                )
                Text(
                    text = stringResource(R.string.home_nutrition_log_first),
                    modifier = Modifier.padding(start = PeakSpacing.xs),
                )
            }
        }
        return
    }

    HomeCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_nutrition_title), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = nutrition.windowEnd
                        ?.let { stringResource(R.string.home_nutrition_day, nutrition.dayKind.label(), it) }
                        ?: nutrition.dayKind.label(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("home-nutrition-day"),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(dimensionResource(R.dimen.home_tile_icon)),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
            MacroColumn(
                label = stringResource(R.string.home_nutrition_protein),
                blocks = nutrition.protein,
                tracking = nutrition.tracking,
                tag = "home-nutrition-protein",
                colors = Macro.Protein.colors(),
                modifier = Modifier.weight(1f),
            )
            MacroColumn(
                label = stringResource(R.string.home_nutrition_carbs),
                blocks = nutrition.carbs,
                tracking = nutrition.tracking,
                tag = "home-nutrition-carb",
                colors = Macro.Carb.colors(),
                modifier = Modifier.weight(1f),
            )
            MacroColumn(
                label = stringResource(R.string.home_nutrition_fat),
                blocks = nutrition.fat,
                tracking = nutrition.tracking,
                tag = "home-nutrition-fat",
                colors = Macro.Fat.colors(),
                modifier = Modifier.weight(1f),
            )
        }
        // Calories and macros: the day's kcal under the columns, as Nutrition today shows them.
        if (nutrition.tracking == NutritionTracking.Macros) {
            Text(
                text = stringResource(R.string.home_nutrition_kcal, nutrition.estimateKcal, nutrition.targetKcal),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("home-nutrition-kcal"),
            )
        }
    }
}

@Composable
private fun MacroColumn(
    label: String,
    blocks: MacroBlocks,
    colors: ColorFamily,
    tag: String,
    modifier: Modifier = Modifier,
    tracking: NutritionTracking = NutritionTracking.Blocks,
) {
    val inGrams = tracking == NutritionTracking.Macros
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = buildAnnotatedString {
                append(if (inGrams) GramFormat.format(blocks.eatenGrams) else BlockFormat.format(blocks.eaten))
                append(' ')
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Normal,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    append(
                        if (inGrams) {
                            stringResource(R.string.home_nutrition_of_grams, blocks.targetGrams.toString())
                        } else {
                            stringResource(R.string.home_nutrition_of, blocks.target.toString())
                        },
                    )
                }
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
            modifier = Modifier.testTag(tag),
        )
        if (inGrams) {
            // The same bar as Macros today: grams against the target, striped past the goal.
            ProgressBar(value = blocks.eatenGrams, target = blocks.targetGrams.toDouble(), colors = colors)
        } else {
            // The same pips as Nutrition today: one per block, striped past the goal.
            Pips(eaten = blocks.eaten, target = blocks.target, colors = colors)
            Text(
                text = stringResource(R.string.nutrition_block_size, blocks.gramsPerBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("$tag-size"),
            )
        }
    }
}


//region Previews
@Preview(widthDp = 390)
@Composable
private fun NutritionCard_default_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            NutritionCard(
                nutrition = NutritionToday(
                    dayKind = DayKind.Training,
                    windowEnd = "17:30",
                    protein = MacroBlocks(eaten = 4.0, target = 7, gramsPerBlock = 25),
                    carbs = MacroBlocks(eaten = 3.0, target = 5, gramsPerBlock = 30),
                    fat = MacroBlocks(eaten = 1.5, target = 2, gramsPerBlock = 10),
                ),
                onClick = {},
                onLogFirstMealClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun NutritionCard_overGoal_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            NutritionCard(
                nutrition = NutritionToday(
                    dayKind = DayKind.Rest,
                    windowEnd = null,
                    protein = MacroBlocks(eaten = 5.0, target = 4, gramsPerBlock = 25),
                    carbs = MacroBlocks(eaten = 0.5, target = 4, gramsPerBlock = 30),
                    fat = MacroBlocks(eaten = 1.6, target = 4, gramsPerBlock = 10),
                ),
                onClick = {},
                onLogFirstMealClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun NutritionCard_macros_preview() = PeakPreview {
    NutritionCard(
        nutrition = NutritionToday(
            dayKind = DayKind.Training,
            windowEnd = null,
            protein = MacroBlocks(eaten = 1.0, target = 4, gramsPerBlock = 25),
            carbs = MacroBlocks(eaten = 0.0, target = 5, gramsPerBlock = 30),
            fat = MacroBlocks(eaten = 0.5, target = 5, gramsPerBlock = 10),
            tracking = NutritionTracking.Macros,
            estimateKcal = 170,
            targetKcal = 1670,
        ),
        onClick = {},
        onLogFirstMealClick = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@Composable
private fun NutritionCard_macrosOverGoal_preview() = PeakPreview {
    NutritionCard(
        nutrition = NutritionToday(
            dayKind = DayKind.Rest,
            windowEnd = "17:30",
            protein = MacroBlocks(eaten = 5.0, target = 4, gramsPerBlock = 25),
            carbs = MacroBlocks(eaten = 0.5, target = 4, gramsPerBlock = 30),
            fat = MacroBlocks(eaten = 1.6, target = 4, gramsPerBlock = 10),
            tracking = NutritionTracking.Macros,
            estimateKcal = 220,
            targetKcal = 1430,
        ),
        onClick = {},
        onLogFirstMealClick = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@Preview(widthDp = 390)
@Composable
private fun NutritionCard_empty_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            NutritionCard(
                nutrition = null,
                onClick = {},
                onLogFirstMealClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}
//endregion
