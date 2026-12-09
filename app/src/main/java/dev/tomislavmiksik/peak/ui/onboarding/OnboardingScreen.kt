package dev.tomislavmiksik.peak.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.ExitConfirmBackHandler
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.openHealthConnectInstall
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/** Welcome plus the two steps after it; the dots on Welcome count all three. */
private const val WELCOME_DOTS = 3
internal const val STEP_COUNT = 2

@Composable
fun OnboardingRouteScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToMyRegimen: () -> Unit,
    onLaunchPermissionRequest: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleResumeEffect(viewModel) {
        viewModel.trySendAction(OnboardingAction.Resumed)
        onPauseOrDispose {}
    }

    EventsEffect(viewModel) { event ->
        when (event) {
            is OnboardingEvent.LaunchPermissionRequest -> onLaunchPermissionRequest(event.permissions)
            OnboardingEvent.NavigateToHome -> onNavigateToHome()
            OnboardingEvent.NavigateToMyRegimen -> onNavigateToMyRegimen()
            OnboardingEvent.OpenHealthConnectInstall -> context.openHealthConnectInstall()
        }
    }

    OnboardingScreen(state = state, onAction = viewModel::trySendAction, modifier = modifier)
}

@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Back goes to the previous step; on Welcome it asks before leaving the app.
    BackHandler(enabled = state.step != OnboardingStep.Welcome) { onAction(OnboardingAction.Back) }
    ExitConfirmBackHandler(enabled = state.step == OnboardingStep.Welcome)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (state.step) {
            OnboardingStep.Welcome -> WelcomeStep(onAction)
            OnboardingStep.HealthConnect -> HealthConnectStep(state, onAction)
            OnboardingStep.Calculator -> CalculatorStep(state, onAction)
        }
    }
}

/**
 * The frame every step shares: [content] scrolls, [actions] stay at the bottom (and above the
 * keyboard, through the safe-drawing insets).
 */
@Composable
internal fun OnboardingStepFrame(
    // Pinned below the scrolling content; null when the step keeps its buttons in the page.
    actions: (@Composable ColumnScope.() -> Unit)?,
    modifier: Modifier = Modifier,
    progressStep: Int? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Pinned above the scrolling content, so the step stays in view.
        if (progressStep != null) StepProgress(progressStep)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            content = content,
        )
        if (actions != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PeakSpacing.xl, vertical = PeakSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                content = actions,
            )
        }
    }
}

@Composable
private fun WelcomeStep(onAction: (OnboardingAction) -> Unit) {
    OnboardingStepFrame(
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WelcomeDots()
                Button(
                    onClick = { onAction(OnboardingAction.Next) },
                    modifier = Modifier
                        .heightIn(min = dimensionResource(R.dimen.onboarding_button_height))
                        .testTag("onboarding-next"),
                ) {
                    Text(stringResource(R.string.onboarding_next))
                }
            }
        },
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = { onAction(OnboardingAction.Next) },
                modifier = Modifier
                    .padding(PeakSpacing.sm)
                    .testTag("onboarding-skip"),
            ) {
                Text(stringResource(R.string.onboarding_skip))
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = PeakSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            Image(
                painter = painterResource(R.drawable.illustration_hiker_start),
                contentDescription = stringResource(R.string.onboarding_welcome_illustration),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(dimensionResource(R.dimen.onboarding_welcome_illustration)),
            )
            Spacer(Modifier.height(PeakSpacing.lg))
            Text(
                text = stringResource(R.string.onboarding_brand),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("onboarding-title"),
            )
            Text(
                text = stringResource(R.string.onboarding_welcome_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Position only: the dots aren't buttons, and Welcome doesn't swipe. */
@Composable
private fun WelcomeDots() {
    val description = stringResource(R.string.onboarding_step, 1, WELCOME_DOTS)
    Row(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        repeat(WELCOME_DOTS) { index ->
            Box(
                modifier = Modifier
                    .height(dimensionResource(R.dimen.onboarding_dot))
                    .width(
                        dimensionResource(
                            if (index == 0) R.dimen.onboarding_dot_active_width else R.dimen.onboarding_dot
                        )
                    )
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(
                        if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
            )
        }
    }
}

/** The progress bar of steps 1 and 2: one segment per step, filled up to [step]. */
@Composable
private fun StepProgress(step: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PeakSpacing.xl, end = PeakSpacing.xl, top = PeakSpacing.xl, bottom = PeakSpacing.sm)
            .testTag("onboarding-progress"),
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        repeat(STEP_COUNT) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(dimensionResource(R.dimen.onboarding_progress_height))
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(
                        if (index < step) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
            )
        }
    }
}

/** Illustration, "Step n of 2", title and body: the top of steps 1 and 2's scrolling content. */
@Composable
internal fun StepHeader(
    step: Int,
    @DrawableRes illustration: Int,
    title: String,
    body: String,
    titleTestTag: String,
) {
    Column(
        modifier = Modifier.padding(horizontal = PeakSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        Image(
            painter = painterResource(illustration),
            // Decorative: the title and body next to it say what the step is about.
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = PeakSpacing.sm)
                .width(dimensionResource(R.dimen.onboarding_step_illustration_width))
                .height(dimensionResource(R.dimen.onboarding_step_illustration_height)),
        )
        Text(
            text = stringResource(R.string.onboarding_step, step, STEP_COUNT),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .semantics { heading() }
                .testTag(titleTestTag),
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun OnboardingWelcomePreview() = PeakPreview {
    OnboardingScreen(state = OnboardingState(isLoading = false), onAction = {})
}
//endregion
