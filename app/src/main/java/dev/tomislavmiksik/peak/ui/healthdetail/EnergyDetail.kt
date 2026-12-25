package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.EnergyDayReport
import dev.tomislavmiksik.peak.core.domain.model.EnergyRangeReport
import dev.tomislavmiksik.peak.core.domain.model.EnergyTotal
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.PeriodSelection
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.formatCount
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import kotlin.math.roundToInt

/** A day's calories burned, split into at rest and active when Peak can tell them apart. */
@Composable
internal fun EnergyDayCard(report: EnergyDayReport, isToday: Boolean) {
    val energy = report.total ?: return
    val tint = PeakTheme.extendedColors.data.activity
    val none = stringResource(R.string.progress_no_value)
    val atRest = energy.atRest
    val active = energy.active
    PeakCard {
        DetailHero(
            value = energy.total.formatCount(),
            unit = stringResource(R.string.home_tile_kcal),
            caption = when {
                report.isEstimate -> stringResource(R.string.detail_energy_estimate)
                isToday -> stringResource(R.string.detail_today_so_far)
                else -> null
            },
        )
        if (atRest != null && active != null) {
            DetailStrip(
                parts = energyParts(atRest, active),
                description = stringResource(
                    R.string.detail_energy_split,
                    atRest.formatCount(),
                    active.formatCount(),
                ),
            )
        }
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_energy_at_rest) to (atRest?.let { kcal(it) } ?: none),
                stringResource(R.string.detail_energy_active) to (active?.let { kcal(it) } ?: none),
                stringResource(R.string.detail_energy_active_share) to if (atRest != null && energy.total > 0) {
                    stringResource(R.string.home_climb_percent, ((active ?: 0.0) * PERCENT / energy.total).roundToInt())
                } else {
                    none
                },
            ),
            tint = tint,
        )
    }
}

/** At rest and active in the colours of the strip and of the chart's bars. */
@Composable
private fun energyParts(atRest: Double = 0.0, active: Double = 0.0): List<StripPart> {
    val tint = PeakTheme.extendedColors.data.activity
    return listOf(
        StripPart(stringResource(R.string.detail_energy_at_rest), atRest, tint.soft),
        StripPart(stringResource(R.string.detail_energy_active), active, tint.color),
    )
}

/** A week's or month's calories a day over the days with data. */
@Composable
internal fun EnergyRangeCard(report: EnergyRangeReport, today: LocalDate) {
    PeakCard {
        DetailHero(
            value = report.average.formatCount(),
            unit = stringResource(R.string.detail_energy_kcal_a_day),
            caption = averageCaption(report.days.keys, today),
        )
        DetailChart(
            columns = dayColumns(report.range) { day ->
                report.days[day]?.let { ChartColumn(it.total, strong = false, softUpTo = it.atRest) }
            },
            family = PeakTheme.extendedColors.data.activity,
            description = stringResource(
                R.string.detail_energy_chart_days,
                report.average.formatCount(),
                report.highest.formatCount(),
            ),
        )
        // Without a day that tells them apart, the bars have one colour.
        if (report.days.values.any { it.atRest != null }) {
            DetailLegend(energyParts())
        }
        DetailTiles(
            tiles = listOf(
                stringResource(R.string.detail_energy_active_a_day) to
                    (report.averageActive?.let { kcal(it) } ?: stringResource(R.string.progress_no_value)),
                stringResource(R.string.detail_energy_highest_day) to kcal(report.highest),
                stringResource(R.string.detail_total) to kcal(report.total),
            ),
            tint = PeakTheme.extendedColors.data.activity,
        )
    }
}

/** Each day's calories, and how many of them were active. */
@Composable
internal fun energyRows(report: EnergyRangeReport, today: LocalDate): List<DayRow> =
    report.days.entries.sortedByDescending { it.key }.map { (day, energy) ->
        val active = energy.active?.let { stringResource(R.string.home_tile_burned_sub, it.formatCount()) }
        DayRow(day, value = kcal(energy.total), info = dayInfo(active, isToday = day == today))
    }

@Composable
private fun kcal(value: Double): String = stringResource(R.string.detail_energy_kcal, value.formatCount())

private const val PERCENT = 100

//region Previews
internal val previewEnergyDay = EnergyDayReport(EnergyTotal(total = 2_140.0, active = 620.0))

internal val previewEnergyWeek = PeriodSelection(Period.Week, previewDetailToday).range().let { week ->
    EnergyRangeReport(
        range = week,
        days = week.days.filter { it <= previewDetailToday }.associateWith {
            EnergyTotal(total = 2_000.0 + it.dayOfMonth * 53 % 500, active = 300.0 + it.dayOfMonth * 53 % 400)
        },
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun EnergyDayCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.md)) {
        EnergyDayCard(previewEnergyDay, isToday = true)
        EnergyDayCard(EnergyDayReport(EnergyTotal(298.0, null), isEstimate = true), isToday = true)
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun EnergyRangeCardPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg)) { EnergyRangeCard(previewEnergyWeek, previewDetailToday) }
}
//endregion
