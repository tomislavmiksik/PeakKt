package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.localizedDateFormat
import dev.tomislavmiksik.peak.ui.progress.ProgressFormat
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * One body part's entries as a readable chart (TOM-104): every entry is a point with its value
 * written above it and its day below, joined by straight lines, so nothing has to be guessed.
 * With more entries than fit, the values and days of the first, the last, the lowest and the
 * highest are written, and the rest stay points. [description] is what TalkBack reads.
 */
@Composable
fun MeasurementChart(
    history: Map<LocalDate, Double>,
    unit: LengthUnit,
    description: String,
    modifier: Modifier = Modifier,
) {
    val tint = PeakTheme.extendedColors.data.measurements
    val measurer = rememberTextMeasurer()
    val valueStyle = MaterialTheme.typography.labelMedium.copy(color = tint.onSoft)
    val dayStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val lineWidth = dimensionResource(R.dimen.progress_measurement_line_width)
    val radius = dimensionResource(R.dimen.progress_chart_point_radius)
    val dayFormat = localizedDateFormat("MMMd")
    val entries = history.entries.sortedBy { it.key }.map { it.key to ProgressFormat.lengthIn(it.value, unit) }
    if (entries.size < 2) return
    val labelled = labelledIndices(entries.map { it.second })

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(CHART_RATIO)
            .padding(horizontal = PeakSpacing.sm)
            .semantics { contentDescription = description }
            .testTag("progress-measurement-chart"),
    ) {
        val valueHeight = measurer.measure("0", valueStyle).size.height
        val dayHeight = measurer.measure("0", dayStyle).size.height
        val gap = PeakSpacing.xs.toPx()
        val top = valueHeight + gap
        val bottom = size.height - dayHeight - gap * 2
        val low = entries.minOf { it.second }
        val high = entries.maxOf { it.second }
        val span = (high - low).takeIf { it > 0 } ?: 1.0
        val first = entries.first().first
        val days = ChronoUnit.DAYS.between(first, entries.last().first).coerceAtLeast(1)
        fun at(i: Int): Offset {
            val (day, value) = entries[i]
            val x = ChronoUnit.DAYS.between(first, day).toFloat() / days * size.width
            val y = bottom - ((value - low) / span).toFloat() * (bottom - top)
            return Offset(x, y)
        }

        drawLine(grid, Offset(0f, bottom + gap), Offset(size.width, bottom + gap), lineWidth.toPx() / 2)
        for (i in 1 until entries.size) {
            drawLine(tint.color, at(i - 1), at(i), lineWidth.toPx(), cap = StrokeCap.Round)
        }
        entries.indices.forEach { i ->
            val p = at(i)
            drawCircle(tint.color, radius.toPx(), p)
            if (i in labelled) {
                val value = measurer.measure(ProgressFormat.decimal(entries[i].second), valueStyle)
                val day = measurer.measure(entries[i].first.format(dayFormat), dayStyle)
                fun clampX(w: Int) = (p.x - w / 2f).coerceIn(0f, size.width - w)
                drawText(value, topLeft = Offset(clampX(value.size.width), p.y - gap - value.size.height))
                drawText(day, topLeft = Offset(clampX(day.size.width), bottom + gap * 2))
            }
        }
    }
}

/** Every entry when they fit; otherwise the first, last, lowest and highest. */
private fun labelledIndices(values: List<Double>): Set<Int> =
    if (values.size <= MAX_LABELS) {
        values.indices.toSet()
    } else {
        setOf(0, values.lastIndex, values.indexOf(values.min()), values.indexOf(values.max()))
    }

private const val MAX_LABELS = 6
private const val CHART_RATIO = 2.6f

//region Previews
private val previewHistory = mapOf(
    LocalDate.of(2026, 11, 7) to 99.0,
    LocalDate.of(2026, 11, 21) to 97.5,
    LocalDate.of(2026, 12, 5) to 95.5,
    LocalDate.of(2026, 12, 19) to 94.0,
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementChartPreview() = PeakPreview {
    MeasurementChart(previewHistory, LengthUnit.CM, "Waist", Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@Composable
private fun MeasurementChartManyPreview() = PeakPreview {
    val many = (0L..11L).associate {
        LocalDate.of(2026, 12, 19).minusWeeks(it) to 94.0 + it * 0.4 + (it % 3) * 0.3
    }
    MeasurementChart(many, LengthUnit.CM, "Waist", Modifier.padding(PeakSpacing.lg))
}
//endregion
