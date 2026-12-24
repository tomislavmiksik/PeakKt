package dev.tomislavmiksik.peak.ui.language

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.language.AppLanguage
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.RadioOption

/**
 * The Language dialog from Profile's Language row (canvas page "Profile", TOM-138): System
 * default with the language it resolves to underneath, English and Hrvatski. Nothing changes
 * until OK; [onConfirm] gets the picked language.
 */
@Composable
fun LanguageDialog(
    current: AppLanguage,
    systemLanguage: AppLanguage,
    onConfirm: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    var choice by rememberSaveable { mutableStateOf(current) }
    LanguageDialogContent(
        choice = choice,
        systemLanguage = systemLanguage,
        onChoiceChange = { choice = it },
        onConfirm = { onConfirm(choice) },
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LanguageDialogContent(
    choice: AppLanguage,
    systemLanguage: AppLanguage,
    onChoiceChange: (AppLanguage) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // A dialog is its own window: Maestro sees its test tags only with this set here too.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(stringResource(R.string.language_title), modifier = Modifier.testTag("language-title"))
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                AppLanguage.entries.forEach { language ->
                    RadioOption(
                        text = languageName(language),
                        selected = language == choice,
                        onClick = { onChoiceChange(language) },
                        tag = "language-option-${language.testId}",
                        supportingText = if (language == AppLanguage.System) languageName(systemLanguage) else null,
                        supportingTag = "language-system-resolved",
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("language-ok")) {
                Text(stringResource(R.string.language_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("language-cancel")) {
                Text(stringResource(R.string.language_cancel))
            }
        },
    )
}

/** A language's name as the dialog and Profile's Language row show it. */
@Composable
fun languageName(language: AppLanguage): String = stringResource(
    when (language) {
        AppLanguage.System -> R.string.language_system
        AppLanguage.English -> R.string.language_english
        AppLanguage.Croatian -> R.string.language_croatian
    },
)

private val AppLanguage.testId: String
    get() = tag ?: "system"

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun LanguageDialogSystemPreview() {
    PeakPreview {
        LanguageDialogContent(AppLanguage.System, AppLanguage.English, {}, {}, {})
    }
}

@PreviewLightDark
@Composable
private fun LanguageDialogCroatianPreview() {
    PeakPreview {
        LanguageDialogContent(AppLanguage.Croatian, AppLanguage.English, {}, {}, {})
    }
}

@PreviewLightDark
@Composable
private fun LanguageDialogEnglishPreview() {
    PeakPreview {
        LanguageDialogContent(AppLanguage.English, AppLanguage.English, {}, {}, {})
    }
}

/** A phone in Croatian: System default resolves to Hrvatski, and the dialog is in Croatian. */
@Preview(locale = "hr", name = "In Croatian")
@PreviewFontScale
@Composable
private fun LanguageDialogInCroatianPreview() {
    PeakPreview {
        LanguageDialogContent(AppLanguage.System, AppLanguage.Croatian, {}, {}, {})
    }
}
//endregion
