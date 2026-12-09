package dev.tomislavmiksik.peak.ui.placeholder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

@Composable
fun PlaceholderScreen(
    kind: PlaceholderKind,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(PeakSpacing.sm)
                .testTag("placeholder-back"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.common_back),
            )
        }
        EmptyState(
            title = stringResource(kind.title),
            body = stringResource(R.string.placeholder_body),
            modifier = Modifier.weight(1f),
        )
    }
}

//region Previews
@PreviewLightDark
@Composable
private fun PlaceholderScreenPreview() = PeakPreview {
    PlaceholderScreen(kind = PlaceholderKind.Steps, onBack = {})
}
//endregion
