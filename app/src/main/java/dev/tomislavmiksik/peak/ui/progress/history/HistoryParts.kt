package dev.tomislavmiksik.peak.ui.progress.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/** The card's number and, under it, how far it moved in the range: "−3.2 kg since Oct 6". */
@Composable
internal fun HistoryHeadline(value: String, change: String?, valueTag: String, changeTag: String) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.tabular(),
            modifier = Modifier.testTag(valueTag),
        )
        change?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(changeTag),
            )
        }
    }
}

//region Previews
@PreviewLightDark
@Composable
private fun HistoryHeadlinePreview() = PeakPreview {
    HistoryHeadline("94.1 kg", "−3.2 kg since Oct 6", valueTag = "value", changeTag = "change")
}
//endregion
