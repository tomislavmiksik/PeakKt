package dev.tomislavmiksik.peak.ui.onboarding

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import dev.tomislavmiksik.peak.ui.placeholder.PlaceholderKind
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingGraph

@Serializable
data object OnboardingRoute

/**
 * [onOnboardingComplete] gets the screen to open on top of Home, if any: My regimen after Manual
 * (a placeholder until TOM-118).
 */
fun NavGraphBuilder.onboardingGraph(
    onOnboardingComplete: (openOnStart: PlaceholderKind?) -> Unit,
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
                onNavigateToMyRegimen = { onOnboardingComplete(PlaceholderKind.MyRegimen) },
                onLaunchPermissionRequest = { permissions ->
                    onLaunchPermissionRequest(permissions) { granted ->
                        viewModel.trySendAction(OnboardingAction.PermissionsResult(granted))
                    }
                },
            )
        }
    }
}
