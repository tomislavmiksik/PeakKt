package dev.tomislavmiksik.peak.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockSuggestion
import dev.tomislavmiksik.peak.core.domain.InvalidInput
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakTabs
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import kotlin.math.roundToInt

private const val PERCENT = 100

@Composable
internal fun CalculatorStep(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    OnboardingStepFrame(
        progressStep = 2,
        actions = {
            if (state.saveFailed) {
                Text(
                    text = stringResource(R.string.onboarding_calc_save_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("onboarding-calc-save-failed"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
                // Manual takes the width its label needs; Save and start takes the rest.
                OutlinedButton(
                    onClick = { onAction(OnboardingAction.Manual) },
                    enabled = !state.isSaving,
                    modifier = Modifier
                        .heightIn(min = dimensionResource(R.dimen.onboarding_button_height))
                        .testTag("onboarding-calc-manual"),
                ) {
                    Text(stringResource(R.string.onboarding_calc_manual))
                }
                Button(
                    onClick = { onAction(OnboardingAction.Save) },
                    enabled = state.canSave,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = dimensionResource(R.dimen.onboarding_button_height))
                        .testTag("onboarding-calc-save"),
                ) {
                    Text(stringResource(R.string.onboarding_calc_save))
                }
            }
        },
    ) {
        StepHeader(
            step = 2,
            illustration = R.drawable.illustration_blocks,
            title = stringResource(R.string.onboarding_calc_title),
            body = stringResource(R.string.onboarding_calc_body),
            titleTestTag = "onboarding-calc-title",
        )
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
        SuggestionCard(state.selectedDay, state.suggestion)
        Spacer(Modifier.height(PeakSpacing.sm))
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
            imeAction = ImeAction.Next,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        NumberRow(
            label = stringResource(R.string.onboarding_calc_protein),
            unit = stringResource(R.string.onboarding_calc_unit_g),
            value = inputs.proteinGrams,
            onValueChange = { onAction(OnboardingAction.ProteinChanged(it)) },
            testTag = "onboarding-calc-protein",
            imeAction = ImeAction.Done,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        SplitSlider(inputs.carbShare) { onAction(OnboardingAction.SplitChanged(it)) }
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
        val fontScale = LocalDensity.current.fontScale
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
            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                // Grows with the text size, less than the text does: four digits still fit at 200%
                // and the label next to it keeps its line.
                .width(dimensionResource(R.dimen.onboarding_number_field_width) * fieldGrowth(fontScale))
                .onFocusChanged { if (it.isFocused) selectAllOnNextChange = true }
                .semantics { contentDescription = "$label, $unit" }
                .testTag(testTag),
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            // Wide enough for "kcal" at any text size, so both fields line up.
            modifier = Modifier.widthIn(min = PeakSpacing.xxl * fontScale.coerceAtLeast(1f)),
        )
    }
}

/** 1 at normal text size, 1.3 at 200%. */
private fun fieldGrowth(fontScale: Float) = 1f + (fontScale.coerceAtLeast(1f) - 1f) * FIELD_GROWTH_PER_SCALE

private const val FIELD_GROWTH_PER_SCALE = 0.3f

@Composable
private fun SplitSlider(carbShare: Int, onChange: (Int) -> Unit) {
    val range = DayInputs.MIN_CARB_SHARE..DayInputs.MAX_CARB_SHARE
    Column(
        modifier = Modifier.padding(vertical = PeakSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.onboarding_calc_split),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.onboarding_calc_split_value, carbShare, PERCENT - carbShare),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("onboarding-calc-split-value"),
            )
        }
        Slider(
            value = carbShare.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            // Steps between the ends: 40, 45, … 90.
            steps = (range.last - range.first) / DayInputs.CARB_SHARE_STEP - 1,
            modifier = Modifier.testTag("onboarding-calc-split"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.onboarding_calc_more_fat),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.onboarding_calc_more_carbs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SuggestionCard(day: BuiltInDayType, suggestion: BlockSuggestion) {
    val invalid = suggestion is BlockSuggestion.Invalid
    Column(
        modifier = Modifier
            .padding(horizontal = PeakSpacing.lg)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                if (invalid) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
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
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding-calc-error"),
            )

            is BlockSuggestion.Valid -> ValidSuggestion(day, suggestion)
        }
    }
}

@Composable
private fun ValidSuggestion(day: BuiltInDayType, suggestion: BlockSuggestion.Valid) {
    val colors = PeakTheme.extendedColors
    Text(
        text = stringResource(
            when (day) {
                BuiltInDayType.Training -> R.string.onboarding_calc_suggestion_training
                BuiltInDayType.Rest -> R.string.onboarding_calc_suggestion_rest
            }
        ),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        BlockTile(
            count = suggestion.proteinBlocks,
            grams = suggestion.proteinGrams,
            label = stringResource(R.string.onboarding_calc_protein_blocks),
            color = colors.macroProtein.color,
            testTag = "onboarding-calc-protein",
            modifier = Modifier.weight(1f),
        )
        BlockTile(
            count = suggestion.carbBlocks,
            grams = suggestion.carbGrams,
            label = stringResource(R.string.onboarding_calc_carb_blocks),
            color = colors.macroCarb.color,
            testTag = "onboarding-calc-carb",
            modifier = Modifier.weight(1f),
        )
        BlockTile(
            count = suggestion.fatBlocks,
            grams = suggestion.fatGrams,
            label = stringResource(R.string.onboarding_calc_fat_blocks),
            color = colors.macroFat.color,
            testTag = "onboarding-calc-fat",
            modifier = Modifier.weight(1f),
        )
    }
    Text(
        text = stringResource(
            R.string.onboarding_calc_total,
            suggestion.totalKcal,
            (BlockCalculator.HIDDEN_MACRO_SHARE * PERCENT).roundToInt(),
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.testTag("onboarding-calc-total"),
    )
    if (suggestion.isUnlikely) {
        Text(
            text = stringResource(R.string.onboarding_calc_warning),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(PeakSpacing.md)
                .testTag("onboarding-calc-warning"),
        )
    }
}

@Composable
private fun BlockTile(
    count: Int,
    grams: Int,
    label: String,
    color: Color,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(PeakSpacing.md),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium,
            color = color,
            modifier = Modifier.testTag("$testTag-blocks"),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.onboarding_calc_grams, grams),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("$testTag-grams"),
        )
    }
}

private fun InvalidInput.message(): Int = when (this) {
    InvalidInput.MissingCalories -> R.string.onboarding_calc_missing_calories
    InvalidInput.MissingProtein -> R.string.onboarding_calc_missing_protein
    InvalidInput.ProteinOverCalories -> R.string.onboarding_calc_protein_over_calories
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
private fun CalculatorProteinOverCaloriesPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(inputs = DayInputs(proteinGrams = "450")), onAction = {})
}

@PreviewLightDark
@Composable
private fun CalculatorUnlikelyPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(inputs = DayInputs(kcal = "9000")), onAction = {})
}

@PreviewLightDark
@Composable
private fun CalculatorSaveFailedPreview() = PeakPreview {
    OnboardingScreen(state = calculatorState(saveFailed = true), onAction = {})
}
//endregion
