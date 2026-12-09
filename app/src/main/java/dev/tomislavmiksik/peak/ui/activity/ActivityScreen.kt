package dev.tomislavmiksik.peak.ui.activity

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview

/** Not designed yet: a full-screen "Coming soon" empty state. */
@Composable
fun ActivityScreen(
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(R.string.activity_title),
        body = stringResource(R.string.common_coming_soon),
        modifier = modifier,
    )
}

//region Previews
@PreviewLightDark
@Composable
private fun ActivityScreenPreview() = PeakPreview { ActivityScreen() }
//endregion
