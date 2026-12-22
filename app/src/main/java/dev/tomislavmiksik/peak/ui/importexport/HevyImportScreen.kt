package dev.tomislavmiksik.peak.ui.importexport

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.TintedIcon
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/** Day, short month and year in Peak's language: "28 Mar 2024", "Mar 28, 2024", "28. ožu 2024.". */
internal const val IMPORT_DATE_SKELETON = "dMMMyyyy"

internal val sidePadding = Modifier.padding(horizontal = PeakSpacing.lg)

/**
 * Import from Hevy (TOM-150): the preview of a picked file, Import, and the summary. Nothing is
 * saved before Import. Back during the save is held, so the import can't be left half-way.
 */
@Composable
fun HevyImportScreen(
    onBack: () -> Unit,
    onSeeProgress: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HevyImportViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.trySendAction(HevyImportAction.FilePicked(it.toString())) }
    }
    val importing = (state as? HevyImportState.Preview)?.importing == true
    BackHandler(enabled = importing) {}
    HevyImportContent(
        state = state,
        onAction = viewModel::trySendAction,
        onBack = onBack,
        onPickFile = { picker.launch(CSV_MIME_TYPES) },
        onSeeProgress = {
            viewModel.trySendAction(HevyImportAction.SeeOnProgress)
            onSeeProgress()
        },
        modifier = modifier,
    )
}

@Composable
internal fun HevyImportContent(
    state: HevyImportState,
    onAction: (HevyImportAction) -> Unit,
    onBack: () -> Unit,
    onPickFile: () -> Unit,
    onSeeProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = PeakSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            val importing = (state as? HevyImportState.Preview)?.importing == true
            BackAndTitle(stringResource(R.string.hevy_title), "hevy", onBack, backEnabled = !importing)
            when (state) {
                HevyImportState.Reading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.testTag("hevy-loading"))
                }
                HevyImportState.LoadFailed -> LoadFailed { onAction(HevyImportAction.Retry) }
                is HevyImportState.CantRead -> CantRead(state, onPickFile)
                is HevyImportState.Preview -> HevyPreview(state, onAction, onPickFile)
                is HevyImportState.Done -> HevyDone(state, onSeeProgress, onDone = onBack)
            }
        }
    }
}

/** The picked file's name and what it holds, with Change to pick another. */
@Composable
internal fun FileCard(name: String, line: String, onChange: (() -> Unit)?) {
    HomeCard(modifier = sidePadding, verticalSpacing = PeakSpacing.sm) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            TintedIcon(Icons.Outlined.Description, PeakTheme.extendedColors.data.weight)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("hevy-file-name"))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("hevy-file-days"),
                )
            }
            onChange?.let {
                TextButton(onClick = it, modifier = Modifier.testTag("hevy-change")) {
                    Text(stringResource(R.string.hevy_change))
                }
            }
        }
    }
}

@Composable
private fun CantRead(state: HevyImportState.CantRead, onPickFile: () -> Unit) {
    state.fileName?.let { FileCard(it, stringResource(R.string.hevy_not_measurements), onChange = null) }
    HomeCard(modifier = sidePadding, verticalSpacing = PeakSpacing.sm) {
        val nothing = state.reason == CantReadReason.NOTHING
        ImportCardTitle(stringResource(if (nothing) R.string.hevy_nothing_title else R.string.hevy_cant_read_title))
        Text(
            text = stringResource(
                when (state.reason) {
                    CantReadReason.WORKOUTS -> R.string.hevy_cant_read_workouts
                    CantReadReason.OTHER -> R.string.hevy_cant_read_other
                    CantReadReason.NOTHING -> R.string.hevy_nothing_body
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("hevy-cant-read-reason"),
        )
    }
    PillButton(stringResource(R.string.hevy_choose_another), "hevy-choose-another", onClick = onPickFile)
}

@Composable
private fun LoadFailed(onRetry: () -> Unit) {
    HomeCard(modifier = sidePadding, verticalSpacing = PeakSpacing.sm) {
        Text(
            text = stringResource(R.string.common_error),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag("hevy-load-error"),
        )
    }
    PillButton(stringResource(R.string.hevy_try_again), "hevy-retry", onClick = onRetry)
}

@Composable
private fun HevyDone(state: HevyImportState.Done, onSeeProgress: () -> Unit, onDone: () -> Unit) {
    val plan = state.plan
    HomeCard(modifier = sidePadding, verticalSpacing = PeakSpacing.md) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            TintedIcon(Icons.Outlined.CheckCircle, PeakTheme.extendedColors.data.weight)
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
            KindRows(plan.savedCounts, tagPrefix = "hevy-done-kind")
            if (plan.skippedDays > 0) {
                KindRow(
                    name = stringResource(R.string.hevy_skipped),
                    family = null,
                    value = pluralStringResource(R.plurals.hevy_skipped_days, plan.skippedDays, plan.skippedDays),
                    tag = "hevy-done-skipped",
                )
            }
        }
        val line = when (state.healthConnect) {
            DoneHealthConnect.SAVED -> R.string.hevy_done_health_connect
            DoneHealthConnect.LATER -> R.string.hevy_done_health_connect_later
            DoneHealthConnect.NONE -> null
        }
        line?.let {
            Text(
                text = stringResource(it),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("hevy-done-health-connect"),
            )
        }
    }
    PillButton(stringResource(R.string.hevy_see_progress), "hevy-see-progress", onClick = onSeeProgress)
    OutlinedButton(
        onClick = onDone,
        shape = CircleShape,
        modifier = sidePadding
            .fillMaxWidth()
            .testTag("hevy-done"),
    ) { Text(stringResource(R.string.hevy_done)) }
}

/** The main action: a full-width pill button. */
@Composable
internal fun PillButton(
    text: String,
    tag: String,
    enabled: Boolean = true,
    busy: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        shape = CircleShape,
        modifier = sidePadding
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Text(text)
    }
}

/** "28 Mar 2024 – 20 Dec 2026". */
@Composable
internal fun dateRange(first: LocalDate, last: LocalDate): String = stringResource(
    R.string.progress_range_dates,
    localizedDate(first, IMPORT_DATE_SKELETON),
    localizedDate(last, IMPORT_DATE_SKELETON),
)
