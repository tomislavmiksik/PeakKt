package dev.tomislavmiksik.peak.ui.base

/**
 * Room to leave under a scrolling list so its end clears what floats over it (a floating button,
 * and the snackbar above it): from the highest one's top, [fabTopPx], to the list's bottom, plus
 * [gapPx]. With nothing floating ([fabTopPx] null), just the gap. All values are pixels in the
 * same coordinates (for example the root's).
 */
fun fabClearance(listBottomPx: Float, fabTopPx: Float?, gapPx: Float): Float =
    (fabTopPx?.let { (listBottomPx - it).coerceAtLeast(0f) } ?: 0f) + gapPx

/**
 * How far to scroll a list so its last item stays clear after the room under it grew from
 * [oldClearancePx] to [newClearancePx] (the Undo snackbar came up over it). Only when the last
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
