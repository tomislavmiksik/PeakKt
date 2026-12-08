package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** Tonal card: `surfaceContainerLowest` on the screen background, no shadow. */
@Composable
fun PeakBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(PeakSpacing.lg),
    ) {
        content()
    }
}

//region Previews
@Preview(showBackground = true)
@Composable
private fun PeakBox_preview() {
    PeakTheme {
        PeakBox {
            Text(text = "Content inside PeakBox")
        }
    }
}
//endregion
