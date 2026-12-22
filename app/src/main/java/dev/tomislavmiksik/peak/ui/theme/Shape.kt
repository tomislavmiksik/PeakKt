package dev.tomislavmiksik.peak.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Peak's corner radii, read through `MaterialTheme.shapes` (TOM-149: circles, pills, and large
 * corners for containers):
 *
 * - `extraSmall` 4: progress bars, small indicators
 * - `small` 8: skeleton blocks while loading
 * - `medium` 12: Material's own input fields; no new uses
 * - `large` 16: tiles, notices, meal cards, the snackbar
 * - `extraLarge` 24: main screen cards, segmented track
 * - `extraExtraLarge` 28: bottom sheets and dialogs
 *
 * M3 dialogs and sheets default to `extraLarge`, so pass `shapes.extraExtraLarge` to them.
 * Icon badges and avatars are circles, and chips, buttons and the search bar pills: both
 * `CircleShape`.
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
    extraExtraLarge = RoundedCornerShape(28.dp),
)
