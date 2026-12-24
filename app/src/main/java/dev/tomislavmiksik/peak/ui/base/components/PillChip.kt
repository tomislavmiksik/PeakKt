package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * A round chip that is picked or not. TalkBack reads [spoken] where [label] is short, as "3M"; [isNarrow] leaves out
 * the room beside the label, for many chips on one line.
 */
@Composable
fun PillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    spoken: String = label,
    isNarrow: Boolean = false,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                modifier = Modifier
                    .then(if (isNarrow) Modifier else Modifier.padding(horizontal = PeakSpacing.sm))
                    .semantics { if (spoken != label) contentDescription = spoken },
            )
        },
        shape = CircleShape,
        modifier = Modifier
            .heightIn(min = PeakSpacing.touchTarget)
            .testTag(tag),
    )
}

/** Room at the screen's edges and above and below a [ChipRow]. */
val ChipRowPadding = PaddingValues(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm)

/** [PillChip]s in a row that scrolls sideways once they don't fit. */
@Composable
fun ChipRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ChipRowPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            // Chips that all fit leave a sideways flick to the pages around them, as on Progress.
            .horizontalScroll(scroll, enabled = scroll.canScrollForward || scroll.canScrollBackward)
            .padding(contentPadding),
        content = content,
    )
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun PillChipPreview() = PeakPreview {
    ChipRow {
        PillChip("Front", selected = true, onClick = {}, tag = "preview")
        PillChip("Side", selected = false, onClick = {}, tag = "preview")
        PillChip("3M", selected = false, onClick = {}, tag = "preview", spoken = "last 3 months", isNarrow = true)
    }
}
//endregion
