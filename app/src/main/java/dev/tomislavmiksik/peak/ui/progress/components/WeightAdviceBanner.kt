package dev.tomislavmiksik.peak.ui.progress.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockChange
import dev.tomislavmiksik.peak.core.domain.WeightAdvice
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.squareOfLine
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * What the weekly weight says about the blocks (TOM-102, TOM-161): a soft tint when it's on track, a
 * neutral notice otherwise. In Calories and macros it names grams and kcal instead of blocks.
 * Advice that names a change has Adjust, which opens the calculator with it (TOM-125).
 */
@Composable
fun WeightAdviceBanner(
    advice: WeightAdvice,
    tracking: NutritionTracking,
    modifier: Modifier = Modifier,
    onAdjust: (BlockChange) -> Unit = {},
) {
    val onTrack = advice.isOnTrack
    val change = advice.change
    val colors = MaterialTheme.colorScheme
    val extended = PeakTheme.extendedColors
    val style = MaterialTheme.typography.bodyMedium
    Row(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(if (onTrack) extended.positiveSoft else colors.surfaceContainerLowest)
            .padding(horizontal = PeakSpacing.lg)
            // Adjust's touch area already leaves room under it.
            .padding(top = PeakSpacing.md, bottom = if (change != null) PeakSpacing.xs else PeakSpacing.md),
    ) {
        Icon(
            imageVector = if (onTrack) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
            contentDescription = null,
            tint = if (onTrack) extended.onPositiveSoft else colors.onSurfaceVariant,
            modifier = Modifier.squareOfLine(style),
        )
        val title = advice.title()
        val body = advice.body(inGrams = tracking == NutritionTracking.Macros)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(title) }
                    append(" ")
                    append(body)
                },
                style = style,
                color = if (onTrack) extended.onPositiveSoft else colors.onSurface,
                modifier = Modifier.testTag("progress-advice-${advice.tag}"),
            )
            if (change != null) {
                TextButton(
                    onClick = { onAdjust(change) },
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("progress-advice-adjust"),
                ) {
                    Text(stringResource(R.string.progress_advice_adjust))
                }
            }
        }
    }
}

private val WeightAdvice.tag: String
    get() = when (this) {
        WeightAdvice.OnTrack -> "on-track"
        is WeightAdvice.LosingFast -> "losing-fast"
        is WeightAdvice.Stalled -> "stalled"
        WeightAdvice.Steady -> "steady"
        is WeightAdvice.LosingWeight -> "losing-weight"
        is WeightAdvice.GainingWeight -> "gaining-weight"
        WeightAdvice.GainingOnPace -> "gaining-on-pace"
        is WeightAdvice.GainingSlowly -> "gaining-slowly"
        is WeightAdvice.GainingFast -> "gaining-fast"
    }

@Composable
private fun WeightAdvice.title(): String = stringResource(
    when (this) {
        WeightAdvice.OnTrack, WeightAdvice.Steady, WeightAdvice.GainingOnPace -> R.string.progress_advice_on_track_title
        is WeightAdvice.LosingFast -> R.string.progress_advice_fast_title
        is WeightAdvice.Stalled -> R.string.progress_advice_stalled_title
        is WeightAdvice.LosingWeight -> R.string.progress_advice_losing_title
        is WeightAdvice.GainingWeight -> R.string.progress_advice_gaining_title
        is WeightAdvice.GainingSlowly -> R.string.progress_advice_gaining_slowly_title
        is WeightAdvice.GainingFast -> R.string.progress_advice_gaining_fast_title
    },
)

/** The text in blocks and the one in grams. */
private val WeightAdvice.texts: Pair<Int, Int>
    get() = when (this) {
        WeightAdvice.OnTrack -> R.string.progress_advice_on_track to R.string.progress_advice_on_track_macros
        WeightAdvice.Steady -> R.string.progress_advice_steady to R.string.progress_advice_steady_macros
        WeightAdvice.GainingOnPace -> R.string.progress_advice_on_pace to R.string.progress_advice_on_pace_macros
        is WeightAdvice.LosingFast -> R.string.progress_advice_fast to R.string.progress_advice_fast_macros
        is WeightAdvice.LosingWeight, is WeightAdvice.GainingSlowly ->
            R.string.progress_advice_add to R.string.progress_advice_add_macros

        is WeightAdvice.Stalled, is WeightAdvice.GainingWeight, is WeightAdvice.GainingFast -> when {
            change == null -> R.string.progress_advice_rest_low to R.string.progress_advice_rest_low_macros
            this is WeightAdvice.Stalled -> R.string.progress_advice_stalled to R.string.progress_advice_stalled_macros
            else -> R.string.progress_advice_remove to R.string.progress_advice_remove_macros
        }
    }

@Composable
private fun WeightAdvice.body(inGrams: Boolean): String {
    val (blocksText, macrosText) = texts
    return change?.text(inGrams, blocksText, macrosText) ?: stringResource(if (inGrams) macrosText else blocksText)
}

/** The change as one carb block, or as that block's grams and kcal. */
@Composable
private fun BlockChange.text(inGrams: Boolean, blocksText: Int, macrosText: Int): String =
    if (inGrams) {
        stringResource(macrosText, blockSizes.carbGrams, BlockCalculator.totalKcal(0, 1, 0, blockSizes))
    } else {
        stringResource(blocksText)
    }

//region Previews
private fun previewBlockChange(dayType: BuiltInDayType, blocks: Int) = BlockChange(
    dayType = dayType,
    macro = Macro.Carb,
    blocks = blocks,
    blockSizes = BlockSizes.DEFAULT,
    result = DayTargets(dayType.id, proteinBlocks = 6, carbBlocks = 6 + blocks, fatBlocks = 6, inputs = null),
)

private val oneMore = previewBlockChange(BuiltInDayType.Training, 1)
private val oneLess = previewBlockChange(BuiltInDayType.Rest, -1)

private val loseAdvice = listOf(
    WeightAdvice.OnTrack,
    WeightAdvice.LosingFast(oneMore),
    WeightAdvice.Stalled(oneLess),
    WeightAdvice.Stalled(change = null),
)

private val maintainAndGainAdvice = listOf(
    WeightAdvice.Steady,
    WeightAdvice.LosingWeight(oneMore),
    WeightAdvice.GainingWeight(oneLess),
    WeightAdvice.GainingOnPace,
    WeightAdvice.GainingSlowly(oneMore),
    WeightAdvice.GainingFast(oneLess),
    WeightAdvice.GainingFast(change = null),
)

@Composable
private fun AllAdvice(tracking: NutritionTracking, advice: List<WeightAdvice> = loseAdvice) = PeakPreview {
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = Modifier.padding(PeakSpacing.lg),
    ) {
        advice.forEach { WeightAdviceBanner(it, tracking) }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightAdviceBannerPreview() = AllAdvice(NutritionTracking.Blocks)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightAdviceBannerMacrosPreview() = AllAdvice(NutritionTracking.Macros)

@Preview(locale = "hr", fontScale = 1.3f)
@Composable
private fun WeightAdviceBannerCroatianPreview() = AllAdvice(NutritionTracking.Blocks)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun WeightAdviceBannerMaintainGainPreview() = AllAdvice(NutritionTracking.Blocks, maintainAndGainAdvice)

@PreviewLightDark
@Composable
private fun WeightAdviceBannerMaintainGainMacrosPreview() = AllAdvice(NutritionTracking.Macros, maintainAndGainAdvice)

@Preview(locale = "hr", fontScale = 1.3f)
@Composable
private fun WeightAdviceBannerMaintainGainCroatianPreview() =
    AllAdvice(NutritionTracking.Blocks, maintainAndGainAdvice)
//endregion
