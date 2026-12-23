package dev.tomislavmiksik.peak.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.InvalidInput
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakTabs
import dev.tomislavmiksik.peak.ui.base.components.squareOfLine
import dev.tomislavmiksik.peak.ui.base.components.widthOfMeasuredText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.text.NumberFormat
import kotlin.math.roundToInt

private const val PERCENT = 100

@Composable
internal fun CalculatorStep(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    val reopened = state.reopened
    val inGrams = reopened?.inGrams == true
    OnboardingStepFrame(
        progressStep = 4,
        onBack = reopened?.let { { onAction(OnboardingAction.Back) } },
        actions = {
            if (reopened != null) AppliesFromTodayNote()
            if (state.saveFailed) SaveFailedText(inGrams)
            if (reopened == null) OnboardingButtons(state, onAction) else SaveButton(state, onAction)
        },
    ) {
        StepHeader(
            step = 4.takeIf { reopened == null },
            illustration = R.drawable.illustration_blocks.takeIf { reopened == null },
            title = stringResource(if (inGrams) R.string.calculator_title_macros else R.string.onboarding_calc_title),
            body = stringResource(
                when {
                    reopened == null -> R.string.onboarding_calc_body
                    inGrams -> R.string.calculator_body_macros
                    else -> R.string.calculator_body
                },
            ),
            titleTestTag = "onboarding-calc-title",
        )
        if (reopened?.trendDay != null) {
            Spacer(Modifier.height(PeakSpacing.lg))
            FromTrendRow(reopened.trendDay, state.blockSizes, inGrams)
        }
        state.goalResult?.let { result ->
            Spacer(Modifier.height(PeakSpacing.lg))
            FromGoalRow(state.goal, result.targetKcal, onChange = { onAction(OnboardingAction.ChangeGoal) })
        }
        Spacer(Modifier.height(PeakSpacing.lg))
        PeakTabs(
            first = stringResource(R.string.onboarding_calc_training),
            second = stringResource(R.string.onboarding_calc_rest),
            selectedIndex = state.selectedDay.ordinal,
            onSelect = { onAction(OnboardingAction.SelectDay(BuiltInDayType.entries[it])) },
            modifier = Modifier.padding(horizontal = PeakSpacing.lg),
            testTagPrefix = "onboarding-calc-tab",
        )
        Spacer(Modifier.height(PeakSpacing.md))
        InputsCard(state.currentInputs, onAction)
        Spacer(Modifier.height(PeakSpacing.md))
        SuggestionCard(state, onAction)
        Spacer(Modifier.height(PeakSpacing.sm))
    }
}

@Composable
private fun SaveFailedText(inGrams: Boolean) {
    Text(
        text = stringResource(
            if (inGrams) R.string.calculator_save_failed_macros else R.string.onboarding_calc_save_failed,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("onboarding-calc-save-failed"),
    )
}

@Composable
private fun OnboardingButtons(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        // Manual takes the width its label needs; Save and start takes the rest.
        OutlinedButton(
            onClick = { onAction(OnboardingAction.Manual) },
            enabled = !state.isSaving,
            // 16 dp above and below the label: 52 dp at the default text size, growing with it.
            contentPadding = onboardingButtonPadding,
            modifier = Modifier.testTag("onboarding-calc-manual"),
        ) {
            Text(stringResource(R.string.onboarding_calc_manual))
        }
        Button(
            onClick = { onAction(OnboardingAction.Save) },
            enabled = state.canSave,
            contentPadding = onboardingButtonPadding,
            modifier = Modifier
                .weight(1f)
                .testTag("onboarding-calc-save"),
        ) {
            Text(stringResource(R.string.onboarding_calc_save))
        }
    }
}

/** Save alone, when the calculator is opened again: manual entry is on My regimen's day types. */
@Composable
private fun SaveButton(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    Button(
        onClick = { onAction(OnboardingAction.Save) },
        enabled = state.canSave,
        contentPadding = onboardingButtonPadding,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding-calc-save"),
    ) {
        Text(stringResource(R.string.calculator_save))
    }
}

@Composable
private fun AppliesFromTodayNote() {
    Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.squareOfLine(MaterialTheme.typography.bodyMedium),
        )
        Text(
            text = stringResource(R.string.calculator_applies_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("calculator-note"),
        )
    }
}

/** "From your weight trend": the change the calculator opened with (TOM-125). */
@Composable
private fun FromTrendRow(trendDay: BuiltInDayType, sizes: BlockSizes, inGrams: Boolean) {
    // The advice only ever adds on training days and takes on rest days (TOM-102).
    val value = when (trendDay) {
        BuiltInDayType.Training -> if (inGrams) {
            stringResource(R.string.calculator_trend_training_more_macros, sizes.carbGrams)
        } else {
            stringResource(R.string.calculator_trend_training_more)
        }
        BuiltInDayType.Rest -> if (inGrams) {
            stringResource(R.string.calculator_trend_rest_less_macros, sizes.carbGrams)
        } else {
            stringResource(R.string.calculator_trend_rest_less)
        }
    }
    SourceRow(
        label = stringResource(R.string.calculator_from_trend),
        value = value,
        valueTestTag = "calculator-from-trend-value",
    )
}

/** Where the calculator's numbers come from: a small label over the source, and an optional action. */
@Composable
private fun SourceRow(label: String, value: String, valueTestTag: String, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier
            .padding(horizontal = PeakSpacing.lg)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(
                start = PeakSpacing.lg,
                end = if (action != null) PeakSpacing.xs else PeakSpacing.lg,
                top = PeakSpacing.sm,
                bottom = PeakSpacing.sm,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(valueTestTag),
            )
        }
        action?.invoke()
    }
}

@Composable
private fun InputsCard(inputs: DayInputs, onAction: (OnboardingAction) -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = PeakSpacing.lg)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.xs),
    ) {
        NumberRow(
            label = stringResource(R.string.onboarding_calc_calories),
            unit = stringResource(R.string.onboarding_calc_unit_kcal),
            value = inputs.kcal,
            onValueChange = { onAction(OnboardingAction.CaloriesChanged(it)) },
            testTag = "onboarding-calc-kcal",
            imeAction = ImeAction.Done,
        )
    }
}

@Composable
private fun NumberRow(
    label: String,
    unit: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    imeAction: ImeAction,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PeakSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        // The field's own copy of the text with its selection, so a tap can select the whole
        // number: typing then replaces it instead of landing in the middle of "1700".
        var field by remember { mutableStateOf(TextFieldValue(value)) }
        var selectAllOnNextChange by remember { mutableStateOf(false) }
        if (field.text != value) field = TextFieldValue(value, TextRange(value.length))
        // Widths from the text, so they follow the text size: the field fits six digits in its own
        // style plus its 16 dp inner padding (about 88 dp by default), and the unit column fits
        // "kcal", so both rows' fields line up.
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val fieldStyle = MaterialTheme.typography.titleMedium
        val unitStyle = MaterialTheme.typography.bodyMedium
        val kcal = stringResource(R.string.onboarding_calc_unit_kcal)
        val fieldWidth = with(density) {
            measurer.measure(FIELD_WIDTH_SAMPLE, fieldStyle).size.width.toDp()
        } + PeakSpacing.lg * 2
        val unitWidth = with(density) { measurer.measure(kcal, unitStyle).size.width.toDp() } + PeakSpacing.sm
        OutlinedTextField(
            value = field,
            onValueChange = { changed ->
                field = if (selectAllOnNextChange && changed.text == field.text) {
                    // The tap that focused the field places the cursor; select everything instead.
                    changed.copy(selection = TextRange(0, changed.text.length))
                } else {
                    changed
                }
                selectAllOnNextChange = false
                if (changed.text != value) onValueChange(changed.text)
            },
            singleLine = true,
            textStyle = fieldStyle.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .widthOfMeasuredText(fieldWidth)
                .onFocusChanged { if (it.isFocused) selectAllOnNextChange = true }
                .semantics { contentDescription = "$label, $unit" }
                .testTag(testTag),
        )
        Text(
            text = unit,
            style = unitStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.widthIn(min = unitWidth),
        )
    }
}

private const val FIELD_WIDTH_SAMPLE = "000000"

/** "From your goal": the goal, pace and kcal the calories started from, with Change (TOM-124). */
@Composable
private fun FromGoalRow(goal: GoalInputs, kcal: Int, onChange: () -> Unit) {
    val picked = goal.goal ?: return
    val kcalText = NumberFormat.getIntegerInstance().format(kcal)
    val pace = goal.pace(picked)
    val value = if (goal.isOwn) {
        stringResource(R.string.onboarding_calc_from_goal_own, stringResource(picked.titleRes()), kcalText)
    } else if (picked == WeightGoal.MAINTAIN || pace == null) {
        stringResource(R.string.onboarding_calc_from_goal_maintain, stringResource(picked.titleRes()), kcalText)
    } else {
        stringResource(
            R.string.onboarding_calc_from_goal_paced,
            stringResource(picked.titleRes()),
            pace.weekLabel(),
            kcalText,
        )
    }
    SourceRow(
        label = stringResource(R.string.onboarding_calc_from_goal),
        value = value,
        valueTestTag = "onboarding-calc-from-goal-value",
    ) {
        TextButton(onClick = onChange, modifier = Modifier.testTag("onboarding-calc-change")) {
            Text(stringResource(R.string.onboarding_calc_change))
        }
    }
}

@Composable
private fun SuggestionCard(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    val suggestion = state.suggestion
    val invalid = suggestion is BlockSuggestion.Invalid
    Column(
        modifier = Modifier
            .padding(horizontal = PeakSpacing.lg)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                // A calm surface: the tiles and their macro colours carry the emphasis. An error
                // is a soft tint, not a solid red block in dark theme (TOM-148).
                if (invalid) {
                    PeakTheme.extendedColors.errorSoft
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            )
            .padding(PeakSpacing.xl)
            // Read out again when the numbers change as the person types.
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        when (suggestion) {
            is BlockSuggestion.Invalid -> Text(
                text = stringResource(suggestion.reason.message()),
                style = MaterialTheme.typography.bodyLarge,
                color = PeakTheme.extendedColors.onErrorSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding-calc-error"),
            )

            is BlockSuggestion.Valid -> ValidSuggestion(state, suggestion, onAction)
        }
    }
}

@Composable
private fun ValidSuggestion(
    state: OnboardingState,
    suggestion: BlockSuggestion.Valid,
    onAction: (OnboardingAction) -> Unit,
) {
    val colors = PeakTheme.extendedColors
    val inGrams = state.reopened?.inGrams == true
    val isCurrent = state.currentInputs.isCurrent
    Text(
        text = stringResource(
            when (state.selectedDay) {
                BuiltInDayType.Training ->
                    if (isCurrent) R.string.calculator_training_now else R.string.onboarding_calc_suggestion_training
                BuiltInDayType.Rest ->
                    if (isCurrent) R.string.calculator_rest_now else R.string.onboarding_calc_suggestion_rest
            }
        ),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("onboarding-calc-suggestion-title"),
    )
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        with(suggestion) {
            MacroTile(Macro.Protein, proteinBlocks, proteinGrams, colors.macroProtein.color, state, onAction)
            MacroTile(Macro.Carbs, carbBlocks, carbGrams, colors.macroCarb.color, state, onAction)
            MacroTile(Macro.Fat, fatBlocks, fatGrams, colors.macroFat.color, state, onAction)
        }
    }
    Text(
        text = stringResource(
            if (inGrams) R.string.calculator_hidden_macros_macros else R.string.onboarding_calc_hidden_macros,
            (BlockCalculator.HIDDEN_MACRO_SHARE * PERCENT).roundToInt(),
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("onboarding-calc-note"),
    )
    if (suggestion.isUnlikely) {
        // A notice, not an error: the person can still save (TOM-120). Same look as the macro
        // tiles, with the info icon of Health Connect's note.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(PeakSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.squareOfLine(MaterialTheme.typography.bodyMedium),
            )
            Text(
                text = stringResource(R.string.onboarding_calc_warning),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("onboarding-calc-warning"),
            )
        }
    }
}

/** One macro's tile with its − and +. */
@Composable
private fun RowScope.MacroTile(
    macro: Macro,
    count: Int,
    grams: Int,
    color: Color,
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
) {
    val testTag = when (macro) {
        Macro.Protein -> "onboarding-calc-protein"
        Macro.Carbs -> "onboarding-calc-carb"
        Macro.Fat -> "onboarding-calc-fat"
    }
    val inGrams = state.reopened?.inGrams == true
    val labels = if (inGrams) macro.gramLabels() else macro.blockLabels()
    BlockTile(
        count = count.takeUnless { inGrams },
        grams = grams,
        label = labels[0],
        color = color,
        testTag = testTag,
        modifier = Modifier.weight(1f),
    ) {
        BlockStepper(
            decreaseLabel = labels[1],
            increaseLabel = labels[2],
            canDecrease = state.canAdjust(macro, -1),
            canIncrease = state.canAdjust(macro, 1),
            onChange = { onAction(OnboardingAction.AdjustBlocks(macro, it)) },
            testTag = testTag,
        )
    }
}

/** The tile's label, and what − and + do for TalkBack. */
@Composable
private fun Macro.blockLabels(): List<String> = when (this) {
    Macro.Protein -> listOf(
        R.string.onboarding_calc_protein_blocks,
        R.string.onboarding_calc_fewer_protein_blocks,
        R.string.onboarding_calc_more_protein_blocks,
    )
    Macro.Carbs -> listOf(
        R.string.onboarding_calc_carb_blocks,
        R.string.onboarding_calc_fewer_carb_blocks,
        R.string.onboarding_calc_more_carb_blocks,
    )
    Macro.Fat -> listOf(
        R.string.onboarding_calc_fat_blocks,
        R.string.onboarding_calc_fewer_fat_blocks,
        R.string.onboarding_calc_more_fat_blocks,
    )
}.map { stringResource(it) }

/** The same in Calories and macros, where the tile shows grams. */
@Composable
private fun Macro.gramLabels(): List<String> = when (this) {
    Macro.Protein -> listOf(
        R.string.nutrition_macro_protein_mass,
        R.string.calculator_less_protein,
        R.string.calculator_more_protein,
    )
    Macro.Carbs -> listOf(
        R.string.nutrition_macro_carb_mass,
        R.string.calculator_less_carbs,
        R.string.calculator_more_carbs,
    )
    Macro.Fat -> listOf(
        R.string.nutrition_macro_fat_mass,
        R.string.calculator_less_fat,
        R.string.calculator_more_fat,
    )
}.map { stringResource(it) }

/** [count] blocks over their [grams], or the grams alone when it is null (Calories and macros). */
@Composable
private fun BlockTile(
    count: Int?,
    grams: Int,
    label: String,
    color: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    adjust: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            // Tiles in a row share the tallest one's height, so the steppers line up.
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            // The steppers' 48 dp touch areas reach into the tile's padding: 4 dp at the sides
            // and bottom, so their 32 dp circles sit 12 dp from the edges, as the text does.
            .padding(
                start = PeakSpacing.xs,
                end = PeakSpacing.xs,
                top = PeakSpacing.md,
                bottom = if (adjust != null) PeakSpacing.xs else PeakSpacing.md,
            ),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = PeakSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
        ) {
            if (count != null) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = color,
                    modifier = Modifier.testTag("$testTag-blocks"),
                )
            } else {
                Text(
                    text = stringResource(R.string.onboarding_calc_grams, grams),
                    style = MaterialTheme.typography.titleLarge,
                    color = color,
                    modifier = Modifier.testTag("$testTag-grams"),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (count != null) {
                Text(
                    text = stringResource(R.string.onboarding_calc_grams, grams),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("$testTag-grams"),
                )
            }
        }
        if (adjust != null) {
            Spacer(Modifier.weight(1f))
            adjust()
        }
    }
}

/**
 * − and + under a tile's count. The buttons are drawn small to fit a third of the width;
 * Material keeps each one's touch target at 48dp, and each has its own label for TalkBack.
 */
@Composable
private fun BlockStepper(
    decreaseLabel: String,
    increaseLabel: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onChange: (delta: Int) -> Unit,
    testTag: String,
) {
    // No top padding: each button's 48 dp touch area already leaves 8 dp above its circle.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        StepButton(
            icon = Icons.Outlined.Remove,
            label = decreaseLabel,
            enabled = canDecrease,
            onClick = { onChange(-1) },
            modifier = Modifier.testTag("$testTag-decrease"),
        )
        StepButton(
            icon = Icons.Outlined.Add,
            label = increaseLabel,
            enabled = canIncrease,
            onClick = { onChange(1) },
            modifier = Modifier.testTag("$testTag-increase"),
        )
    }
}

/**
 * A small round tonal button: 4 dp around a 24 dp icon, a 32 dp circle, inside Surface's
 * 48 dp minimum touch area (minimumInteractiveComponentSize), which it takes in the layout.
 */
@Composable
private fun StepButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IconButtonDefaults.filledTonalIconButtonColors()
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) colors.containerColor else colors.disabledContainerColor,
        contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
        modifier = modifier,
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.padding(PeakSpacing.xs))
    }
}

private fun InvalidInput.message(): Int = when (this) {
    InvalidInput.MissingCalories -> R.string.onboarding_calc_missing_calories
}

//region Previews
private fun calculatorState(
    day: BuiltInDayType = BuiltInDayType.Training,
    inputs: DayInputs = DayInputs(),
    saveFailed: Boolean = false,
) = OnboardingState(
    isLoading = false,
    step = OnboardingStep.Calculator,
    selectedDay = day,
    inputs = BuiltInDayType.entries.associateWith { if (it == day) inputs else DayInputs() },
    saveFailed = saveFailed,
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorTrainingPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(), onAction = {})
}

@PreviewLightDark
@Composable
private fun CalculatorRestPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(BuiltInDayType.Rest, DayInputs(kcal = "1500")), onAction = {})
}

@PreviewLightDark
@Composable
private fun CalculatorMissingCaloriesPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(inputs = DayInputs(kcal = "")), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorUnlikelyPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(inputs = DayInputs(kcal = "9000")), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorAdjustedPreview() = PeakPreview {
    OnboardingScreen(
        state = calculatorState(inputs = DayInputs(kcal = "1920", counts = BlockCounts(5, 6, 5))),
        onAction = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorFromGoalPreview() = PeakPreview {
    OnboardingScreen(
        state = calculatorState(inputs = DayInputs(kcal = "2180")).copy(
            aboutYou = sampleAboutYou,
            goal = GoalInputs(goal = WeightGoal.LOSE),
            calculatorStartKcal = 2180,
        ),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun CalculatorFromOwnNumberPreview() = PeakPreview {
    OnboardingScreen(
        state = calculatorState(inputs = DayInputs(kcal = "1800")).copy(
            aboutYou = sampleAboutYou,
            goal = GoalInputs(goal = WeightGoal.LOSE, ownKcal = "1800"),
            calculatorStartKcal = 1800,
        ),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun CalculatorSaveFailedPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(saveFailed = true), onAction = {})
}

// Opened again from My regimen or the weight advice (TOM-125).
private fun reopenedState(
    day: BuiltInDayType = BuiltInDayType.Training,
    inputs: DayInputs = DayInputs(kcal = "1700", counts = BlockCounts(7, 5, 2), isCurrent = true),
    reopened: ReopenedCalculator = ReopenedCalculator(),
    saveFailed: Boolean = false,
) = calculatorState(day, inputs, saveFailed).copy(reopened = reopened)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorReopenedPreview() = PeakPreview {
    OnboardingScreen(state = reopenedState(), onAction = {})
}

@PreviewLightDark
@Composable
private fun CalculatorReopenedChangedPreview() = PeakPreview {
    OnboardingScreen(state = reopenedState(inputs = DayInputs(kcal = "2020")), onAction = {})
}

private val previewTrend = BuiltInDayType.Rest
private val previewTrendInputs = DayInputs(kcal = "2000", counts = BlockCounts(6, 5, 6))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorFromTrendPreview() = PeakPreview {
    OnboardingScreen(
        state = reopenedState(BuiltInDayType.Rest, previewTrendInputs, ReopenedCalculator(trendDay = previewTrend)),
        onAction = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorReopenedMacrosPreview() = PeakPreview {
    OnboardingScreen(
        state = reopenedState(
            BuiltInDayType.Rest,
            previewTrendInputs,
            ReopenedCalculator(NutritionTracking.Macros, previewTrend),
        ),
        onAction = {},
    )
}

@Preview(locale = "hr", fontScale = 1.3f)
@Composable
private fun CalculatorReopenedCroatianPreview() = PeakPreview {
    OnboardingScreen(
        state = reopenedState(
            BuiltInDayType.Rest,
            previewTrendInputs,
            ReopenedCalculator(NutritionTracking.Macros, previewTrend),
        ),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun CalculatorReopenedSaveFailedPreview() = PeakPreview {
    OnboardingScreen(state = reopenedState(saveFailed = true), onAction = {})
}
//endregion
