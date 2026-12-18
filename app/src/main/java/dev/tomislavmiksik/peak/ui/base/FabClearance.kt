package dev.tomislavmiksik.peak.ui.base

/**
 * Room to leave under a scrolling list so its end clears a floating button: from the button's top
 * to the list's bottom, plus [gapPx]. With no button on screen ([fabTopPx] null), just the gap.
 * All values are pixels in the same coordinates (for example the root's).
 */
fun fabClearance(listBottomPx: Float, fabTopPx: Float?, gapPx: Float): Float =
    (fabTopPx?.let { (listBottomPx - it).coerceAtLeast(0f) } ?: 0f) + gapPx

/**
 * How far to scroll a list so its last item stays clear after the room under it grew from
 * [oldClearancePx] to [newClearancePx] (the Undo snackbar raised the button). Only when the last
 * item was clear of the old room and the new room covers it; otherwise 0, so a list the person
 * scrolled elsewhere doesn't move. [lastItemBottomPx] is the last item's bottom in the list's
 * viewport, or null when it isn't laid out.
 */
fun scrollToKeepEndClear(
    lastItemBottomPx: Float?,
    viewportHeightPx: Float,
    oldClearancePx: Float,
    newClearancePx: Float,
): Float {
    if (lastItemBottomPx == null || newClearancePx <= oldClearancePx) return 0f
    val wasClear = lastItemBottomPx <= viewportHeightPx - oldClearancePx
    val overlap = lastItemBottomPx - (viewportHeightPx - newClearancePx)
    return if (wasClear && overlap > 0f) overlap else 0f
}
