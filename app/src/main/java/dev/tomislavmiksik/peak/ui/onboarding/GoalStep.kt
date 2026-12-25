package dev.tomislavmiksik.peak.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.domain.energy.EnergyConfig
import dev.tomislavmiksik.peak.core.domain.energy.EnergyResult
import dev.tomislavmiksik.peak.core.domain.energy.ExplanationRow
import dev.tomislavmiksik.peak.core.domain.energy.MaintenanceHistory
import dev.tomislavmiksik.peak.core.domain.energy.MeasuredMaintenance
import dev.tomislavmiksik.peak.core.domain.energy.RestingFormula
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.squareOfLine
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.text.NumberFormat
import java.time.LocalDate
import kotlin.math.abs

private const val ILLUSTRATION_ASPECT_RATIO = 318f / 120f
private const val FACTOR_DIGITS = 3
private const val GRAMS_PER_KG = 1000

/** Step 3 of 4 (TOM-123): Lose, Maintain or Gain, with its daily kcal and "Why this number?". */
@Composable
internal fun GoalStep(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    val results = state.goalResults
    // Opened from Profile's Goal and pace (TOM-125): Save stores the goal, and no calculator follows.
    val endsHere = state.reopened?.endsAtGoal == true
    OnboardingStepFrame(
        progressStep = 3,
        onBack = state.reopened?.let { { onAction(OnboardingAction.Back) } },
        actions = {
            if (state.saveFailed && endsHere) {
                Text(
                    text = stringResource(R.string.calculator_goal_save_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("goal-save-failed"),
                )
            }
            Button(
                onClick = { onAction(OnboardingAction.GoalContinue) },
                enabled = state.goalResult != null && !state.isSaving,
                contentPadding = onboardingButtonPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal-continue"),
            ) {
                Text(stringResource(if (endsHere) R.string.calculator_save else R.string.onboarding_goal_continue))
            }
        },
    ) {
        StepHeader(
            step = 3.takeIf { state.reopened == null },
            illustration = null,
            title = stringResource(R.string.onboarding_goal_title),
            body = stringResource(R.string.onboarding_goal_body),
            titleTestTag = "goal-title",
        )
        Spacer(Modifier.height(PeakSpacing.lg))
        Column(
            modifier = Modifier
                .padding(horizontal = PeakSpacing.lg)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            WeightGoal.entries.forEach { goal ->
                val estimate = results[goal] ?: return@forEach
                GoalCard(goal, estimate, state.goalResult.takeIf { state.goal.goal == goal }, state.goal, onAction)
            }
        }
        Spacer(Modifier.height(PeakSpacing.sm))
    }
    val picked = state.goal.goal
    // "Why this number?" explains Peak's estimate, also while an own number is set.
    val result = state.goalEstimate
    if (state.goal.isWhyOpen && picked != null && result != null) {
        WhySheet(
            goal = picked,
            pace = state.goal.pace(picked),
            result = result,
            // Onboarding has no history to measure from, so it doesn't talk about it (TOM-157).
            showSource = state.reopened != null,
            onDismiss = { onAction(OnboardingAction.ShowWhy(false)) },
        )
    }
}

/** Plain integer with the locale's grouping: 2180 → "2,180" in English. */
internal fun Int.formatKcal(): String = NumberFormat.getIntegerInstance().format(this)

@StringRes
internal fun WeightGoal.titleRes(): Int = when (this) {
    WeightGoal.LOSE -> R.string.onboarding_goal_lose
    WeightGoal.MAINTAIN -> R.string.onboarding_goal_maintain
    WeightGoal.GAIN -> R.string.onboarding_goal_gain
}

/** The pace's kg in the locale's format: 0.25 → "0.25" in English, "0,25" in Croatian. */
private fun GoalPace.kgText(): String =
    NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(kgPerWeek)

/** "0.5 kg a week", for the calculator's row and the "Why" sheet. */
@Composable
internal fun GoalPace.weekLabel(): String = stringResource(R.string.onboarding_goal_pace_week, kgText())

/** Test IDs by grams a week: `goal-pace-250` … `goal-pace-1000`. */
private fun GoalPace.tag(): String = "goal-pace-${(kgPerWeek * GRAMS_PER_KG).toInt()}"

private fun WeightGoal.tag(): String = name.lowercase()

@StringRes
private fun meaningRes(goal: WeightGoal, pace: GoalPace?): Int = when (goal) {
    WeightGoal.MAINTAIN -> R.string.onboarding_goal_meaning_maintain
    WeightGoal.LOSE -> when (pace ?: GoalPace.KG_0_5) {
        GoalPace.KG_0_25 -> R.string.onboarding_goal_meaning_lose_250
        GoalPace.KG_0_5 -> R.string.onboarding_goal_meaning_lose_500
        GoalPace.KG_0_75 -> R.string.onboarding_goal_meaning_lose_750
        GoalPace.KG_1 -> R.string.onboarding_goal_meaning_lose_1000
    }
    WeightGoal.GAIN -> when (pace ?: GoalPace.KG_0_25) {
        GoalPace.KG_0_25 -> R.string.onboarding_goal_meaning_gain_250
        GoalPace.KG_0_5 -> R.string.onboarding_goal_meaning_gain_500
        GoalPace.KG_0_75 -> R.string.onboarding_goal_meaning_gain_750
        GoalPace.KG_1 -> R.string.onboarding_goal_meaning_gain_1000
    }
}

@Composable
private fun GoalCard(
    goal: WeightGoal,
    estimate: EnergyResult,
    result: EnergyResult?,
    inputs: GoalInputs,
    onAction: (OnboardingAction) -> Unit,
) {
    val selected = inputs.goal == goal
    val nonePicked = inputs.goal == null
    val shape = MaterialTheme.shapes.extraLarge
    Column(
        modifier = Modifier
            .fillMaxWidth()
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
            // Grows and shrinks as the card opens; off when the system's animations are off.
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PeakSpacing.touchTarget)
                .selectable(
                    selected = selected,
                    onClick = { onAction(OnboardingAction.PickGoal(goal)) },
                    role = Role.RadioButton,
                )
                .padding(horizontal = PeakSpacing.md, vertical = if (nonePicked) PeakSpacing.lg else PeakSpacing.sm)
                .testTag("goal-card-${goal.tag()}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            RadioButton(selected = selected, onClick = null)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
                Text(
                    text = stringResource(goal.titleRes()),
                    style = if (nonePicked) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val hint = when (goal) {
                    WeightGoal.LOSE -> R.string.onboarding_goal_lose_hint
                    WeightGoal.MAINTAIN -> R.string.onboarding_goal_maintain_hint
                    WeightGoal.GAIN -> R.string.onboarding_goal_gain_hint
                }
                if (nonePicked || selected) {
                    Text(
                        text = stringResource(hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!nonePicked && !selected) {
                Text(
                    text = stringResource(R.string.onboarding_goal_kcal_short, estimate.targetKcal.formatKcal()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("goal-kcal-short-${goal.tag()}"),
                )
            }
        }
        if (selected) GoalDetails(goal, estimate, result, inputs, onAction)
    }
}

/**
 * The picked card's details. [result] is the target (the own number when one is set; null
 * while it can't be used), [estimate] Peak's.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalDetails(
    goal: WeightGoal,
    estimate: EnergyResult,
    result: EnergyResult?,
    inputs: GoalInputs,
    onAction: (OnboardingAction) -> Unit,
) {
    val pace = inputs.pace(goal)
    // While the own number can't be used, the card keeps showing it as typed.
    val shown = result ?: estimate
    Column(
        modifier = Modifier.padding(start = PeakSpacing.lg, end = PeakSpacing.lg, bottom = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        GoalIllustration(goal)
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                Text(
                    text = if (inputs.isOwn) {
                        (result?.targetKcal ?: inputs.ownKcalValue ?: 0).formatKcal()
                    } else {
                        stringResource(R.string.onboarding_goal_kcal, estimate.targetKcal.formatKcal())
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("goal-kcal-${goal.tag()}"),
                )
                Text(
                    text = stringResource(R.string.onboarding_goal_kcal_a_day),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = PeakSpacing.xs),
                )
            }
            Text(
                text = if (inputs.isOwn) {
                    stringResource(R.string.onboarding_goal_own_meaning, estimate.targetKcal.formatKcal())
                } else {
                    stringResource(meaningRes(goal, pace))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("goal-meaning"),
            )
        }
        if (shown.raisedToFloor) {
            InfoNote(
                text = stringResource(R.string.onboarding_goal_floor, EnergyConfig.Default.minimumKcal.formatKcal()),
                tag = "goal-floor-note",
            )
        }
        if (inputs.isOwn) {
            OwnKcalField(inputs, onAction)
        } else if (goal != WeightGoal.MAINTAIN) {
            PaceChoice(goal, pace, onAction)
        }
        // Side by side; wraps to two lines at large font sizes (Tomislav, 2026-12-21).
        FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = { onAction(OnboardingAction.ShowWhy(true)) },
                modifier = Modifier.testTag("goal-why"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = PeakSpacing.sm)
                        .squareOfLine(MaterialTheme.typography.labelLarge),
                )
                Text(stringResource(R.string.onboarding_goal_why))
            }
            TextButton(
                onClick = { onAction(OnboardingAction.UseOwnKcal(!inputs.isOwn)) },
                modifier = Modifier.testTag(if (inputs.isOwn) "goal-own-reset" else "goal-own-toggle"),
            ) {
                Text(
                    stringResource(
                        if (inputs.isOwn) R.string.onboarding_goal_own_reset else R.string.onboarding_goal_own_set
                    )
                )
            }
        }
    }
}

/** "Per week" and the four paces, 0.25 to 1 kg (change 0022). */
@Composable
private fun PaceChoice(goal: WeightGoal, pace: GoalPace?, onAction: (OnboardingAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        Text(
            text = stringResource(R.string.onboarding_goal_pace_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        ) {
            GoalPace.entries.forEach { option ->
                PaceChip(
                    label = stringResource(R.string.onboarding_goal_pace_chip, option.kgText()),
                    selected = option == pace,
                    onClick = { onAction(OnboardingAction.PickPace(goal, option)) },
                    testTag = option.tag(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** The person's own daily kcal: empty or above 6,000 shows a message (change 0022). */
@Composable
private fun OwnKcalField(inputs: GoalInputs, onAction: (OnboardingAction) -> Unit) {
    val error = inputs.ownKcalError
    OutlinedTextField(
        value = inputs.ownKcal.orEmpty(),
        onValueChange = { onAction(OnboardingAction.OwnKcalChanged(it)) },
        label = { Text(stringResource(R.string.onboarding_goal_own_label)) },
        suffix = { Text(stringResource(R.string.onboarding_calc_unit_kcal)) },
        isError = error != null,
        supportingText = error?.let {
            {
                Text(
                    text = when (it) {
                        OwnKcalError.Empty -> stringResource(R.string.onboarding_goal_own_empty)
                        OwnKcalError.TooHigh -> stringResource(
                            R.string.onboarding_goal_own_too_high,
                            GoalInputs.OWN_KCAL_MAX.formatKcal(),
                        )
                    },
                    modifier = Modifier.testTag("goal-own-kcal-error"),
                )
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal-own-kcal"),
    )
}

/** Outlined; picked, a 2 dp primary outline, never an accent fill (TOM-123). */
@Composable
private fun PaceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.medium
    Box(
        modifier = modifier
            .heightIn(min = PeakSpacing.touchTarget)
            .clip(shape)
            .border(
                if (selected) {
                    BorderStroke(PeakSpacing.selectedOutline, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(PeakSpacing.outline, MaterialTheme.colorScheme.outlineVariant)
                },
                shape,
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = PeakSpacing.md, vertical = PeakSpacing.sm)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The goal's placeholder illustration: a trail going down, level or up (Storyset later). */
@Composable
private fun GoalIllustration(goal: WeightGoal) {
    val description = stringResource(
        when (goal) {
            WeightGoal.LOSE -> R.string.onboarding_goal_illustration_lose
            WeightGoal.MAINTAIN -> R.string.onboarding_goal_illustration_maintain
            WeightGoal.GAIN -> R.string.onboarding_goal_illustration_gain
        }
    )
    val sky = MaterialTheme.colorScheme.surfaceContainerLowest
    val far = MaterialTheme.colorScheme.surfaceContainerHigh
    val near = MaterialTheme.colorScheme.secondaryContainer
    val trail = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ILLUSTRATION_ASPECT_RATIO)
            .clip(MaterialTheme.shapes.large)
            .semantics { contentDescription = description },
    ) {
        drawRect(sky)
        drawTrail(goal, far, near, trail)
    }
}

// Shapes in a 318 × 120 box, scaled to the canvas.
@Suppress("MagicNumber")
private fun DrawScope.drawTrail(goal: WeightGoal, far: Color, near: Color, trail: Color) {
    val sx = size.width / 318f
    val sy = size.height / 120f
    fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
    fun path(vararg points: Pair<Float, Float>, close: Boolean) = Path().apply {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * sx, y * sy) else lineTo(x * sx, y * sy) }
        if (close) {
            lineTo(318f * sx, 120f * sy)
            lineTo(0f, 120f * sy)
            close()
        }
    }
    val ridge = arrayOf(0f to 64f, 50f to 40f, 100f to 58f, 150f to 30f, 205f to 58f, 260f to 40f, 318f to 60f)
    drawPath(path(*ridge, close = true), far)
    val (ground, line, dot) = when (goal) {
        WeightGoal.LOSE -> Triple(
            arrayOf(0f to 30f, 100f to 50f, 200f to 85f, 318f to 106f),
            arrayOf(16f to 42f, 110f to 62f, 200f to 92f, 304f to 111f),
            128f to 69f,
        )
        WeightGoal.MAINTAIN -> Triple(
            arrayOf(0f to 70f, 140f to 62f, 280f to 61f, 318f to 64f),
            arrayOf(14f to 70f, 120f to 63f, 220f to 64f, 304f to 64f),
            170f to 63f,
        )
        WeightGoal.GAIN -> Triple(
            arrayOf(0f to 106f, 170f to 78f, 292f to 22f, 318f to 32f),
            arrayOf(12f to 110f, 180f to 76f, 254f to 42f, 284f to 30f),
            176f to 78f,
        )
    }
    drawPath(path(*ground, close = true), near)
    drawPath(path(*line, close = false), trail, style = Stroke(width = 3f * sx, cap = StrokeCap.Round))
    drawCircle(trail.copy(alpha = 0.18f), radius = 11f * sx, center = p(dot.first, dot.second))
    drawCircle(trail, radius = 6f * sx, center = p(dot.first, dot.second))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun WhySheet(
    goal: WeightGoal,
    pace: GoalPace?,
    result: EnergyResult,
    showSource: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        WhyContent(goal, pace, result, showSource, onDismiss)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WhyContent(
    goal: WeightGoal,
    pace: GoalPace?,
    result: EnergyResult,
    showSource: Boolean,
    onDismiss: () -> Unit,
) {
    val formula = when (result.formula) {
        RestingFormula.MIFFLIN_ST_JEOR -> R.string.onboarding_why_formula_mifflin
        RestingFormula.MIFFLIN_ST_JEOR_MIDDLE -> R.string.onboarding_why_formula_mifflin_middle
        RestingFormula.CUNNINGHAM -> R.string.onboarding_why_formula_cunningham
        RestingFormula.MEASURED -> R.string.onboarding_why_formula_measured
    }
    val delta = result.rows.filterIsInstance<ExplanationRow.Pace>().firstOrNull()?.deltaKcal ?: 0
    val adjust = when {
        goal == WeightGoal.MAINTAIN || pace == null -> stringResource(R.string.onboarding_why_maintain)
        delta < 0 -> stringResource(R.string.onboarding_why_lose, abs(delta))
        else -> stringResource(R.string.onboarding_why_gain, delta)
    }
    // Only the formula's number is a starting point.
    val start = if (result.measured == null) stringResource(R.string.onboarding_why_start) else null
    val text = listOfNotNull(stringResource(formula), adjust, start).joinToString(" ")
    Column(
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .padding(start = PeakSpacing.xl, end = PeakSpacing.xl, bottom = PeakSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        Text(
            text = stringResource(R.string.onboarding_why_title, result.targetKcal.formatKcal()),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .semantics { heading() }
                .testTag("goal-why-title"),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("goal-why-text"),
        )
        if (showSource) {
            Text(
                text = result.measured.sourceText(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("goal-why-source"),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(PeakSpacing.md),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            result.rows.forEachIndexed { index, row ->
                WhyRow(index, row, isLast = index == result.rows.lastIndex)
            }
        }
        Button(
            onClick = onDismiss,
            contentPadding = onboardingButtonPadding,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal-why-close"),
        ) {
            Text(stringResource(R.string.onboarding_why_close))
        }
    }
}

/** Whether maintenance is the formula's or measured, and over how many days (TOM-157). */
@Composable
private fun MeasuredMaintenance?.sourceText(): String = when {
    this == null -> stringResource(R.string.onboarding_why_source_formula)
    isMostlyMeasured -> stringResource(R.string.onboarding_why_source_measured, days)
    else -> stringResource(R.string.onboarding_why_source_partly, days)
}

@Composable
private fun WhyRow(index: Int, row: ExplanationRow, isLast: Boolean) {
    val label = when (row) {
        is ExplanationRow.Resting -> stringResource(R.string.onboarding_why_row_rest)
        is ExplanationRow.Activity -> stringResource(
            R.string.onboarding_why_row_activity,
            NumberFormat.getNumberInstance().apply { maximumFractionDigits = FACTOR_DIGITS }.format(row.factor),
            stringResource(row.level.titleRes()),
        )
        is ExplanationRow.Measured -> stringResource(R.string.onboarding_why_row_measured)
        is ExplanationRow.Pace -> stringResource(
            R.string.onboarding_why_row_pace,
            if (row.deltaKcal < 0) "−" else "+",
            abs(row.deltaKcal),
            row.pace.weekLabel(),
        )
        is ExplanationRow.Floor -> stringResource(R.string.onboarding_why_row_floor)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .testTag("goal-why-row-$index-label"),
        )
        Text(
            text = stringResource(R.string.onboarding_why_row_value, row.kcal.formatKcal()),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("goal-why-row-$index-value"),
        )
    }
}

@StringRes
internal fun ActivityLevel.titleRes(): Int = when (this) {
    ActivityLevel.SITTING -> R.string.onboarding_about_activity_sitting
    ActivityLevel.ON_FEET -> R.string.onboarding_about_activity_on_feet
    ActivityLevel.PHYSICAL_WORK -> R.string.onboarding_about_activity_physical_work
}

//region Previews
private fun goalState(
    goal: WeightGoal?,
    aboutYou: AboutYouInputs = sampleAboutYou,
    why: Boolean = false,
) = OnboardingState(
    isLoading = false,
    step = OnboardingStep.Goal,
    aboutYou = aboutYou,
    isAboutYouLoaded = true,
    goal = GoalInputs(goal = goal, isWhyOpen = why),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalNonePreview() = PeakPreview {
    OnboardingScreen(state = goalState(null), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalLosePreview() = PeakPreview {
    OnboardingScreen(state = goalState(WeightGoal.LOSE), onAction = {})
}

@PreviewLightDark
@Composable
private fun GoalMaintainPreview() = PeakPreview {
    OnboardingScreen(state = goalState(WeightGoal.MAINTAIN), onAction = {})
}

@PreviewLightDark
@Composable
private fun GoalGainPreview() = PeakPreview {
    OnboardingScreen(state = goalState(WeightGoal.GAIN), onAction = {})
}

@PreviewLightDark
@Composable
private fun GoalFloorPreview() = PeakPreview {
    val small = AboutYouInputs(
        sex = Gender.FEMALE,
        age = "60",
        height = "155",
        weight = "50",
        activity = ActivityLevel.SITTING,
    )
    OnboardingScreen(state = goalState(WeightGoal.LOSE, small), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalOwnPreview() = PeakPreview {
    val state = goalState(WeightGoal.LOSE)
    OnboardingScreen(state = state.copy(goal = state.goal.copy(ownKcal = "1800")), onAction = {})
}

@PreviewLightDark
@Composable
private fun GoalOwnBelowFloorPreview() = PeakPreview {
    val state = goalState(WeightGoal.LOSE)
    OnboardingScreen(state = state.copy(goal = state.goal.copy(ownKcal = "1000")), onAction = {})
}

@PreviewLightDark
@Composable
private fun GoalOwnTooHighPreview() = PeakPreview {
    val state = goalState(WeightGoal.LOSE)
    OnboardingScreen(state = state.copy(goal = state.goal.copy(ownKcal = "7000")), onAction = {})
}

@PreviewLightDark
@Composable
private fun GoalLoseFastPreview() = PeakPreview {
    val state = goalState(WeightGoal.LOSE)
    OnboardingScreen(
        state = state.copy(goal = state.goal.copy(paces = state.goal.paces + (WeightGoal.LOSE to GoalPace.KG_1))),
        onAction = {},
    )
}

/** Goal and pace, opened from Profile (TOM-125): Save instead of Continue. */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalReopenedPreview() = PeakPreview {
    val reopened = ReopenedCalculator(firstStep = OnboardingStep.Goal, endsAtGoal = true)
    OnboardingScreen(state = goalState(WeightGoal.LOSE).copy(reopened = reopened), onAction = {})
}

@PreviewLightDark
@Composable
private fun GoalReopenedSaveFailedPreview() = PeakPreview {
    val reopened = ReopenedCalculator(firstStep = OnboardingStep.Goal, endsAtGoal = true)
    OnboardingScreen(
        state = goalState(WeightGoal.LOSE).copy(reopened = reopened, saveFailed = true),
        onAction = {},
    )
}

// The sheet's content alone: a ModalBottomSheet doesn't draw in previews.
@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalWhyPreview() = PeakPreview {
    val state = goalState(WeightGoal.LOSE)
    WhyContent(
        WeightGoal.LOSE, GoalPace.KG_0_5, requireNotNull(state.goalEstimate), showSource = false, onDismiss = {},
    )
}

/** Other, without body fat: the formula's middle value (TOM-163). */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalWhyMiddlePreview() = PeakPreview {
    val state = goalState(WeightGoal.LOSE, sampleAboutYou.copy(sex = Gender.OTHER))
    WhyContent(
        WeightGoal.LOSE, GoalPace.KG_0_5, requireNotNull(state.goalEstimate), showSource = false, onDismiss = {},
    )
}

/** Opened from Profile, with [days] days of 2,000 kcal at a stable weight (TOM-157). */
@Composable
private fun WhyFromProfile(days: Int) {
    val today = LocalDate.of(2026, 12, 23)
    val dates = (1..days).map { today.minusDays(it.toLong()) }
    val history = MaintenanceHistory(today, dates.associateWith { 2000.0 }, dates.associateWith { 94.1 })
    val state = goalState(WeightGoal.LOSE).copy(reopened = ReopenedCalculator(history = history))
    WhyContent(
        WeightGoal.LOSE, GoalPace.KG_0_5, requireNotNull(state.goalEstimate), showSource = true, onDismiss = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalWhyFormulaPreview() = PeakPreview { WhyFromProfile(days = 0) }

@PreviewLightDark
@Composable
private fun GoalWhyPartlyMeasuredPreview() = PeakPreview { WhyFromProfile(days = 21) }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalWhyMeasuredPreview() = PeakPreview { WhyFromProfile(days = 35) }
//endregion
