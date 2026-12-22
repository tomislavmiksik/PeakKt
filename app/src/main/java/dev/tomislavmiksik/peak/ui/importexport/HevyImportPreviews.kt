package dev.tomislavmiksik.peak.ui.importexport

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.HevyImportPlan
import dev.tomislavmiksik.peak.core.domain.model.ImportSource
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import java.time.LocalDate

// Previews of Import from Hevy (TOM-150): one per state, with made-up numbers.

private val first = LocalDate.of(2024, 3, 28)
private val last = LocalDate.of(2026, 12, 20)

private fun previewPlan(changed: Int, existing: Int, skipped: Int, counts: Map<MeasurementType, Int>) = HevyImportPlan(
    actions = emptyList(),
    existingDays = existing,
    changedDays = List(changed) { first.plusDays(it.toLong()) },
    skippedDays = skipped,
    savedCounts = counts,
)

private val weightOnly = HevyImportState.Preview(
    fileName = "measurement_data.csv",
    firstDay = first,
    lastDay = last,
    days = 205,
    kindCounts = mapOf(MeasurementType.WEIGHT to 205, MeasurementType.BODY_FAT to 33),
    unreadableRows = 0,
    hasArms = false,
    hasThighs = false,
    canWriteHealthConnect = true,
    plan = previewPlan(166, 39, 39, mapOf(MeasurementType.WEIGHT to 166, MeasurementType.BODY_FAT to 28)),
)

private val withLimbs = weightOnly.copy(
    days = 64,
    kindCounts = mapOf(
        MeasurementType.WEIGHT to 64,
        MeasurementType.BODY_FAT to 12,
        MeasurementType.WAIST to 30,
        MeasurementType.CHEST to 30,
        MeasurementType.ARMS to 30,
        MeasurementType.THIGHS to 30,
    ),
    unreadableRows = 2,
    hasArms = true,
    hasThighs = true,
    canWriteHealthConnect = false,
    plan = previewPlan(58, 6, 6, emptyMap()),
)

@Composable
private fun HevyPreviewOf(state: HevyImportState) = PeakPreview {
    HevyImportContent(state = state, onAction = {}, onBack = {}, onPickFile = {}, onSeeProgress = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HevyImportPreviewWeightOnly() = HevyPreviewOf(weightOnly)

@PreviewLightDark
@Composable
private fun HevyImportPreviewArmsThighs() = HevyPreviewOf(withLimbs)

@Preview(locale = "hr", name = "In Croatian")
@Composable
private fun HevyImportPreviewCroatian() = HevyPreviewOf(withLimbs)

@PreviewLightDark
@Composable
private fun HevyImportPreviewImporting() = HevyPreviewOf(weightOnly.copy(importing = true))

@PreviewLightDark
@Composable
private fun HevyImportPreviewSaveFailed() = HevyPreviewOf(weightOnly.copy(saveFailed = true))

@PreviewLightDark
@Composable
private fun HevyImportPreviewNothingNew() = HevyPreviewOf(weightOnly.copy(plan = previewPlan(0, 205, 205, emptyMap())))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HevyImportDonePreview() = HevyPreviewOf(
    HevyImportState.Done(weightOnly.plan, DoneHealthConnect.SAVED),
)

@PreviewLightDark
@Composable
private fun HevyImportDoneLaterPreview() = HevyPreviewOf(
    HevyImportState.Done(previewPlan(10, 0, 0, mapOf(MeasurementType.WEIGHT to 10)), DoneHealthConnect.LATER),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HevyImportWrongFilePreview() = HevyPreviewOf(
    HevyImportState.CantRead("workout_data.csv", CantReadReason.WORKOUTS),
)

@PreviewLightDark
@Composable
private fun HevyImportNothingPreview() = HevyPreviewOf(HevyImportState.CantRead("neck.csv", CantReadReason.NOTHING))

@PreviewLightDark
@Composable
private fun HevyImportOtherFilePreview() = HevyPreviewOf(HevyImportState.CantRead(null, CantReadReason.OTHER))

@PreviewLightDark
@Composable
private fun HevyImportReadingPreview() = HevyPreviewOf(HevyImportState.Reading)

@PreviewLightDark
@Composable
private fun HevyImportLoadFailedPreview() = HevyPreviewOf(HevyImportState.LoadFailed)

// A Peak measurements export (TOM-151): no Arms and thighs card, no Hevy note, the file's overwrite.
@Composable
private fun PeakPreviewOf(state: HevyImportState) = PeakPreview {
    HevyImportContent(state = state, onAction = {}, onBack = {}, onPickFile = {}, onSeeProgress = {}, peak = true)
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakMeasurementsPreview() = PeakPreviewOf(
    withLimbs.copy(
        fileName = "peak-measurements-2026-12-22.csv",
        hasArms = false,
        hasThighs = false,
        source = ImportSource.PEAK,
    ),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun PeakWrongFilePreview() = PeakPreviewOf(HevyImportState.CantRead(
    "measurement_data.csv",
    CantReadReason.NOT_PEAK,
))

@PreviewLightDark
@Composable
private fun PeakNothingPreview() = PeakPreviewOf(HevyImportState.CantRead(
    "peak-food-log.csv",
    CantReadReason.NOTHING_PEAK,
))
