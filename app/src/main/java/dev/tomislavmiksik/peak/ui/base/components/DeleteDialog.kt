package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R

/** Asks before something is deleted: a [ConfirmDialog] with Delete and Cancel. */
@Composable
fun DeleteDialog(title: String, body: String, onConfirm: () -> Unit, onDismiss: () -> Unit, tag: String) =
    ConfirmDialog(
        title = title,
        body = body,
        confirm = stringResource(R.string.common_delete),
        dismiss = stringResource(R.string.common_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        tag = tag,
    )

/** Asks before something is lost. Test IDs are `<tag>-title`, `-body`, `-confirm` and `-cancel`. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    tag: String,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // A dialog is its own window: Maestro needs the test tags as resource ids here too.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(title, modifier = Modifier.testTag("$tag-title")) },
        text = { Text(body, modifier = Modifier.testTag("$tag-body")) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("$tag-confirm")) {
                Text(confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("$tag-cancel")) {
                Text(dismiss)
            }
        },
    )
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun DeleteDialogPreview() = PeakPreview {
    DeleteDialog(
        title = "Delete this photo?",
        body = "It’s removed from Peak. This can’t be undone.",
        onConfirm = {},
        onDismiss = {},
        tag = "preview",
    )
}
//endregion
