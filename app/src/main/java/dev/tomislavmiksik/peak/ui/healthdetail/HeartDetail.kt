package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.HeartDayReport
import dev.tomislavmiksik.peak.core.domain.model.HeartHour
import dev.tomislavmiksik.peak.core.domain.model.HeartRangeReport
import dev.tomislavmiksik.peak.core.domain.model.HeartRates
import dev.tomislavmiksik.peak.core.domain.model.HeartReading
import dev.tomislavmiksik.peak.core.domain.model.HourValue
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.ui.base.clockTime
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.formatCount
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.LocalTime

/** A day's latest reading, as on Home, and the lowest to the highest of each hour. */
@Composable
internal fun HeartDayCard(report: HeartDayReport) {
    val rates = report.rates ?: return
    PeakCard {
        val latest = report.latest
        DetailHero(
            value = (latest?.bpm ?: rates.average).formatCount(),
            unit = stringResource(R.string.home_tile_bpm),
            caption = if (latest == null) {
                stringResource(R.string.detail_average)
            } else {
                stringResource(R.string.detail_heart_latest, clockTime(latest.time))
            },
        )
        val hours = hourColumns(report.hours.map { HourValue(it.start, null) })
        DetailChart(
            columns = report.hours.zip(hours) { hour, column -> hour.rates.toColumn().copy(label = column.label) },
            family = PeakTheme.extendedColors.data.heart,
            description = stringResource(
                R.string.detail_heart_chart_hours,
                rates.lowest.formatCount(),
                rates.highest.formatCount(),
            ),
            floor = floorOf(rates.lowest),
        )
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_average) to bpm(rates.average),
                stringResource(R.string.detail_lowest) to bpm(rates.lowest),
                stringResource(R.string.detail_highest) to bpm(rates.highest),
            ),
            tint = PeakTheme.extendedColors.data.heart,
        )
    }
}

/** A week's or month's average, and the lowest to the highest of each day. */
@Composable
internal fun HeartRangeCard(report: HeartRangeReport, today: LocalDate) {
    PeakCard {
        DetailHero(
            value = report.average.formatCount(),
            unit = stringResource(R.string.home_tile_bpm),
            caption = averageCaption(report.days.keys, today),
        )
        DetailChart(
            columns = dayColumns(report.range) { day -> report.days[day].toColumn() },
            family = PeakTheme.extendedColors.data.heart,
            description = stringResource(
                R.string.detail_heart_chart_days,
                report.lowest.formatCount(),
                report.highest.formatCount(),
            ),
            floor = floorOf(report.lowest),
        )
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_lowest) to bpm(report.lowest),
                stringResource(R.string.detail_highest) to bpm(report.highest),
                stringResource(R.string.detail_days_with_data) to
                    stringResource(R.string.detail_of, report.days.size, report.range.days.count { it <= today }),
            ),
            tint = PeakTheme.extendedColors.data.heart,
        )
    }
}

/** Each day's average, with its lowest and highest reading. */
@Composable
internal fun heartRows(report: HeartRangeReport, today: LocalDate): List<DayRow> =
    report.days.entries.sortedByDescending { it.key }.map { (day, rates) ->
        DayRow(
            day = day,
            value = bpm(rates.average),
            info = dayInfo(
                stringResource(R.string.detail_heart_band, rates.lowest.formatCount(), rates.highest.formatCount()),
                isToday = day == today,
            ),
        )
    }

private fun HeartRates?.toColumn(): ChartColumn =
    if (this == null) ChartColumn(null) else ChartColumn(highest.toDouble(), from = lowest.toDouble())

/** A little under the lowest reading: a heart rate never starts from zero. */
private fun floorOf(lowest: Long): Double = (lowest - FLOOR_BELOW).coerceAtLeast(0).toDouble()

@Composable
private fun bpm(value: Long): String = stringResource(R.string.detail_heart_bpm, value.formatCount())

private const val FLOOR_BELOW = 10

//region Previews
internal val previewHeartDay = HeartDayReport(
    rates = HeartRates(average = 74, lowest = 52, highest = 148),
    latest = HeartReading(LocalTime.of(14, 32), 68),
    hours = List(24) { hour ->
        val low = 52L + hour * 7 % 18
        val high = if (hour == 13) 148L else low + 8 + hour * 5 % 30
        HeartHour(LocalTime.of(hour, 0), HeartRates(low + 5, low, high).takeIf { hour < 15 && hour != 9 })
    },
)

internal val previewHeartWeek = PeriodSelection(Period.Week, previewDetailToday).range().let { week ->
    HeartRangeReport(
        range = week,
        days = week.days.filter { it <= previewDetailToday }.associateWith {
            val number = it.dayOfMonth.toLong()
            HeartRates(average = 68 + number % 6, lowest = 51 + number % 4, highest = 120 + number)
        },
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HeartDayCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) { HeartDayCard(previewHeartDay) }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HeartRangeCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) { HeartRangeCard(previewHeartWeek, previewDetailToday) }
}
//endregion
