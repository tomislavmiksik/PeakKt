package dev.tomislavmiksik.peak.ui.home.components

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import dev.tomislavmiksik.peak.R
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant

/** White rounded card used by every Home section. Clickable when [onClick] is set. */
@Composable
fun HomeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    radius: Dp = dimensionResource(R.dimen.home_card_radius),
    contentPadding: Dp = dimensionResource(R.dimen.home_card_padding),
    verticalSpacing: Dp = dimensionResource(R.dimen.spacing_lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content,
    )
}

/** Grey placeholder block for loading skeletons. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(dimensionResource(R.dimen.home_chip_radius)))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}

internal val homeHorizontalPadding: Modifier
    @Composable get() = Modifier.padding(horizontal = dimensionResource(R.dimen.padding_screen))

/** Card titles: 16/24, semibold. */
internal val cardTitleStyle: TextStyle
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)

/** Big numbers with tabular figures so they don't jump while animating. */
internal fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

internal fun Long.formatCount(): String = NumberFormat.getIntegerInstance().format(this)

internal fun Double.formatCount(): String = NumberFormat.getIntegerInstance().format(this)

internal fun Double.formatDecimal(digits: Int = 1): String =
    NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = digits
        maximumFractionDigits = digits
    }.format(this)

@Composable
internal fun formatDuration(minutes: Long): String {
    val hours = minutes / MINUTES_PER_HOUR
    val rest = minutes % MINUTES_PER_HOUR
    return if (hours > 0) {
        stringResource(R.string.home_duration_hours_minutes, hours, rest)
    } else {
        stringResource(R.string.home_duration_minutes, rest)
    }
}

/** "4 min. ago", "2 hr. ago", or null when it was under a minute ago. */
internal fun relativeAge(time: Instant, now: Instant = Instant.now()): String? {
    if (Duration.between(time, now) < Duration.ofMinutes(1)) return null
    return DateUtils.getRelativeTimeSpanString(
        time.toEpochMilli(),
        now.toEpochMilli(),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
}

private const val MINUTES_PER_HOUR = 60
