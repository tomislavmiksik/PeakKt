package dev.tomislavmiksik.peak.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Peak's spacing scale (design system `space-2xs` … `space-3xl`). The screen edge and card padding
 * are [lg]; the gap between cards is [md]; hero cards are padded with [xl].
 */
object PeakSpacing {
    /** 2dp: icon to text inside a tag. */
    val xxs = 2.dp

    /** 4dp: label under a number, inside a chip. */
    val xs = 4.dp

    /** 8dp: between chips, blocks and buttons in a row. */
    val sm = 8.dp

    /** 12dp: between cards on a screen. */
    val md = 12.dp

    /** 16dp: screen edge and card padding. */
    val lg = 16.dp

    /** 24dp: between sections; hero card padding. */
    val xl = 24.dp

    /** 32dp: between large blocks. */
    val xxl = 32.dp

    /** 48dp: empty states and onboarding. */
    val xxxl = 48.dp

    /** 48dp: minimum height of anything tappable. Never go below 44dp. */
    val touchTarget = 48.dp

    /** 1dp: the outline of a card that can be picked but isn't. */
    val outline = 1.dp

    /** 2dp: the primary outline of a picked card or chip (TOM-122, TOM-123). */
    val selectedOutline = 2.dp
}
