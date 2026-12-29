package dev.tomislavmiksik.peak.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.ui.base.components.Mountain
import dev.tomislavmiksik.peak.ui.base.components.MountainScene
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * The goal's picture, a mountain like Home's: the trail winds down, runs level or climbs. The marker
 * is part of the picture and stands for no real progress.
 */
@Composable
internal fun GoalMountain(goal: WeightGoal, modifier: Modifier = Modifier) {
    val description = stringResource(
        when (goal) {
            WeightGoal.LOSE -> R.string.onboarding_goal_illustration_lose
            WeightGoal.MAINTAIN -> R.string.onboarding_goal_illustration_maintain
            WeightGoal.GAIN -> R.string.onboarding_goal_illustration_gain
        }
    )
    Mountain(
        scene = when (goal) {
            WeightGoal.LOSE -> loseScene
            WeightGoal.MAINTAIN -> maintainScene
            WeightGoal.GAIN -> gainScene
        },
        walked = { WALKED },
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .semantics { contentDescription = description }
            .testTag("goal-mountain"),
    )
}

private const val WALKED = 0.5f
private val viewBox = Size(width = 318f, height = 120f)

/** Down from the summit into the valley. */
private val loseScene by lazy(LazyThreadSafetyMode.NONE) {
    MountainScene(
        viewBox = viewBox,
        farHills = "M120 120 L176 62 L206 82 L246 50 L282 78 L318 58 L318 120 Z",
        face = "M0 120 L0 52 L34 34 L72 12 L104 36 L150 62 L206 90 L262 106 L318 112 L318 120 Z",
        shadow = "M72 12 L104 36 L150 62 L206 90 L262 106 L318 112 L318 120 L112 120 L98 84 L82 52 Z",
        trees = "M7 120 L16 94 L25 120 Z M27 120 L33 102 L39 120 Z " +
            "M162 120 L168 102 L174 120 Z M178 120 L182 107 L186 120 Z",
        trail = "M72 14 Q58 26 74 34 L92 42 Q106 49 90 56 L80 61 Q68 68 86 73 L122 80 L150 86 " +
            "Q168 91 186 98 L226 107 L288 113",
        flag = "M288 113 L288 96 L302 101 L288 106",
    )
}

/** Level along a ridge. */
private val maintainScene by lazy(LazyThreadSafetyMode.NONE) {
    MountainScene(
        viewBox = viewBox,
        farHills = "M0 120 L0 62 L40 34 L84 60 L128 30 L176 58 L226 32 L272 60 L318 40 L318 120 Z",
        face = "M0 120 L0 84 L46 62 L92 68 L150 58 L206 67 L262 60 L318 78 L318 120 Z",
        shadow = "M46 62 L92 68 L118 120 L70 120 L58 88 Z M150 58 L206 67 L232 120 L176 120 L163 86 Z " +
            "M262 60 L318 78 L318 120 L290 120 L275 88 Z",
        trees = "M7 120 L14 100 L21 120 Z M22 120 L27 106 L32 120 Z " +
            "M133 120 L140 100 L147 120 Z M149 120 L154 106 L159 120 Z",
        trail = "M14 82 L46 67 Q68 71 92 73 L150 63 L206 72 L262 65 L284 71",
        flag = "M284 71 L284 54 L298 59 L284 64",
    )
}

/** Up to the flag on the summit. */
private val gainScene by lazy(LazyThreadSafetyMode.NONE) {
    MountainScene(
        viewBox = viewBox,
        farHills = "M0 120 L0 70 L38 48 L74 72 L112 52 L150 78 L190 120 Z",
        face = "M0 120 L0 112 L56 104 L112 88 L168 62 L214 38 L246 20 L280 46 L318 72 L318 120 Z",
        shadow = "M246 20 L280 46 L318 72 L318 120 L274 120 L262 84 L252 50 Z",
        trees = "M189 120 L196 100 L203 120 Z M205 120 L210 106 L215 120 Z " +
            "M281 120 L290 94 L299 120 Z M300 120 L306 102 L312 120 Z",
        trail = "M20 114 L78 106 Q104 101 126 97 L160 89 L204 80 Q220 75 204 69 L196 66 " +
            "Q184 60 200 55 L228 46 Q242 41 236 34 L246 22",
        flag = "M246 21 L246 4 L260 9 L246 14",
    )
}

//region Previews
@PreviewLightDark
@Composable
private fun GoalMountainPreview() = PeakPreview {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        WeightGoal.entries.forEach { GoalMountain(it) }
    }
}
//endregion
