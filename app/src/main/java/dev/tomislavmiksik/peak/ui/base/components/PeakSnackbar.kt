package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

enum class SnackbarTone { Neutral, Success, Loading, Error }

/**
 * A snackbar message with its [tone]. Pass it to `SnackbarHostState.showSnackbar`; a loading
 * message stays until the screen replaces or dismisses it, one with an action stays longer.
 */
data class ToneSnackbarVisuals(
    override val message: String,
    val tone: SnackbarTone,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = false,
    override val duration: SnackbarDuration = when {
        tone == SnackbarTone.Loading -> SnackbarDuration.Indefinite
        actionLabel != null -> SnackbarDuration.Long
        else -> SnackbarDuration.Short
    },
) : SnackbarVisuals

/** Shows [hostState]'s snackbars as [PeakSnackbar]s; plain `SnackbarVisuals` read as neutral. */
@Composable
fun PeakSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val visuals = data.visuals
        PeakSnackbar(
            message = visuals.message,
            tone = (visuals as? ToneSnackbarVisuals)?.tone ?: SnackbarTone.Neutral,
            actionLabel = visuals.actionLabel,
            onAction = data::performAction,
        )
    }
}

/** A snackbar with a tone icon (or a spinner while loading) and an optional action such as Undo. */
@Composable
fun PeakSnackbar(
    message: String,
    tone: SnackbarTone,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Snackbar(
        modifier = modifier.padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm),
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        action = actionLabel?.let {
            {
                TextButton(onClick = onAction, modifier = Modifier.testTag("snackbar-action")) {
                    Text(text = it, color = MaterialTheme.colorScheme.inversePrimary)
                }
            }
        },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            ToneIcon(tone)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("snackbar-message"),
            )
        }
    }
}

@Composable
private fun ToneIcon(tone: SnackbarTone) {
    val iconModifier = Modifier.size(dimensionResource(R.dimen.snackbar_icon_size))
    when (tone) {
        SnackbarTone.Success -> Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.inversePrimary,
            modifier = iconModifier.testTag("snackbar-icon-success"),
        )

        SnackbarTone.Loading -> CircularProgressIndicator(
            color = MaterialTheme.colorScheme.inversePrimary,
            strokeWidth = dimensionResource(R.dimen.border_width_md),
            modifier = iconModifier.testTag("snackbar-icon-loading"),
        )

        SnackbarTone.Error -> Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = PeakTheme.extendedColors.inverseError,
            modifier = iconModifier.testTag("snackbar-icon-error"),
        )

        SnackbarTone.Neutral -> Unit
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakSnackbarNeutralPreview() = PeakPreview {
    PeakSnackbar(message = "Weight saved", tone = SnackbarTone.Neutral)
}

@PreviewLightDark
@Composable
private fun PeakSnackbarNeutralUndoPreview() = PeakPreview {
    PeakSnackbar(message = "Meal deleted", tone = SnackbarTone.Neutral, actionLabel = "Undo")
}

@PreviewLightDark
@Composable
private fun PeakSnackbarSuccessPreview() = PeakPreview {
    PeakSnackbar(message = "Updated just now", tone = SnackbarTone.Success)
}

@PreviewLightDark
@Composable
private fun PeakSnackbarLoadingPreview() = PeakPreview {
    PeakSnackbar(message = "Syncing with Health Connect…", tone = SnackbarTone.Loading)
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakSnackbarErrorRetryPreview() = PeakPreview {
    PeakSnackbar(
        message = "Couldn’t sync. Showing data from 2 hr. ago.",
        tone = SnackbarTone.Error,
        actionLabel = "Retry",
    )
}
//endregion
