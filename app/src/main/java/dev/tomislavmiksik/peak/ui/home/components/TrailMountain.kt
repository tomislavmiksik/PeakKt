package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * The Today's climb illustration: the mountain is always fully drawn, and the trail fills from
 * the trailhead to the flag as [progress] goes from 0 to 1.
 *
 * @param showHiker draws the hiker marker at the current position on the trail.
 */
@Composable
fun TrailMountain(
    progress: Float,
    modifier: Modifier = Modifier,
    showHiker: Boolean = true,
) {
    val target = progress.coerceIn(0f, 1f)
    // Previews and screenshot tests render the final frame instead of animating from 0.
    val inPreview = LocalInspectionMode.current
    val animated = remember { Animatable(if (inPreview) target else 0f) }
    LaunchedEffect(target) {
        animated.animateTo(target, tween(durationMillis = TRAIL_ANIMATION_MS, easing = FastOutSlowInEasing))
    }

    val colors = MountainColors(
        farHills = MaterialTheme.colorScheme.surfaceContainerHighest,
        face = lerp(
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.outlineVariant,
            FACE_BLEND,
        ),
        shadow = lerp(
            MaterialTheme.colorScheme.outlineVariant,
            MaterialTheme.colorScheme.outline,
            SHADOW_BLEND,
        ),
        snow = MaterialTheme.colorScheme.surfaceContainerLowest,
        trees = MaterialTheme.colorScheme.onSecondaryContainer,
        trailBase = MaterialTheme.colorScheme.surfaceContainerLowest,
        trailDots = MaterialTheme.colorScheme.outline,
        trail = MaterialTheme.colorScheme.primary,
        flag = if (target >= 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        marker = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
    val trailWidth = dimensionResource(R.dimen.home_trail_width)
    val trailBaseWidth = dimensionResource(R.dimen.home_trail_base_width)
    val dotsWidth = dimensionResource(R.dimen.home_trail_dots_width)
    val markerRadius = dimensionResource(R.dimen.home_trail_marker_radius)
    val markerStroke = dimensionResource(R.dimen.home_trail_marker_stroke)
    val shapes = remember { MountainShapes() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(TRAIL_MOUNTAIN_ASPECT_RATIO),
    ) {
        val scale = size.width / VIEWBOX_WIDTH
        val matrix = Matrix().apply { scale(scale, scale) }
        fun Path.scaled() = Path().also { it.addPath(this); it.transform(matrix) }

        listOf(
            shapes.farLeft to colors.farHills,
            shapes.farRight to colors.farHills,
            shapes.main to colors.face,
            shapes.shadow to colors.shadow,
            shapes.snow to colors.snow,
            shapes.trees to colors.trees,
        ).forEach { (path, color) -> drawPath(path.scaled(), color, style = Fill) }

        val trail = shapes.trail.scaled()
        drawTrail(trail, colors.trailBase, trailBaseWidth.toPx())
        drawPath(
            trail,
            colors.trailDots,
            style = Stroke(
                width = dotsWidth.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(DOT_ON * scale, DOT_OFF * scale),
                ),
            ),
        )

        val measure = PathMeasure().apply { setPath(trail, forceClosed = false) }
        val walked = measure.length * animated.value
        if (walked > 0f) {
            val segment = Path()
            measure.getSegment(0f, walked, segment, startWithMoveTo = true)
            drawTrail(segment, colors.trail, trailWidth.toPx())
        }

        val flag = shapes.flag.scaled()
        drawPath(flag, colors.flag, style = Fill)
        drawPath(flag, colors.flag, style = Stroke(width = FLAG_STROKE * scale, join = StrokeJoin.Round))

        if (showHiker) {
            val position: Offset = measure.getPosition(walked)
            drawCircle(colors.marker, markerRadius.toPx(), position)
            drawCircle(colors.trail, markerRadius.toPx(), position, style = Stroke(markerStroke.toPx()))
        }
    }
}

private fun DrawScope.drawTrail(path: Path, color: Color, width: Float) {
    drawPath(
        path,
        color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private data class MountainColors(
    val farHills: Color,
    val face: Color,
    val shadow: Color,
    val snow: Color,
    val trees: Color,
    val trailBase: Color,
    val trailDots: Color,
    val trail: Color,
    val flag: Color,
    val marker: Color,
)

/** Geometry from the Peak v1 design (HomeClimbCard), in a 310×160 viewBox. */
private class MountainShapes {
    val farLeft = parse("M0 160 L46 104 L78 122 L120 86 L150 110 L0 160 Z")
    val farRight = parse("M190 160 L250 92 L280 112 L310 96 L310 160 Z")
    val main = parse("M0 160 L100 66 L160 16 L215 60 L310 160 Z")
    val shadow = parse("M160 16 L215 60 L310 160 L200 160 L182 96 L170 52 Z")
    val snow = parse("M160 16 L180 32 L172 35 L166 30 L162 34 Z")
    val trees = parse(
        "M4 160 L14 132 L24 160 Z M26 160 L33 142 L40 160 Z " +
            "M262 160 L272 128 L282 160 Z M284 160 L291 142 L298 160 Z",
    )
    val trail = parse(
        "M52 151 L104.4 139.5 Q120 136 105.6 129.1 L92.4 122.9 Q78 116 93.5 112.1 " +
            "L134.5 101.9 Q150 98 135.7 90.8 L124.3 85.2 Q110 78 125.3 73.3 L154 64.3 " +
            "Q168 60 155.3 52.7 L151.7 50.7 Q140 44 149.1 34 L160 22",
    )
    val flag = parse("M160 18 L160 2 L174 7 L160 12")

    private fun parse(data: String): Path = PathParser().parsePathString(data).toPath()
}

private const val VIEWBOX_WIDTH = 310f
private const val VIEWBOX_HEIGHT = 160f

/** The mountain's width over its height, for anything standing in for it (the loading skeleton). */
internal const val TRAIL_MOUNTAIN_ASPECT_RATIO = VIEWBOX_WIDTH / VIEWBOX_HEIGHT
private const val DOT_ON = 2f
private const val DOT_OFF = 5f
private const val FLAG_STROKE = 1.5f
private const val FACE_BLEND = 0.6f
private const val SHADOW_BLEND = 0.3f
private const val TRAIL_ANIMATION_MS = 1200

//region Previews
@Preview(showBackground = true, widthDp = 310)
@Composable
private fun TrailMountain_progress_preview() {
    PeakTheme { TrailMountain(progress = 0.68f) }
}

@Preview(showBackground = true, widthDp = 310)
@Composable
private fun TrailMountain_goal_preview() {
    PeakTheme { TrailMountain(progress = 1f) }
}
//endregion
