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

/** Import and export (TOM-150), from Profile. */
@Serializable
data object ImportExportRoute

/** Import from Hevy (TOM-150), with the file picked on Import and export. */
@Serializable
data class HevyImportRoute(val uri: String)

/** Add food (TOM-116); [fromNutrition] makes Nutrition today show "Added: …" when it returns. */
@Serializable
data class AddFoodRoute(val fromNutrition: Boolean)

/** The route each bottom-bar tab opens. */
val BottomNavDestination.route: Any
    get() = when (this) {
        BottomNavDestination.Home -> HomeRoute
        BottomNavDestination.Activity -> ActivityRoute
        BottomNavDestination.Nutrition -> NutritionRoute
        BottomNavDestination.Progress -> ProgressRoute
    }

fun NavGraphBuilder.mainGraph() {
    navigation<MainGraph>(
        startDestination = MainRoute,
    ) {
        composable<MainRoute> {
            MainScreen()
        }
    }
}
