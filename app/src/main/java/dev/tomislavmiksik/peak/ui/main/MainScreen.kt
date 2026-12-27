package dev.tomislavmiksik.peak.ui.main

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.ui.activity.ActivityScreen
import dev.tomislavmiksik.peak.ui.calculator.CalculatorRoute
import dev.tomislavmiksik.peak.ui.calculator.CalculatorScreen
import dev.tomislavmiksik.peak.ui.food.AddFoodScreen
import dev.tomislavmiksik.peak.ui.importexport.HevyImportScreen
import dev.tomislavmiksik.peak.ui.importexport.ImportExportScreen
import dev.tomislavmiksik.peak.ui.licenses.DataSourcesScreen
import dev.tomislavmiksik.peak.ui.licenses.LibrariesScreen
import dev.tomislavmiksik.peak.ui.licenses.LibraryLicenseScreen
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.ui.healthdetail.HealthDetailScreen
import dev.tomislavmiksik.peak.ui.home.HomeDestination
import dev.tomislavmiksik.peak.ui.home.HomeScreen
import dev.tomislavmiksik.peak.ui.meals.SavedMealsScreen
import dev.tomislavmiksik.peak.ui.regimen.MyRegimenScreen
import dev.tomislavmiksik.peak.ui.profile.ProfileScreen
import androidx.navigation.NavController
import androidx.navigation.toRoute
import dev.tomislavmiksik.peak.ui.base.ExitConfirmBackHandler
import dev.tomislavmiksik.peak.ui.base.components.BottomNavDestination
import dev.tomislavmiksik.peak.ui.base.components.PeakBottomNav
import dev.tomislavmiksik.peak.ui.nutrition.NutritionScreen
import dev.tomislavmiksik.peak.ui.progress.ProgressHistory
import dev.tomislavmiksik.peak.ui.progress.ProgressScreen
import dev.tomislavmiksik.peak.ui.progress.history.MeasurementHistoryScreen
import dev.tomislavmiksik.peak.ui.progress.history.WeightHistoryScreen
import dev.tomislavmiksik.peak.ui.progress.photos.PhotoCompareScreen
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    // Home's weight card opens Progress at the top; the bottom bar brings it back where it was (TOM-154).
    var progressToTop by rememberSaveable { mutableStateOf(false) }
    // Weight history's Log weight goes back to Progress, which opens New measurement (TOM-113).
    var logWeight by rememberSaveable { mutableStateOf(false) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val selectedTab = when {
        currentDestination?.hasRoute<ActivityRoute>() == true -> BottomNavDestination.Activity
        currentDestination?.hasRoute<NutritionRoute>() == true -> BottomNavDestination.Nutrition
        // A Nutrition setting, so the Nutrition tab.
        currentDestination?.hasRoute<MyRegimenRoute>() == true -> BottomNavDestination.Nutrition
        currentDestination?.hasRoute<SavedMealsRoute>() == true -> BottomNavDestination.Nutrition
        navBackStackEntry?.takeIf { it.destination.hasRoute<AddFoodRoute>() }
            ?.toRoute<AddFoodRoute>()?.let { it.fromNutrition || it.forMeal } == true -> BottomNavDestination.Nutrition
        currentDestination?.hasRoute<ProgressRoute>() == true -> BottomNavDestination.Progress
        currentDestination?.hasRoute<PhotoCompareRoute>() == true -> BottomNavDestination.Progress
        currentDestination?.hasRoute<WeightHistoryRoute>() == true -> BottomNavDestination.Progress
        currentDestination?.hasRoute<MeasurementHistoryRoute>() == true -> BottomNavDestination.Progress
        else -> BottomNavDestination.Home
    }

    // Home is the first screen: Back there asks before leaving. Elsewhere navigation handles it.
    ExitConfirmBackHandler(enabled = currentDestination?.hasRoute<HomeRoute>() == true)

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // The calculator is a step of its own, with its buttons at the bottom (TOM-125).
            if (currentDestination?.hasRoute<CalculatorRoute>() != true) {
                PeakBottomNav(
                    current = selectedTab,
                    onSelect = { destination ->
                        val onTabRoot = currentDestination?.hasRoute(destination.route::class) == true
                        when {
                            onTabRoot -> Unit
                            // Profile and the detail screens sit on top of Home and count as the
                            // Home tab, so going "to Home" from them means popping back to it.
                            selectedTab == BottomNavDestination.Home &&
                                destination == BottomNavDestination.Home ->
                                navController.popBackStack(HomeRoute, inclusive = false)

                            else -> navController.navigateToTab(destination)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier
                .padding(bottom = innerPadding.calculateBottomPadding())
                // The bottom bar's space counts as handled, so a screen's keyboard padding adds only
                // what the keyboard covers beyond it, with no gap above the keyboard (change 0024).
                .consumeWindowInsets(PaddingValues(bottom = innerPadding.calculateBottomPadding())),
            enterTransition = { fadeIn(animationSpec = tween(150)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    onNavigate = { destination ->
                        when (destination) {
                            HomeDestination.Activity -> navController.navigateToTab(BottomNavDestination.Activity)
                            HomeDestination.Nutrition -> navController.navigateToTab(BottomNavDestination.Nutrition)
                            HomeDestination.Weight -> {
                                progressToTop = true
                                navController.navigateToTab(BottomNavDestination.Progress)
                            }
                            HomeDestination.Profile -> navController.navigate(ProfileRoute)
                            HomeDestination.AddFood -> navController.navigate(AddFoodRoute(fromNutrition = false))
                            HomeDestination.Steps -> navController.navigate(HealthMetric.Steps.route)
                            HomeDestination.Sleep -> navController.navigate(HealthMetric.Sleep.route)
                            HomeDestination.HeartRate -> navController.navigate(HealthMetric.HeartRate.route)
                            HomeDestination.Energy -> navController.navigate(HealthMetric.Energy.route)
                        }
                    },
                )
            }
            composable<ActivityRoute> {
                ActivityScreen()
            }
            composable<NutritionRoute> {
                NutritionScreen(
                    onAddFood = { date ->
                        navController.navigate(AddFoodRoute(fromNutrition = true, date = date?.toString()))
                    },
                    onOpenMyRegimen = { navController.navigate(MyRegimenRoute) },
                    onOpenSavedMeals = { navController.navigate(SavedMealsRoute(it?.toString())) },
                )
            }
            composable<SavedMealsRoute> {
                SavedMealsScreen(
                    onBack = { navController.popBackStack() },
                    onLogged = { navController.popBackStack<SavedMealsRoute>(inclusive = true) },
                    onAddFood = { navController.navigate(AddFoodRoute(fromNutrition = false, forMeal = true)) },
                )
            }
            composable<ProgressRoute> {
                ProgressScreen(
                    scrollToTop = progressToTop,
                    onScrolledToTop = { progressToTop = false },
                    onAdjustBlocks = { navController.navigate(CalculatorRoute.fromTrend(it)) },
                    onComparePhotos = { navController.navigate(PhotoCompareRoute(it.name)) },
                    onOpenHistory = {
                        navController.navigate(
                            when (it) {
                                ProgressHistory.Weight -> WeightHistoryRoute
                                ProgressHistory.Measurements -> MeasurementHistoryRoute
                            },
                        )
                    },
                    logWeight = logWeight,
                    onLogWeightOpened = { logWeight = false },
                )
            }
            composable<WeightHistoryRoute> {
                WeightHistoryScreen(
                    onBack = { navController.popBackStack() },
                    onLogWeight = {
                        logWeight = true
                        navController.popBackStack<WeightHistoryRoute>(inclusive = true)
                    },
                )
            }
            composable<MeasurementHistoryRoute> {
                MeasurementHistoryScreen(onBack = { navController.popBackStack() })
            }
            composable<PhotoCompareRoute> {
                PhotoCompareScreen(onBack = { navController.popBackStack() })
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onOpenMyRegimen = { navController.navigate(MyRegimenRoute) },
                    onOpenImportExport = { navController.navigate(ImportExportRoute) },
                    onOpenDataSources = { navController.navigate(DataSourcesRoute) },
                    onOpenCalculator = { navController.navigate(CalculatorRoute(it)) },
                )
            }
            composable<DataSourcesRoute> {
                DataSourcesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLibraries = { navController.navigate(LibrariesRoute) },
                )
            }
            composable<LibrariesRoute> {
                LibrariesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLibrary = { navController.navigate(LibraryLicenseRoute(it)) },
                )
            }
            composable<LibraryLicenseRoute> {
                LibraryLicenseScreen(
                    id = it.toRoute<LibraryLicenseRoute>().id,
                    onBack = { navController.popBackStack() },
                )
            }
            composable<ImportExportRoute> {
                ImportExportScreen(
                    onBack = { navController.popBackStack() },
                    onFilePicked = { uri, source -> navController.navigate(HevyImportRoute(uri, source.name)) },
                )
            }
            composable<HevyImportRoute> {
                HevyImportScreen(
                    onBack = { navController.popBackStack(ImportExportRoute, inclusive = false) },
                    onSeeProgress = { navController.leaveImportFor(BottomNavDestination.Progress) },
                    onSeeNutrition = { navController.leaveImportFor(BottomNavDestination.Nutrition) },
                )
            }
            composable<AddFoodRoute> {
                AddFoodScreen(
                    onBack = { navController.popBackStack() },
                    onAdded = { navController.popBackStack() },
                )
            }
            composable<MyRegimenRoute> {
                MyRegimenScreen(
                    onBack = { navController.popBackStack() },
                    onCalculate = { navController.navigate(CalculatorRoute()) },
                )
            }
            composable<CalculatorRoute> {
                // Whatever opened it is right under it.
                CalculatorScreen(onClose = { navController.popBackStack<CalculatorRoute>(inclusive = true) })
            }
            composable<HealthDetailRoute> {
                HealthDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDay = { metric, day ->
                        navController.navigate(HealthDetailRoute(metric.name, day.toString()))
                    },
                )
            }
        }
    }
}

private fun NavController.navigateToTab(destination: BottomNavDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

// Back to Home first, dropping Profile → Import and export → the import screens, then the tab as
// the bottom bar opens it: Home then opens on Home, not on the import's Done screen (TOM-151, TOM-159).
private fun NavController.leaveImportFor(destination: BottomNavDestination) {
    popBackStack(HomeRoute, inclusive = false)
    navigateToTab(destination)
}

/** The detail screen of a number on Home, opened on Home's day. */
private val HealthMetric.route: HealthDetailRoute get() = HealthDetailRoute(name)

//region Previews
@Preview(showBackground = true)
@Composable
private fun MainScreen_preview() {
    PeakTheme {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                PeakBottomNav(
                    current = BottomNavDestination.Home,
                    onSelect = {}
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Text("Home Screen Content")
            }
        }
    }
}
//endregion
