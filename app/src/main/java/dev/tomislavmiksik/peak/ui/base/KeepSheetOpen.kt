package dev.tomislavmiksik.peak.ui.base

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

/**
 * Keeps a bottom sheet with a form open while its content is scrolled (TOM-166). What is left of a scroll at the
 * content's top would otherwise drag the sheet down, and a quick one closes it with everything typed in it. Goes before
 * the content's `verticalScroll`. The sheet's handle, Back and a tap outside still close it.
 */
fun Modifier.keepSheetOpenOnScroll(): Modifier = nestedScroll(KeepSheetOpen)

/** Takes what the content didn't scroll, so the sheet gets none of it. */
private object KeepSheetOpen : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}
