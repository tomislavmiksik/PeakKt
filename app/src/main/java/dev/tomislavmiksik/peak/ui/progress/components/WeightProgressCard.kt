package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.progress.ProgressFormat
import dev.tomislavmiksik.peak.ui.progress.WeightSummary
import dev.tomislavmiksik.peak.ui.progress.percentText
import dev.tomislavmiksik.peak.ui.progress.signedWeightText
import dev.tomislavmiksik.peak.ui.progress.weightText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * The weight card on Progress (TOM-113): the 7-day average with the change since the first
 * weigh-in, an 8-week chart with the goal line, and the This week, To goal and Body fat chips.
 * Without weigh-ins it asks for one.
 */
@Composable
fun WeightProgressCard(
    weight: WeightSummary?,
    unit: WeightUnit,
    fromHealthConnect: Boolean,
    onLogWeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.progress_weight_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (fromHealthConnect) {
                Text(
                    text = stringResource(R.string.progress_source_health_connect),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("progress-weight-source"),
                )
            }
        }
        if (weight == null) {
            Text(
                text = stringResource(R.string.progress_weight_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onLogWeight,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("progress-weight-log"),
            ) { Text(stringResource(R.string.progress_log_weight)) }
        } else {
            WeightNumbers(weight, unit)
            WeightChart(weight, unit)
            WeightChips(weight, unit)
        }
    }
}

@Composable
private fun WeightNumbers(weight: WeightSummary, unit: WeightUnit) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        Text(
            text = stringResource(R.string.progress_weight_average),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = weightText(weight.averageKg, unit),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.testTag("progress-weight-average"),
        )
        weight.sinceStartKg?.let {
            Text(
                text = stringResource(R.string.progress_since_start, signedWeightText(it, unit)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("progress-weight-since-start"),
            )
        }
    }
}

/** Weekly averages as a line, oldest left; the goal as a dashed line. Drawn only, so described for TalkBack. */
@Composable
private fun WeightChart(weight: WeightSummary, unit: WeightUnit) {
    val noWeighIn = stringResource(R.string.progress_chart_no_weigh_in)
    val weeks = weight.weeks.map { kg -> kg?.let { weightText(it, unit) } ?: noWeighIn }
    val description = stringResource(R.string.progress_chart_description, weeks.joinToString())
    val lineColor = MaterialTheme.colorScheme.primary
    val goalColor = MaterialTheme.colorScheme.outline
    val stroke = dimensionResource(R.dimen.border_width_md)
    val dash = dimensionResource(R.dimen.home_chart_dash)
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CHART_ASPECT_RATIO)
                .semantics { contentDescription = description }
                .testTag("progress-weight-chart"),
        ) {
            val values = weight.weeks.filterNotNull() + listOfNotNull(weight.goalKg)
            if (values.isEmpty()) return@Canvas
            val low = values.min()
            val high = values.max()
            val span = (high - low).takeIf { it > 0 } ?: 1.0
            val inset = stroke.toPx() * 2
            fun y(kg: Double) = (inset + (high - kg) / span * (size.height - 2 * inset)).toFloat()
            fun x(index: Int) = inset + index * (size.width - 2 * inset) / (weight.weeks.size - 1).coerceAtLeast(1)

            weight.goalKg?.let { goal ->
                drawLine(
                    color = goalColor,
                    start = Offset(0f, y(goal)),
                    end = Offset(size.width, y(goal)),
                    strokeWidth = stroke.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx())),
                )
            }
            val path = Path()
            var started = false
            weight.weeks.forEachIndexed { index, kg ->
                if (kg == null) {
                    started = false
                    return@forEachIndexed
                }
                val point = Offset(x(index), y(kg))
                if (started) path.lineTo(point.x, point.y) else path.moveTo(point.x, point.y)
                started = true
                drawCircle(color = lineColor, radius = stroke.toPx() * 2, center = point)
            }
            drawPath(path, color = lineColor, style = Stroke(width = stroke.toPx()))
        }
        weight.goalKg?.let {
            Text(
                text = stringResource(R.string.progress_goal, weightText(it, unit)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("progress-weight-goal"),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightChips(weight: WeightSummary, unit: WeightUnit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        weight.weekChangePercent?.let {
            StatChip(
                label = stringResource(R.string.progress_chip_week),
                value = stringResource(R.string.unit_percent, ProgressFormat.signed(it)),
                tag = "progress-weight-chip-week",
            )
        }
        weight.toGoalKg?.let {
            StatChip(stringResource(R.string.progress_chip_to_goal), weightText(it, unit), "progress-weight-chip-goal")
        }
        weight.bodyFatPercent?.let {
            StatChip(stringResource(R.string.progress_chip_body_fat), percentText(it), "progress-weight-chip-body-fat")
        }
    }
}

/** A label over a value on a neutral surface; the value carries `<tag>-value` for the flows. */
@Composable
private fun StatChip(label: String, value: String, tag: String) {
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = PeakSpacing.md, vertical = PeakSpacing.sm)
            .testTag(tag),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, modifier = Modifier.testTag("$tag-value"))
    }
}

private const val CHART_ASPECT_RATIO = 3f

//region Previews
private val previewWeight = WeightSummary(
    averageKg = 94.1,
    sinceStartKg = -3.2,
    weekChangePercent = -0.7,
    goalKg = 90.0,
    toGoalKg = 4.1,
    bodyFatPercent = 21.8,
    weeks = listOf(97.3, 96.8, null, 96.0, 95.4, 95.0, 94.8, 94.1),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightProgressCardPreview() = PeakPreview {
    WeightProgressCard(
        previewWeight,
        WeightUnit.KG,
        fromHealthConnect = true,
        onLogWeight = {},
        Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@Composable
private fun WeightProgressCardPoundsNoGoalPreview() = PeakPreview {
    WeightProgressCard(
        previewWeight.copy(goalKg = null, toGoalKg = null, bodyFatPercent = null, sinceStartKg = null),
        WeightUnit.LBS,
        fromHealthConnect = false,
        onLogWeight = {},
        Modifier.padding(PeakSpacing.lg),
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightProgressCardEmptyPreview() = PeakPreview {
    WeightProgressCard(
        null,
        WeightUnit.KG,
        fromHealthConnect = true,
        onLogWeight = {},
        Modifier.padding(PeakSpacing.lg),
    )
}
//endregion
