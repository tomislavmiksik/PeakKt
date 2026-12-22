package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * A soft tinted circle with an icon, the leading mark of a row (TOM-150): the family's `soft`
 * fill with the icon in `onSoft`. Sized by padding around the icon, no fixed size. Decorative:
 * the row's text says what it is.
 */
@Composable
fun TintedIcon(icon: ImageVector, family: ColorFamily, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(family.soft)
            .padding(PeakSpacing.sm),
    ) {
        Icon(icon, contentDescription = null, tint = family.onSoft)
    }
}

//region Previews
@PreviewLightDark
@Composable
private fun TintedIconPreview() = PeakPreview {
    val data = PeakTheme.extendedColors.data
    Row(modifier = Modifier.padding(PeakSpacing.lg)) {
        TintedIcon(Icons.Outlined.FavoriteBorder, data.heart)
        TintedIcon(Icons.Outlined.Straighten, data.weight, Modifier.padding(start = PeakSpacing.sm))
        TintedIcon(Icons.Outlined.CloudUpload, data.goal, Modifier.padding(start = PeakSpacing.sm))
    }
}
//endregion
