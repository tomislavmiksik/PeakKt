package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R

/**
 * Draws [scene] over the full width, in the theme's colours: the trail is dotted, and solid from its
 * start to [walked], 0 to 1.
 *
 * @param showHiker draws the hiker's marker at [walked].
 * @param flagReached draws the flag in the trail's colour instead of grey.
 */
@Composable
fun Mountain(
    scene: MountainScene,
    walked: () -> Float,
    modifier: Modifier = Modifier,
    showHiker: Boolean = true,
    flagReached: Boolean = true,
) {
    val colors = mountainColors()
    val trailWidth = dimensionResource(R.dimen.home_trail_width)
    val trailBaseWidth = dimensionResource(R.dimen.home_trail_base_width)
    val dotsWidth = dimensionResource(R.dimen.home_trail_dots_width)
    val markerRadius = dimensionResource(R.dimen.home_trail_marker_radius)
    val markerStroke = dimensionResource(R.dimen.home_trail_marker_stroke)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(scene.aspectRatio),
    ) {
        val scale = size.width / scene.viewBox.width
        val matrix = Matrix().apply { scale(scale, scale) }
        fun Path.scaled() = Path().also { it.addPath(this); it.transform(matrix) }

        listOf(
            scene.farHillsPath to colors.farHills,
            scene.facePath to colors.face,
            scene.shadowPath to colors.shadow,
            scene.snowPath to colors.snow,
            scene.treesPath to colors.trees,
        ).forEach { (path, color) -> drawPath(path.scaled(), color) }

        val trail = scene.trailPath.scaled()
        drawTrail(trail, colors.snow, trailBaseWidth.toPx())
        drawPath(
            trail,
            colors.trailDots,
            style = Stroke(
                width = dotsWidth.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(DOT_ON * scale, DOT_OFF * scale)),
            ),
        )

        val measure = PathMeasure().apply { setPath(trail, forceClosed = false) }
        val distance = measure.length * walked()
        if (distance > 0f) {
            val segment = Path()
            measure.getSegment(0f, distance, segment, startWithMoveTo = true)
            drawTrail(segment, colors.trail, trailWidth.toPx())
        }

        val flag = scene.flagPath.scaled()
        val flagColor = if (flagReached) colors.trail else colors.trailDots
        drawPath(flag, flagColor)
        drawPath(flag, flagColor, style = Stroke(width = FLAG_STROKE * scale, join = StrokeJoin.Round))

        if (showHiker) {
            val position = measure.getPosition(distance)
            drawCircle(colors.snow, markerRadius.toPx(), position)
            drawCircle(colors.trail, markerRadius.toPx(), position, style = Stroke(markerStroke.toPx()))
        }
    }
}

private fun DrawScope.drawTrail(path: Path, color: Color, width: Float) {
    drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** [snow] is also the trail's base and the marker's middle; [trail] also the reached flag. */
private data class MountainColors(
    val farHills: Color,
    val face: Color,
    val shadow: Color,
    val snow: Color,
    val trees: Color,
    val trailDots: Color,
    val trail: Color,
)

@Composable
private fun mountainColors() = with(MaterialTheme.colorScheme) {
    MountainColors(
        farHills = surfaceContainerHighest,
        face = lerp(surfaceContainerHighest, outlineVariant, FACE_BLEND),
        shadow = lerp(outlineVariant, outline, SHADOW_BLEND),
        snow = surfaceContainerLowest,
        trees = onSecondaryContainer,
        trailDots = outline,
        trail = primary,
    )
}

private const val DOT_ON = 2f
private const val DOT_OFF = 5f
private const val FLAG_STROKE = 1.5f
private const val FACE_BLEND = 0.6f
private const val SHADOW_BLEND = 0.3f

//region Previews
private val previewScene = MountainScene(
    viewBox = Size(width = 200f, height = 100f),
    farHills = "M0 100 L40 50 L80 100 Z",
    face = "M20 100 L110 20 L200 100 Z",
    shadow = "M110 20 L200 100 L130 100 Z",
    trees = "M10 100 L16 84 L22 100 Z",
    trail = "M50 92 L120 70 L90 50 L110 24",
    flag = "M110 20 L110 6 L122 10 L110 15",
)

@PreviewLightDark
@Composable
private fun MountainPreview() = PeakPreview { Mountain(previewScene, walked = { 0.4f }) }

@PreviewLightDark
@Composable
private fun MountainNoHikerPreview() = PeakPreview {
    Mountain(previewScene, walked = { 0f }, showHiker = false, flagReached = false)
}
//endregion
