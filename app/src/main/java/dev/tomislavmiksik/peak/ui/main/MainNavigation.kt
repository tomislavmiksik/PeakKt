package dev.tomislavmiksik.peak.ui.main

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import dev.tomislavmiksik.peak.ui.base.components.BottomNavDestination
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

/**
 * A detail screen behind one of Home's Health Connect numbers (TOM-155): [metric] is a `HealthMetric` name,
 * [day] the day it opens on (ISO), or null for today.
 */
@Serializable
data class HealthDetailRoute(val metric: String, val day: String? = null)

@Serializable
data object MyRegimenRoute

/** Data sources and licenses (TOM-139), from Profile. */
@Serializable
data object DataSourcesRoute

/** Open source licenses, from Data sources and licenses. */
@Serializable
data object LibrariesRoute

/** One library's license; [id] is an `OpenSourceLibrary` ID. */
@Serializable
data class LibraryLicenseRoute(val id: String)

/** Import and export (TOM-150), from Profile. */
@Serializable
data object ImportExportRoute

/**
 * Import from Hevy (TOM-150) or from a Peak export (TOM-151), with the file picked on Import and
 * export. [source] is an `ImportSource` name.
 */
@Serializable
data class HevyImportRoute(val uri: String, val source: String = "HEVY")

/**
 * Add food (TOM-116); [fromNutrition] makes Nutrition show "Added: …" when it returns. [date] is
 * the past day Nutrition shows (ISO, TOM-152), or null to add to today. [forMeal] hands the food to the
 * meal editor instead of logging it (TOM-117).
 */
@Serializable
data class AddFoodRoute(val fromNutrition: Boolean, val date: String? = null, val forMeal: Boolean = false)

/** Saved meals (TOM-117); [date] is the past day Nutrition shows (ISO), or null to log to today. */
@Serializable
data class SavedMealsRoute(val date: String? = null)

/** Two progress photos next to each other (TOM-113); [angle] is a `PhotoAngle` name. */
@Serializable
data class PhotoCompareRoute(val angle: String)

/** Weight history and Measurement history (TOM-113), from Progress's cards. */
@Serializable
data object WeightHistoryRoute

@Serializable
data object MeasurementHistoryRoute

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
