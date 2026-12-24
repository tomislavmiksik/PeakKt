package dev.tomislavmiksik.peak.ui.importexport

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.ImportSource
import dev.tomislavmiksik.peak.core.domain.model.LimbPick
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.TintedIcon
import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** The preview of a Hevy file (mock-ups 03 and 04): nothing is saved until Import. */
@Composable
internal fun HevyPreview(
    state: HevyImportState.Preview,
    onAction: (HevyImportAction) -> Unit,
    onPickFile: () -> Unit,
) {
    val data = PeakTheme.extendedColors.data
    FileCard(
        name = state.fileName,
        line = pluralStringResource(
            R.plurals.hevy_file_days,
            state.days,
            state.days,
            localizedDateText(state.firstDay),
            localizedDateText(state.lastDay),
        ),
        onChange = onPickFile.takeIf { !state.importing },
    )
    PeakCard(modifier = sidePadding, verticalSpacing = PeakSpacing.xs) {
        ImportCardTitle(stringResource(R.string.hevy_in_file))
        KindRows(state.kindCounts, tagPrefix = "hevy-kind")
        if (!state.hasLengths) {
            KindRow(
                name = stringResource(R.string.hevy_kind_measurements),
                family = null,
                value = stringResource(R.string.hevy_none),
                tag = "hevy-kind-measurements",
            )
        }
        if (state.source == ImportSource.HEVY) {
            InfoNote(stringResource(R.string.hevy_left_out_note), Modifier.padding(top = PeakSpacing.sm))
        }
        UnreadableRows(state.unreadableRows)
    }
    if (state.hasArms || state.hasThighs) LimbsCard(state, onAction, data.measurements)
    if (state.plan.existingDays > 0) {
        ExistingCard(
            days = state.plan.existingDays,
            body = stringResource(R.string.hevy_existing_body),
            overwrite = stringResource(
                if (state.source == ImportSource.PEAK) R.string.peak_overwrite else R.string.hevy_overwrite,
            ),
            choice = state.choice,
            family = data.weight,
            enabled = !state.importing,
            onSelect = { onAction(HevyImportAction.PickChoice(it)) },
        )
    }
    if (state.canWriteHealthConnect) HealthConnectCard(state, onAction)
    if (state.saveFailed) SaveFailed()
    ImportButton(state.daysToImport, state.importing) { onAction(HevyImportAction.Import) }
}

/** "N rows couldn't be read and are left out.", when there are some. */
@Composable
internal fun UnreadableRows(count: Int) {
    if (count > 0) {
        Text(
            text = pluralStringResource(R.plurals.hevy_unreadable, count, count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(top = PeakSpacing.xs)
                .testTag("hevy-unreadable"),
        )
    }
}

/** Days Peak already has, with Keep Peak's or the overwrite option. */
@Composable
@Suppress("LongParameterList")
internal fun ExistingCard(
    days: Int,
    body: String,
    overwrite: String,
    choice: ExistingChoice,
    family: ColorFamily,
    enabled: Boolean,
    onSelect: (ExistingChoice) -> Unit,
) {
    PeakCard(modifier = sidePadding, verticalSpacing = PeakSpacing.sm) {
        ImportCardTitle(
            text = stringResource(R.string.hevy_existing_title),
            trailing = pluralStringResource(R.plurals.hevy_days, days, days),
            trailingTag = "hevy-existing-count",
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Segments(
            options = listOf(
                ExistingChoice.KEEP_PEAK to stringResource(R.string.hevy_keep_peak),
                ExistingChoice.OVERWRITE to overwrite,
            ),
            selected = choice,
            family = family,
            tagPrefix = "hevy-existing",
            onSelect = onSelect,
            enabled = enabled,
        )
    }
}

/** The save failed: real error colours (AGENTS.md, 2026-12-10). */
@Composable
internal fun SaveFailed() {
    Text(
        text = stringResource(R.string.hevy_save_failed),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = sidePadding.testTag("hevy-save-error"),
    )
}

/** "Import N days", busy while saving. */
@Composable
internal fun ImportButton(count: Int, importing: Boolean, onClick: () -> Unit) {
    PillButton(
        text = if (count == 0) {
            stringResource(R.string.hevy_import_nothing)
        } else {
            pluralStringResource(R.plurals.hevy_import_days, count, count)
        },
        tag = "hevy-import",
        enabled = count > 0,
        busy = importing,
        onClick = onClick,
    )
}

@Composable
private fun LimbsCard(state: HevyImportState.Preview, onAction: (HevyImportAction) -> Unit, family: ColorFamily) {
    val options = listOf(
        LimbPick.LEFT to stringResource(R.string.hevy_left),
        LimbPick.RIGHT to stringResource(R.string.hevy_right),
        LimbPick.AVERAGE to stringResource(R.string.hevy_average),
    )
    PeakCard(modifier = sidePadding, verticalSpacing = PeakSpacing.sm) {
        ImportCardTitle(stringResource(R.string.hevy_limbs_title))
        Text(
            text = stringResource(R.string.hevy_limbs_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.hasArms) {
            Text(stringResource(R.string.hevy_kind_arms), style = MaterialTheme.typography.bodyLarge)
            Segments(
                options,
                state.arms,
                family,
                "hevy-arms",
                { onAction(HevyImportAction.PickArms(it)) },
                !state.importing,
            )
        }
        if (state.hasThighs) {
            Text(stringResource(R.string.hevy_kind_thighs), style = MaterialTheme.typography.bodyLarge)
            Segments(
                options,
                state.thighs,
                family,
                "hevy-thighs",
                { onAction(HevyImportAction.PickThighs(it)) },
                !state.importing,
            )
        }
    }
}

@Composable
private fun HealthConnectCard(state: HevyImportState.Preview, onAction: (HevyImportAction) -> Unit) {
    PeakCard(modifier = sidePadding, verticalSpacing = PeakSpacing.xs) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            TintedIcon(Icons.Outlined.FavoriteBorder, PeakTheme.extendedColors.data.heart)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.hevy_health_connect), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.hevy_health_connect_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                Switch(
                    checked = state.toHealthConnect,
                    onCheckedChange = { onAction(HevyImportAction.HealthConnectSwitch(it)) },
                    enabled = !state.importing,
                    modifier = Modifier.testTag("hevy-health-connect-switch"),
                )
            }
        }
    }
}

/** A pill and count for each kind in [counts], in the order given. */
@Composable
internal fun KindRows(counts: Map<MeasurementType, Int>, tagPrefix: String) {
    val data = PeakTheme.extendedColors.data
    counts.forEach { (type, count) ->
        val (name, family) = when (type) {
            MeasurementType.WEIGHT -> R.string.hevy_kind_weight to data.weight
            MeasurementType.BODY_FAT -> R.string.hevy_kind_body_fat to data.bodyFat
            MeasurementType.WAIST -> R.string.hevy_kind_waist to data.measurements
            MeasurementType.CHEST -> R.string.hevy_kind_chest to data.measurements
            MeasurementType.ARMS -> R.string.hevy_kind_arms to data.measurements
            MeasurementType.THIGHS -> R.string.hevy_kind_thighs to data.measurements
            MeasurementType.HIPS -> return@forEach
        }
        KindRow(
            name = stringResource(name),
            family = family,
            value = if (type == MeasurementType.WEIGHT) {
                pluralStringResource(R.plurals.hevy_weigh_ins, count, count)
            } else {
                pluralStringResource(R.plurals.hevy_days, count, count)
            },
            tag = "$tagPrefix-${type.name.lowercase().replace('_', '-')}",
        )
    }
}

@Composable
private fun localizedDateText(date: java.time.LocalDate): String =
    dev.tomislavmiksik.peak.ui.base.localizedDate(date, IMPORT_DATE_SKELETON)
