package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.ui.base.components.Mountain
import dev.tomislavmiksik.peak.ui.base.components.MountainScene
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
    Mountain(
        scene = climbScene,
        walked = { animated.value },
        modifier = modifier,
        showHiker = showHiker,
        flagReached = target >= 1f,
    )
}

private const val VIEWBOX_WIDTH = 310f
private const val VIEWBOX_HEIGHT = 160f

/** The mountain's width over its height, for anything standing in for it (the loading skeleton). */
internal const val TRAIL_MOUNTAIN_ASPECT_RATIO = VIEWBOX_WIDTH / VIEWBOX_HEIGHT
private const val TRAIL_ANIMATION_MS = 1200

/** Geometry from the Peak v1 design (HomeClimbCard). */
private val climbScene by lazy(LazyThreadSafetyMode.NONE) {
    MountainScene(
        viewBox = Size(VIEWBOX_WIDTH, VIEWBOX_HEIGHT),
        farHills = "M0 160 L46 104 L78 122 L120 86 L150 110 L0 160 Z " +
            "M190 160 L250 92 L280 112 L310 96 L310 160 Z",
        face = "M0 160 L100 66 L160 16 L215 60 L310 160 Z",
        shadow = "M160 16 L215 60 L310 160 L200 160 L182 96 L170 52 Z",
        snow = "M160 16 L180 32 L172 35 L166 30 L162 34 Z",
        trees = "M4 160 L14 132 L24 160 Z M26 160 L33 142 L40 160 Z " +
            "M262 160 L272 128 L282 160 Z M284 160 L291 142 L298 160 Z",
        trail = "M52 151 L104.4 139.5 Q120 136 105.6 129.1 L92.4 122.9 Q78 116 93.5 112.1 " +
            "L134.5 101.9 Q150 98 135.7 90.8 L124.3 85.2 Q110 78 125.3 73.3 L154 64.3 " +
            "Q168 60 155.3 52.7 L151.7 50.7 Q140 44 149.1 34 L160 22",
        flag = "M160 18 L160 2 L174 7 L160 12",
    )
}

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
