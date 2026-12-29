package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.ui.base.localizedDateFormat
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/**
 * What a tap on a date opens (TOM-165): the screen's [choices] of period as chips, and a month calendar. A chip
 * changes the period at once and the dialog stays, so its last day can be picked too; a day, Today and Apply close
 * it. [Period.Custom] turns the calendar to picking two days. A swipe or an arrow changes only the month shown.
 * [loggedDays] get a filled circle and other past days an empty one; null when the screen doesn't know them.
 */
@Composable
fun CalendarDialog(
    selection: PeriodSelection,
    today: LocalDate,
    onSelect: (PeriodSelection) -> Unit,
    onDismiss: () -> Unit,
    choices: List<Period> = emptyList(),
    loggedDays: Set<LocalDate>? = null,
    /** Where [Period.All] starts. */
    firstDay: LocalDate? = loggedDays?.minOrNull(),
) {
    val shown = selection.range(firstDay)
    val months = rememberMonths(minOf(shown.end, today), today)
    var isRanging by rememberSaveable { mutableStateOf(selection.period == Period.Custom) }
    var start by rememberSaveable { mutableStateOf(shown.start.takeIf { isRanging }) }
    var end by rememberSaveable { mutableStateOf(shown.end.takeIf { isRanging }) }

    fun close(new: PeriodSelection) {
        onSelect(new)
        onDismiss()
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraExtraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.semantics { testTagsAsResourceId = true },
        ) {
            CalendarDialogContent(
                months = months,
                marked = if (isRanging) MarkedDays(start, end, isRanging = true) else selection.marked(shown, today),
                today = today,
                loggedDays = loggedDays,
                onSelect = { day ->
                    val first = start
                    when {
                        !isRanging -> close(selection.copy(day = day))
                        first == null || end != null -> {
                            start = day
                            end = null
                        }
                        else -> {
                            start = minOf(first, day)
                            end = maxOf(first, day)
                        }
                    }
                },
                onToday = { close(selection.copy(day = today)) },
                onDismiss = onDismiss,
                chips = {
                    PeriodChips(choices, if (isRanging) Period.Custom else selection.period) { period ->
                        isRanging = period == Period.Custom
                        start = null
                        end = null
                        if (!isRanging) onSelect(selection.changedTo(period, today))
                    }
                },
                onClearRange = {
                    start = null
                    end = null
                },
                onApplyRange = {
                    start?.let { close(PeriodSelection(Period.Custom, day = end ?: it, customStart = it)) }
                },
            )
        }
    }
}

/** The calendar's months as pages, open on the one with [day]; the last is the current month. */
@Composable
private fun rememberMonths(day: LocalDate, today: LocalDate, offset: Float = 0f): PagerState =
    rememberPagerState(YearMonth.from(day).toCalendarPage(), offset) { YearMonth.from(today).toCalendarPage() + 1 }

/** The days the calendar marks: a band from [start] to [end], solid on [solid]. */
private data class MarkedDays(
    val start: LocalDate?,
    val end: LocalDate?,
    val isRanging: Boolean = false,
    val solid: Set<LocalDate?> = setOf(start, end),
) {
    fun contains(day: LocalDate?): Boolean =
        day != null && start != null && end != null && start < end && day in start..end
}

/** The period's days up to [today], solid on its last one; a week or a calendar month is only a band. */
private fun PeriodSelection.marked(range: DayRange, today: LocalDate): MarkedDays {
    val isWhole = period == Period.Week || period == Period.Month
    val end = minOf(range.end, today)
    return MarkedDays(range.start, end, solid = if (isWhole) emptySet() else setOf(end))
}

/** The screen's periods; they wrap to a second line in a large font. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodChips(choices: List<Period>, selected: Period, onSelect: (Period) -> Unit) {
    if (choices.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth(),
    ) {
        choices.forEach {
            PillChip(
                label = periodLabel(it),
                selected = it == selected,
                onClick = { onSelect(it) },
                tag = "calendar-period-${it.tag}",
                spoken = periodName(it),
                isNarrow = true,
            )
        }
    }
}

private val Period.tag: String
    get() = when (this) {
        Period.LastMonth -> "1m"
        Period.LastQuarter -> "3m"
        Period.LastHalf -> "6m"
        Period.LastYear -> "1y"
        else -> name.lowercase()
    }

/** The dialog's content, on its own so previews can draw it without a window. */
@Composable
private fun CalendarDialogContent(
    months: PagerState,
    marked: MarkedDays,
    today: LocalDate,
    loggedDays: Set<LocalDate>?,
    onSelect: (LocalDate) -> Unit,
    onToday: () -> Unit,
    onDismiss: () -> Unit,
    chips: @Composable () -> Unit,
    onClearRange: () -> Unit,
    onApplyRange: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier
            // A large font can need more than a small phone's height.
            .verticalScroll(rememberScrollState())
            // Narrow at the sides, so five chips fit on a line on most phones.
            .padding(horizontal = PeakSpacing.md, vertical = PeakSpacing.lg)
            .testTag("calendar"),
    ) {
        chips()
        MonthHeader(months)
        WeekdayNames(firstDay)
        HorizontalPager(months, pageSpacing = PeakSpacing.md) { page ->
            Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                monthWeeks(calendarMonth(page), firstDay).forEach { week ->
                    WeekRow(week, marked, today, loggedDays, onSelect)
                }
            }
        }
        if (loggedDays != null) CalendarLegend()
        if (marked.isRanging && marked.start != null) RangeText(marked.start, marked.end)
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            if (marked.isRanging) {
                DialogButton(R.string.common_calendar_clear, "calendar-clear", onClearRange)
                DialogButton(R.string.common_calendar_apply, "calendar-apply", onApplyRange, marked.start != null)
            } else {
                DialogButton(R.string.common_today, "calendar-today", onToday)
                DialogButton(R.string.common_close, "calendar-close", onDismiss)
            }
        }
    }
}

@Composable
private fun DialogButton(label: Int, tag: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.testTag(tag)) { Text(stringResource(label)) }
}

@Composable
private fun MonthHeader(months: PagerState) {
    val scope = rememberCoroutineScope()
    // From where the pager is heading, so quick taps each count.
    fun move(by: Int) {
        scope.launch { months.animateScrollToPage(months.targetPage + by) }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { move(-1) }, Modifier.testTag("calendar-previous")) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.common_calendar_previous_month),
            )
        }
        Text(
            text = calendarMonth(months.currentPage).atDay(1).format(localizedDateFormat("LLLLy")),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .testTag("calendar-month"),
        )
        IconButton(
            onClick = { move(1) },
            enabled = months.canScrollForward,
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
 * One week of day circles. The period is an outlined band around them, one pill per week row: without a fill of its
 * own, so logged days look the same inside it, outside it and in the legend.
 */
@Composable
private fun WeekRow(
    week: List<LocalDate?>,
    marked: MarkedDays,
    today: LocalDate,
    loggedDays: Set<LocalDate>?,
    onSelect: (LocalDate) -> Unit,
) {
    val band = MaterialTheme.colorScheme.outline
    val inBand = week.indices.filter { marked.contains(week[it]) }
    Row(
        Modifier.drawBehind {
            if (inBand.isEmpty()) return@drawBehind
            val line = PeakSpacing.outline.toPx()
            val column = size.width / week.size
            val height = size.height - line
            drawRoundRect(
                color = band,
                topLeft = Offset(column * inBand.first() + line / 2, line / 2),
                size = Size(column * inBand.size - line, height),
                cornerRadius = CornerRadius(height / 2),
                style = Stroke(line),
            )
        },
    ) {
        week.forEach { day ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .padding(PeakSpacing.xxs),
            ) {
                if (day != null) {
                    DayCell(
                        day = day,
                        look = DayLook(
                            isSelected = day in marked.solid,
                            isToday = day == today,
                            isFuture = day > today,
                            isLogged = loggedDays != null && day in loggedDays,
                            isEmpty = loggedDays != null && day !in loggedDays,
                            inBand = marked.contains(day),
                        ),
                        onSelect = onSelect,
                    )
                }
            }
        }
    }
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

/** How a day circle looks; the first that applies wins: selected, future, logged. */
private data class DayLook(
    val isSelected: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val isLogged: Boolean,
    val isEmpty: Boolean,
    val inBand: Boolean,
) {
    /** Only a plain past day with nothing logged gets the empty circle. */
    val isOutlined: Boolean get() = isEmpty && !isFuture && !isSelected && !inBand
}

@Composable
private fun DayCell(day: LocalDate, look: DayLook, onSelect: (LocalDate) -> Unit) {
    val tint = PeakTheme.extendedColors.data.weight
    val scheme = MaterialTheme.colorScheme
    val (fill, text) = when {
        look.isSelected -> tint.color to tint.onColor
        look.isFuture -> null to scheme.onSurface.copy(alpha = FUTURE_ALPHA)
        look.isLogged -> tint.soft to tint.onSoft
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

private const val FUTURE_ALPHA = 0.38f

//region Previews
private val previewToday = LocalDate.of(2026, 12, 19)
private val previewLogged = (0L..40L).filter { it % 3 != 1L }.map { previewToday.minusDays(it) }.toSet()

@Composable
private fun CalendarPreview(
    selection: PeriodSelection,
    choices: List<Period> = emptyList(),
    loggedDays: Set<LocalDate>? = previewLogged,
    swiped: Float = 0f,
) = PeakPreview {
    val range = selection.range(loggedDays?.min())
    val isRanging = selection.period == Period.Custom
    CalendarDialogContent(
        months = rememberMonths(minOf(range.end, previewToday), previewToday, swiped),
        marked = if (isRanging) MarkedDays(range.start, range.end, true) else selection.marked(range, previewToday),
        today = previewToday,
        loggedDays = loggedDays,
        onSelect = {},
        onToday = {},
        onDismiss = {},
        chips = { PeriodChips(choices, selection.period, onSelect = {}) },
        onClearRange = {},
        onApplyRange = {},
    )
}

private val previewChoices = listOf(Period.LastMonth, Period.LastQuarter, Period.LastYear, Period.All, Period.Custom)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalendarPeriodPreview() =
    CalendarPreview(PeriodSelection(Period.LastMonth, previewToday.minusDays(2)), previewChoices)

@PreviewLightDark
@Composable
private fun CalendarRangePreview() = CalendarPreview(
    PeriodSelection(Period.Custom, previewToday.minusDays(9), customStart = previewToday.minusDays(18)),
    previewChoices,
)

/** Between November and December, with a range over both. */
@PreviewLightDark
@Composable
private fun CalendarSwipePreview() = CalendarPreview(
    PeriodSelection(Period.Custom, previewToday.minusDays(9), customStart = previewToday.minusDays(28)),
    previewChoices,
    swiped = -0.4f,
)

@PreviewLightDark
@Composable
private fun CalendarWeekPreview() = CalendarPreview(
    PeriodSelection(Period.Week, previewToday),
    listOf(Period.Day, Period.Week, Period.Month),
    loggedDays = null,
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun CalendarDayPreview() = CalendarPreview(PeriodSelection(Period.Day, previewToday.minusDays(9)))
//endregion
