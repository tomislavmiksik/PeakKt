package dev.tomislavmiksik.peak.ui.base

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Tapping outside a text field clears its focus, which hides the keyboard (change 0024). Taps on
 * anything that handles them (buttons, chips, rows, fields) go to it as before; drags and
 * scrolling don't count as a tap.
 *
 * Applied once at the app's root (`MainActivity`) and once inside each bottom sheet that has
 * fields, because a sheet is its own window, which the root's doesn't reach. Screens don't add it.
 */
fun Modifier.clearFocusOnTap(): Modifier = this then ClearFocusOnTapElement

private data object ClearFocusOnTapElement : ModifierNodeElement<ClearFocusOnTapNode>() {
    override fun create() = ClearFocusOnTapNode()

    override fun update(node: ClearFocusOnTapNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "clearFocusOnTap"
    }
}

/** Delegates to a tap detector; the delegate's pointer input reaches this node's place in the tree. */
private class ClearFocusOnTapNode : DelegatingNode(), CompositionLocalConsumerModifierNode {
    init {
        delegate(
            SuspendingPointerInputModifierNode {
                detectTapGestures(onTap = { currentValueOf(LocalFocusManager).clearFocus() })
            },
        )
    }
}
