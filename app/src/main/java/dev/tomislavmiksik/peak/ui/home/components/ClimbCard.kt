package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.units.UnitFormat
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.SkeletonBlock
import dev.tomislavmiksik.peak.ui.base.components.heightOfText
import dev.tomislavmiksik.peak.ui.base.components.iconSizedTo
import dev.tomislavmiksik.peak.ui.base.components.squareOfText
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.home.model.ClimbUiState
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.Instant
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun ClimbCard(
    state: ClimbUiState,
    onStepsClick: () -> Unit,
    onConnectClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onGetHealthConnectClick: () -> Unit,
    onNotNowClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is ClimbUiState.Progress -> ClimbProgress(state, onStepsClick, modifier)
        ClimbUiState.Syncing -> ClimbSkeleton(modifier)
        ClimbUiState.NoAccess -> ClimbPrompt(
            title = stringResource(R.string.home_hc_connect_title),
            body = stringResource(R.string.home_hc_connect_body),
            modifier = modifier,
        ) {
            PrimaryAction(stringResource(R.string.home_hc_connect_action), onConnectClick)
        }

        ClimbUiState.Connecting -> ClimbPrompt(
            title = stringResource(R.string.home_hc_connect_title),
            body = stringResource(R.string.home_hc_connecting_body),
            modifier = modifier,
        ) { WaitingAction() }

        ClimbUiState.Denied -> ClimbPrompt(
            title = stringResource(R.string.home_hc_denied_title),
            body = stringResource(R.string.home_hc_denied_body),
            modifier = modifier,
        ) {
            PrimaryAction(stringResource(R.string.home_hc_try_again), onConnectClick)
            TextButton(onClick = onOpenSettingsClick) {
                Text(stringResource(R.string.home_hc_open_settings))
            }
        }

        ClimbUiState.NoApp -> ClimbPrompt(
            title = stringResource(R.string.home_hc_missing_title),
            body = stringResource(R.string.home_hc_missing_body),
            modifier = modifier,
        ) {
            PrimaryAction(stringResource(R.string.home_hc_get), onGetHealthConnectClick)
            TextButton(onClick = onNotNowClick) {
                Text(stringResource(R.string.home_hc_not_now))
            }
        }

        ClimbUiState.Unavailable -> ClimbPrompt(
            title = stringResource(R.string.home_hc_unavailable_title),
            body = stringResource(R.string.home_hc_unavailable_body),
            modifier = modifier,
        ) {
            PrimaryAction(stringResource(R.string.home_hc_try_again), onRetryClick)
        }

        ClimbUiState.Hidden -> Unit
    }
}

@Composable
private fun ClimbProgress(
    state: ClimbUiState.Progress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val percent = (state.fraction * PERCENT).roundToInt()
    val trailDescription = stringResource(R.string.home_climb_description, percent)
    // Re-reads the clock while the card is on screen, so "just now" turns into "5 min. ago".
    val now by produceState(initialValue = Instant.now()) {
        while (true) {
            delay(SYNC_LABEL_TICK_MS)
            value = Instant.now()
        }
    }
    PeakCard(
        modifier = modifier,
        onClick = onClick,
        clickLabel = stringResource(R.string.home_climb_steps_detail),
        contentPadding = PeakSpacing.xl,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_climb_title), style = MaterialTheme.typography.titleMedium)
            // Weighted and end-aligned: with large text the sync time wraps on its own side,
            // clear of the title.
            Text(
                text = state.lastSyncedAt
                    ?.let { relativeAge(it, now) }
                    ?.let { stringResource(R.string.home_climb_synced, it) }
                    ?: stringResource(R.string.home_climb_synced_just_now),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = PeakSpacing.sm),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            // Weighted so the goal and distance wrap before they squeeze the percentage chip.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = PeakSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
            ) {
                Text(
                    text = state.steps.formatCount(),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold).tabular(),
                )
                Text(
                    text = stringResource(
                        R.string.home_climb_of_goal,
                        state.goal.formatCount(),
                        UnitFormat.distance(state.distanceMeters, state.distanceUnit).asString(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val tint = PeakTheme.extendedColors.data.activity
            // A pill in the activity tint (TOM-146).
            Surface(
                shape = CircleShape,
                color = tint.soft,
                contentColor = tint.onSoft,
            ) {
                Text(
                    text = stringResource(R.string.home_climb_percent, percent),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(
                        horizontal = PeakSpacing.md,
                        vertical = PeakSpacing.xs,
                    ),
                )
            }
        }
        TrailMountain(
            progress = state.fraction,
            modifier = Modifier.semantics { contentDescription = trailDescription },
        )
        Text(
            text = climbLine(state),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun climbLine(state: ClimbUiState.Progress): String {
    val remaining = state.remaining.formatCount()
    return when {
        state.reachedGoal -> stringResource(R.string.home_climb_line_goal)
        state.fraction <= 0f -> stringResource(R.string.home_climb_line_start, remaining)
        state.fraction < QUARTER -> stringResource(R.string.home_climb_line_early, remaining)
        state.fraction < THREE_QUARTERS -> stringResource(R.string.home_climb_line_middle, remaining)
        state.fraction < ALMOST -> stringResource(R.string.home_climb_line_late, remaining)
        else -> stringResource(R.string.home_climb_line_almost, remaining)
    }
}

@Composable
private fun ClimbSkeleton(modifier: Modifier = Modifier) {
    PeakCard(modifier = modifier, contentPadding = PeakSpacing.xl) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_climb_title), style = MaterialTheme.typography.titleMedium)
            Row(
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.squareOfText(MaterialTheme.typography.bodySmall),
                    strokeWidth = dimensionResource(R.dimen.border_width_md),
                )
                Text(
                    text = stringResource(R.string.home_climb_syncing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SkeletonBlock(
            Modifier
                .fillMaxWidth(SKELETON_TITLE_FRACTION)
                .heightOfText(MaterialTheme.typography.headlineMedium),
        )
        SkeletonBlock(
            Modifier
                .fillMaxWidth(SKELETON_LINE_FRACTION)
                .heightOfText(MaterialTheme.typography.bodySmall, lines = SKELETON_LINE_LINES),
        )
        SkeletonBlock(
            Modifier
                // Where the mountain will be, in its proportions.
                .fillMaxWidth()
                .aspectRatio(TRAIL_MOUNTAIN_ASPECT_RATIO),
        )
    }
}

@Composable
private fun ClimbPrompt(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(PeakSpacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
    ) {
        TrailMountain(
            progress = 0f,
            showHiker = false,
            // A share of the width: 220 dp on a 411 dp phone.
            modifier = Modifier.fillMaxWidth(PROMPT_MOUNTAIN_FRACTION),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) { actions() }
    }
}

@Composable
private fun PrimaryAction(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.heightIn(min = PeakSpacing.touchTarget),
    ) {
        Text(text)
    }
}

@Composable
private fun WaitingAction() {
    val label = stringResource(R.string.home_hc_connecting_action)
    Button(
        onClick = {},
        enabled = false,
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier
            .heightIn(min = PeakSpacing.touchTarget)
            .semantics { contentDescription = label },
    ) {
        CircularProgressIndicator(
            modifier = Modifier.iconSizedTo(MaterialTheme.typography.labelLarge),
            strokeWidth = dimensionResource(R.dimen.border_width_md),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = PeakSpacing.sm),
        )
    }
}

private const val PERCENT = 100
private const val SYNC_LABEL_TICK_MS = 30_000L
private const val QUARTER = 0.25f
private const val THREE_QUARTERS = 0.75f
private const val ALMOST = 0.9f
private const val SKELETON_TITLE_FRACTION = 0.45f
private const val SKELETON_LINE_FRACTION = 0.6f

// bodySmall's 16 sp line × 0.75: 12 dp at the default text size.
private const val SKELETON_LINE_LINES = 0.75f
// 220 dp of the 339 dp inside the card on a 411 dp phone.
private const val PROMPT_MOUNTAIN_FRACTION = 220f / 339f

//region Previews
private val previewProgress = ClimbUiState.Progress(
    steps = 6_840,
    goal = 10_000,
    distanceMeters = 4_900.0,
    lastSyncedAt = Instant.now().minusSeconds(240),
)

@Composable
private fun ClimbPreview(state: ClimbUiState) {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ClimbCard(
                state = state,
                onStepsClick = {},
                onConnectClick = {},
                onOpenSettingsClick = {},
                onGetHealthConnectClick = {},
                onNotNowClick = {},
                onRetryClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}

@Preview(widthDp = 390)
@PreviewLightDark
@PreviewFontScale
@Composable
private fun ClimbCard_default_preview() = ClimbPreview(previewProgress)

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_goal_preview() =
    ClimbPreview(previewProgress.copy(steps = 10_412, distanceMeters = 7_500.0))

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_miles_preview() =
    ClimbPreview(previewProgress.copy(steps = 10_412, distanceMeters = 7_500.0, distanceUnit = DistanceUnit.MI))

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_noAccess_preview() = ClimbPreview(ClimbUiState.NoAccess)

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_connecting_preview() = ClimbPreview(ClimbUiState.Connecting)

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_denied_preview() = ClimbPreview(ClimbUiState.Denied)

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_noApp_preview() = ClimbPreview(ClimbUiState.NoApp)

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_syncing_preview() = ClimbPreview(ClimbUiState.Syncing)

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_unavailable_preview() = ClimbPreview(ClimbUiState.Unavailable)
//endregion
