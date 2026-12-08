package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** Wraps a preview in [PeakTheme] on the screen background, so light and dark previews read right. */
@Composable
internal fun PeakPreview(content: @Composable () -> Unit) {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background, content = content)
    }
}
