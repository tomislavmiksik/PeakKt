package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.home.model.ClimbUiState
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.math.roundToInt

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
                Text(stringResource(R.string.home_hc_open_settings), fontWeight = FontWeight.SemiBold)
            }
        }

        ClimbUiState.NoApp -> ClimbPrompt(
            title = stringResource(R.string.home_hc_missing_title),
            body = stringResource(R.string.home_hc_missing_body),
            modifier = modifier,
        ) {
            PrimaryAction(stringResource(R.string.home_hc_get), onGetHealthConnectClick)
            TextButton(onClick = onNotNowClick) {
                Text(stringResource(R.string.home_hc_not_now), fontWeight = FontWeight.SemiBold)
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
    HomeCard(
        modifier = modifier,
        onClick = onClick,
        clickLabel = stringResource(R.string.home_climb_steps_detail),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_climb_title), style = cardTitleStyle)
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
                    .padding(start = dimensionResource(R.dimen.spacing_sm)),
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
                    .padding(end = dimensionResource(R.dimen.spacing_sm)),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xxs)),
            ) {
                Text(
                    text = state.steps.formatCount(),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold).tabular(),
                )
                Text(
                    text = stringResource(
                        R.string.home_climb_of_goal,
                        state.goal.formatCount(),
                        stringResource(R.string.home_climb_km, (state.distanceMeters / METERS_PER_KM).formatDecimal()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(dimensionResource(R.dimen.home_chip_radius)),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.home_climb_percent, percent),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(
                        horizontal = dimensionResource(R.dimen.spacing_md),
                        vertical = dimensionResource(R.dimen.spacing_xs),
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
    HomeCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.home_climb_title), style = cardTitleStyle)
            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xs)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(dimensionResource(R.dimen.spacing_md)),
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
                .height(dimensionResource(R.dimen.home_skeleton_title)),
        )
        SkeletonBlock(
            Modifier
                .fillMaxWidth(SKELETON_LINE_FRACTION)
                .height(dimensionResource(R.dimen.home_skeleton_line)),
        )
        SkeletonBlock(
            Modifier
                .fillMaxWidth()
                .height(dimensionResource(R.dimen.home_skeleton_block)),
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
            .padding(dimensionResource(R.dimen.spacing_xs)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_lg)),
    ) {
        TrailMountain(
            progress = 0f,
            showHiker = false,
            modifier = Modifier.width(dimensionResource(R.dimen.home_illustration_width)),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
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
        modifier = Modifier.height(dimensionResource(R.dimen.home_button_height)),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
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
            .height(dimensionResource(R.dimen.home_button_height))
            .semantics { contentDescription = label },
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(dimensionResource(R.dimen.home_tile_icon)),
            strokeWidth = dimensionResource(R.dimen.border_width_md),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = dimensionResource(R.dimen.spacing_sm)),
        )
    }
}

private const val PERCENT = 100
private const val METERS_PER_KM = 1000.0
private const val SYNC_LABEL_TICK_MS = 30_000L
private const val QUARTER = 0.25f
private const val THREE_QUARTERS = 0.75f
private const val ALMOST = 0.9f
private const val SKELETON_TITLE_FRACTION = 0.45f
private const val SKELETON_LINE_FRACTION = 0.6f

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
                modifier = Modifier.padding(dimensionResource(R.dimen.padding_screen)),
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_default_preview() = ClimbPreview(previewProgress)

@Preview(widthDp = 390)
@Composable
private fun ClimbCard_goal_preview() =
    ClimbPreview(previewProgress.copy(steps = 10_412, distanceMeters = 7_500.0))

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
