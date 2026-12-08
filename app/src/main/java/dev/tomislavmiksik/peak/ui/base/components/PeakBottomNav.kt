package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R

/**
 * The bottom bar: Home, Activity, Nutrition, Progress. Draws no insets of its own; the
 * `Scaffold` that hosts it pads it above the system navigation bar.
 */
@Composable
fun PeakBottomNav(
    current: BottomNavDestination,
    onSelect: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        windowInsets = WindowInsets(0),
    ) {
        BottomNavDestination.entries.forEach { destination ->
            val label = stringResource(destination.labelRes)
            NavigationBarItem(
                selected = current == destination,
                alwaysShowLabel = true,
                onClick = { onSelect(destination) },
                modifier = Modifier.testTag(destination.testTag),
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                // The label below reads the item; the icon would only repeat it to TalkBack.
                icon = { Icon(imageVector = destination.icon, contentDescription = null) },
                label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakBottomNavHomePreview() = PeakPreview {
    PeakBottomNav(current = BottomNavDestination.Home, onSelect = {})
}

@PreviewLightDark
@Composable
private fun PeakBottomNavActivityPreview() = PeakPreview {
    PeakBottomNav(current = BottomNavDestination.Activity, onSelect = {})
}

@PreviewLightDark
@Composable
private fun PeakBottomNavNutritionPreview() = PeakPreview {
    PeakBottomNav(current = BottomNavDestination.Nutrition, onSelect = {})
}

@PreviewLightDark
@Composable
private fun PeakBottomNavProgressPreview() = PeakPreview {
    PeakBottomNav(current = BottomNavDestination.Progress, onSelect = {})
}
//endregion
