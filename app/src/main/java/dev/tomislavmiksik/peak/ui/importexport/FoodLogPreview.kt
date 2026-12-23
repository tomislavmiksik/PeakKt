package dev.tomislavmiksik.peak.ui.importexport

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan
import dev.tomislavmiksik.peak.core.domain.model.FoodLogRow
import dev.tomislavmiksik.peak.core.domain.model.MacroGrams
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.TintedIcon
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.LocalTime

/** The preview of a Peak food log export (TOM-151): nothing is saved until Import. */
@Composable
internal fun FoodLogPreview(
    state: HevyImportState.FoodPreview,
    onAction: (HevyImportAction) -> Unit,
    onPickFile: () -> Unit,
) {
    FileCard(
        name = state.fileName,
        line = pluralStringResource(
            R.plurals.hevy_file_days,
            state.days,
            state.days,
            localizedDate(state.firstDay, IMPORT_DATE_SKELETON),
            localizedDate(state.lastDay, IMPORT_DATE_SKELETON),
        ),
        onChange = onPickFile.takeIf { !state.importing },
    )
    HomeCard(modifier = sidePadding, verticalSpacing = PeakSpacing.xs) {
        ImportCardTitle(stringResource(R.string.hevy_in_file))
        FoodKindRows(state.foods, state.quickAdds, tagPrefix = "peak-food-kind")
        UnreadableRows(state.unreadableRows)
    }
    if (state.plan.existingDays > 0) {
        ExistingCard(
            days = state.plan.existingDays,
            body = stringResource(R.string.peak_food_existing_body),
            overwrite = stringResource(R.string.peak_overwrite),
            choice = state.choice,
            family = PeakTheme.extendedColors.data.carbs,
            enabled = !state.importing,
            onSelect = { onAction(HevyImportAction.PickChoice(it)) },
        )
    }
    if (state.saveFailed) SaveFailed()
    ImportButton(state.daysToImport, state.importing) { onAction(HevyImportAction.Import) }
}

/** Done after a food log import: the days, the counts, the skipped days, Nutrition and Done. */
@Composable
internal fun FoodLogDone(state: HevyImportState.FoodDone, onSeeNutrition: () -> Unit, onDone: () -> Unit) {
    val plan = state.plan
    HomeCard(modifier = sidePadding, verticalSpacing = PeakSpacing.md) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            TintedIcon(Icons.Outlined.CheckCircle, PeakTheme.extendedColors.data.carbs)
            Column(Modifier.weight(1f)) {
                Text(
                    text = plan.changedDays.size.let { pluralStringResource(R.plurals.hevy_done_title, it, it) },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("hevy-done-title"),
                )
                if (plan.changedDays.isNotEmpty()) {
                    Text(
                        text = dateRange(plan.changedDays.first(), plan.changedDays.last()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("hevy-done-dates"),
                    )
                }
            }
        }
        Column {
            FoodKindRows(plan.foods, plan.quickAdds, tagPrefix = "peak-food-done-kind")
            if (plan.skippedDays > 0) {
                KindRow(
                    name = stringResource(R.string.hevy_skipped),
                    family = null,
                    value = pluralStringResource(R.plurals.hevy_skipped_days, plan.skippedDays, plan.skippedDays),
                    tag = "hevy-done-skipped",
                )
            }
        }
    }
    PillButton(stringResource(R.string.peak_see_nutrition), "peak-see-nutrition", onClick = onSeeNutrition)
    OutlinedButton(
        onClick = onDone,
        shape = CircleShape,
        modifier = sidePadding
            .fillMaxWidth()
            .testTag("hevy-done"),
    ) { Text(stringResource(R.string.hevy_done)) }
}

/** Foods and Quick adds with their entry counts; a kind with none is left out. */
@Composable
private fun FoodKindRows(foods: Int, quickAdds: Int, tagPrefix: String) {
    val data = PeakTheme.extendedColors.data
    if (foods > 0) {
        KindRow(
            name = stringResource(R.string.peak_kind_foods),
            family = data.carbs,
            value = pluralStringResource(R.plurals.peak_entries, foods, foods),
            tag = "$tagPrefix-foods",
        )
    }
    if (quickAdds > 0) {
        KindRow(
            name = stringResource(R.string.peak_kind_quick),
            family = data.protein,
            value = pluralStringResource(R.plurals.peak_entries, quickAdds, quickAdds),
            tag = "$tagPrefix-quick",
        )
    }
}

//region Previews
private val previewToday = LocalDate.of(2026, 12, 22)

private fun row(kcal: Double, food: String? = null) =
    FoodLogRow(LocalTime.NOON, food, if (food == null) null else 200.0, kcal, MacroGrams(20.0, 30.0, 10.0))

private val previewPlan = FoodLogImportPlan(
    days = sortedMapOf(
        previewToday.minusDays(1) to listOf(row(300.0, "Chicken"), row(450.0)),
        previewToday to listOf(row(250.0, "Oats")),
    ),
    replace = false,
    existingDays = 1,
    skippedDays = 1,
)

private val previewState = HevyImportState.FoodPreview(
    fileName = "peak-food-log-2026-12-22.csv",
    firstDay = previewToday.minusDays(47),
    lastDay = previewToday,
    days = 48,
    foods = 120,
    quickAdds = 1,
    unreadableRows = 2,
    choice = ExistingChoice.KEEP_PEAK,
    plan = previewPlan,
)

@Composable
private fun FoodPreviewOf(state: HevyImportState) = PeakPreview {
    HevyImportContent(state = state, onAction = {}, onBack = {}, onPickFile = {}, onSeeProgress = {}, peak = true)
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun FoodLogPreviewPreview() = FoodPreviewOf(previewState)

@PreviewLightDark
@Composable
private fun FoodLogImportingPreview() = FoodPreviewOf(previewState.copy(importing = true))

@PreviewLightDark
@Composable
private fun FoodLogSaveFailedPreview() = FoodPreviewOf(previewState.copy(saveFailed = true))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun FoodLogDonePreview() = FoodPreviewOf(HevyImportState.FoodDone(previewPlan))

@Preview(locale = "hr", name = "In Croatian")
@Composable
private fun FoodLogCroatianPreview() = FoodPreviewOf(previewState)
//endregion
