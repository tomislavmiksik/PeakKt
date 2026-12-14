package dev.tomislavmiksik.peak.ui.main

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import dev.tomislavmiksik.peak.ui.base.components.BottomNavDestination
import dev.tomislavmiksik.peak.ui.placeholder.PlaceholderKind
import kotlinx.serialization.Serializable

@Serializable
data object MainGraph

@Serializable
data object MainRoute

@Serializable
data object HomeRoute

@Serializable
data object ActivityRoute

@Serializable
data object NutritionRoute

@Serializable
data object ProgressRoute

@Serializable
data object ProfileRoute

@Serializable
data class PlaceholderRoute(val kind: PlaceholderKind)

@Serializable
data object MyRegimenRoute

/** A screen opened on top of Home once, right after onboarding. */
enum class OpenOnStart { MyRegimen }

/** The route each bottom-bar tab opens. */
val BottomNavDestination.route: Any
    get() = when (this) {
        BottomNavDestination.Home -> HomeRoute
        BottomNavDestination.Activity -> ActivityRoute
        BottomNavDestination.Nutrition -> NutritionRoute
        BottomNavDestination.Progress -> ProgressRoute
    }

fun NavGraphBuilder.mainGraph(
    openOnStart: OpenOnStart? = null,
    onOpenedOnStart: () -> Unit = {},
) {
    navigation<MainGraph>(
        startDestination = MainRoute,
    ) {
        composable<MainRoute> {
            MainScreen(openOnStart = openOnStart, onOpenedOnStart = onOpenedOnStart)
        }
    }
}
