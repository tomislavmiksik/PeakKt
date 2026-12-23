package dev.tomislavmiksik.peak.ui.calculator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingAction
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingScreen
import dev.tomislavmiksik.peak.ui.onboarding.StepBackButton

/** Onboarding's block calculator, opened again (TOM-125). [onClose] returns to where it came from. */
@Composable
fun CalculatorScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalculatorViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    EventsEffect(viewModel) { event ->
        when (event) {
            CalculatorEvent.Close -> onClose()
        }
    }
    CalculatorContent(state = state, onAction = viewModel::trySendAction, modifier = modifier)
}

@Composable
private fun CalculatorContent(
    state: CalculatorState,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onStep: (OnboardingAction) -> Unit = { onAction(CalculatorAction.Step(it)) }
    when {
        state.isError -> Column(modifier.fillMaxSize()) {
            StepBackButton(onClick = { onStep(OnboardingAction.Back) })
            EmptyState(
                title = stringResource(R.string.regimen_error),
                body = stringResource(R.string.calculator_error_body),
                primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                    onAction(CalculatorAction.Retry)
                },
                modifier = Modifier.testTag("calculator-error"),
            )
        }

        state.isLoading -> Column(modifier.fillMaxSize()) {
            StepBackButton(onClick = { onStep(OnboardingAction.Back) })
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.testTag("calculator-loading"))
            }
        }

        else -> OnboardingScreen(state = state.steps, onAction = onStep, modifier = modifier)
    }
}

//region Previews
// The calculator's own states are previewed with the step, in CalculatorStep.kt.
@PreviewLightDark
@Composable
private fun CalculatorLoadingPreview() = PeakPreview {
    CalculatorContent(state = CalculatorState(), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalculatorErrorPreview() = PeakPreview {
    CalculatorContent(state = CalculatorState(isLoading = false, isError = true), onAction = {})
}
//endregion
