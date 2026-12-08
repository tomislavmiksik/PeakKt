package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import dev.tomislavmiksik.peak.ui.theme.errorDark

enum class SnackbarTone { Neutral, Success, Error }

/** Snackbar content with a tone icon. Moves to the shared Snackbar in TOM-109. */
data class ToneSnackbarVisuals(
    override val message: String,
    val tone: SnackbarTone,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration =
        if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long,
) : SnackbarVisuals

@Composable
fun HomeSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    val visuals = data.visuals
    ToneSnackbar(
        message = visuals.message,
        tone = (visuals as? ToneSnackbarVisuals)?.tone ?: SnackbarTone.Neutral,
        actionLabel = visuals.actionLabel,
        onAction = data::performAction,
        modifier = modifier,
    )
}

@Composable
private fun ToneSnackbar(
    message: String,
    tone: SnackbarTone,
    actionLabel: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Snackbar(
        modifier = modifier.padding(
            horizontal = dimensionResource(R.dimen.padding_screen),
            vertical = dimensionResource(R.dimen.spacing_sm),
        ),
        action = actionLabel?.let {
            {
                TextButton(onClick = onAction) {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.inversePrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_sm)),
        ) {
            when (tone) {
                SnackbarTone.Success -> Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.inversePrimary,
                    modifier = Modifier.size(dimensionResource(R.dimen.home_tile_icon)),
                )

                SnackbarTone.Error -> Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    // The light error is unreadable on the inverse surface; the dark one isn't.
                    tint = errorDark,
                    modifier = Modifier.size(dimensionResource(R.dimen.home_tile_icon)),
                )

                SnackbarTone.Neutral -> Unit
            }
            Text(message)
        }
    }
}

//region Previews
@Preview(widthDp = 390)
@Composable
private fun HomeSnackbar_success_preview() {
    PeakTheme {
        ToneSnackbar("Updated just now", SnackbarTone.Success, actionLabel = null, onAction = {})
    }
}

@Preview(widthDp = 390)
@Composable
private fun HomeSnackbar_error_preview() {
    PeakTheme {
        ToneSnackbar(
            message = "Couldn’t sync. Showing data from 2 hr. ago.",
            tone = SnackbarTone.Error,
            actionLabel = "Retry",
            onAction = {},
        )
    }
}
//endregion
