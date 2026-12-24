package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * A calm note: an info icon in onSurfaceVariant and text in onSurface, never the error colours (AGENTS.md,
 * 2026-12-10). It sits in a neutral box, or without one ([isBoxed]) inside a card or a sheet. [tag] is the text's
 * test ID; [content] goes under the text.
 */
@Composable
fun InfoNote(
    text: String,
    modifier: Modifier = Modifier,
    tag: String = "",
    isBoxed: Boolean = true,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val box = if (isBoxed) {
        Modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(PeakSpacing.md)
    } else {
        Modifier
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .then(box),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.squareOfLine(MaterialTheme.typography.bodyMedium),
        )
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(tag),
            )
            content()
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun InfoNotePreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        InfoNote("Measure in the morning, before food, with the tape snug and not tight.")
        InfoNote("Health Connect may have older data.") { TextButton(onClick = {}) { Text("Allow past data") } }
        InfoNote("Saved in Peak.", isBoxed = false)
    }
}
//endregion
