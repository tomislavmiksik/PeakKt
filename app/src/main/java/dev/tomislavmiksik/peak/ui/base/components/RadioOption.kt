package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * One choice of a dialog's list, with an optional second line under [text]. The list around it needs
 * `selectableGroup()`. [tag] is the row's test ID, [supportingTag] the second line's.
 */
@Composable
fun RadioOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    supportingText: String? = null,
    supportingTag: String = "",
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = PeakSpacing.sm)
            .testTag(tag),
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            supportingText?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag(supportingTag),
                )
            }
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun RadioOptionPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) {
        RadioOption("System default", selected = true, onClick = {}, tag = "preview", supportingText = "Hrvatski")
        RadioOption("English", selected = false, onClick = {}, tag = "preview")
    }
}
//endregion
