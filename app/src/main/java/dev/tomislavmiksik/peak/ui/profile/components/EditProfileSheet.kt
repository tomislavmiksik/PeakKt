package dev.tomislavmiksik.peak.ui.profile.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.base.clearFocusOnTap
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.ui.base.FormSheet
import dev.tomislavmiksik.peak.ui.base.components.FromHealthConnect
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.SexTabs
import dev.tomislavmiksik.peak.ui.base.keepSheetOpenOnScroll
import dev.tomislavmiksik.peak.ui.profile.HeightError
import dev.tomislavmiksik.peak.ui.profile.ProfileAction
import dev.tomislavmiksik.peak.ui.profile.ProfileEditor
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/** The Edit profile sheet over Profile (TOM-114, TOM-133). */
@Composable
fun EditProfileSheet(editor: ProfileEditor.Profile, onAction: (ProfileAction) -> Unit) {
    FormSheet(isChanged = editor.isChanged, onClose = { onAction(ProfileAction.Edit.Cancel) }) { requestClose ->
        EditProfileContent(editor, onAction, onCancel = requestClose)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EditProfileContent(
    editor: ProfileEditor.Profile,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
    onCancel: () -> Unit = {},
) {
    Column(
        modifier = modifier
            // A sheet is its own window: Maestro needs the test tags as resource ids here too.
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            // Tapping outside a field clears its focus (change 0024); the root's doesn't reach a sheet.
            .clearFocusOnTap()
            .keepSheetOpenOnScroll()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = PeakSpacing.xl)
            .padding(bottom = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
            Text(
                text = stringResource(R.string.edit_profile_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("edit-profile-title"),
            )
            Text(
                text = stringResource(R.string.edit_profile_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedTextField(
            value = editor.name,
            onValueChange = { onAction(ProfileAction.Edit.NameChanged(it)) },
            label = { Text(stringResource(R.string.edit_profile_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit-profile-name"),
        )
        HeightFields(editor, onAction)
        NumberField(
            value = editor.birthYear,
            label = stringResource(R.string.edit_profile_birth_year),
            error = stringResource(R.string.edit_profile_error_birth_year).takeIf { editor.birthYearError },
            tag = "edit-profile-birth-year",
            onChange = { onAction(ProfileAction.Edit.BirthYearChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            Text(stringResource(R.string.edit_profile_sex), style = MaterialTheme.typography.bodyMedium)
            SexTabs(
                selected = editor.sex,
                onSelect = { onAction(ProfileAction.Edit.SexChanged(it)) },
                testTagPrefix = "edit-profile-sex",
            )
        }
        InfoNote(stringResource(R.string.edit_profile_note), isBoxed = false)
        SheetButtons(
            onCancel = onCancel,
            onSave = { onAction(ProfileAction.Edit.Save) },
            saveEnabled = editor.canSave,
            tagPrefix = "edit-profile",
        )
    }
}

@Composable
private fun HeightFields(editor: ProfileEditor.Profile, onAction: (ProfileAction) -> Unit) {
    val error = when (editor.heightError) {
        HeightError.CmRange -> stringResource(R.string.edit_profile_error_height_cm)
        HeightError.FeetInchesRange -> stringResource(R.string.edit_profile_error_height_ft)
        HeightError.Inches -> stringResource(R.string.edit_profile_error_inches)
        null -> null
    }
    when (editor.lengthUnit) {
        LengthUnit.CM -> NumberField(
            value = editor.heightCm,
            label = stringResource(R.string.edit_profile_height),
            suffix = stringResource(R.string.edit_profile_unit_cm),
            error = error,
            tag = "edit-profile-height",
            isFromHealthConnect = editor.isHeightFromHealthConnect,
            onChange = { onAction(ProfileAction.Edit.HeightCmChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
        )

        LengthUnit.IN -> Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                NumberField(
                    value = editor.feet,
                    label = stringResource(R.string.edit_profile_feet),
                    suffix = stringResource(R.string.edit_profile_unit_ft),
                    isError = error != null && editor.heightError != HeightError.Inches,
                    tag = "edit-profile-height-feet",
                    onChange = { onAction(ProfileAction.Edit.FeetChanged(it)) },
                )
                NumberField(
                    value = editor.inches,
                    label = stringResource(R.string.edit_profile_inches),
                    suffix = stringResource(R.string.edit_profile_inches),
                    isError = editor.heightError == HeightError.Inches,
                    tag = "edit-profile-height-inches",
                    onChange = { onAction(ProfileAction.Edit.InchesChanged(it)) },
                )
            }
            error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(horizontal = PeakSpacing.lg)
                        .testTag("edit-profile-height-error"),
                )
            }
            if (editor.isHeightFromHealthConnect) {
                FromHealthConnect("edit-profile-height-from-hc", Modifier.padding(horizontal = PeakSpacing.lg))
            }
        }
    }
}

/** A number field. Under it, its [error] as `<tag>-error`, or "From Health Connect" as `<tag>-from-hc`. */
@Composable
private fun RowScope.NumberField(
    value: String,
    label: String,
    tag: String,
    onChange: (String) -> Unit,
    suffix: String? = null,
    isError: Boolean = false,
) = NumberField(value, label, tag, onChange, Modifier.weight(1f), suffix, error = null, isError = isError)

@Composable
private fun NumberField(
    value: String,
    label: String,
    tag: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    error: String? = null,
    isError: Boolean = error != null,
    isFromHealthConnect: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = suffix?.let { { Text(it) } },
        isError = isError,
        supportingText = when {
            error != null -> {
                { Text(error, modifier = Modifier.testTag("$tag-error")) }
            }
            isFromHealthConnect -> {
                { FromHealthConnect(tag = "$tag-from-hc") }
            }
            else -> null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier.testTag(tag),
    )
}

/** Cancel and Save, side by side; Save is `<tagPrefix>-save`. */
@Composable
internal fun SheetButtons(onCancel: () -> Unit, onSave: () -> Unit, saveEnabled: Boolean, tagPrefix: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = PeakSpacing.touchTarget)
                .testTag("$tagPrefix-cancel"),
        ) { Text(stringResource(R.string.edit_profile_cancel)) }
        Button(
            onClick = onSave,
            enabled = saveEnabled,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = PeakSpacing.touchTarget)
                .testTag("$tagPrefix-save"),
        ) { Text(stringResource(R.string.edit_profile_save)) }
    }
}

//region Previews
private val previewEditor = ProfileEditor.Profile(
    name = "Tomislav",
    heightCm = "186",
    feet = "6",
    inches = "1",
    birthYear = "2000",
    sex = Gender.MALE,
    lengthUnit = LengthUnit.CM,
    birthYears = 1926..2013,
)
private val healthConnectEditor = previewEditor.copy(original = previewEditor, healthConnectCm = 186.0)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun EditProfileCmPreview() = PeakPreview { EditProfileContent(previewEditor, onAction = {}) }

@PreviewLightDark
@Composable
private fun EditProfileFeetInchesPreview() =
    PeakPreview { EditProfileContent(previewEditor.copy(lengthUnit = LengthUnit.IN), onAction = {}) }

/** Filled in by Health Connect (TOM-140). */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun EditProfileFromHealthConnectPreview() =
    PeakPreview { EditProfileContent(healthConnectEditor, onAction = {}) }

@PreviewLightDark
@Composable
private fun EditProfileFeetInchesFromHealthConnectPreview() =
    PeakPreview { EditProfileContent(healthConnectEditor.copy(lengthUnit = LengthUnit.IN), onAction = {}) }

@PreviewLightDark
@Composable
private fun EditProfileEmptyPreview() = PeakPreview {
    EditProfileContent(
        previewEditor.copy(name = "", heightCm = "", birthYear = "", sex = null),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun EditProfileInvalidPreview() = PeakPreview {
    EditProfileContent(previewEditor.copy(heightCm = "30", birthYear = "1900"), onAction = {})
}

@PreviewLightDark
@Composable
private fun EditProfileInchesInvalidPreview() = PeakPreview {
    EditProfileContent(previewEditor.copy(lengthUnit = LengthUnit.IN, inches = "12"), onAction = {})
}
//endregion
