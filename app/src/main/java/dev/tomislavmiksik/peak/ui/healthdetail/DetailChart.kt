package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * One column of a [DetailChart]: an hour or a day. A null [value] leaves the column empty, since no data
 * isn't zero; zero is a short grey stub. [strong] columns are in the full colour, the others in its soft tint.
 * With [from] the bar floats, from the lowest to the highest reading. With [softUpTo] it is soft up to there
 * and strong above.
 */
data class ChartColumn(
    val value: Double?,
    val strong: Boolean = true,
    val label: String? = null,
    val from: Double? = null,
    val softUpTo: Double? = null,
)

/** A dashed line across a [DetailChart] with its [text] above it, such as the step goal. */
data class ChartLine(val value: Double, val text: String)

/** Bars with a few labels under them (TOM-155). TalkBack reads [description] instead. The bars stand on [floor]. */
@Composable
fun DetailChart(
    columns: List<ChartColumn>,
    family: ColorFamily,
    description: String,
    modifier: Modifier = Modifier,
    line: ChartLine? = null,
    floor: Double = 0.0,
) {
    val measurer = rememberTextMeasurer()
    val style = ChartStyle(
        full = family.color,
        soft = family.soft,
        zero = MaterialTheme.colorScheme.surfaceContainerHigh,
        line = MaterialTheme.colorScheme.outline,
        text = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
    )
    val dash = dimensionResource(R.dimen.home_chart_dash)
    val lineWidth = dimensionResource(R.dimen.border_width_sm)
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(CHART_RATIO)
            .semantics { contentDescription = description }
            .testTag("detail-chart"),
    ) {
        val textHeight = measurer.measure("0", style.text).size.height
        // Room for the line's text above the tallest bar, and for the labels below.
        val top = if (line == null) 0f else textHeight + PeakSpacing.xxs.toPx()
        val bottom = size.height - textHeight - PeakSpacing.xs.toPx()
        val highest = maxOf(columns.maxOfOrNull { it.value ?: 0.0 } ?: 0.0, line?.value ?: 0.0)
            .coerceAtLeast(floor + 1)
        fun y(value: Double) = bottom - ((value - floor) / (highest - floor)).toFloat() * (bottom - top)

        drawBars(columns, style, bottom, ::y)
        drawLabels(columns, measurer, style.text)
        line?.let {
            drawLine(
                color = style.line,
                start = Offset(0f, y(it.value)),
                end = Offset(size.width, y(it.value)),
                strokeWidth = lineWidth.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx())),
            )
            val text = measurer.measure(it.text, style.text)
            drawText(text, topLeft = Offset(size.width - text.size.width, y(it.value) - text.size.height))
        }
    }
}

private class ChartStyle(val full: Color, val soft: Color, val zero: Color, val line: Color, val text: TextStyle)

private fun DrawScope.drawBars(columns: List<ChartColumn>, style: ChartStyle, bottom: Float, y: (Double) -> Float) {
    val slot = size.width / columns.size.coerceAtLeast(1)
    val width = slot * BAR_SHARE
    val stub = PeakSpacing.xs.toPx()
    columns.forEachIndexed { index, column ->
        val value = column.value ?: return@forEachIndexed
        val base = column.from?.let(y) ?: bottom
        val height = (base - y(value)).coerceAtLeast(stub)
        val radius = CornerRadius(minOf(PeakSpacing.sm.toPx(), width / 2, height / 2))
        // One reading's bar is centred on it instead of standing above.
        val top = if (column.from == null) base - height else (base + y(value) - height) / 2
        val bar = Rect(Offset(slot * index + (slot - width) / 2, top), Size(width, height))
        drawRoundRect(
            color = when {
                value == 0.0 -> style.zero
                column.strong && column.softUpTo == null -> style.full
                else -> style.soft
            },
            topLeft = bar.topLeft,
            size = bar.size,
            cornerRadius = radius,
        )
        column.softUpTo?.let { split ->
            clipPath(Path().apply { addRoundRect(RoundRect(bar, radius)) }) {
                drawRect(style.full, bar.topLeft, Size(width, (y(split) - top).coerceAtLeast(0f)))
            }
        }
    }
}

private fun DrawScope.drawLabels(columns: List<ChartColumn>, measurer: TextMeasurer, style: TextStyle) {
    val slot = size.width / columns.size.coerceAtLeast(1)
    columns.forEachIndexed { index, column ->
        val text = measurer.measure(column.label ?: return@forEachIndexed, style)
        val x = (slot * (index + HALF) - text.size.width / 2f)
            .coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f))
        drawText(text, topLeft = Offset(x, size.height - text.size.height))
    }
}

// 310 × 142 on the board; bars 27.5 of a 44.3 wide column.
private const val CHART_RATIO = 310f / 142f
private const val BAR_SHARE = 27.5f / 44.3f
private const val HALF = 0.5f

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun DetailChartWeekPreview() = PeakPreview {
    val days = listOf(12_400.0, 6_100.0, null, 10_000.0, 0.0, 3_500.0, null)
    DetailChart(
        columns = days.mapIndexed { i, value ->
            ChartColumn(value, strong = (value ?: 0.0) >= 10_000, label = "MTWTFSS"[i].toString())
        },
        family = PeakTheme.extendedColors.data.activity,
        description = "",
        modifier = Modifier.padding(PeakSpacing.lg),
        line = ChartLine(10_000.0, "goal 10,000"),
    )
}

@PreviewLightDark
@Composable
private fun DetailChartHoursPreview() = PeakPreview {
    DetailChart(
        columns = List(24) { hour ->
            ChartColumn(
                value = if (hour in 7..17) (hour * 137 % 900).toDouble() else null,
                label = "%02d:00".format(java.util.Locale.ROOT, hour).takeIf { hour % 6 == 0 },
            )
        },
        family = PeakTheme.extendedColors.data.activity,
        description = "",
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}

/** A band from the lowest to the highest reading, and bars split in two. */
@PreviewLightDark
@Composable
private fun DetailChartBandsPreview() = PeakPreview {
    Column(Modifier.padding(PeakSpacing.lg), verticalArrangement = Arrangement.spacedBy(PeakSpacing.lg)) {
        val data = PeakTheme.extendedColors.data
        DetailChart(
            columns = List(7) { ChartColumn(96.0 + it * 9 % 40, from = 52.0 + it % 3).takeIf { _ -> it != 2 } }
                .map { it ?: ChartColumn(null) } + ChartColumn(60.0, from = 60.0),
            family = data.heart,
            description = "",
            floor = 40.0,
        )
        DetailChart(
            columns = List(7) { ChartColumn(2_100.0 + it * 90 % 400, softUpTo = 1_560.0) },
            family = data.activity,
            description = "",
        )
    }
}
//endregion
