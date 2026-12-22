package dev.tomislavmiksik.peak.ui.nutrition.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.GramFormat
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.nutrition.LoggedButtons
import dev.tomislavmiksik.peak.ui.nutrition.MacroRow
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalTime
import java.util.Locale

// Calories and macros (TOM-137): Macros today, the bars, and the macros' names in grams.

/**
 * Macros today, for Calories and macros (TOM-137): the day's kcal against its target with a bar
 * and what's left, then a row per macro in grams. The kcal are the ones Blocks today shows.
 */
@Composable
fun MacrosCard(
    rows: List<MacroRow>,
    eatenKcal: Int,
    targetKcal: Int,
    onAdjust: (Macro, Double) -> Unit,
    modifier: Modifier = Modifier,
    isToday: Boolean = true,
) {
    HomeCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            Text(
                text = stringResource(
                    if (isToday) R.string.nutrition_macros_title else R.string.nutrition_macros_title_day,
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("nutrition-macros-title"),
            )
            KcalSummary(eatenKcal = eatenKcal, targetKcal = targetKcal)
        }
        rows.forEach { row ->
            MacroRowItem(
                row = row,
                onAdjust = { blocks -> onAdjust(row.macro, blocks) },
                tracking = NutritionTracking.Macros,
            )
        }
    }
}

/** "~180 / 1670 kcal", a bar in the primary colour, and "1490 kcal to go". */
@Composable
private fun KcalSummary(eatenKcal: Int, targetKcal: Int) {
    val scheme = MaterialTheme.colorScheme
    val colors = ColorFamily(
        color = scheme.primary,
        onColor = scheme.onPrimary,
        container = scheme.primaryContainer,
        onContainer = scheme.onPrimaryContainer,
        track = scheme.surfaceContainerHighest,
    )
    val barDescription = stringResource(R.string.nutrition_kcal_bar_description, eatenKcal, targetKcal)
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        Text(
            text = stringResource(R.string.nutrition_kcal, eatenKcal, targetKcal),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.testTag("nutrition-kcal"),
        )
        ProgressBar(
            value = eatenKcal.toDouble(),
            target = targetKcal.toDouble(),
            colors = colors,
            modifier = Modifier.clearAndSetSemantics { contentDescription = barDescription },
        )
        val left = targetKcal - eatenKcal
        Text(
            text = when {
                left > 0 -> stringResource(R.string.nutrition_kcal_to_go, left)
                left < 0 -> stringResource(R.string.nutrition_kcal_over_goal, -left)
                else -> stringResource(R.string.nutrition_goal_reached)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("nutrition-kcal-left"),
        )
    }
}

/**
 * A bar for grams or kcal against a target (TOM-137). Up to the target it fills in [colors]'
 * colour; past it, the bar is full and the extra part is striped in that colour, not red, as the
 * pips do (AGENTS.md, 2026-12-10).
 */
@Composable
fun ProgressBar(
    value: Double,
    target: Double,
    colors: ColorFamily,
    modifier: Modifier = Modifier,
) {
    val total = maxOf(value, target)
    val filled = if (total > 0.0) (minOf(value, target) / total).toFloat() else 0f
    val over = if (total > 0.0 && value > target) ((value - target) / total).toFloat() else 0f
    Row(
        modifier = modifier
            .fillMaxWidth()
            // No fixed height (Tomislav, 2026-12-18): a floor from the spacing scale, and the
            // children fill whatever height the row ends up with.
            .heightIn(min = PeakSpacing.sm)
            .height(IntrinsicSize.Min)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(colors.track),
    ) {
        if (filled > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(filled)
                    .background(colors.color),
            )
        }
        if (over > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(over)
                    .stripes(colors.color),
            )
        }
        val rest = 1f - filled - over
        if (rest > 0f) Spacer(modifier = Modifier.weight(rest))
    }
}

@Composable
internal fun MacroRow.gramsLeftText(): String {
    val left = targetGrams - GramFormat.round(eatenGrams)
    return when {
        left > 0 -> stringResource(R.string.nutrition_grams_to_go, left.toString())
        left < 0 -> stringResource(R.string.nutrition_grams_over_goal, (-left).toString())
        else -> stringResource(R.string.nutrition_goal_reached)
    }
}

/** "25 g P · 15 g C": the grams the buttons added, leaving out zeros (TOM-137). */
@Composable
internal fun LoggedButtons.gramsText(): String = Macro.entries
    .mapNotNull { macro ->
        grams[macro]?.takeIf { GramFormat.round(it) > 0 }?.let { macro to it }
    }
    .map { (macro, value) ->
        stringResource(R.string.nutrition_logged_grams, GramFormat.format(value), macro.shortName())
    }
    .joinToString(" · ")

/** "protein", "carbs", "fat": the macro after an amount, as in "+15 g carbs". */
@Composable
fun Macro.massName(): String = stringResource(
    when (this) {
        Macro.Protein -> R.string.nutrition_macro_protein_mass
        Macro.Carb -> R.string.nutrition_macro_carb_mass
        Macro.Fat -> R.string.nutrition_macro_fat_mass
    },
)

//region Previews
private fun sampleRow(macro: Macro, eaten: Double, target: Int, canRemove: Boolean = eaten > 0) =
    MacroRow(macro = macro, eaten = eaten, target = target, gramsPerBlock = 25, canRemove = canRemove)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MacroRowGramsPreview() = PeakPreview {
    MacroRowItem(
        row = sampleRow(Macro.Protein, 1.0, 4),
        onAdjust = {},
        tracking = NutritionTracking.Macros,
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@Composable
private fun MacroRowGramsGoalReachedPreview() = PeakPreview {
    MacroRowItem(
        row = sampleRow(Macro.Protein, 4.0, 4),
        onAdjust = {},
        tracking = NutritionTracking.Macros,
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@Composable
private fun MacroRowGramsOverGoalPreview() = PeakPreview {
    MacroRowItem(
        row = sampleRow(Macro.Protein, 5.0, 4),
        onAdjust = {},
        tracking = NutritionTracking.Macros,
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MacrosCardPreview() = PeakPreview {
    MacrosCard(
        rows = listOf(
            sampleRow(Macro.Protein, 1.0, 4),
            MacroRow(Macro.Carb, 0.5, 5, gramsPerBlock = 30, canRemove = true),
            MacroRow(Macro.Fat, 0.0, 5, gramsPerBlock = 10, canRemove = false),
        ),
        eatenKcal = 180,
        targetKcal = 1670,
        onAdjust = { _, _ -> },
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@Composable
private fun MacrosCardEmptyPreview() = PeakPreview {
    MacrosCard(
        rows = listOf(
            sampleRow(Macro.Protein, 0.0, 4),
            MacroRow(Macro.Carb, 0.0, 5, gramsPerBlock = 30, canRemove = false),
            MacroRow(Macro.Fat, 0.0, 5, gramsPerBlock = 10, canRemove = false),
        ),
        eatenKcal = 0,
        targetKcal = 1670,
        onAdjust = { _, _ -> },
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LoggedTodayCardGramsPreview() = PeakPreview {
    LoggedTodayCard(
        logged = LoggedButtons(
            blocks = mapOf(Macro.Protein to 1.0, Macro.Carb to 0.5, Macro.Fat to 0.0),
            at = LocalTime.of(13, 5),
            grams = mapOf(Macro.Protein to 25.0, Macro.Carb to 15.0, Macro.Fat to 0.0),
        ),
        onLogFirstMealClick = {},
        modifier = Modifier.padding(PeakSpacing.lg),
        locale = Locale.US,
        tracking = NutritionTracking.Macros,
    )
}

@PreviewLightDark
@Composable
private fun ProgressBarPreview() = PeakPreview {
    Column(modifier = Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        ProgressBar(value = 0.0, target = 100.0, colors = Macro.Protein.colors())
        ProgressBar(value = 25.0, target = 100.0, colors = Macro.Protein.colors())
        ProgressBar(value = 100.0, target = 100.0, colors = Macro.Carb.colors())
        ProgressBar(value = 125.0, target = 100.0, colors = Macro.Fat.colors())
    }
}
//endregion
