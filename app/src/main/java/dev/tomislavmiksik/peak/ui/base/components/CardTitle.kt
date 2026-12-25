package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/** The title inside a card. */
@Composable
fun CardTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

/** The title over a list of cards or rows. */
@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(top = PeakSpacing.sm)
            .semantics { heading() },
    )
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun TitlesPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) {
        SectionTitle("Weeks")
        PeakCard { CardTitle("Block size") }
    }
}
//endregion
