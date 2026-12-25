package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.units.UnitFormat
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.squareToContent
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.home.model.WeeklyWeight
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * Weekly average weight, or the "Log your weight" prompt when there are no weigh-ins this week.
 * The pace chip ("On track") comes with the weight rules in TOM-102.
 */
@Composable
fun WeightCard(
    weight: WeeklyWeight?,
    weightUnit: WeightUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PeakCard(
        modifier = modifier,
        onClick = onClick,
        clickLabel = stringResource(R.string.home_weight_detail),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.lg),
        ) {
            val tint = PeakTheme.extendedColors.data.weight
            Surface(
                shape = CircleShape,
                color = tint.soft,
                contentColor = tint.onSoft,
            ) {
                // 24 dp icon and 10 dp around it: a 44 dp circle.
                Box(
                    modifier = Modifier
                        .squareToContent()
                        .padding(PeakSpacing.sm + PeakSpacing.xxs),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.MonitorWeight, contentDescription = null)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
            ) {
                if (weight == null) {
                    Text(
                        text = stringResource(R.string.home_weight_empty_title),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = stringResource(R.string.home_weight_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.home_weight_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    WeightValue(weight, weightUnit)
                }
            }
            if (weight == null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeightValue(weight: WeeklyWeight, unit: WeightUnit) {
    val change = weight.changePercent
    // Whether a change is good depends on the user's goal; TOM-102 adds that judgement.
    val changeColor = if (change != null && change < 0) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = buildAnnotatedString {
            append(UnitFormat.weight(weight.averageKg, unit).asString())
            if (change != null) {
                append(' ')
                withStyle(
                    SpanStyle(
                        color = changeColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                    ),
                ) {
                    val sign = if (change > 0) "+" else "−"
                    append(stringResource(R.string.home_weight_change, sign + kotlin.math.abs(change).formatDecimal()))
                }
            }
        },
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).tabular(),
        modifier = Modifier.testTag("home-weight-value"),
    )
}

//region Previews
@Preview(widthDp = 390)
@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightCard_default_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            WeightCard(
                weight = WeeklyWeight(averageKg = 94.1, changePercent = -0.7),
                weightUnit = WeightUnit.KG,
                onClick = {},
                modifier = Modifier.padding(PeakSpacing.lg).fillMaxWidth(),
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun WeightCard_pounds_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            WeightCard(
                weight = WeeklyWeight(averageKg = 94.1, changePercent = -0.7),
                weightUnit = WeightUnit.LBS,
                onClick = {},
                modifier = Modifier.padding(PeakSpacing.lg).fillMaxWidth(),
            )
        }
    }
}

@Preview(widthDp = 390)
@PreviewLightDark
@Composable
private fun WeightCard_empty_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            WeightCard(
                weight = null,
                weightUnit = WeightUnit.KG,
                onClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}
//endregion
