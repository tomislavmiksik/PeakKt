package dev.tomislavmiksik.peak.ui.profile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.keepSheetOpenOnScroll
import dev.tomislavmiksik.peak.ui.profile.GoalKind
import dev.tomislavmiksik.peak.ui.profile.GoalSpec
import dev.tomislavmiksik.peak.ui.profile.ProfileAction
import dev.tomislavmiksik.peak.ui.profile.ProfileEditor
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.text.NumberFormat

/** The Edit goal sheet: one stepper for steps, cardio minutes or goal weight (TOM-114). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGoalSheet(editor: ProfileEditor.Goal, onAction: (ProfileAction) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = { onAction(ProfileAction.Edit.Cancel) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        EditGoalContent(editor, onAction)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EditGoalContent(editor: ProfileEditor.Goal, onAction: (ProfileAction) -> Unit, modifier: Modifier = Modifier) {
    val (title, intro, unit) = when (editor.kind) {
        GoalKind.Steps -> Triple(
            R.string.edit_goal_steps_title,
            R.string.edit_goal_steps_intro,
            R.string.edit_goal_unit_steps,
        )

        GoalKind.Cardio -> Triple(
            R.string.edit_goal_cardio_title,
            R.string.edit_goal_cardio_intro,
            R.string.edit_goal_unit_minutes,
        )

        GoalKind.GoalWeight -> Triple(
            R.string.edit_goal_weight_title,
            R.string.edit_goal_weight_intro,
            if (editor.weightUnit == WeightUnit.KG) R.string.edit_goal_unit_kg else R.string.edit_goal_unit_lb,
        )
    }
    val unitText = stringResource(unit)
    Column(
        modifier = modifier
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .keepSheetOpenOnScroll()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = PeakSpacing.xl)
            .padding(bottom = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("edit-goal-title"),
            )
            Text(
                text = stringResource(intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
            modifier = Modifier.fillMaxWidth(),
        ) {
            FilledTonalIconButton(
                onClick = { onAction(ProfileAction.Edit.GoalAdjust(-1)) },
                enabled = editor.canDecrease,
                modifier = Modifier.testTag("edit-goal-minus"),
            ) { Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.edit_goal_minus)) }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(
                    text = formatGoal(editor.value, editor.spec),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.testTag("edit-goal-value"),
                )
                Text(
                    text = unitText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("edit-goal-unit"),
                )
            }
            FilledTonalIconButton(
                onClick = { onAction(ProfileAction.Edit.GoalAdjust(+1)) },
                enabled = editor.canIncrease,
                modifier = Modifier.testTag("edit-goal-plus"),
            ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.edit_goal_plus)) }
        }
        if (editor.kind == GoalKind.Steps) {
            val integer = NumberFormat.getIntegerInstance()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                GoalSpec.STEP_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = editor.value == preset.toDouble(),
                        onClick = { onAction(ProfileAction.Edit.GoalPreset(preset)) },
                        label = { Text(integer.format(preset)) },
                        modifier = Modifier.testTag("edit-goal-preset-$preset"),
                    )
                }
            }
            editor.stepAverage?.let {
                Text(
                    text = stringResource(R.string.edit_goal_average, integer.format(it)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("edit-goal-average"),
                )
            }
        }
        SheetButtons(
            onCancel = { onAction(ProfileAction.Edit.Cancel) },
            onSave = { onAction(ProfileAction.Edit.Save) },
            saveEnabled = true,
            tagPrefix = "edit-goal",
        )
    }
}

/** Whole numbers with grouping ("10,000"); goal weight in kg keeps its half ("70.5"). */
private fun formatGoal(value: Double, spec: GoalSpec): String =
    NumberFormat.getNumberInstance().apply {
        maximumFractionDigits = if (spec.step < 1.0) 1 else 0
    }.format(value)

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun EditGoalStepsPreview() = PeakPreview {
    EditGoalContent(
        ProfileEditor.Goal(GoalKind.Steps, 10_000.0, 10_000.0, WeightUnit.KG, stepAverage = 9_420),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun EditGoalCardioPreview() = PeakPreview {
    EditGoalContent(ProfileEditor.Goal(GoalKind.Cardio, 120.0, 120.0, WeightUnit.KG), onAction = {})
}

@PreviewLightDark
@Composable
private fun EditGoalWeightKgPreview() = PeakPreview {
    EditGoalContent(ProfileEditor.Goal(GoalKind.GoalWeight, 90.5, 90.5, WeightUnit.KG), onAction = {})
}

@PreviewLightDark
@Composable
private fun EditGoalWeightLbPreview() = PeakPreview {
    EditGoalContent(ProfileEditor.Goal(GoalKind.GoalWeight, 154.0, 154.0, WeightUnit.LBS), onAction = {})
}
//endregion
