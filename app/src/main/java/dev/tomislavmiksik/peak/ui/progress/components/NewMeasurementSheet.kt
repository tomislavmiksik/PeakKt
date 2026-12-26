package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.base.clearFocusOnTap
import dev.tomislavmiksik.peak.ui.base.keepSheetOpenOnScroll
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.DayPicker
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.progress.MeasurementDraft
import dev.tomislavmiksik.peak.ui.progress.MeasurementField
import dev.tomislavmiksik.peak.ui.progress.ProgressAction
import dev.tomislavmiksik.peak.ui.progress.lengthText
import dev.tomislavmiksik.peak.ui.progress.percentText
import dev.tomislavmiksik.peak.ui.progress.photos.SheetPhotos
import dev.tomislavmiksik.peak.ui.progress.weightText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate

/** The New measurement sheet over Progress (TOM-104). Back or a tap outside cancels. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewMeasurementSheet(
    draft: MeasurementDraft,
    today: LocalDate,
    loggedDays: Set<LocalDate>,
    healthConnect: Boolean,
    onAction: (ProgressAction) -> Unit,
    /** The side whose photo is being copied. */
    draftingAngle: PhotoAngle? = null,
    onAddPhoto: (PhotoAngle, fromCamera: Boolean) -> Unit = { _, _ -> },
) {
    ModalBottomSheet(
        onDismissRequest = { if (!draft.isSaving) onAction(ProgressAction.SheetCancel) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        NewMeasurementContent(
            draft = draft,
            today = today,
            healthConnect = healthConnect,
            onAction = onAction,
            loggedDays = loggedDays,
            requestFocus = true,
            draftingAngle = draftingAngle,
            onAddPhoto = onAddPhoto,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NewMeasurementContent(
    draft: MeasurementDraft,
    today: LocalDate,
    healthConnect: Boolean,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
    loggedDays: Set<LocalDate> = emptySet(),
    requestFocus: Boolean = false,
    draftingAngle: PhotoAngle? = null,
    onAddPhoto: (PhotoAngle, fromCamera: Boolean) -> Unit = { _, _ -> },
) {
    val focus = remember { FocusRequester() }
    // Once per sheet: one that comes back after Android ended Peak shows what it had, not the keyboard over it.
    var isFocusPending by rememberSaveable { mutableStateOf(requestFocus) }
    LaunchedEffect(Unit) {
        if (isFocusPending) focus.requestFocus()
        isFocusPending = false
    }
    val errors = draft.errors
    Column(
        modifier = modifier
            // A sheet is its own window: Maestro needs the test tags as resource ids here too.
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            // Tapping outside a field clears its focus (change 0024); the root's doesn't reach a sheet.
            .clearFocusOnTap()
            // Around the scrolling part, so nothing of it is behind the keyboard.
            .imePadding()
            .keepSheetOpenOnScroll()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = PeakSpacing.xl)
            .padding(bottom = PeakSpacing.lg)
            .testTag("measurement-sheet"),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
    ) {
        TitleAndDay(draft, today, loggedDays, onAction)
        WeightStepper(
            draft = draft,
            isError = MeasurementField.Weight in errors,
            onAction = onAction,
            modifier = if (draft.focus == MeasurementField.Weight) Modifier.focusRequester(focus) else Modifier,
        )
        MeasurementInput(
            field = MeasurementField.BodyFat,
            draft = draft,
            label = stringResource(R.string.measurement_body_fat),
            suffix = stringResource(R.string.unit_percent_sign),
            hint = draft.lastBodyFatPercent?.let { stringResource(R.string.measurement_last, percentText(it)) }
                ?: stringResource(R.string.measurement_optional),
            error = stringResource(R.string.measurement_error_body_fat).takeIf { MeasurementField.BodyFat in errors },
            tag = "measurement-body-fat",
            onAction = onAction,
        )
        Text(stringResource(R.string.measurement_lengths), style = MaterialTheme.typography.titleSmall)
        val inCm = draft.units.length == LengthUnit.CM
        val lengthSuffix = stringResource(if (inCm) R.string.unit_cm else R.string.unit_in)
        val lengthError = stringResource(
            if (inCm) R.string.measurement_error_length_cm else R.string.measurement_error_length_in,
        )
        LENGTH_FIELDS.forEach { (field, label, tag) ->
            MeasurementInput(
                field = field,
                draft = draft,
                label = stringResource(label),
                suffix = lengthSuffix,
                hint = draft.lastLengthsCm[field.type]?.let {
                    stringResource(R.string.measurement_last, lengthText(it, draft.units.length))
                },
                error = lengthError.takeIf { field in errors },
                tag = tag,
                onAction = onAction,
                modifier = if (draft.focus == field) Modifier.focusRequester(focus) else Modifier,
            )
        }
        SheetPhotos(
            photos = draft.photos,
            day = draft.date ?: today,
            draftingAngle = draftingAngle,
            enabled = !draft.isSaving,
            problem = draft.photoProblem,
            onAdd = onAddPhoto,
            onRemove = { onAction(ProgressAction.SheetPhotoRemove(it)) },
        )
        InfoNote(
            stringResource(
                if (healthConnect) R.string.measurement_note_health_connect else R.string.measurement_note_peak,
            ),
            tag = "measurement-hc-note",
            isBoxed = false,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { onAction(ProgressAction.SheetCancel) },
                enabled = !draft.isSaving,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("measurement-cancel"),
            ) { Text(stringResource(R.string.measurement_cancel)) }
            Button(
                onClick = { onAction(ProgressAction.SheetSave) },
                enabled = draft.canSave && draftingAngle == null,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("measurement-save"),
            ) {
                if (draft.isSaving) {
                    CircularProgressIndicator(
                        strokeWidth = dimensionResource(R.dimen.border_width_md),
                        modifier = Modifier.testTag("measurement-saving"),
                    )
                } else {
                    Text(stringResource(R.string.measurement_save))
                }
            }
        }
    }
}

/** The day goes under the title when both don't fit on a line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitleAndDay(
    draft: MeasurementDraft,
    today: LocalDate,
    loggedDays: Set<LocalDate>,
    onAction: (ProgressAction) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.measurement_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        DayPicker(
            day = draft.date ?: today,
            today = today,
            onSelect = { onAction(ProgressAction.SheetDay(it)) },
            tag = "measurement-date",
            loggedDays = loggedDays,
            enabled = !draft.isSaving,
        )
    }
}

/** Weight: − and + around a number field; the first tap on an empty field fills in the last weigh-in. */
@Composable
private fun WeightStepper(
    draft: MeasurementDraft,
    isError: Boolean,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unit = draft.units.weight
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        FilledTonalIconButton(
            onClick = { onAction(ProgressAction.WeightAdjust(-1)) },
            enabled = !draft.isSaving,
            modifier = Modifier.testTag("measurement-weight-minus"),
        ) { Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.measurement_minus)) }
        MeasurementInput(
            field = MeasurementField.Weight,
            draft = draft,
            label = stringResource(R.string.measurement_weight),
            suffix = stringResource(if (unit == WeightUnit.KG) R.string.unit_kg else R.string.unit_lb),
            hint = draft.lastWeightKg?.let { stringResource(R.string.measurement_last, weightText(it, unit)) },
            error = stringResource(
                if (unit == WeightUnit.KG) {
                    R.string.measurement_error_weight_kg
                } else {
                    R.string.measurement_error_weight_lb
                },
            ).takeIf { isError },
            tag = "measurement-weight",
            onAction = onAction,
            modifier = modifier.weight(1f),
        )
        FilledTonalIconButton(
            onClick = { onAction(ProgressAction.WeightAdjust(+1)) },
            enabled = !draft.isSaving,
            modifier = Modifier.testTag("measurement-weight-plus"),
        ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.measurement_plus)) }
    }
}

/** A decimal field; [error] replaces [hint] under it, as `<tag>-error`, in the error colour. */
@Composable
private fun MeasurementInput(
    field: MeasurementField,
    draft: MeasurementDraft,
    label: String,
    suffix: String,
    hint: String?,
    error: String?,
    tag: String,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = draft.text(field),
        onValueChange = { onAction(ProgressAction.SheetText(field, it)) },
        label = { Text(label) },
        suffix = { Text(suffix) },
        isError = error != null,
        enabled = !draft.isSaving,
        supportingText = when {
            error != null -> {
                { Text(error, modifier = Modifier.testTag("$tag-error")) }
            }

            hint != null -> {
                { Text(hint, modifier = Modifier.testTag("$tag-hint")) }
            }

            else -> null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag),
    )
}

private val LENGTH_FIELDS = listOf(
    Triple(MeasurementField.Waist, R.string.progress_waist, "measurement-waist"),
    Triple(MeasurementField.Chest, R.string.progress_chest, "measurement-chest"),
    Triple(MeasurementField.Arm, R.string.measurement_arm, "measurement-arm"),
    Triple(MeasurementField.Thigh, R.string.measurement_thigh, "measurement-thigh"),
)

//region Previews
private val previewDraft = MeasurementDraft(
    units = Units(),
    texts = mapOf(MeasurementField.Weight to "94.2"),
    lastWeightKg = 94.6,
    lastBodyFatPercent = 21.8,
    lastLengthsCm = mapOf(MeasurementType.WAIST to 98.5, MeasurementType.CHEST to 108.0),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun NewMeasurementPreview() = PeakPreview {
    NewMeasurementContent(previewDraft, previewToday, healthConnect = true, onAction = {})
}

@PreviewLightDark
@Composable
private fun NewMeasurementPoundsInchesPreview() = PeakPreview {
    NewMeasurementContent(
        previewDraft.copy(units = Units(weight = WeightUnit.LBS, length = LengthUnit.IN), texts = emptyMap()),
        today = previewToday,
        healthConnect = false,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun NewMeasurementInvalidPreview() = PeakPreview {
    NewMeasurementContent(
        previewDraft.copy(texts = mapOf(MeasurementField.Weight to "12", MeasurementField.BodyFat to "80")),
        today = previewToday,
        healthConnect = true,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun NewMeasurementEarlierDayPreview() = PeakPreview {
    NewMeasurementContent(
        previewDraft.copy(date = LocalDate.of(2026, 12, 10)),
        today = previewToday,
        healthConnect = true,
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun NewMeasurementSavingPreview() = PeakPreview {
    NewMeasurementContent(previewDraft.copy(isSaving = true), previewToday, healthConnect = true, onAction = {})
}
//endregion
