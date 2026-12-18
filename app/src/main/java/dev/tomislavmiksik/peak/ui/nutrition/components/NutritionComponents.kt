package dev.tomislavmiksik.peak.ui.nutrition.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.BlockFormat
import dev.tomislavmiksik.peak.core.domain.GramFormat
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.clockTime
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.iconSizedTo
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.nutrition.DayKind
import dev.tomislavmiksik.peak.ui.nutrition.LoggedButtons
import dev.tomislavmiksik.peak.ui.nutrition.MacroRow
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

// region Day chip and notice

/** Today's day type; tapping it opens the "Today is…" sheet. [customName] names a custom type. */
@Composable
fun DayChip(
    dayKind: DayKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customName: String? = null,
) {
    val label = customName ?: dayKind.label()
    val action = stringResource(R.string.nutrition_day_chip_action)
    AssistChip(
        onClick = onClick,
        label = { Text(text = label, modifier = Modifier.testTag("nutrition-day-chip-label")) },
        leadingIcon = {
            Icon(
                imageVector = dayKind.icon,
                contentDescription = null,
                modifier = Modifier.iconSizedTo(MaterialTheme.typography.labelLarge),
            )
        },
        modifier = modifier
            .testTag("nutrition-day-chip")
            .semantics { onClick(label = action) { onClick(); true } },
    )
}

private val DayKind.icon: ImageVector
    get() = when (this) {
        DayKind.Training -> Icons.Outlined.FitnessCenter
        DayKind.Rest -> Icons.Outlined.SelfImprovement
        DayKind.Other -> Icons.Outlined.Event
    }

@Composable
fun DayKind.label(): String = stringResource(
    when (this) {
        DayKind.Training -> R.string.nutrition_day_training
        DayKind.Rest -> R.string.nutrition_day_rest
        DayKind.Other -> R.string.nutrition_day_other
    },
)

/** A muted notice that a missed training moved to today (AGENTS.md, 2026-12-10). */
@Composable
fun MovedTrainingNotice(
    movedFrom: DayOfWeek,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(PeakSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(
                R.string.nutrition_moved_notice,
                movedFrom.getDisplayName(TextStyle.FULL, locale),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("nutrition-moved-notice"),
        )
    }
}

/** The last meal time, next to the day chip: a muted reminder, not a control. */
@Composable
fun LastMealChip(time: LocalTime, modifier: Modifier = Modifier) {
    val text = stringResource(
        R.string.nutrition_last_meal,
        clockTime(time),
    )
    Row(
        modifier = modifier
            .heightIn(min = AssistChipDefaults.Height)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = PeakSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.iconSizedTo(MaterialTheme.typography.labelLarge),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("nutrition-last-meal"),
        )
    }
}

// endregion

// region Blocks today

/** Blocks today: the day's estimate and a row per macro. */
@Composable
fun BlocksCard(
    rows: List<MacroRow>,
    estimateKcal: Int,
    targetKcal: Int,
    proteinGrams: Double,
    onAdjust: (Macro, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(
                text = stringResource(R.string.nutrition_blocks_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("nutrition-blocks-title"),
            )
            Text(
                text = stringResource(R.string.nutrition_estimate, estimateKcal, targetKcal, proteinGrams.roundToInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("nutrition-estimate"),
            )
        }
        rows.forEach { row ->
            MacroRowItem(row = row, onAdjust = { blocks -> onAdjust(row.macro, blocks) })
        }
    }
}

/**
 * One macro: name and block size, count against target, pips, what's left, and the buttons. In
 * Calories and macros ([tracking]), grams against target grams with a bar instead of pips, and
 * the buttons labelled with the grams they add (TOM-137); they still add half or one block.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MacroRowItem(
    row: MacroRow,
    onAdjust: (Double) -> Unit,
    modifier: Modifier = Modifier,
    tracking: NutritionTracking = NutritionTracking.Blocks,
) {
    val tag = "nutrition-${row.macro.tagName}"
    val colors = row.macro.colors()
    val name = row.macro.lowerName()
    val inGrams = tracking == NutritionTracking.Macros
    val halfGrams = GramFormat.format(row.gramsPerBlock * HALF)
    val oneGrams = GramFormat.format(row.gramsPerBlock.toDouble())
    val massName = row.macro.massName()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = row.macro.label(),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                // Calories and macros counts grams, so the block size isn't shown.
                text = if (inGrams) "" else stringResource(R.string.nutrition_block_size, row.gramsPerBlock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = PeakSpacing.sm)
                    .weight(1f),
            )
            Text(
                text = if (inGrams) {
                    stringResource(R.string.nutrition_grams_count, GramFormat.format(row.eatenGrams), row.targetGrams)
                } else {
                    stringResource(R.string.nutrition_count, BlockFormat.format(row.eaten), row.target)
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.testTag("$tag-count"),
            )
        }
        if (inGrams) {
            val barDescription = stringResource(
                R.string.nutrition_grams_bar_description,
                GramFormat.format(row.eatenGrams),
                row.targetGrams,
                massName,
            )
            ProgressBar(
                value = row.eatenGrams,
                target = row.targetGrams.toDouble(),
                colors = colors,
                modifier = Modifier
                    .testTag("$tag-bar")
                    .clearAndSetSemantics { contentDescription = barDescription },
            )
        } else {
            val pipsDescription = stringResource(
                R.string.nutrition_pips_description,
                BlockFormat.format(row.eaten),
                row.target,
                name,
            )
            Pips(
                eaten = row.eaten,
                target = row.target,
                colors = colors,
                modifier = Modifier.clearAndSetSemantics { contentDescription = pipsDescription },
            )
        }
        val adjustButtons: @Composable RowScope.(equalWidths: Boolean) -> Unit = { equalWidths ->
            // A floor for the touch target, never a fixed size; with equal widths each button takes
            // the same share of the row, so the three macro rows line up at any text length.
            val minHeight = Modifier
                .heightIn(min = PeakSpacing.touchTarget)
                .then(if (equalWidths) Modifier.weight(1f) else Modifier)
            val padding = if (equalWidths) {
                PaddingValues(horizontal = PeakSpacing.xs)
            } else {
                ButtonDefaults.ContentPadding
            }
            val minusDescription = if (inGrams) {
                stringResource(R.string.nutrition_minus_grams_description, halfGrams, massName)
            } else {
                stringResource(R.string.nutrition_minus_description, name)
            }
            OutlinedButton(
                onClick = { onAdjust(-HALF) },
                enabled = row.canRemove,
                contentPadding = padding,
                modifier = minHeight
                    .testTag("$tag-minus")
                    .semantics { contentDescription = minusDescription },
            ) { Text(stringResource(R.string.nutrition_minus)) }
            val halfDescription = if (inGrams) {
                stringResource(R.string.nutrition_plus_grams_description, halfGrams, massName)
            } else {
                stringResource(R.string.nutrition_plus_half_description, name)
            }
            FilledTonalButton(
                onClick = { onAdjust(HALF) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.container,
                    contentColor = colors.onContainer,
                ),
                contentPadding = padding,
                modifier = minHeight
                    .testTag("$tag-half")
                    .semantics { contentDescription = halfDescription },
            ) {
                Text(
                    if (inGrams) {
                        stringResource(R.string.nutrition_plus_grams, halfGrams)
                    } else {
                        stringResource(R.string.nutrition_plus_half)
                    },
                )
            }
            val oneDescription = if (inGrams) {
                stringResource(R.string.nutrition_plus_grams_description, oneGrams, massName)
            } else {
                stringResource(R.string.nutrition_plus_one_description, name)
            }
            Button(
                onClick = { onAdjust(1.0) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.color,
                    contentColor = colors.onColor,
                ),
                contentPadding = padding,
                modifier = minHeight
                    .testTag("$tag-plus")
                    .semantics { contentDescription = oneDescription },
            ) {
                Text(
                    if (inGrams) {
                        stringResource(R.string.nutrition_plus_grams, oneGrams)
                    } else {
                        stringResource(R.string.nutrition_plus_one)
                    },
                )
            }
        }
        val left = if (inGrams) row.gramsLeftText() else row.leftText()
        if (inGrams) {
            // Calories and macros: the buttons' labels differ per macro ("+5 g", "+13 g"), so they
            // share a fixed part of the row by weight instead of their own widths (Tomislav,
            // 2026-12-18).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = left,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("$tag-left"),
                )
                Row(
                    modifier = Modifier.weight(BUTTONS_WEIGHT),
                    horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
                ) { adjustButtons(true) }
            }
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = left,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("$tag-left"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) { adjustButtons(false) }
            }
        }
    }
}

/**
 * One pip per target block, plus one for each block past it. Eaten blocks fill in the macro's
 * colour (partly, for fractions); pips past the target are striped in it, not red: going over
 * isn't an error (AGENTS.md, 2026-12-10).
 */
@Composable
fun Pips(
    eaten: Double,
    target: Int,
    colors: ColorFamily,
    modifier: Modifier = Modifier,
) {
    val count = maxOf(target, ceil(eaten).toInt())
    Row(
        modifier = modifier
            .fillMaxWidth()
            // No fixed height: a 10 dp floor from the spacing scale, like the macros bar.
            .heightIn(min = PeakSpacing.sm + PeakSpacing.xxs)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
    ) {
        repeat(count) { index ->
            val fill = (eaten - index).coerceIn(0.0, 1.0).toFloat()
            val over = index >= target
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(colors.track)
                    .then(if (over) Modifier.stripes(colors.color) else Modifier),
            ) {
                if (!over && fill > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fill)
                            .background(colors.color),
                    )
                }
            }
        }
    }
}

/** Diagonal stripes across the whole box, sized from its height so no dp values are needed. */
internal fun Modifier.stripes(color: Color): Modifier = clipToBounds().drawBehind {
    val step = size.height * STRIPE_STEP
    val stroke = size.height * STRIPE_WIDTH
    var x = -size.height
    while (x < size.width) {
        drawLine(
            color = color,
            start = Offset(x, size.height),
            end = Offset(x + size.height, 0f),
            strokeWidth = stroke,
        )
        x += step
    }
}

@Composable
private fun MacroRow.leftText(): String {
    val left = target - eaten
    return when {
        left > EPSILON -> stringResource(R.string.nutrition_to_go, BlockFormat.format(left))
        left < -EPSILON -> stringResource(R.string.nutrition_over_goal, BlockFormat.format(-left))
        else -> stringResource(R.string.nutrition_goal_reached)
    }
}

// endregion

// region Quick log and Logged today

/** Quick log before saved meals exist (TOM-117 brings the chips). */
@Composable
fun QuickLogCard(modifier: Modifier = Modifier) {
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.sm) {
        Text(stringResource(R.string.nutrition_quicklog_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.nutrition_quicklog_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("nutrition-quicklog-empty"),
        )
    }
}

/** What was logged today: the buttons' entry, or the empty state with "Log first meal". */
@Composable
fun LoggedTodayCard(
    logged: LoggedButtons?,
    onLogFirstMealClick: () -> Unit,
    modifier: Modifier = Modifier,
    locale: Locale = Locale.getDefault(),
    tracking: NutritionTracking = NutritionTracking.Blocks,
) {
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.md) {
        Text(stringResource(R.string.nutrition_logged_title), style = MaterialTheme.typography.titleMedium)
        if (logged == null) {
            Text(
                text = stringResource(R.string.nutrition_logged_empty_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.testTag("nutrition-logged-empty"),
            )
            Text(
                text = stringResource(R.string.nutrition_logged_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = onLogFirstMealClick,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("nutrition-log-first"),
            ) { Text(stringResource(R.string.nutrition_log_first)) }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nutrition-logged-buttons"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.nutrition_logged_buttons), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = logged.at.format(
                            DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(PeakSpacing.sm))
                Text(
                    text = if (tracking == NutritionTracking.Macros) logged.gramsText() else logged.blocksText(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.testTag("nutrition-logged-buttons-blocks"),
                )
            }
        }
    }
}

/** "1 P · ½ C": the macros the buttons added, leaving out zeros. */
@Composable
private fun LoggedButtons.blocksText(): String = Macro.entries
    .mapNotNull { macro ->
        blocks[macro]?.takeIf { it > EPSILON }?.let { macro to it }
    }
    .map { (macro, value) ->
        stringResource(R.string.nutrition_logged_block, BlockFormat.format(value), macro.shortName())
    }
    .joinToString(" · ")

// endregion

// region Macro names and colours

val Macro.tagName: String
    get() = when (this) {
        Macro.Protein -> "protein"
        Macro.Carb -> "carb"
        Macro.Fat -> "fat"
    }

@Composable
fun Macro.label(): String = stringResource(
    when (this) {
        Macro.Protein -> R.string.nutrition_macro_protein
        Macro.Carb -> R.string.nutrition_macro_carb
        Macro.Fat -> R.string.nutrition_macro_fat
    },
)

@Composable
fun Macro.shortName(): String = stringResource(
    when (this) {
        Macro.Protein -> R.string.nutrition_macro_protein_short
        Macro.Carb -> R.string.nutrition_macro_carb_short
        Macro.Fat -> R.string.nutrition_macro_fat_short
    },
)

@Composable
private fun Macro.lowerName(): String = stringResource(
    when (this) {
        Macro.Protein -> R.string.nutrition_macro_protein_lower
        Macro.Carb -> R.string.nutrition_macro_carb_lower
        Macro.Fat -> R.string.nutrition_macro_fat_lower
    },
)

@Composable
fun Macro.colors(): ColorFamily = when (this) {
    Macro.Protein -> PeakTheme.extendedColors.macroProtein
    Macro.Carb -> PeakTheme.extendedColors.macroCarb
    Macro.Fat -> PeakTheme.extendedColors.macroFat
}

// endregion

internal const val HALF = 0.5
private const val EPSILON = 1e-6
private const val BUTTONS_WEIGHT = 2f
private const val STRIPE_STEP = 0.9f
private const val STRIPE_WIDTH = 0.3f

//region Previews
private fun sampleRow(macro: Macro, eaten: Double, target: Int, canRemove: Boolean = eaten > 0) =
    MacroRow(macro = macro, eaten = eaten, target = target, gramsPerBlock = 25, canRemove = canRemove)

@PreviewLightDark
@Composable
private fun DayChipTrainingPreview() = PeakPreview { DayChip(dayKind = DayKind.Training, onClick = {}) }

@PreviewLightDark
@Composable
private fun DayChipRestPreview() = PeakPreview { DayChip(dayKind = DayKind.Rest, onClick = {}) }

@PreviewLightDark
@Composable
private fun DayChipCustomPreview() = PeakPreview {
    DayChip(dayKind = DayKind.Other, customName = "Refeed", onClick = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LastMealChipPreview() = PeakPreview { LastMealChip(time = LocalTime.of(17, 30)) }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MovedTrainingNoticePreview() = PeakPreview {
    MovedTrainingNotice(movedFrom = DayOfWeek.MONDAY, modifier = Modifier.padding(PeakSpacing.lg), locale = Locale.US)
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MacroRowTodayPreview() = PeakPreview {
    MacroRowItem(row = sampleRow(Macro.Protein, 1.5, 4), onAdjust = {}, modifier = Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@Composable
private fun MacroRowEmptyPreview() = PeakPreview {
    MacroRowItem(row = sampleRow(Macro.Carb, 0.0, 5), onAdjust = {}, modifier = Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@Composable
private fun MacroRowGoalReachedPreview() = PeakPreview {
    MacroRowItem(row = sampleRow(Macro.Fat, 5.0, 5), onAdjust = {}, modifier = Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@Composable
private fun MacroRowOverGoalPreview() = PeakPreview {
    MacroRowItem(row = sampleRow(Macro.Protein, 5.5, 4), onAdjust = {}, modifier = Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@Composable
private fun MacroRowFractionPreview() = PeakPreview {
    MacroRowItem(row = sampleRow(Macro.Protein, 1.6, 4), onAdjust = {}, modifier = Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BlocksCardPreview() = PeakPreview {
    BlocksCard(
        rows = listOf(sampleRow(Macro.Protein, 1.0, 4), sampleRow(Macro.Carb, 0.5, 5), sampleRow(Macro.Fat, 0.0, 5)),
        estimateKcal = 180,
        targetKcal = 1670,
        proteinGrams = 25.0,
        onAdjust = { _, _ -> },
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@Composable
private fun QuickLogCardPreview() = PeakPreview { QuickLogCard(modifier = Modifier.padding(PeakSpacing.lg)) }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LoggedTodayCardPreview() = PeakPreview {
    LoggedTodayCard(
        logged = LoggedButtons(
            blocks = mapOf(Macro.Protein to 1.0, Macro.Carb to 0.5, Macro.Fat to 0.0),
            at = LocalTime.of(13, 5),
        ),
        onLogFirstMealClick = {},
        modifier = Modifier.padding(PeakSpacing.lg),
        locale = Locale.US,
    )
}

@PreviewLightDark
@Composable
private fun LoggedTodayCardEmptyPreview() = PeakPreview {
    LoggedTodayCard(logged = null, onLogFirstMealClick = {}, modifier = Modifier.padding(PeakSpacing.lg))
}
//endregion
