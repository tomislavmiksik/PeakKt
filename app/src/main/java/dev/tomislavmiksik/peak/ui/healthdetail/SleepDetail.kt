package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.LONG_SLEEP
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.core.domain.model.Sleep
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepRangeReport
import dev.tomislavmiksik.peak.core.domain.model.SleepStage
import dev.tomislavmiksik.peak.core.domain.model.isLong
import dev.tomislavmiksik.peak.ui.base.clockTime
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.home.components.formatDuration
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneOffset

/** A day's main sleep: the time asleep, its stages when the app recorded them, and when it was. */
@Composable
internal fun SleepDayCard(night: Sleep) {
    val bedDay = night.start.toLocalDate()
    val wakeDay = night.end.toLocalDate()
    PeakCard {
        DetailHero(
            value = hoursAndMinutes(night.minutes),
            unit = stringResource(R.string.home_tile_sleep_unit),
            caption = if (bedDay == wakeDay) {
                null
            } else {
                stringResource(R.string.detail_sleep_night, localizedDate(bedDay, "EEE"), localizedDate(wakeDay, "EEE"))
            },
        )
        if (night.stages.isNotEmpty()) {
            DetailStrip(stageParts(night), description = stringResource(R.string.detail_sleep_stages))
        }
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_sleep_bedtime) to clockTime(night.start.toLocalTime()),
                stringResource(R.string.detail_sleep_wake) to clockTime(night.end.toLocalTime()),
                stringResource(R.string.detail_sleep_in_bed) to formatDuration(night.length.toMinutes()),
            ),
            tint = PeakTheme.extendedColors.data.sleep,
        )
    }
}

/** The day's other sleeps, each from when to when and how long. */
@Composable
internal fun SleepNaps(naps: List<Sleep>) {
    DetailList(stringResource(R.string.detail_sleep_naps), naps.withIndex().toList()) { (index, nap) ->
        DetailRow(title = times(nap), value = formatDuration(nap.minutes), tag = "detail-nap-$index")
    }
}

/** Deep to awake, from the family's darkest tone to its lightest (the other way round in dark theme). */
@Composable
private fun stageParts(night: Sleep): List<StripPart> {
    val sleep = PeakTheme.extendedColors.data.sleep
    return SleepStage.entries.map { stage ->
        val length = night.stages[stage] ?: Duration.ZERO
        val name = stringResource(
            when (stage) {
                SleepStage.Deep -> R.string.detail_sleep_deep
                SleepStage.Light -> R.string.detail_sleep_light
                SleepStage.Rem -> R.string.detail_sleep_rem
                SleepStage.Awake -> R.string.detail_sleep_awake
            },
        )
        StripPart(
            text = stringResource(R.string.detail_part, name, formatDuration(length.toMinutes())),
            amount = length.seconds.toDouble(),
            color = lerp(sleep.onContainer, sleep.container, stage.ordinal / SleepStage.entries.lastIndex.toFloat()),
        )
    }
}

/** A week's or month's sleep a night, over the nights with data. */
@Composable
internal fun SleepRangeCard(report: SleepRangeReport) {
    val none = stringResource(R.string.progress_no_value)
    PeakCard {
        DetailHero(
            value = hoursAndMinutes(report.averageMinutes),
            unit = stringResource(R.string.detail_sleep_min_a_night),
            caption = pluralStringResource(R.plurals.detail_average_nights, report.nights.size, report.nights.size),
        )
        DetailChart(
            columns = dayColumns(report.range) { day ->
                report.days[day]?.night?.let { ChartColumn(it.asleep.seconds.toDouble(), strong = it.isLong) }
            },
            family = PeakTheme.extendedColors.data.sleep,
            description = stringResource(R.string.detail_sleep_chart, report.longNights, report.nights.size),
            line = ChartLine(LONG_SLEEP.seconds.toDouble(), stringResource(R.string.detail_sleep_seven_hours)),
        )
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_sleep_average_bedtime) to
                    (report.averageBedtime?.let { clockTime(it) } ?: none),
                stringResource(R.string.detail_sleep_average_wake) to
                    (report.averageWake?.let { clockTime(it) } ?: none),
                stringResource(R.string.detail_sleep_long_nights) to
                    stringResource(R.string.detail_of, report.longNights, report.nights.size),
            ),
            tint = PeakTheme.extendedColors.data.sleep,
        )
    }
}

/** Each day's main sleep, from when to when it was, and its naps. */
@Composable
internal fun sleepRows(report: SleepRangeReport): List<DayRow> =
    report.days.entries.sortedByDescending { it.key }.map { (day, sleep) ->
        val night = sleep.night?.let { times(it) }
        val naps = sleep.naps.size.takeIf { it > 0 }?.let { count ->
            pluralStringResource(
                R.plurals.detail_sleep_nap_count, count, count, formatDuration(sleep.naps.sumOf { it.minutes }),
            )
        }
        DayRow(
            day = day,
            value = sleep.night?.let { formatDuration(it.minutes) } ?: stringResource(R.string.progress_no_value),
            info = if (night != null && naps != null) {
                stringResource(R.string.detail_part, night, naps)
            } else {
                night ?: naps
            },
        )
    }

/** "23:40 – 06:52" */
@Composable
private fun times(sleep: Sleep): String = stringResource(
    R.string.home_tile_sleep_range,
    clockTime(sleep.start.toLocalTime()),
    clockTime(sleep.end.toLocalTime()),
)

/** "7 h 12", for the big number with "min" after it, as on Home's tile. */
@Composable
private fun hoursAndMinutes(minutes: Long): String =
    stringResource(R.string.home_tile_sleep_value, minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)

private const val MINUTES_PER_HOUR = 60

//region Previews
private fun previewSleep(end: LocalDateTime, minutes: Long) =
    end.atZone(ZoneOffset.UTC).let { Sleep(it.minusMinutes(minutes), it) }

private val previewNight = previewSleep(previewDetailToday.atTime(6, 52), minutes = 432).copy(
    awake = Duration.ofMinutes(16),
    stages = mapOf(
        SleepStage.Deep to Duration.ofMinutes(82),
        SleepStage.Light to Duration.ofMinutes(236),
        SleepStage.Rem to Duration.ofMinutes(98),
        SleepStage.Awake to Duration.ofMinutes(16),
    ),
)

private val previewNap = previewSleep(previewDetailToday.atTime(17, 40), minutes = 40)

internal val previewSleepDay = SleepDayReport(previewNight, listOf(previewNap))

internal val previewSleepWeek = PeriodSelection(Period.Week, previewDetailToday).range().let { week ->
    SleepRangeReport(
        range = week,
        days = week.days.filter { it <= previewDetailToday }.associateWith { day ->
            val night = previewSleep(day.atTime(6, 48), minutes = 380L + day.dayOfMonth * 37 % 90)
            when (day) {
                previewDetailToday -> SleepDayReport(night, listOf(previewNap))
                previewDetailToday.minusDays(1) -> SleepDayReport(night = null, listOf(previewNap, previewNap))
                else -> SleepDayReport(night)
            }
        },
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SleepDayCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        SleepDayCard(previewNight)
        SleepDayCard(previewNight.copy(stages = emptyMap()))
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SleepNapsPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) { SleepNaps(listOf(previewNap, previewNap)) }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SleepRangeCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) { SleepRangeCard(previewSleepWeek) }
}
//endregion
