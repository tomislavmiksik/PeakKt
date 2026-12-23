package dev.tomislavmiksik.peak.ui.calculator

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import kotlinx.coroutines.launch

/**
 * Shows "New blocks apply from today" with Undo in [hostState] when the calculator returns to this
 * screen with saved blocks (TOM-125). Only the screen in view takes the notice.
 */
@Composable
fun CalculatorSavedSnackbar(
    hostState: SnackbarHostState,
    viewModel: CalculatorSavedViewModel = hiltViewModel(),
) {
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    suspend fun show(message: Int, tone: SnackbarTone, action: Int? = null): SnackbarResult {
        hostState.currentSnackbarData?.dismiss()
        return hostState.showSnackbar(
            ToneSnackbarVisuals(resources.getString(message), tone, actionLabel = action?.let(resources::getString)),
        )
    }

    LaunchedEffect(pending) {
        val saved = pending ?: return@LaunchedEffect
        viewModel.consume(saved)
        // In the screen's scope: taking the notice restarts this effect.
        scope.launch {
            val undo = saved.undo
            val result = show(
                message = if (saved.inGrams) R.string.calculator_saved_macros else R.string.calculator_saved,
                tone = SnackbarTone.Success,
                action = R.string.calculator_undo.takeIf { undo != null },
            )
            if (result == SnackbarResult.ActionPerformed && undo != null) {
                viewModel.undo(undo) {
                    scope.launch { show(R.string.regimen_snackbar_failed, SnackbarTone.Error) }
                }
            }
        }
    }
}
