package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.window.Dialog
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.base.localizedDateFormat
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/**
 * ◀ date ▶ under a screen's title (TOM-104): the arrows step a day, tapping the date opens
 * [MonthCalendarDialog]. Shared by Progress and Nutrition; [tag] prefixes the test IDs
 * (`<tag>-date-previous`, `<tag>-date`, `<tag>-date-next`). ▶ stops at [today].
 */
@Composable
fun DateSwitcher(
    date: LocalDate,
    today: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    onOpenCalendar: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        IconButton(
            onClick = { onDateChange(date.minusDays(1)) },
            modifier = Modifier.testTag("$tag-date-previous"),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.common_date_previous),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = PeakSpacing.touchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.common_date_open_calendar)) {
                    onOpenCalendar()
                }
                .testTag("$tag-date"),
        ) {
            Icon(
                Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = switcherDate(date, today),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        IconButton(
            onClick = { onDateChange(date.plusDays(1)) },
            enabled = date < today,
            modifier = Modifier.testTag("$tag-date-next"),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.common_date_next),
            )
        }
    }
}

/** "Today", "Yesterday", or "Sat, 12 Dec" (the year added outside the current one). */
@Composable
private fun switcherDate(date: LocalDate, today: LocalDate): String = when (date) {
    today -> stringResource(R.string.common_today)
    today.minusDays(1) -> stringResource(R.string.common_yesterday)
    else -> localizedDate(date, if (date.year == today.year) "EEEMMMd" else "EEEMMMdy")
}

/** What tapping a day in [MonthCalendar] does: pick one day, or the two ends of a range. */
enum class CalendarMode { Day, Range }

/**
 * The month calendar [DateSwitcher] opens, as a dialog. Days in [loggedDays] get a filled circle,
 * other past days an empty one; the [selected] day is in the weight tint; days after [today]
 * can't be picked. With [onSelectRange], a Day | Range switch lets the person tap two days and
 * apply them as a range instead (Progress's charts); without it only days can be picked.
 */
@Composable
fun MonthCalendarDialog(
    selected: LocalDate,
    today: LocalDate,
    loggedDays: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    onSelectRange: ((LocalDate, LocalDate) -> Unit)? = null,
) {
    var month by rememberSaveable { mutableStateOf(YearMonth.from(selected)) }
    var mode by rememberSaveable { mutableStateOf(CalendarMode.Day) }
    var start by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var end by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraExtraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.semantics { testTagsAsResourceId = true },
        ) {
            MonthCalendar(
                month = month,
                selected = selected,
                today = today,
                loggedDays = loggedDays,
                onMonthChange = { month = it },
                onSelect = { day ->
                    if (mode == CalendarMode.Day) {
                        onSelect(day)
                    } else {
                        val first = start
                        if (first == null || end != null) {
                            start = day
                            end = null
                        } else {
                            start = minOf(first, day)
                            end = maxOf(first, day)
                        }
                    }
                },
                onToday = { onSelect(today) },
                onDismiss = onDismiss,
                mode = mode,
                onModeChange = onSelectRange?.let { { new: CalendarMode -> mode = new } },
                rangeStart = start,
                rangeEnd = end,
                onClearRange = {
                    start = null
                    end = null
                },
                onApplyRange = {
                    val from = start
                    val to = end ?: start
                    if (from != null && to != null) onSelectRange?.invoke(from, to)
                },
            )
        }
    }
}

/** The dialog's content, on its own so previews and screenshots can draw it without a window. */
@Composable
fun MonthCalendar(
    month: YearMonth,
    selected: LocalDate,
    today: LocalDate,
    loggedDays: Set<LocalDate>,
    onMonthChange: (YearMonth) -> Unit,
    onSelect: (LocalDate) -> Unit,
    onToday: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    mode: CalendarMode = CalendarMode.Day,
    onModeChange: ((CalendarMode) -> Unit)? = null,
    rangeStart: LocalDate? = null,
    rangeEnd: LocalDate? = null,
    onClearRange: () -> Unit = {},
    onApplyRange: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val ranging = mode == CalendarMode.Range
    val range = if (ranging) CalendarRange(rangeStart, rangeEnd) else CalendarRange(null, null)
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = modifier
            .padding(PeakSpacing.lg)
            .testTag("calendar"),
    ) {
        onModeChange?.let { ModeSwitch(mode, it) }
        MonthHeader(month, today, onMonthChange)
        WeekdayNames(firstDay)
        monthWeeks(month, firstDay).forEach { week ->
            WeekRow(week, range, selected.takeUnless { ranging }, today, loggedDays, onSelect)
        }
        CalendarLegend()
        if (ranging && rangeStart != null) RangeText(rangeStart, rangeEnd)
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            if (ranging) {
                TextButton(onClick = onClearRange, modifier = Modifier.testTag("calendar-clear")) {
                    Text(stringResource(R.string.common_calendar_clear))
                }
                TextButton(
                    onClick = onApplyRange,
                    enabled = rangeStart != null,
                    modifier = Modifier.testTag("calendar-apply"),
                ) { Text(stringResource(R.string.common_calendar_apply)) }
            } else {
                TextButton(onClick = onToday, modifier = Modifier.testTag("calendar-today")) {
                    Text(stringResource(R.string.common_today))
                }
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("calendar-close")) {
                    Text(stringResource(R.string.common_close))
                }
            }
        }
    }
}

/** The two ends of a range being picked; both null outside Range mode. */
private data class CalendarRange(val start: LocalDate?, val end: LocalDate?) {
    fun contains(day: LocalDate?): Boolean =
        day != null && start != null && end != null && day >= start && day <= end

    fun isEnd(day: LocalDate?): Boolean = day != null && (day == start || day == end)
}

@Composable
private fun MonthHeader(month: YearMonth, today: LocalDate, onMonthChange: (YearMonth) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onMonthChange(month.minusMonths(1)) }, Modifier.testTag("calendar-previous")) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.common_calendar_previous_month),
            )
        }
        Text(
            text = month.atDay(1).format(localizedDateFormat("LLLLy")),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .testTag("calendar-month"),
        )
        IconButton(
            onClick = { onMonthChange(month.plusMonths(1)) },
            enabled = month < YearMonth.from(today),
            modifier = Modifier.testTag("calendar-next"),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.common_calendar_next_month),
            )
        }
    }
}

@Composable
private fun WeekdayNames(firstDay: DayOfWeek) {
    val locale = LocalConfiguration.current.locales[0]
    Row {
        for (offset in 0L until DAYS_IN_WEEK) {
            Text(
                text = firstDay.plus(offset).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * One week of day circles. A picked range is a band behind them in its own shade (so logged
 * days inside it still read as logged), one pill per week row, as round as the circles at its ends.
 */
@Composable
private fun WeekRow(
    week: List<LocalDate?>,
    range: CalendarRange,
    selected: LocalDate?,
    today: LocalDate,
    loggedDays: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
) {
    val band = MaterialTheme.colorScheme.secondaryContainer
    Row {
        week.forEachIndexed { column, day ->
            val inRange = range.contains(day)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .padding(vertical = PeakSpacing.xxs)
                    .then(if (inRange) Modifier.background(band, bandShape(week, column, range)) else Modifier)
                    .padding(horizontal = PeakSpacing.xxs),
            ) {
                if (day != null) {
                    DayCell(
                        day = day,
                        look = DayLook(
                            isSelected = day == selected || range.isEnd(day),
                            isToday = day == today,
                            isFuture = day > today,
                            isLogged = day in loggedDays,
                            inBand = inRange && !range.isEnd(day),
                        ),
                        onSelect = onSelect,
                    )
                }
            }
        }
    }
}

/** The band's piece behind one day: rounded where the range or the week row starts or ends. */
private fun bandShape(week: List<LocalDate?>, column: Int, range: CalendarRange): RoundedCornerShape {
    val day = week[column]
    val opens = day == range.start || column == 0 || day?.dayOfMonth == 1
    val closes = day == range.end || column == week.lastIndex || week.getOrNull(column + 1) == null
    return RoundedCornerShape(
        topStartPercent = if (opens) HALF else 0,
        bottomStartPercent = if (opens) HALF else 0,
        topEndPercent = if (closes) HALF else 0,
        bottomEndPercent = if (closes) HALF else 0,
    )
}

@Composable
private fun RangeText(start: LocalDate, end: LocalDate?) {
    val format = localizedDateFormat("yMMMd")
    Text(
        text = if (end == null || end == start) {
            stringResource(R.string.common_calendar_range_pick_end, start.format(format))
        } else {
            stringResource(R.string.common_calendar_range, start.format(format), end.format(format))
        },
        style = MaterialTheme.typography.titleSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calendar-range"),
    )
}

@Composable
private fun ModeSwitch(mode: CalendarMode, onModeChange: (CalendarMode) -> Unit) {
    val tint = PeakTheme.extendedColors.data.weight
    val modes = CalendarMode.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, item ->
            SegmentedButton(
                selected = item == mode,
                onClick = { onModeChange(item) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = tint.soft,
                    activeContentColor = tint.onSoft,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
                modifier = Modifier.testTag("calendar-mode-${item.name.lowercase()}"),
            ) {
                Text(
                    stringResource(
                        if (item == CalendarMode.Day) {
                            R.string.common_calendar_mode_day
                        } else {
                            R.string.common_calendar_mode_range
                        },
                    ),
                )
            }
        }
    }
}

/** How a day circle looks; the first that applies wins: selected, future, logged, in a range. */
private data class DayLook(
    val isSelected: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val isLogged: Boolean,
    val inBand: Boolean,
) {
    /** Only a plain past day with nothing logged gets the empty circle. */
    val isOutlined: Boolean get() = listOf(isFuture, isSelected, isLogged, inBand).none { it }
}

@Composable
private fun DayCell(day: LocalDate, look: DayLook, onSelect: (LocalDate) -> Unit) {
    val tint = PeakTheme.extendedColors.data.weight
    val scheme = MaterialTheme.colorScheme
    val (fill, text) = when {
        look.isSelected -> tint.color to tint.onColor
        look.isFuture -> null to scheme.onSurface.copy(alpha = FUTURE_ALPHA)
        look.isLogged -> tint.soft to tint.onSoft
        look.inBand -> null to scheme.onSecondaryContainer
        else -> null to scheme.onSurface
    }
    val logged = stringResource(R.string.common_calendar_logged)
    var cell = Modifier
        .fillMaxWidth()
        .aspectRatio(1f)
        .clip(CircleShape)
    if (fill != null) cell = cell.background(fill)
    if (look.isOutlined) cell = cell.border(PeakSpacing.outline, scheme.outlineVariant, CircleShape)
    if (look.isToday && !look.isSelected) cell = cell.border(PeakSpacing.selectedOutline, tint.color, CircleShape)
    Box(
        contentAlignment = Alignment.Center,
        modifier = cell
            .clickable(enabled = !look.isFuture, role = Role.Button) { onSelect(day) }
            .semantics {
                selected = look.isSelected
                if (look.isLogged) contentDescription = "${day.dayOfMonth}, $logged"
            }
            .testTag("calendar-day-${day.dayOfMonth}"),
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (look.isToday || look.isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = text,
        )
    }
}

@Composable
private fun CalendarLegend() {
    val tint = PeakTheme.extendedColors.data.weight
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.lg, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        LegendDot(Modifier.background(tint.soft), stringResource(R.string.common_calendar_logged))
        LegendDot(
            Modifier.border(PeakSpacing.outline, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            stringResource(R.string.common_calendar_nothing_logged),
        )
    }
}

@Composable
private fun LegendDot(look: Modifier, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .padding(PeakSpacing.xxs)
                .clip(CircleShape)
                .then(look)
                .padding(PeakSpacing.xs + PeakSpacing.xxs),
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The month's days in weeks starting on [firstDay]; null pads the first and last week. */
private fun monthWeeks(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate?>> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_IN_WEEK.toInt()) % DAYS_IN_WEEK.toInt()
    val days = List<LocalDate?>(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    return days.chunked(DAYS_IN_WEEK.toInt()).map { it + List(DAYS_IN_WEEK.toInt() - it.size) { null } }
}

private const val DAYS_IN_WEEK = 7L
private const val FUTURE_ALPHA = 0.38f
private const val HALF = 50

//region Previews
private val previewToday = LocalDate.of(2026, 12, 19)
private val previewLogged = (0L..40L).filter { it % 3 != 1L }.map { previewToday.minusDays(it) }.toSet()

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DateSwitcherTodayPreview() = PeakPreview {
    DateSwitcher(previewToday, previewToday, onDateChange = {}, onOpenCalendar = {}, tag = "preview")
}

@PreviewLightDark
@Composable
private fun DateSwitcherPastPreview() = PeakPreview {
    DateSwitcher(previewToday.minusDays(9), previewToday, onDateChange = {}, onOpenCalendar = {}, tag = "preview")
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MonthCalendarPreview() = PeakPreview {
    MonthCalendar(
        YearMonth.from(previewToday), previewToday.minusDays(9), previewToday, previewLogged,
        onMonthChange = {}, onSelect = {}, onToday = {}, onDismiss = {}, onModeChange = {},
    )
}

@PreviewLightDark
@Composable
private fun MonthCalendarRangePreview() = PeakPreview {
    MonthCalendar(
        YearMonth.from(previewToday), previewToday, previewToday, previewLogged,
        onMonthChange = {}, onSelect = {}, onToday = {}, onDismiss = {},
        mode = CalendarMode.Range, onModeChange = {},
        rangeStart = previewToday.minusDays(18), rangeEnd = previewToday.minusDays(9),
    )
}
//endregion
