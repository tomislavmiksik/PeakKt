package dev.tomislavmiksik.peak.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.squareOfLine
import dev.tomislavmiksik.peak.ui.base.components.squareToContent
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** One kind of data Peak asks Health Connect for. The request itself is the repository's list. */
private data class PermissionRow(
    val testTag: String,
    val icon: ImageVector,
    @StringRes val name: Int,
    @StringRes val use: Int,
    @StringRes val access: Int,
)

private val permissionRows = listOf(
    PermissionRow(
        "onboarding-hc-row-steps",
        Icons.AutoMirrored.Outlined.DirectionsWalk,
        R.string.onboarding_hc_steps,
        R.string.onboarding_hc_steps_use,
        R.string.onboarding_hc_read,
    ),
    PermissionRow(
        "onboarding-hc-row-sleep",
        Icons.Outlined.Bedtime,
        R.string.onboarding_hc_sleep,
        R.string.onboarding_hc_sleep_use,
        R.string.onboarding_hc_read,
    ),
    PermissionRow(
        "onboarding-hc-row-heart-rate",
        Icons.Outlined.FavoriteBorder,
        R.string.onboarding_hc_heart_rate,
        R.string.onboarding_hc_heart_rate_use,
        R.string.onboarding_hc_read,
    ),
    PermissionRow(
        "onboarding-hc-row-workouts",
        Icons.Outlined.FitnessCenter,
        R.string.onboarding_hc_workouts,
        R.string.onboarding_hc_workouts_use,
        R.string.onboarding_hc_read,
    ),
    PermissionRow(
        "onboarding-hc-row-body",
        Icons.Outlined.MonitorWeight,
        R.string.onboarding_hc_body_measurements,
        R.string.onboarding_hc_body_measurements_use,
        R.string.onboarding_hc_read_write,
    ),
)

@Composable
internal fun HealthConnectStep(state: OnboardingState, onAction: (OnboardingAction) -> Unit) {
    // Until the check finishes, show Connect (disabled): the usual case on Android 14 and later.
    val isMissing = !state.isLoading && !state.isHealthConnectAvailable
    OnboardingStepFrame(
        progressStep = 1,
        actions = null,
    ) {
        StepHeader(
            step = 1,
            illustration = R.drawable.illustration_connect,
            title = stringResource(R.string.onboarding_hc_title),
            body = stringResource(R.string.onboarding_hc_body),
            titleTestTag = "onboarding-hc-title",
        )
        if (isMissing) MissingNotice()
        Column(
            modifier = Modifier
                .padding(start = PeakSpacing.lg, end = PeakSpacing.lg, top = PeakSpacing.xl)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.xs),
        ) {
            permissionRows.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                PermissionRowItem(row)
            }
        }
        Row(
            modifier = Modifier
                .padding(PeakSpacing.lg)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(PeakSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.squareOfLine(MaterialTheme.typography.bodyMedium),
            )
            Text(
                text = stringResource(R.string.onboarding_hc_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // At the end of the page, not pinned: one compact row, Later then the main action.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = PeakSpacing.lg, end = PeakSpacing.lg, bottom = PeakSpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { onAction(OnboardingAction.Later) },
                enabled = !state.isRequestingPermissions,
                modifier = Modifier.testTag("onboarding-hc-later"),
            ) {
                Text(stringResource(R.string.onboarding_hc_later))
            }
            Button(
                onClick = { onAction(OnboardingAction.Connect) },
                // Disabled while Health Connect's screen is open, so a second tap can't open it twice.
                enabled = !state.isLoading && !state.isRequestingPermissions,
                modifier = Modifier.testTag(if (isMissing) "onboarding-hc-get" else "onboarding-hc-connect"),
            ) {
                Text(stringResource(if (isMissing) R.string.onboarding_hc_get else R.string.onboarding_hc_connect))
            }
        }
    }
}

/** Health Connect isn't installed (Android 11 to 13) or needs an update. */
@Composable
private fun MissingNotice() {
    Row(
        modifier = Modifier
            .padding(start = PeakSpacing.lg, end = PeakSpacing.lg, top = PeakSpacing.xl)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(PeakSpacing.lg)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.squareOfLine(MaterialTheme.typography.bodyMedium),
        )
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(
                text = stringResource(R.string.onboarding_hc_missing_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.testTag("onboarding-hc-missing"),
            )
            Text(
                text = stringResource(R.string.onboarding_hc_missing_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun PermissionRowItem(row: PermissionRow) {
    val (container, onContainer) = row.colors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = PeakSpacing.md)
            // One TalkBack element: "Sleep, Duration and bedtime, Read".
            .semantics(mergeDescendants = true) {}
            .testTag(row.testTag),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                // A 20 dp glyph and 10 dp around it: 40 dp, square.
                .squareToContent()
                .clip(MaterialTheme.shapes.medium)
                .background(container)
                .padding(PeakSpacing.sm + PeakSpacing.xxs),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = row.icon,
                contentDescription = null,
                tint = onContainer,
                modifier = Modifier.squareOfLine(MaterialTheme.typography.bodyMedium),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(
                text = stringResource(row.name),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(row.use),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(row.access),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The canvas's tints: green for activity, blue for sleep, red for heart rate, amber for the body. */
@Composable
private fun PermissionRow.colors(): Pair<Color, Color> = when (name) {
    R.string.onboarding_hc_sleep ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    R.string.onboarding_hc_heart_rate ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    R.string.onboarding_hc_body_measurements ->
        PeakTheme.extendedColors.macroFat.container to PeakTheme.extendedColors.macroFat.onContainer
    else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun HealthConnectStepPreview() = PeakPreview {
    OnboardingScreen(
        state = OnboardingState(
            isLoading = false,
            step = OnboardingStep.HealthConnect,
            isHealthConnectAvailable = true,
        ),
        onAction = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HealthConnectStepMissingPreview() = PeakPreview {
    OnboardingScreen(
        state = OnboardingState(
            isLoading = false,
            step = OnboardingStep.HealthConnect,
            isHealthConnectAvailable = false,
        ),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun HealthConnectStepWaitingPreview() = PeakPreview {
    OnboardingScreen(
        state = OnboardingState(
            isLoading = false,
            step = OnboardingStep.HealthConnect,
            isHealthConnectAvailable = true,
            isRequestingPermissions = true,
        ),
        onAction = {},
    )
}
//endregion
