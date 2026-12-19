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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.domain.energy.EnergyConfig
import dev.tomislavmiksik.peak.core.domain.energy.EnergyResult
import dev.tomislavmiksik.peak.core.domain.energy.ExplanationRow
import dev.tomislavmiksik.peak.core.domain.energy.RestingFormula
import dev.tomislavmiksik.peak.core.domain.model.ActivityLevel
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.squareOfLine
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.text.NumberFormat
import kotlin.math.abs

private const val ILLUSTRATION_ASPECT_RATIO = 318f / 120f
private const val FACTOR_DIGITS = 3

/** Step 3 of 4 (TOM-123): Lose, Maintain or Gain, with its daily kcal and "Why this number?". */
@Composable
internal fun GoalStep(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    val results = state.goalResults
    OnboardingStepFrame(
        progressStep = 3,
        actions = {
            Button(
                onClick = { onAction(OnboardingAction.GoalContinue) },
                enabled = state.goalResult != null,
                contentPadding = onboardingButtonPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal-continue"),
            ) {
                Text(stringResource(R.string.onboarding_goal_continue))
            }
        },
    ) {
        StepHeader(
            step = 3,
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
                val result = results[goal] ?: return@forEach
                GoalCard(goal, result, state.goal, onAction)
            }
        }
        Spacer(Modifier.height(PeakSpacing.sm))
    }
    val picked = state.goal.goal
    val result = state.goalResult
    if (state.goal.isWhyOpen && picked != null && result != null) {
        WhySheet(picked, state.goal.pace(picked), result, onDismiss = { onAction(OnboardingAction.ShowWhy(false)) })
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

@StringRes
internal fun GoalPace.labelRes(): Int = when (this) {
    GoalPace.GENTLE -> R.string.onboarding_goal_pace_gentle
    GoalPace.STANDARD -> R.string.onboarding_goal_pace_standard
}

private fun WeightGoal.tag(): String = name.lowercase()

@StringRes
private fun meaningRes(goal: WeightGoal, pace: GoalPace?): Int = when (goal) {
    WeightGoal.MAINTAIN -> R.string.onboarding_goal_meaning_maintain
    WeightGoal.LOSE -> if (pace == GoalPace.GENTLE) {
        R.string.onboarding_goal_meaning_lose_gentle
    } else {
        R.string.onboarding_goal_meaning_lose_standard
    }
    WeightGoal.GAIN -> if (pace == GoalPace.STANDARD) {
        R.string.onboarding_goal_meaning_gain_standard
    } else {
        R.string.onboarding_goal_meaning_gain_gentle
    }
}

@Composable
private fun GoalCard(goal: WeightGoal, result: EnergyResult, inputs: GoalInputs, onAction: (OnboardingAction) -> Unit) {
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
                    text = stringResource(R.string.onboarding_goal_kcal_short, result.targetKcal.formatKcal()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("goal-kcal-short-${goal.tag()}"),
                )
            }
        }
        if (selected) GoalDetails(goal, result, inputs.pace(goal), onAction)
    }
}

@Composable
private fun GoalDetails(goal: WeightGoal, result: EnergyResult, pace: GoalPace?, onAction: (OnboardingAction) -> Unit) {
    Column(
        modifier = Modifier.padding(start = PeakSpacing.lg, end = PeakSpacing.lg, bottom = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        GoalIllustration(goal)
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                Text(
                    text = stringResource(R.string.onboarding_goal_kcal, result.targetKcal.formatKcal()),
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
                text = stringResource(meaningRes(goal, pace)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("goal-meaning"),
            )
        }
        if (result.raisedToFloor) {
            OnboardingNotice(
                text = stringResource(R.string.onboarding_goal_floor, EnergyConfig.Default.minimumKcal.formatKcal()),
                testTag = "goal-floor-note",
            )
        }
        if (goal != WeightGoal.MAINTAIN) {
            Row(
                modifier = Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            ) {
                GoalPace.entries.forEach { option ->
                    PaceChip(
                        label = stringResource(option.labelRes()),
                        selected = option == pace,
                        onClick = { onAction(OnboardingAction.PickPace(goal, option)) },
                        testTag = "goal-pace-${option.name.lowercase()}",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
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
    }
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
private fun WhySheet(goal: WeightGoal, pace: GoalPace?, result: EnergyResult, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        WhyContent(goal, pace, result, onDismiss)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun WhyContent(goal: WeightGoal, pace: GoalPace?, result: EnergyResult, onDismiss: () -> Unit) {
    val formula = when (result.formula) {
        RestingFormula.MIFFLIN_ST_JEOR -> R.string.onboarding_why_formula_mifflin
        RestingFormula.TEN_HAAF -> R.string.onboarding_why_formula_ten_haaf
        RestingFormula.CUNNINGHAM -> R.string.onboarding_why_formula_cunningham
        RestingFormula.MEASURED -> R.string.onboarding_why_formula_measured
    }
    val delta = result.rows.filterIsInstance<ExplanationRow.Pace>().firstOrNull()?.deltaKcal ?: 0
    val adjust = when {
        goal == WeightGoal.MAINTAIN || pace == null -> stringResource(R.string.onboarding_why_maintain)
        delta < 0 -> stringResource(R.string.onboarding_why_lose, abs(delta))
        else -> stringResource(R.string.onboarding_why_gain, delta)
    }
    val text = listOf(stringResource(formula), adjust, stringResource(R.string.onboarding_why_start)).joinToString(" ")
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

@Composable
private fun WhyRow(index: Int, row: ExplanationRow, isLast: Boolean) {
    val label = when (row) {
        is ExplanationRow.Resting -> stringResource(R.string.onboarding_why_row_rest)
        is ExplanationRow.Activity -> stringResource(
            R.string.onboarding_why_row_activity,
            NumberFormat.getNumberInstance().apply { maximumFractionDigits = FACTOR_DIGITS }.format(row.factor),
            stringResource(row.level.titleRes()),
        )
        is ExplanationRow.Pace -> stringResource(
            R.string.onboarding_why_row_pace,
            if (row.deltaKcal < 0) "−" else "+",
            abs(row.deltaKcal),
            stringResource(row.pace.labelRes()),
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
    ActivityLevel.TRAINING -> R.string.onboarding_about_activity_training
    ActivityLevel.VERY_ACTIVE -> R.string.onboarding_about_activity_very_active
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

// The sheet's content alone: a ModalBottomSheet doesn't draw in previews.
@PreviewLightDark
@PreviewFontScale
@Composable
private fun GoalWhyPreview() = PeakPreview {
    val state = goalState(WeightGoal.LOSE)
    WhyContent(WeightGoal.LOSE, GoalPace.STANDARD, requireNotNull(state.goalResult), onDismiss = {})
}
//endregion
