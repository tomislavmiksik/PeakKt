package dev.tomislavmiksik.peak.ui.progress.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.tabular
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * Back, a title and a line under it, for the two history screens (TOM-113) and the detail screens (TOM-155).
 * [tag] starts the test IDs.
 */
@Composable
internal fun HistoryHeader(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "history",
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = PeakSpacing.sm, end = PeakSpacing.lg, top = PeakSpacing.sm),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("$tag-back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("$tag-title"),
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("$tag-subtitle"),
                )
            }
        }
    }
}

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
@PreviewFontScale
@Composable
private fun HistoryHeaderPreview() = PeakPreview { HistoryHeader("Waist", "At the navel, relaxed", onBack = {}) }

@PreviewLightDark
@Composable
private fun HistoryHeadlinePreview() = PeakPreview {
    HistoryHeadline("94.1 kg", "−3.2 kg since Oct 6", valueTag = "value", changeTag = "change")
}
//endregion
