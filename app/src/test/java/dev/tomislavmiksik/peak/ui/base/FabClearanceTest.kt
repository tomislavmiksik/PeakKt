package dev.tomislavmiksik.peak.ui.base

import org.junit.Assert.assertEquals
import org.junit.Test

class FabClearanceTest {

    @Test
    fun `clearance is the button's height above the list's bottom plus the gap`() {
        assertEquals(240f, fabClearance(listBottomPx = 2000f, fabTopPx = 1800f, gapPx = 40f), 0f)
    }

    @Test
    fun `the snackbar raising the button raises the clearance`() {
        val idle = fabClearance(listBottomPx = 2000f, fabTopPx = 1800f, gapPx = 40f)
        val withSnackbar = fabClearance(listBottomPx = 2000f, fabTopPx = 1630f, gapPx = 40f)
        assertEquals(170f, withSnackbar - idle, 0f)
    }

    @Test
    fun `no button leaves just the gap, and a button below the list adds nothing`() {
        assertEquals(40f, fabClearance(listBottomPx = 2000f, fabTopPx = null, gapPx = 40f), 0f)
        assertEquals(40f, fabClearance(listBottomPx = 2000f, fabTopPx = 2100f, gapPx = 40f), 0f)
    }

    @Test
    fun `a last item that was clear and is now covered scrolls by the overlap`() {
        // Viewport 2000: clear above 1760 before, above 1590 now; the item ends at 1700.
        val scroll = scrollToKeepEndClear(
            lastItemBottomPx = 1700f,
            viewportHeightPx = 2000f,
            oldClearancePx = 240f,
            newClearancePx = 410f,
        )
        assertEquals(110f, scroll, 0f)
    }

    @Test
    fun `nothing moves when the item stays clear, wasn't clear before, isn't laid out, or the room shrank`() {
        assertEquals(0f, scrollToKeepEndClear(1500f, 2000f, 240f, 410f), 0f)
        assertEquals(0f, scrollToKeepEndClear(1900f, 2000f, 240f, 410f), 0f)
        assertEquals(0f, scrollToKeepEndClear(null, 2000f, 240f, 410f), 0f)
        assertEquals(0f, scrollToKeepEndClear(1700f, 2000f, 410f, 240f), 0f)
    }
}
