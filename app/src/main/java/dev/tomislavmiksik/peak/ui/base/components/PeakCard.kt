package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/** The app's tonal card. Clickable when [onClick] is set. */
@Composable
fun PeakCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    contentPadding: Dp = PeakSpacing.lg,
    verticalSpacing: Dp = PeakSpacing.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
}

/** Grey placeholder block for loading skeletons. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}

/** Big numbers with tabular figures so they don't jump while animating. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakCardPreview() = PeakPreview {
    PeakCard(Modifier.padding(PeakSpacing.lg)) {
        CardTitle("Weight")
        Text("94.1 kg", style = MaterialTheme.typography.displaySmall.tabular())
        SkeletonBlock(
            Modifier
                .fillMaxWidth()
                .heightOfText(MaterialTheme.typography.displaySmall),
        )
    }
}
//endregion
