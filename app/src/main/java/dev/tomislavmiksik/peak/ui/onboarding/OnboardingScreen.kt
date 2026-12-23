package dev.tomislavmiksik.peak.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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

internal const val STEP_COUNT = 4

/** Onboarding's big buttons: 52 dp tall at the default text size, from padding around the label. */
internal val onboardingButtonPadding = PaddingValues(horizontal = PeakSpacing.xl, vertical = PeakSpacing.lg)

// Shares of the 363 dp a 411 dp phone leaves inside the 24 dp margins: 300 and 200 dp.
private const val WELCOME_ILLUSTRATION_FRACTION = 300f / 363f
private const val STEP_ILLUSTRATION_FRACTION = 200f / 363f
private const val STEP_ILLUSTRATION_ASPECT_RATIO = 200f / 140f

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
    // Back goes to the previous step; on Welcome it asks before leaving the app. Opened again later
    // (TOM-125), navigation closes the screen from its first step.
    BackHandler(enabled = state.step != OnboardingStep.Welcome && state.step != state.reopened?.firstStep) {
        onAction(OnboardingAction.Back)
    }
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
            OnboardingStep.AboutYou -> AboutYouStep(state, onAction)
            OnboardingStep.Goal -> GoalStep(state, onAction)
            OnboardingStep.Calculator -> CalculatorStep(state, onAction)
        }
    }
}

/**
 * The frame every step shares: [content] scrolls, [actions] stay at the bottom (and above the
 * keyboard, through the safe-drawing insets). With [onBack], for steps opened again after
 * onboarding (TOM-125), a back arrow takes the place of the progress bar.
 */
@Composable
internal fun OnboardingStepFrame(
    // Pinned below the scrolling content; null when the step keeps its buttons in the page.
    actions: (@Composable ColumnScope.() -> Unit)?,
    modifier: Modifier = Modifier,
    progressStep: Int? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Pinned above the scrolling content, so the step stays in view.
        if (onBack != null) {
            StepBackButton(onBack)
        } else if (progressStep != null) {
            StepProgress(progressStep)
        }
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

/** The back arrow above a step opened again after onboarding (TOM-125). */
@Composable
internal fun StepBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .padding(start = PeakSpacing.sm, top = PeakSpacing.sm)
            .testTag("calculator-back"),
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
    }
}

@Composable
private fun WelcomeStep(onAction: (OnboardingAction) -> Unit) {
    OnboardingStepFrame(
        // One intro screen: no step dots or Skip, which suggested slides that aren't there (TOM-132).
        actions = {
            Button(
                onClick = { onAction(OnboardingAction.Next) },
                contentPadding = onboardingButtonPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding-next"),
            ) {
                Text(stringResource(R.string.onboarding_get_started))
            }
        },
    ) {
        Spacer(Modifier.height(PeakSpacing.xxxl))
        Column(
            modifier = Modifier.padding(horizontal = PeakSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            Image(
                painter = painterResource(R.drawable.illustration_hiker_start),
                contentDescription = stringResource(R.string.onboarding_welcome_illustration),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    // A share of the width: 300 × 300 dp on a 411 dp phone.
                    .fillMaxWidth(WELCOME_ILLUSTRATION_FRACTION)
                    .aspectRatio(1f),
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

/** The progress bar of steps 1 to 4: one segment per step, filled up to [step]. */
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
                    .heightIn(min = PeakSpacing.xs)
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

/**
 * Illustration (when there is one), "Step n of 4" (null when the step is opened again after
 * onboarding), title and body: the top of each step's scrolling content.
 */
@Composable
internal fun StepHeader(
    step: Int?,
    @DrawableRes illustration: Int?,
    title: String,
    body: String,
    titleTestTag: String,
) {
    Column(
        modifier = Modifier.padding(horizontal = PeakSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        if (illustration != null) {
            Image(
                painter = painterResource(illustration),
                // Decorative: the title and body next to it say what the step is about.
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = PeakSpacing.sm)
                    // A share of the width: 200 × 140 dp on a 411 dp phone.
                    .fillMaxWidth(STEP_ILLUSTRATION_FRACTION)
                    .aspectRatio(STEP_ILLUSTRATION_ASPECT_RATIO),
            )
        }
        if (step != null) {
            Text(
                text = stringResource(R.string.onboarding_step, step, STEP_COUNT),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("onboarding-step"),
            )
        }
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
