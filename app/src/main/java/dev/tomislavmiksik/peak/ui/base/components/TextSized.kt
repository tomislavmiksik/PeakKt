package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Sizes that follow the text instead of fixed dp (AGENTS.md, 2026-12-18): they match the old
 * fixed sizes at the default text size and grow with the person's text size setting.
 */

/** An icon beside text in [style]: 1.3 × its font size, 18 dp beside 14 sp text. */
fun Modifier.iconSizedTo(style: TextStyle): Modifier = squareOf(style, ICON_TO_TEXT)

/** An icon as tall as one line of [style]: 20 dp beside bodyMedium, for an icon leading a paragraph. */
fun Modifier.squareOfLine(style: TextStyle): Modifier = layout { measurable, _ ->
    val side = style.lineHeight.roundToPx()
    val placeable = measurable.measure(Constraints.fixed(side, side))
    layout(side, side) { placeable.place(0, 0) }
}

/** A square as tall as [style]'s font size, for a small spinner beside that text. */
fun Modifier.squareOfText(style: TextStyle): Modifier = squareOf(style, 1f)

/**
 * As tall as [lines] lines of [style] (line height × [lines]), for a skeleton standing in for
 * that text. Width comes from the incoming constraints (use `fillMaxWidth`).
 */
fun Modifier.heightOfText(style: TextStyle, lines: Float = 1f): Modifier = layout { measurable, constraints ->
    val height = (style.lineHeight.toPx() * lines).roundToInt()
        .coerceIn(constraints.minHeight, constraints.maxHeight)
    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
    layout(placeable.width, height) { placeable.place(0, 0) }
}

/**
 * Makes the content square: as wide and tall as its larger side (at least the incoming minimum). For
 * round or square containers whose size is padding around an icon or initials; put it before
 * the clip and background so they cover the square.
 */
fun Modifier.squareToContent(): Modifier = layout { measurable, constraints ->
    // The content's natural size, from its intrinsics, then the content laid out at the square.
    val width = measurable.maxIntrinsicWidth(Constraints.Infinity)
    val height = measurable.maxIntrinsicHeight(width)
    val side = max(max(width, height), max(constraints.minWidth, constraints.minHeight))
        .coerceAtMost(minOf(constraints.maxWidth, constraints.maxHeight))
    val placeable = measurable.measure(Constraints.fixed(side, side))
    layout(side, side) { placeable.place(0, 0) }
}

/**
 * Exactly [width] wide, for a width measured from text at runtime (a field as wide as the digits
 * it holds). Never pass a fixed dp: that is what the FixedLayoutSize rule keeps out.
 */
fun Modifier.widthOfMeasuredText(width: Dp): Modifier = layout { measurable, constraints ->
    val px = width.roundToPx().coerceIn(constraints.minWidth, constraints.maxWidth)
    val placeable = measurable.measure(constraints.copy(minWidth = px, maxWidth = px))
    layout(px, placeable.height) { placeable.place(0, 0) }
}

private fun Modifier.squareOf(style: TextStyle, factor: Float): Modifier = layout { measurable, constraints ->
    val side = (style.fontSize.toPx() * factor).roundToInt()
    val placeable = measurable.measure(Constraints.fixed(side, side))
    layout(side, side) { placeable.place(0, 0) }
}

private const val ICON_TO_TEXT = 9f / 7f
