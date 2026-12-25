package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.clockTime
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.iconSizedTo
import dev.tomislavmiksik.peak.ui.base.components.squareToContent
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.home.HomeDestination
import dev.tomislavmiksik.peak.ui.home.model.TodayTiles
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalTime

/** Sleep, Heart rate, Burned and Active. Each tile opens its own detail screen. */
@Composable
fun TodayTilesGrid(
    tiles: TodayTiles,
    onTileClick: (HomeDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val noValue = stringResource(R.string.home_tile_no_value)
    val data = PeakTheme.extendedColors.data
    val gap = PeakSpacing.md
    val description = stringResource(R.string.home_tiles_description)
    Column(
        modifier = modifier.semantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
            val hasSleep = tiles.sleepMinutes > 0
            TodayTile(
                label = stringResource(R.string.home_tile_sleep),
                icon = Icons.Outlined.Bedtime,
                family = data.sleep,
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
                    stringResource(
                        R.string.home_tile_sleep_range,
                        clockTime(tiles.sleepStart),
                        clockTime(tiles.sleepEnd),
                    )
                } else {
                    stringResource(R.string.home_tile_sleep_empty)
                },
                supportingTag = "home-sleep-times",
                note = if (hasSleep && tiles.sleepIsYesterdays) stringResource(R.string.common_yesterday) else null,
                onClick = { onTileClick(HomeDestination.Sleep) },
                modifier = Modifier.weight(1f),
            )
            val hasHeartRate = tiles.heartRate > 0
            TodayTile(
                label = stringResource(R.string.home_tile_heart_rate),
                icon = Icons.Outlined.FavoriteBorder,
                family = data.heart,
                value = if (hasHeartRate) tiles.heartRate.toString() else noValue,
                unit = stringResource(R.string.home_tile_bpm),
                supporting = stringResource(
                    if (hasHeartRate) R.string.home_tile_hr_sub else R.string.home_tile_hr_empty,
                ),
                onClick = { onTileClick(HomeDestination.HeartRate) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
            val hasTotal = tiles.totalCalories > 0
            TodayTile(
                label = stringResource(R.string.home_tile_burned),
                icon = Icons.Outlined.LocalFireDepartment,
                family = data.activity,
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
                family = data.activity,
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
    family: ColorFamily,
    value: String,
    unit: String?,
    supporting: String,
    supportingTag: String = "",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    PeakCard(
        modifier = modifier.fillMaxHeight(),
        onClick = onClick,
        clickLabel = stringResource(R.string.home_tile_detail, label),
        shape = MaterialTheme.shapes.large,
        verticalSpacing = PeakSpacing.xs,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            // A soft circle badge in the data's tint (TOM-146), sized by the icon and its padding.
            Surface(
                shape = CircleShape,
                color = family.soft,
                contentColor = family.onSoft,
            ) {
                Box(
                    modifier = Modifier
                        .squareToContent()
                        .padding(PeakSpacing.xs),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.iconSizedTo(MaterialTheme.typography.bodyMedium),
                    )
                }
            }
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
        // Its own line: "Yesterday 23:00 – 06:30" would read as last night's sleep.
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("home-sleep-day"),
            )
        }
        Text(
            text = supporting,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag(supportingTag),
        )
    }
}

private const val MINUTES_PER_HOUR = 60

//region Previews
private val previewTiles = TodayTiles(
    sleepMinutes = 432,
    sleepStart = LocalTime.of(23, 40),
    sleepEnd = LocalTime.of(6, 52),
    heartRate = 58,
    totalCalories = 2_140.0,
    activeCalories = 620.0,
    activeMinutes = 54,
    workouts = 1,
)

@Composable
private fun TilesPreview(tiles: TodayTiles) = PeakPreview {
    TodayTilesGrid(tiles = tiles, onTileClick = {}, modifier = Modifier.padding(PeakSpacing.lg))
}

@Preview(widthDp = 390)
@PreviewLightDark
@PreviewFontScale
@Composable
private fun TodayTilesGrid_default_preview() = TilesPreview(previewTiles)

@PreviewLightDark
@PreviewFontScale
@Preview(widthDp = 360, locale = "hr", fontScale = 2f)
@Composable
private fun TodayTilesGrid_yesterdaysSleep_preview() = TilesPreview(previewTiles.copy(sleepIsYesterdays = true))

@Preview(widthDp = 390)
@PreviewLightDark
@Composable
private fun TodayTilesGrid_noData_preview() = TilesPreview(TodayTiles.NoData)
//endregion
