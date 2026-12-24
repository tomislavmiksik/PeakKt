package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.SwapHoriz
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
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * The top of a screen opened from another one: Back, the title with an optional line under it, and an optional
 * [action] at the end. Test IDs are `<tag>-back`, `<tag>-title` and `<tag>-subtitle`.
 */
@Composable
fun BackHeader(
    title: String,
    onBack: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: @Composable () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = PeakSpacing.sm, end = PeakSpacing.sm, top = PeakSpacing.sm),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("$tag-back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
        }
        Column(Modifier.weight(1f)) {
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
        action()
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun BackHeaderPreview() = PeakPreview {
    Column {
        BackHeader("Add food", onBack = {}, tag = "preview")
        BackHeader("Waist", onBack = {}, tag = "preview", subtitle = "At the navel, relaxed")
        BackHeader("Compare", onBack = {}, tag = "preview") {
            IconButton(onClick = {}) { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) }
        }
    }
}
//endregion
