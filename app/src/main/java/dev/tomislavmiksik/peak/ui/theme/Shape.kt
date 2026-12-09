package dev.tomislavmiksik.peak.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Peak's corner radii, read through `MaterialTheme.shapes`:
 *
 * - `extraSmall` 4: progress bars, small indicators
 * - `small` 8: blocks, tags, filter chips
 * - `medium` 12: input fields, tonal blocks inside a card
 * - `large` 16: FAB, meal cards, tiles
 * - `extraLarge` 24: main screen cards, segmented track
 * - `extraExtraLarge` 28: bottom sheets and dialogs
 *
 * M3 dialogs and sheets default to `extraLarge`, so pass `shapes.extraExtraLarge` to them.
 * Buttons, the search bar and avatars are fully rounded (`CircleShape`).
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
    extraExtraLarge = RoundedCornerShape(28.dp),
)
