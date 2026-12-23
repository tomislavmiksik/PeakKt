package dev.tomislavmiksik.peak.ui.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.base.components.squareOfLine
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.onboarding.formatKcal
import dev.tomislavmiksik.peak.ui.regimen.BlockChip
import dev.tomislavmiksik.peak.ui.regimen.tag
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import kotlinx.coroutines.launch

/** "Update your blocks?" on Profile, after a goal that the current blocks don't fit (TOM-125). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockOfferSheetHost(snackbarHostState: SnackbarHostState, viewModel: BlockOfferViewModel = hiltViewModel()) {
    val offer by viewModel.stateFlow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    EventsEffect(viewModel) { event ->
        when (event) {
            BlockOfferEvent.ShowLoadFailed -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(resources.getString(R.string.regimen_error), SnackbarTone.Error),
                )
            }
        }
    }
    offer?.let {
        ModalBottomSheet(
            onDismissRequest = { viewModel.trySendAction(BlockOfferAction.Keep) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            BlockOfferContent(it, onAction = viewModel::trySendAction)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun BlockOfferContent(
    offer: BlockOffer,
    onAction: (BlockOfferAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inGrams = offer.inGrams
    Column(
        modifier = modifier
            // A sheet is its own window: Maestro needs the test tags as resource ids here too.
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = PeakSpacing.lg)
            .padding(bottom = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = PeakSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        ) {
            Text(
                text = stringResource(if (inGrams) R.string.offer_title_macros else R.string.offer_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .semantics { heading() }
                    .testTag("offer-title"),
            )
            val kcal = offer.goalKcal.formatKcal()
            Text(
                text = stringResource(
                    if (inGrams) R.string.offer_body_macros else R.string.offer_body,
                    // The person's own number is exact; Peak's is an estimate.
                    if (offer.isOwnKcal) kcal else stringResource(R.string.onboarding_goal_kcal, kcal),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("offer-body"),
            )
        }
        offer.days.forEach { OfferedDayCard(it, offer.sizes, inGrams) }
        Row(
            modifier = Modifier.padding(horizontal = PeakSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.squareOfLine(MaterialTheme.typography.bodyMedium),
            )
            Text(
                text = stringResource(R.string.daytype_sheet_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        OfferButtons(offer, onAction)
    }
}

@Composable
private fun OfferButtons(offer: BlockOffer, onAction: (BlockOfferAction) -> Unit) {
    val padding = PaddingValues(horizontal = PeakSpacing.xl, vertical = PeakSpacing.lg)
    Column(
        modifier = Modifier.padding(horizontal = PeakSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        if (offer.saveFailed) {
            Text(
                text = stringResource(
                    if (offer.inGrams) R.string.calculator_save_failed_macros else R.string.onboarding_calc_save_failed,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("offer-save-failed"),
            )
        }
        Button(
            onClick = { onAction(BlockOfferAction.Update) },
            enabled = !offer.isSaving,
            contentPadding = padding,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("offer-update"),
        ) { Text(stringResource(if (offer.inGrams) R.string.offer_update_macros else R.string.offer_update)) }
        OutlinedButton(
            onClick = { onAction(BlockOfferAction.Keep) },
            enabled = !offer.isSaving,
            contentPadding = padding,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("offer-keep"),
        ) { Text(stringResource(if (offer.inGrams) R.string.offer_keep_macros else R.string.offer_keep)) }
    }
}

@Composable
private fun OfferedDayCard(day: OfferedDay, sizes: BlockSizes, inGrams: Boolean) {
    HomeCard(verticalSpacing = PeakSpacing.sm) {
        Text(
            text = stringResource(
                when (day.day) {
                    BuiltInDayType.Training -> R.string.regimen_training_name
                    BuiltInDayType.Rest -> R.string.regimen_rest_name
                },
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        TargetsRow(stringResource(R.string.offer_now), day.now, sizes, inGrams, "offer-${day.day.id}-now")
        TargetsRow(
            label = stringResource(R.string.offer_suggested),
            targets = day.suggested,
            sizes = sizes,
            inGrams = inGrams,
            tag = "offer-${day.day.id}-suggested",
            isSuggested = true,
        )
    }
}

// The three columns' shares of the card, so both rows line up at every text size.
private const val LABEL_WEIGHT = 0.8f
private const val CHIPS_WEIGHT = 1.4f
private const val KCAL_WEIGHT = 0.9f

/** "Now" or "Suggested", its blocks (grams in Calories and macros) and its calories. */
@Composable
private fun TargetsRow(
    label: String,
    targets: DayTargets?,
    sizes: BlockSizes,
    inGrams: Boolean,
    tag: String,
    isSuggested: Boolean = false,
) {
    val color =
        if (isSuggested) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val style = if (isSuggested) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
    ) {
        Text(text = label, style = style, color = color, modifier = Modifier.weight(LABEL_WEIGHT))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
            modifier = Modifier.weight(CHIPS_WEIGHT),
        ) {
            targets?.let {
                Macro.entries.forEach { macro ->
                    BlockChip(
                        macro = macro,
                        count = it.blocks(macro),
                        testTag = "$tag-${macro.tag}",
                        grams = (it.blocks(macro) * sizes.grams(macro)).takeIf { inGrams },
                        isMuted = !isSuggested,
                    )
                }
            }
        }
        Text(
            text = targets?.let {
                val kcal = if (inGrams) it.kcal(sizes) else it.blocksKcal(sizes)
                stringResource(R.string.onboarding_goal_kcal_short, kcal.formatKcal())
            } ?: stringResource(R.string.regimen_not_set),
            style = style,
            color = color,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(KCAL_WEIGHT)
                .testTag("$tag-kcal"),
        )
    }
}

private fun DayTargets.blocks(macro: Macro): Int = when (macro) {
    Macro.Protein -> proteinBlocks
    Macro.Carb -> carbBlocks
    Macro.Fat -> fatBlocks
}

private fun BlockSizes.grams(macro: Macro): Int = when (macro) {
    Macro.Protein -> proteinGrams
    Macro.Carb -> carbGrams
    Macro.Fat -> fatGrams
}

private fun DayTargets.blocksKcal(sizes: BlockSizes): Int =
    BlockCalculator.totalKcal(proteinBlocks, carbBlocks, fatBlocks, sizes)

//region Previews
// The sheet's content alone: a ModalBottomSheet doesn't draw in previews.
private fun previewOffer(inGrams: Boolean = false, hasBlocks: Boolean = true) = requireNotNull(
    BlockOffer.of(
        goalKcal = 2450,
        isOwnKcal = false,
        sizes = BlockSizes.DEFAULT,
        stored = if (hasBlocks) {
            BuiltInDayType.entries.map { DayTargets(it.id, 6, 6, 6, inputs = null) }
        } else {
            emptyList()
        },
        inGrams = inGrams,
        before = ProfileBefore(User(), Units()),
    ),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BlockOfferPreview() = PeakPreview { BlockOfferContent(previewOffer(), onAction = {}) }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun BlockOfferMacrosPreview() = PeakPreview { BlockOfferContent(previewOffer(inGrams = true), onAction = {}) }

@PreviewLightDark
@Composable
private fun BlockOfferNotSetPreview() = PeakPreview {
    BlockOfferContent(previewOffer(hasBlocks = false), onAction = {})
}

@PreviewLightDark
@Composable
private fun BlockOfferSaveFailedPreview() = PeakPreview {
    BlockOfferContent(previewOffer().copy(saveFailed = true), onAction = {})
}

@Preview(locale = "hr", fontScale = 1.3f)
@Composable
private fun BlockOfferCroatianPreview() = PeakPreview {
    BlockOfferContent(previewOffer(inGrams = true), onAction = {})
}
//endregion
