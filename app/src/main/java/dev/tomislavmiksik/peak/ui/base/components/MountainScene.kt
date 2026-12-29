package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

/**
 * What [Mountain] draws, as SVG path data in a [viewBox]: from back to front the far hills, the lit
 * face, its shaded side, snow and trees, then the trail from its start to the flag's foot.
 */
data class MountainScene(
    val viewBox: Size,
    private val farHills: String,
    private val face: String,
    private val shadow: String,
    private val trees: String,
    private val trail: String,
    private val flag: String,
    private val snow: String = "",
) {
    internal val farHillsPath = parse(farHills)
    internal val facePath = parse(face)
    internal val shadowPath = parse(shadow)
    internal val snowPath = parse(snow)
    internal val treesPath = parse(trees)
    internal val trailPath = parse(trail)
    internal val flagPath = parse(flag)

    /** The picture's width over its height. */
    val aspectRatio = viewBox.width / viewBox.height

    private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()
}
