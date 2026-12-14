package dev.tomislavmiksik.peak.ui.onboarding

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import dev.tomislavmiksik.peak.ui.main.OpenOnStart
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingGraph

@Serializable
data object OnboardingRoute

/**
 * [onOnboardingComplete] gets the screen to open on top of Home, if any: My regimen after Manual.
 */
fun NavGraphBuilder.onboardingGraph(
    onOnboardingComplete: (openOnStart: OpenOnStart?) -> Unit,
    onLaunchPermissionRequest: (Set<String>, (Set<String>) -> Unit) -> Unit,
) {
    navigation<OnboardingGraph>(
        startDestination = OnboardingRoute,
    ) {
        composable<OnboardingRoute> {
            val viewModel: OnboardingViewModel = hiltViewModel()

            OnboardingRouteScreen(
                viewModel = viewModel,
                onNavigateToHome = { onOnboardingComplete(null) },
                onNavigateToMyRegimen = { onOnboardingComplete(OpenOnStart.MyRegimen) },
                onLaunchPermissionRequest = { permissions ->
                    onLaunchPermissionRequest(permissions) { granted ->
                        viewModel.trySendAction(OnboardingAction.PermissionsResult(granted))
                    }
                },
            )
        }
    }
}
