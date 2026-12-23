package dev.tomislavmiksik.peak.ui.onboarding

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakTabs
import dev.tomislavmiksik.peak.ui.base.components.squareOfLine
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/** Step 2 of 4 (TOM-122): sex, age, height, weight, activity and, optionally, body fat. */
@Composable
internal fun AboutYouStep(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    val inputs = state.aboutYou
    OnboardingStepFrame(
        progressStep = 2,
        onBack = state.reopened?.let { { onAction(OnboardingAction.Back) } },
        actions = {
            Button(
                onClick = { onAction(OnboardingAction.AboutYouNext) },
                enabled = inputs.canGoOn,
                contentPadding = onboardingButtonPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about-you-next"),
            ) {
                Text(stringResource(R.string.onboarding_about_next))
            }
        },
    ) {
        StepHeader(
            step = 2.takeIf { state.reopened == null },
            illustration = null,
            title = stringResource(R.string.onboarding_about_title),
            body = stringResource(R.string.onboarding_about_body),
            titleTestTag = "about-you-title",
        )
        if (state.isAboutYouLoaded && !inputs.hasHealthConnect && state.reopened == null) {
            Spacer(Modifier.height(PeakSpacing.lg))
            OnboardingNotice(
                text = stringResource(R.string.onboarding_about_no_hc),
                testTag = "about-you-no-hc-note",
                modifier = Modifier.padding(horizontal = PeakSpacing.lg),
            )
        }
        Spacer(Modifier.height(PeakSpacing.lg))
        BodyCard(inputs, onAction)
        Text(
            text = stringResource(R.string.onboarding_about_activity_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(start = PeakSpacing.xl, end = PeakSpacing.xl, top = PeakSpacing.xl, bottom = PeakSpacing.sm)
                .semantics { heading() },
        )
        ActivityCard(inputs.activity, onAction)
        Spacer(Modifier.height(PeakSpacing.md))
        BodyFatCard(inputs, onAction)
        Spacer(Modifier.height(PeakSpacing.sm))
    }
}

@Composable
private fun BodyCard(inputs: AboutYouInputs, onAction: (OnboardingAction) -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = PeakSpacing.lg)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            Text(
                text = stringResource(R.string.onboarding_about_sex),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PeakTabs(
                first = stringResource(R.string.onboarding_about_male),
                second = stringResource(R.string.onboarding_about_female),
                selectedIndex = when (inputs.sex) {
                    Gender.MALE -> 0
                    Gender.FEMALE -> 1
                    // Nothing chosen yet: no segment is selected.
                    Gender.OTHER, null -> -1
                },
                onSelect = { onAction(OnboardingAction.AboutYou.Sex(if (it == 0) Gender.MALE else Gender.FEMALE)) },
                testTagPrefix = "about-you-sex",
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
            AboutField(AboutYouField.Age, inputs, onAction, Modifier.weight(1f))
            AboutField(AboutYouField.Height, inputs, onAction, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
            AboutField(AboutYouField.Weight, inputs, onAction, Modifier.weight(1f))
            // Keeps weight the same width as age and height above it.
            Spacer(Modifier.weight(1f))
        }
    }
}

/** One number with its unit, and under it the range message or "From Health Connect". */
@Composable
private fun AboutField(
    field: AboutYouField,
    inputs: AboutYouInputs,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tag = "about-you-" + when (field) {
        AboutYouField.Age -> "age"
        AboutYouField.Height -> "height"
        AboutYouField.Weight -> "weight"
        AboutYouField.BodyFat -> "body-fat"
    }
    val (label, unit) = when (field) {
        AboutYouField.Age -> R.string.onboarding_about_age to R.string.onboarding_about_unit_years
        AboutYouField.Height -> R.string.onboarding_about_height to R.string.onboarding_about_unit_cm
        AboutYouField.Weight -> R.string.onboarding_about_weight to R.string.onboarding_about_unit_kg
        AboutYouField.BodyFat -> R.string.onboarding_about_body_fat to R.string.onboarding_about_unit_percent
    }
    val fromHealthConnect = when (field) {
        AboutYouField.Weight -> inputs.isWeightFromHealthConnect
        AboutYouField.BodyFat -> inputs.isBodyFatFromHealthConnect
        else -> false
    }
    val isError = inputs.isError(field)
    OutlinedTextField(
        value = inputs.text(field),
        onValueChange = { onAction(OnboardingAction.AboutYou.Text(field, it)) },
        label = { Text(stringResource(label)) },
        suffix = { Text(stringResource(unit)) },
        isError = isError,
        supportingText = when {
            isError -> {
                { Text(rangeMessage(field), modifier = Modifier.testTag("$tag-error")) }
            }
            fromHealthConnect -> {
                { FromHealthConnect(Modifier.testTag("$tag-from-hc")) }
            }
            else -> null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (field == AboutYouField.Age) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = ImeAction.Next,
        ),
        modifier = modifier.testTag(tag),
    )
}

@Composable
private fun rangeMessage(field: AboutYouField): String = when (field) {
    AboutYouField.Age -> stringResource(
        R.string.onboarding_about_error_age,
        AboutYouValidation.AGE.first,
        AboutYouValidation.AGE.last,
    )
    AboutYouField.Height -> stringResource(
        R.string.onboarding_about_error_height,
        AboutYouValidation.HEIGHT_CM.start.toInt(),
        AboutYouValidation.HEIGHT_CM.endInclusive.toInt(),
    )
    AboutYouField.Weight -> stringResource(
        R.string.onboarding_about_error_weight,
        AboutYouValidation.WEIGHT_KG.start.toInt(),
        AboutYouValidation.WEIGHT_KG.endInclusive.toInt(),
    )
    AboutYouField.BodyFat -> stringResource(
        R.string.onboarding_about_error_body_fat,
        AboutYouValidation.BODY_FAT_PERCENT.start.toInt(),
        AboutYouValidation.BODY_FAT_PERCENT.endInclusive.toInt(),
    )
}

@Composable
private fun FromHealthConnect(modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Sync,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.squareOfLine(MaterialTheme.typography.bodySmall),
        )
        Text(
            text = stringResource(R.string.onboarding_about_from_hc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
    }
}

@Composable
private fun ActivityCard(selected: ActivityLevel?, onAction: (OnboardingAction) -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = PeakSpacing.lg)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(PeakSpacing.sm)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
    ) {
        ActivityLevel.entries.forEach { level ->
            val (title, hint, tag) = when (level) {
                ActivityLevel.SITTING -> Triple(
                    R.string.onboarding_about_activity_sitting,
                    R.string.onboarding_about_activity_sitting_hint,
                    "sitting",
                )
                ActivityLevel.ON_FEET -> Triple(
                    R.string.onboarding_about_activity_on_feet,
                    R.string.onboarding_about_activity_on_feet_hint,
                    "on-feet",
                )
                ActivityLevel.PHYSICAL_WORK -> Triple(
                    R.string.onboarding_about_activity_physical_work,
                    R.string.onboarding_about_activity_physical_work_hint,
                    "physical-work",
                )
            }
            SelectableRow(
                selected = level == selected,
                onClick = { onAction(OnboardingAction.AboutYou.Activity(level)) },
                testTag = "about-you-activity-$tag",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
                    Text(
                        text = stringResource(title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * A radio choice drawn as a card: picked, it is `surfaceContainerHigh` with a 2 dp primary
 * outline, never an accent fill (TOM-122, TOM-123). The whole card is the touch target.
 */
@Composable
internal fun SelectableRow(
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                }
            )
            .border(
                if (selected) {
                    BorderStroke(PeakSpacing.selectedOutline, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(PeakSpacing.outline, MaterialTheme.colorScheme.outlineVariant)
                },
                shape,
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = PeakSpacing.sm, vertical = PeakSpacing.sm)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        // Drawn only: the card itself is the selectable element for TalkBack.
        RadioButton(selected = selected, onClick = null)
        Column(modifier = Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun BodyFatCard(inputs: AboutYouInputs, onAction: (OnboardingAction) -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = PeakSpacing.lg)
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .animateContentSize(),
    ) {
        val expanded = inputs.isBodyFatOpen
        Surface(
            onClick = { onAction(OnboardingAction.AboutYou.ToggleBodyFat) },
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PeakSpacing.touchTarget)
                .testTag("about-you-composition-toggle"),
        ) {
            Row(
                modifier = Modifier.padding(PeakSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
                    Text(
                        text = stringResource(R.string.onboarding_about_body_fat_toggle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.onboarding_about_body_fat_toggle_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (expanded) {
            Column(
                modifier = Modifier.padding(start = PeakSpacing.lg, end = PeakSpacing.lg, bottom = PeakSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            ) {
                AboutField(AboutYouField.BodyFat, inputs, onAction, Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.onboarding_about_body_fat_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * A calm note: neutral surface, an info icon in onSurfaceVariant, text in onSurface (the
 * project's muted-notice rule). Never the error colours.
 */
@Composable
internal fun OnboardingNotice(text: String, testTag: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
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
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag(testTag),
        )
    }
}

//region Previews
internal val sampleAboutYou = AboutYouInputs(
    sex = Gender.MALE,
    age = "25",
    height = "186",
    weight = "94.1",
    activity = ActivityLevel.ON_FEET,
    hasHealthConnect = true,
    weightFromHealthConnect = "94.1",
    prefilledWeightKg = 94.1,
)

private fun aboutYouState(inputs: AboutYouInputs) =
    OnboardingState(isLoading = false, step = OnboardingStep.AboutYou, aboutYou = inputs, isAboutYouLoaded = true)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AboutYouFromHealthConnectPreview() = PeakPreview {
    OnboardingScreen(state = aboutYouState(sampleAboutYou), onAction = {})
}

@PreviewLightDark
@Composable
private fun AboutYouEmptyPreview() = PeakPreview {
    OnboardingScreen(state = aboutYouState(AboutYouInputs()), onAction = {})
}

@PreviewLightDark
@Composable
private fun AboutYouInvalidPreview() = PeakPreview {
    OnboardingScreen(state = aboutYouState(sampleAboutYou.copy(weight = "940")), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AboutYouBodyFatPreview() = PeakPreview {
    OnboardingScreen(
        state = aboutYouState(
            sampleAboutYou.copy(isBodyFatOpen = true, bodyFat = "21.8", bodyFatFromHealthConnect = "21.8"),
        ),
        onAction = {},
    )
}

/** Opened again from Profile (TOM-125). */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun AboutYouReopenedPreview() = PeakPreview {
    OnboardingScreen(
        state = aboutYouState(sampleAboutYou)
            .copy(reopened = ReopenedCalculator(firstStep = OnboardingStep.AboutYou)),
        onAction = {},
    )
}
//endregion
