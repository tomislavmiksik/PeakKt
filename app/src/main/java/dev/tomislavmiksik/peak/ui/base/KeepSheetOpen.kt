package dev.tomislavmiksik.peak.ui.base

import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Velocity
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.ConfirmDialog
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview

/**
 * A bottom sheet with a form (TOM-173). While it [isChanged], Back, a tap outside, the handle and Cancel
 * ask whether to discard; otherwise they close it. Nothing closes it while it [isBusy] saving. Cancel calls
 * [content]'s `requestClose`. The content's scrolling part takes [keepSheetOpenOnScroll].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSheet(
    isChanged: Boolean,
    onClose: () -> Unit,
    isBusy: Boolean = false,
    content: @Composable (requestClose: () -> Unit) -> Unit,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    // One saved when Android ended Peak doesn't come up later, over another sheet.
    LaunchedEffect(isChanged) { if (!isChanged) isAsking = false }
    val mayClose by rememberUpdatedState {
        if (isChanged && !isBusy) isAsking = true
        !isChanged && !isBusy
    }
    val requestClose = { if (mayClose()) onClose() }
    ModalBottomSheet(
        onDismissRequest = requestClose,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            // A refused drag settles back fully open, and a refused tap outside doesn't move the sheet.
            confirmValueChange = remember { { it != SheetValue.Hidden || mayClose() } },
        ),
        sheetGesturesEnabled = !isBusy,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        // The sheet's own back gesture would leave it shrunk when it stays open.
        BackHandler(enabled = isChanged || isBusy, onBack = requestClose)
        content(requestClose)
    }
    if (isAsking && isChanged) {
        DiscardDialog(
            onDiscard = {
                isAsking = false
                onClose()
            },
            onKeepEditing = { isAsking = false },
        )
    }
}

/** Neutral, not error red: discarding is a choice. */
@Composable
private fun DiscardDialog(onDiscard: () -> Unit, onKeepEditing: () -> Unit) = ConfirmDialog(
    title = stringResource(R.string.common_discard_title),
    body = stringResource(R.string.common_discard_body),
    confirm = stringResource(R.string.common_discard),
    dismiss = stringResource(R.string.common_keep_editing),
    onConfirm = onDiscard,
    onDismiss = onKeepEditing,
    tag = "discard",
)

/**
 * Keeps a bottom sheet with a form open while its content is scrolled (TOM-166). What is left of a scroll at the
 * content's top would otherwise drag the sheet down, and a quick one closes it with everything typed in it. Goes before
 * the content's `verticalScroll`, in a [FormSheet].
 */
fun Modifier.keepSheetOpenOnScroll(): Modifier = nestedScroll(KeepSheetOpen)

/** Takes what the content didn't scroll, so the sheet gets none of it. */
private object KeepSheetOpen : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun DiscardDialogPreview() = PeakPreview { DiscardDialog(onDiscard = {}, onKeepEditing = {}) }
//endregion
