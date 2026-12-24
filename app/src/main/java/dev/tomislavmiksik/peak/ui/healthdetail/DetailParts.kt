package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DetailPeriod
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.StatTile
import dev.tomislavmiksik.peak.ui.base.components.heightOfText
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.home.components.SkeletonBlock
import dev.tomislavmiksik.peak.ui.home.components.tabular
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.temporal.IsoFields

/** The period's name between arrows to the earlier and the later one, like Progress's date switcher. */
@Composable
internal fun PeriodSwitcher(
    period: DetailPeriod,
    range: DayRange,
    today: LocalDate,
    onEarlier: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        IconButton(onClick = onEarlier, modifier = Modifier.testTag("detail-previous")) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.detail_earlier),
            )
        }
        Text(
            text = periodName(period, range, today),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("detail-range"),
        )
        IconButton(
            onClick = onLater,
            enabled = range.end < today,
            modifier = Modifier.testTag("detail-next"),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.detail_later),
            )
        }
    }
}

/** "Today", "Tue, Dec 15"; "Week 51 · Dec 14 – Dec 20"; "December 2026". */
@Composable
internal fun periodName(period: DetailPeriod, range: DayRange, today: LocalDate): String = when (period) {
    DetailPeriod.Day -> when (range.start) {
        today -> stringResource(R.string.common_today)
        today.minusDays(1) -> stringResource(R.string.common_yesterday)
        else -> localizedDate(range.start, if (range.start.year == today.year) "EEEMMMd" else "EEEMMMdy")
    }

    DetailPeriod.Week -> stringResource(
        R.string.detail_week_range,
        stringResource(R.string.history_week, range.start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)),
        localizedDate(range.start, "MMMd"),
        localizedDate(range.end, if (range.end.year == today.year) "MMMd" else "yMMMd"),
    )

    DetailPeriod.Month -> localizedDate(range.start, "LLLLy")
}

/** The big number with its unit, and what it is over. */
@Composable
internal fun DetailHero(value: String, unit: String, caption: String?, modifier: Modifier = Modifier) {
    val unitStyle = MaterialTheme.typography.bodyLarge.toSpanStyle().copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
        Text(
            text = buildAnnotatedString {
                append(value)
                append(' ')
                withStyle(SpanStyle().merge(unitStyle)) { append(unit) }
            },
            style = MaterialTheme.typography.displaySmall.tabular(),
            modifier = Modifier.testTag("detail-value"),
        )
        caption?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("detail-caption"),
            )
        }
    }
}

/** "average of 4 days with data", and that today isn't over when it is one of them. */
@Composable
internal fun averageCaption(days: Set<LocalDate>, today: LocalDate): String {
    val average = pluralStringResource(R.plurals.detail_average_days, days.size, days.size)
    return if (today in days) stringResource(R.string.detail_average_with_today, average) else average
}

/** Three [tiles], a label and a value each. */
@Composable
internal fun DetailTiles(tiles: List<Pair<String, String>>, tint: ColorFamily, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = modifier.height(IntrinsicSize.Min),
    ) {
        tiles.forEachIndexed { index, (label, value) ->
            StatTile(label, value, tint, tag = "detail-tile-$index", Modifier.weight(1f))
        }
    }
}

/** One day of a week or month: its [value] on the right, [info] under the date. */
internal data class DayRow(val day: LocalDate, val value: String, val info: String?, val goalReached: Boolean = false)

/** The days with data, newest first; a tap opens the day. */
@Composable
internal fun DetailDays(rows: List<DayRow>, onOpenDay: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    DetailList(stringResource(R.string.detail_days), rows, modifier) { DayRowItem(it, onOpenDay) }
}

/** Rows on one card under a [title]. */
@Composable
internal fun <T> DetailList(
    title: String,
    rows: List<T>,
    modifier: Modifier = Modifier,
    row: @Composable (T) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = PeakSpacing.sm)
                .semantics { heading() },
        )
        Column(
            Modifier
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        ) {
            rows.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = PeakSpacing.lg))
                row(item)
            }
        }
    }
}

@Composable
private fun DayRowItem(row: DayRow, onOpenDay: (LocalDate) -> Unit) {
    val tag = "detail-day-${row.day}"
    DetailRow(
        title = localizedDate(row.day, "EEEEMMMd"),
        value = row.value,
        tag = tag,
        info = row.info,
        modifier = Modifier.clickable(role = Role.Button) { onOpenDay(row.day) },
    ) {
        if (row.goalReached) {
            val tint = PeakTheme.extendedColors.data.activity
            Text(
                text = stringResource(R.string.detail_goal),
                style = MaterialTheme.typography.labelMedium,
                color = tint.onSoft,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(tint.soft)
                    .padding(horizontal = PeakSpacing.sm, vertical = PeakSpacing.xs)
                    .testTag("$tag-goal"),
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A row of a [DetailList]: [info] under the [title], the [value] on the right and [trailing] after it. */
@Composable
internal fun DetailRow(
    title: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .heightIn(min = PeakSpacing.touchTarget)
            .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.md)
            .testTag(tag),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            info?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("$tag-info"),
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.tabular(),
            modifier = Modifier.testTag("$tag-value"),
        )
        trailing()
    }
}

/** A neutral note with an information icon; [content] goes under the text. */
@Composable
internal fun DetailNote(
    text: String,
    modifier: Modifier = Modifier,
    tag: String = "detail-note",
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(PeakSpacing.lg),
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag(tag))
            content()
        }
    }
}

/** Without past data, Health Connect may hold more for this period than it gives Peak. */
@Composable
internal fun HistoryNote(onAllow: () -> Unit, modifier: Modifier = Modifier) {
    DetailNote(stringResource(R.string.detail_history_note), modifier, tag = "detail-history-note") {
        TextButton(onClick = onAllow, modifier = Modifier.testTag("detail-history-allow")) {
            Text(stringResource(R.string.detail_history_allow))
        }
    }
}

/** The period has no data, which isn't the same as zero. */
@Composable
internal fun DetailEmptyCard(period: DetailPeriod, modifier: Modifier = Modifier) {
    HomeCard(modifier) {
        Text(
            text = stringResource(
                when (period) {
                    DetailPeriod.Day -> R.string.detail_empty_day
                    DetailPeriod.Week -> R.string.detail_empty_week
                    DetailPeriod.Month -> R.string.detail_empty_month
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("detail-empty"),
        )
    }
}

@Composable
internal fun DetailSkeleton(modifier: Modifier = Modifier) {
    val loading = stringResource(R.string.common_loading)
    HomeCard(
        modifier
            .semantics { contentDescription = loading }
            .testTag("detail-loading"),
    ) {
        SkeletonBlock(
            Modifier
                .fillMaxWidth(SKELETON_NUMBER_WIDTH)
                .heightOfText(MaterialTheme.typography.displaySmall),
        )
        SkeletonBlock(
            Modifier
                .fillMaxWidth()
                .aspectRatio(SKELETON_CHART_RATIO),
        )
    }
}

private const val SKELETON_NUMBER_WIDTH = 0.5f
private const val SKELETON_CHART_RATIO = 1.5f


//region Previews
private val previewToday = LocalDate.of(2026, 12, 24)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeriodSwitcherPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        DetailPeriod.entries.forEach { period ->
            PeriodSwitcher(period, period.range(previewToday), previewToday, onEarlier = {}, onLater = {})
        }
        val past = previewToday.minusDays(9)
        PeriodSwitcher(DetailPeriod.Day, DetailPeriod.Day.range(past), previewToday, onEarlier = {}, onLater = {})
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailHeroPreview() = PeakPreview {
    HomeCard(Modifier.padding(PeakSpacing.lg)) {
        DetailHero("9,840", "a day", averageCaption(setOf(previewToday, previewToday.minusDays(1)), previewToday))
        DetailTiles(
            listOf("Total" to "68,880", "Best day" to "13,204", "Goal days" to "3 of 7"),
            PeakTheme.extendedColors.data.activity,
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailDaysPreview() = PeakPreview {
    DetailDays(
        rows = listOf(
            DayRow(previewToday, "6,776", "4.9 km · so far"),
            DayRow(previewToday.minusDays(1), "13,204", "9.6 km", goalReached = true),
            DayRow(previewToday.minusDays(2), "8,420", null),
        ),
        onOpenDay = {},
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailListPreview() = PeakPreview {
    DetailList(
        title = "Naps",
        rows = listOf("13:00 – 13:30" to "30 min", "18:00 – 18:40" to "40 min"),
        modifier = Modifier.padding(PeakSpacing.lg),
    ) { (times, length) -> DetailRow(title = times, value = length, tag = "") }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailNotesPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        DetailNote(stringResource(R.string.detail_steps_note))
        HistoryNote(onAllow = {})
        DetailEmptyCard(DetailPeriod.Week)
    }
}

@PreviewLightDark
@Composable
private fun DetailSkeletonPreview() = PeakPreview { DetailSkeleton(Modifier.padding(PeakSpacing.lg)) }
//endregion
