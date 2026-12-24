package dev.tomislavmiksik.peak.ui.home.components

import android.text.format.DateUtils
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant

internal val homeHorizontalPadding: Modifier
    @Composable get() = Modifier.padding(horizontal = PeakSpacing.lg)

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
