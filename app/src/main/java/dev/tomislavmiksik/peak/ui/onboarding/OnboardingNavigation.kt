package dev.tomislavmiksik.peak.ui.onboarding

import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.regimen.MyRegimenScreen
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingGraph

@Serializable
data object OnboardingRoute

/** My regimen opened by Manual on step 2: still onboarding, so no bottom bar. */
@Serializable
data object OnboardingRegimenRoute

fun NavGraphBuilder.onboardingGraph(
    navController: NavController,
    onOnboardingComplete: () -> Unit,
    onLaunchPermissionRequest: (Set<String>, (Set<String>) -> Unit) -> Unit,
) {
    navigation<OnboardingGraph>(
        startDestination = OnboardingRoute,
    ) {
        composable<OnboardingRoute> {
            val viewModel: OnboardingViewModel = hiltViewModel()

            OnboardingRouteScreen(
                viewModel = viewModel,
                onNavigateToHome = onOnboardingComplete,
                onNavigateToMyRegimen = { navController.navigate(OnboardingRegimenRoute) },
                onLaunchPermissionRequest = { permissions ->
                    onLaunchPermissionRequest(permissions) { granted ->
                        viewModel.trySendAction(OnboardingAction.PermissionsResult(granted))
                    }
                },
            )
        }
        composable<OnboardingRegimenRoute> { entry ->
            // Step 2's ViewModel, so Done finishes onboarding and Back finds the calculator as it was.
            val parent = remember(entry) { navController.getBackStackEntry(OnboardingRoute) }
            val onboarding: OnboardingViewModel = hiltViewModel(parent)
            EventsEffect(onboarding) { event ->
                if (event == OnboardingEvent.NavigateToHome) onOnboardingComplete()
            }
            MyRegimenScreen(
                onBack = { navController.popBackStack() },
                onDone = { onboarding.trySendAction(OnboardingAction.ManualDone) },
            )
        }
    }
}
