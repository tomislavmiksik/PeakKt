package dev.tomislavmiksik.peak.ui.licenses

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.base.openWebPage
import kotlinx.coroutines.launch

/** Opens a page in the browser, or says in [snackbarHostState] that the phone has none. */
@Composable
internal fun rememberWebLink(snackbarHostState: SnackbarHostState): (String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val noBrowser = stringResource(R.string.licenses_no_browser)
    return { url ->
        if (!context.openWebPage(url)) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(ToneSnackbarVisuals(noBrowser, SnackbarTone.Neutral))
            }
        }
    }
}
