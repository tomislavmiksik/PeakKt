package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.home.HomeDestination
import dev.tomislavmiksik.peak.ui.home.model.TodayTiles
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** Sleep, Heart rate, Burned and Active. Each tile opens its own detail screen. */
@Composable
fun TodayTilesGrid(
    tiles: TodayTiles,
    onTileClick: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val noValue = stringResource(R.string.home_tile_no_value)
    val gap = dimensionResource(R.dimen.spacing_md)
    val description = stringResource(R.string.home_tiles_description)
    Column(
        modifier = modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            val hasSleep = tiles.sleepMinutes > 0
            TodayTile(
                label = stringResource(R.string.home_tile_sleep),
                icon = Icons.Outlined.Bedtime,
                tint = MaterialTheme.colorScheme.tertiary,
                value = if (hasSleep) {
                    stringResource(
                        R.string.home_tile_sleep_value,
                        tiles.sleepMinutes / MINUTES_PER_HOUR,
                        tiles.sleepMinutes % MINUTES_PER_HOUR,
                    )
                } else {
                    noValue
                },
                unit = if (hasSleep) stringResource(R.string.home_tile_sleep_unit) else null,
                supporting = if (hasSleep && tiles.sleepStart != null && tiles.sleepEnd != null) {
                    stringResource(R.string.home_tile_sleep_range, tiles.sleepStart, tiles.sleepEnd)
                } else {
                    stringResource(R.string.home_tile_sleep_empty)
                },
                onClick = { onTileClick(HomeDestination.Sleep) },
                modifier = Modifier.weight(1f),
            )
            val hasHeartRate = tiles.heartRate > 0
            TodayTile(
                label = stringResource(R.string.home_tile_heart_rate),
                icon = Icons.Outlined.FavoriteBorder,
                tint = MaterialTheme.colorScheme.error,
                value = if (hasHeartRate) tiles.heartRate.toString() else noValue,
                unit = stringResource(R.string.home_tile_bpm),
                supporting = stringResource(
                    if (hasHeartRate) R.string.home_tile_hr_sub else R.string.home_tile_hr_empty,
                ),
                onClick = { onTileClick(HomeDestination.HeartRate) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            val hasTotal = tiles.totalCalories > 0
            TodayTile(
                label = stringResource(R.string.home_tile_burned),
                icon = Icons.Outlined.LocalFireDepartment,
                tint = MaterialTheme.colorScheme.secondary,
                value = if (hasTotal) tiles.totalCalories.formatCount() else noValue,
                unit = stringResource(R.string.home_tile_kcal),
                // Active calories can exist without a total (not granted, or no records).
                supporting = if (hasTotal || tiles.activeCalories > 0) {
                    stringResource(R.string.home_tile_burned_sub, tiles.activeCalories.formatCount())
                } else {
                    stringResource(R.string.home_tile_burned_empty)
                },
                onClick = { onTileClick(HomeDestination.Energy) },
                modifier = Modifier.weight(1f),
            )
            TodayTile(
                label = stringResource(R.string.home_tile_active),
                icon = Icons.Outlined.FitnessCenter,
                tint = MaterialTheme.colorScheme.primary,
                value = tiles.activeMinutes.toString(),
                unit = stringResource(R.string.home_tile_min),
                supporting = if (tiles.workouts > 0) {
                    pluralStringResource(R.plurals.home_tile_workouts, tiles.workouts, tiles.workouts)
                } else {
                    stringResource(R.string.home_tile_active_empty)
                },
                onClick = { onTileClick(HomeDestination.Energy) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TodayTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    value: String,
    unit: String?,
    supporting: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeCard(
        modifier = modifier,
        onClick = onClick,
        clickLabel = stringResource(R.string.home_tile_detail, label),
        radius = dimensionResource(R.dimen.home_tile_radius),
        contentPadding = dimensionResource(R.dimen.home_card_padding_compact),
        verticalSpacing = dimensionResource(R.dimen.spacing_xs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_sm)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(dimensionResource(R.dimen.home_tile_icon)),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val unitStyle = MaterialTheme.typography.bodyMedium.toSpanStyle().copy(
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = buildAnnotatedString {
                append(value)
                if (unit != null) {
                    append(' ')
                    withStyle(SpanStyle().merge(unitStyle)) { append(unit) }
                }
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
        )
        Text(
            text = supporting,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private const val MINUTES_PER_HOUR = 60

//region Previews
@Preview(widthDp = 390)
@Composable
private fun TodayTilesGrid_default_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TodayTilesGrid(
                tiles = TodayTiles(
                    sleepMinutes = 432,
                    sleepStart = "23:40",
                    sleepEnd = "06:52",
                    heartRate = 58,
                    totalCalories = 2_140.0,
                    activeCalories = 620.0,
                    activeMinutes = 54,
                    workouts = 1,
                ),
                onTileClick = {},
                modifier = Modifier.padding(dimensionResource(R.dimen.padding_screen)),
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun TodayTilesGrid_noData_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TodayTilesGrid(
                tiles = TodayTiles.NoData,
                onTileClick = {},
                modifier = Modifier.padding(dimensionResource(R.dimen.padding_screen)),
            )
        }
    }
}
//endregion
