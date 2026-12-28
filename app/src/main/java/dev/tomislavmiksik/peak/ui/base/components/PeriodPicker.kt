package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate
import java.time.temporal.IsoFields

/**
 * The date bar (TOM-165): the day or period in words between arrows that move by one of it. A tap on the words
 * opens [CalendarDialog] with [choices], the screen's periods, above the calendar; without any, only a day is
 * picked. Test IDs are `<tag>-date`, `<tag>-date-text`, `<tag>-date-previous` and `<tag>-date-next`.
 */
@Composable
fun PeriodPicker(
    selection: PeriodSelection,
    today: LocalDate,
    onSelect: (PeriodSelection) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    choices: List<Period> = emptyList(),
    /** Days with entries, for the calendar's circles; null when the screen doesn't know. */
    loggedDays: Set<LocalDate>? = null,
    /** Where All starts. */
    firstDay: LocalDate? = loggedDays?.minOrNull(),
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val isDay = selection.period == Period.Day
    val earlier = selection.earlier()
    val later = selection.later(today)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Arrow(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            label = if (isDay) R.string.common_date_previous else R.string.common_period_earlier,
            tag = "$tag-date-previous",
            onClick = earlier?.let { { onSelect(it) } },
        )
        val period = periodName(selection.period)
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = PeakSpacing.touchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.common_date_open_calendar)) {
                    isOpen = true
                }
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    if (choices.isNotEmpty()) stateDescription = period
                }
                .testTag("$tag-date"),
        ) {
            Icon(
                Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = periodText(selection.period, selection.range(firstDay), today),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .testTag("$tag-date-text"),
            )
        }
        Arrow(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            label = if (isDay) R.string.common_date_next else R.string.common_period_later,
            tag = "$tag-date-next",
            onClick = later?.let { { onSelect(it) } },
        )
    }
    if (isOpen) {
        CalendarDialog(selection, today, onSelect, onDismiss = { isOpen = false }, choices, loggedDays, firstDay)
    }
}

/** Off without [onClick]. */
@Composable
private fun Arrow(icon: ImageVector, label: Int, tag: String, onClick: (() -> Unit)?) {
    IconButton(onClick = onClick ?: {}, enabled = onClick != null, modifier = Modifier.testTag(tag)) {
        Icon(icon, contentDescription = stringResource(label))
    }
}

/**
 * A day to pick in a sheet (TOM-165): a button that reads it and opens the calendar. Test IDs are [tag] and
 * `<tag>-value`.
 */
@Composable
fun DayPicker(
    day: LocalDate,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    text: String = dayText(day, today),
    loggedDays: Set<LocalDate>? = null,
    enabled: Boolean = true,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { isOpen = true },
        enabled = enabled,
        modifier = modifier
            .heightIn(min = PeakSpacing.touchTarget)
            .testTag(tag),
    ) {
        Icon(Icons.Outlined.CalendarMonth, contentDescription = stringResource(R.string.common_change_date))
        Text(
            text = text,
            modifier = Modifier
                .padding(start = PeakSpacing.sm)
                .testTag("$tag-value"),
        )
    }
    if (isOpen) {
        CalendarDialog(
            selection = PeriodSelection(Period.Day, day),
            today = today,
            onSelect = { onSelect(it.day) },
            onDismiss = { isOpen = false },
            loggedDays = loggedDays,
        )
    }
}

/** "Today"; "Week 51 · Dec 14 – Dec 20"; "December 2026"; "Sep 24 – Dec 24". */
@Composable
fun periodText(period: Period, range: DayRange, today: LocalDate): String = when {
    period == Period.Month -> localizedDate(range.start, "LLLLy")
    range.start == range.end -> dayText(range.end, today)
    else -> {
        val days = daysText(range, today)
        if (period == Period.Week) {
            val week = stringResource(R.string.history_week, range.start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
            stringResource(R.string.common_period_week_days, week, days)
        } else {
            days
        }
    }
}

/** "Sep 24 – Dec 24" this year, "Sep 24 – Dec 24, 2025", or "Dec 24, 2025 – Dec 24, 2026". */
@Composable
fun daysText(range: DayRange, today: LocalDate): String {
    val sameYear = range.start.year == range.end.year
    return stringResource(
        R.string.common_calendar_range,
        localizedDate(range.start, if (sameYear) "MMMd" else "yMMMd"),
        localizedDate(range.end, if (sameYear && range.end.year == today.year) "MMMd" else "yMMMd"),
    )
}

/** "Today", "Yesterday", or "Sat, Dec 12", with the year outside the current one. */
@Composable
fun dayText(day: LocalDate, today: LocalDate): String = when (day) {
    today -> stringResource(R.string.common_today)
    today.minusDays(1) -> stringResource(R.string.common_yesterday)
    else -> localizedDate(day, if (day.year == today.year) "EEEMMMd" else "EEEMMMdy")
}

/** What a period's chip reads. */
@Composable
internal fun periodLabel(period: Period): String = stringResource(
    when (period) {
        Period.Day -> R.string.common_period_day
        Period.Week -> R.string.common_period_week
        Period.Month -> R.string.common_period_month
        Period.LastMonth -> R.string.common_period_last_month
        Period.LastQuarter -> R.string.common_period_last_quarter
        Period.LastHalf -> R.string.common_period_last_half
        Period.LastYear -> R.string.common_period_last_year
        Period.All -> R.string.common_period_all
        Period.Custom -> R.string.common_period_custom
    },
)

/** The period in full, for TalkBack: "last 3 months" for the chip "3M". */
@Composable
fun periodName(period: Period): String = when (period) {
    Period.LastMonth -> stringResource(R.string.common_period_last_month_name)
    Period.LastQuarter -> stringResource(R.string.common_period_last_quarter_name)
    Period.LastHalf -> stringResource(R.string.common_period_last_half_name)
    Period.LastYear -> stringResource(R.string.common_period_last_year_name)
    Period.All -> stringResource(R.string.common_period_all_name)
    else -> periodLabel(period)
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeriodPickerPreview() = PeakPreview {
    val today = LocalDate.of(2026, 12, 24)
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        listOf(
            PeriodSelection(Period.Day, today),
            PeriodSelection(Period.Day, today.minusDays(9)),
            PeriodSelection(Period.Week, today.minusWeeks(1)),
            PeriodSelection(Period.Month, today),
            PeriodSelection(Period.LastQuarter, today),
            PeriodSelection(Period.LastYear, today.minusYears(1)),
            PeriodSelection(Period.All, today),
        ).forEach {
            PeriodPicker(it, today, onSelect = {}, tag = "preview", loggedDays = setOf(today.minusDays(400)))
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DayPickerPreview() = PeakPreview {
    val today = LocalDate.of(2026, 12, 24)
    Column(Modifier.padding(PeakSpacing.lg)) {
        DayPicker(today, today, onSelect = {}, tag = "preview")
        DayPicker(today.minusDays(9), today, onSelect = {}, tag = "preview", enabled = false)
    }
}
//endregion
