package dev.tomislavmiksik.peak.ui.base.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.ui.graphics.vector.ImageVector
import dev.tomislavmiksik.peak.R

/** The four top-level tabs, in the order the bottom bar shows them. */
enum class BottomNavDestination(
    val icon: ImageVector,
    @StringRes val labelRes: Int,
    val testTag: String,
) {
    Home(Icons.Default.Home, R.string.nav_home, "nav-home"),
    Activity(Icons.AutoMirrored.Filled.DirectionsRun, R.string.nav_activity, "nav-activity"),
    Nutrition(Icons.Default.Restaurant, R.string.nav_nutrition, "nav-nutrition"),
    Progress(Icons.AutoMirrored.Filled.TrendingUp, R.string.nav_progress, "nav-progress"),
}
