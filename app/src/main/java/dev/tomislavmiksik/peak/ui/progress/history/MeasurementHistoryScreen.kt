package dev.tomislavmiksik.peak.ui.progress.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.BODY_LENGTH_TYPES
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.MeasurementUndo
import dev.tomislavmiksik.peak.core.domain.model.Period
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.BackHeader
import dev.tomislavmiksik.peak.ui.base.components.ChipRow
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.PeriodPicker
import dev.tomislavmiksik.peak.ui.base.components.PillChip
import dev.tomislavmiksik.peak.ui.base.components.SectionTitle
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.base.components.tabular
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.progress.MeasurementDraft
import dev.tomislavmiksik.peak.ui.progress.MeasurementField
import dev.tomislavmiksik.peak.ui.progress.components.MeasurementChart
import dev.tomislavmiksik.peak.ui.progress.lengthName
import dev.tomislavmiksik.peak.ui.progress.lengthText
import dev.tomislavmiksik.peak.ui.progress.signedLengthText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Measurement history (TOM-113), from Progress's measurements card. */
@Composable
fun MeasurementHistoryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeasurementHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    fun offerUndo(message: Int, undo: MeasurementUndo) = scope.launch {
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
            ToneSnackbarVisuals(
                message = resources.getString(message),
                tone = SnackbarTone.Success,
                actionLabel = resources.getString(R.string.progress_undo),
            ),
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.trySendAction(MeasurementHistoryAction.Undo(undo))
    }

    EventsEffect(viewModel) { event ->
        when (event) {
            is MeasurementHistoryEvent.ShowSaved -> offerUndo(R.string.progress_snackbar_saved, event.undo)
            is MeasurementHistoryEvent.ShowDeleted -> offerUndo(R.string.history_entry_deleted, event.undo)
            MeasurementHistoryEvent.ShowFailed -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(
                        resources.getString(R.string.progress_snackbar_save_failed),
                        SnackbarTone.Error,
                    ),
                )
            }
        }
    }
    val photos = rememberDayPhotos(snackbarHostState)
    MeasurementHistoryContent(state, viewModel::trySendAction, onBack, modifier, snackbarHostState, photos)
}

@Composable
private fun MeasurementHistoryContent(
    state: MeasurementHistoryState,
    onAction: (MeasurementHistoryAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    photos: DayPhotos = DayPhotos(),
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The app's scaffold already handles the bars; this one only places the snackbar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { PeakSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
        ) {
            BackHeader(
                title = if (state.isLoading) {
                    stringResource(R.string.progress_measurements_title)
                } else {
                    lengthName(state.type)
                },
                subtitle = stringResource(R.string.history_waist_where)
                    .takeIf { !state.isLoading && state.type == MeasurementType.WAIST },
                onBack = onBack,
                tag = "history",
            )
            when {
                state.isLoading -> Unit
                state.isError -> EmptyState(
                    title = stringResource(R.string.progress_error_title),
                    body = stringResource(R.string.progress_error_body),
                    primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                        onAction(MeasurementHistoryAction.Retry)
                    },
                )

                else -> {
                    ChipRow {
                        BODY_LENGTH_TYPES.forEach { type ->
                            PillChip(
                                label = lengthName(type),
                                selected = type == state.type,
                                onClick = { onAction(MeasurementHistoryAction.SelectType(type)) },
                                tag = "measurement-part-${type.name.lowercase()}",
                            )
                        }
                    }
                    if (state.hasAny || photos.days.isNotEmpty()) {
                        PeriodPicker(
                            selection = state.selection,
                            today = state.today,
                            onSelect = { onAction(MeasurementHistoryAction.SelectPeriod(it)) },
                            tag = "history",
                            choices = listOf(Period.LastQuarter, Period.LastHalf, Period.All),
                            loggedDays = state.loggedDays,
                            firstDay = state.firstListedDay(photos.days),
                            modifier = Modifier.padding(horizontal = PeakSpacing.lg),
                        )
                        EntryList(state, onAction, photos)
                    } else {
                        Text(
                            text = stringResource(R.string.history_part_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(PeakSpacing.lg)
                                .testTag("measurement-history-empty"),
                        )
                    }
                }
            }
        }
    }
    state.entry?.let { EntryDialog(it, onAction) }
}

@Composable
private fun EntryList(
    state: MeasurementHistoryState,
    onAction: (MeasurementHistoryAction) -> Unit,
    photos: DayPhotos,
) {
    val unit = state.units.length
    val rows = state.rows(photos.days)
    LazyColumn(
        contentPadding = PaddingValues(
            start = PeakSpacing.lg,
            end = PeakSpacing.lg,
            top = PeakSpacing.sm,
            bottom = PeakSpacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "card") { SummaryCard(state, unit) }
        item(key = "entries") { SectionTitle(stringResource(R.string.history_entries)) }
        items(rows, key = { it.first.toString() }) { (day, cm) ->
            EntryRow(
                day = day,
                value = cm?.let { lengthText(it, unit) },
                isFirst = day == state.firstDate,
                today = state.today,
                photos = photos,
                onClick = { if (cm == null) photos.onOpen(day) else onAction(MeasurementHistoryAction.Edit(day)) },
            )
        }
        item(key = "note") { InfoNote(stringResource(R.string.history_measure_note), tag = "measurement-history-note") }
    }
}

@Composable
private fun SummaryCard(state: MeasurementHistoryState, unit: LengthUnit) {
    val first = state.entries.entries.firstOrNull()
    val last = state.entries.entries.lastOrNull()
    val change = state.changeCm
    PeakCard {
        HistoryHeadline(
            value = state.latestCm?.let { lengthText(it, unit) } ?: stringResource(R.string.progress_no_value),
            change = if (change != null && first != null) {
                stringResource(R.string.history_since, signedLengthText(change, unit), sinceDay(first.key, state.today))
            } else {
                null
            },
            valueTag = "measurement-history-latest",
            changeTag = "measurement-history-change",
        )
        if (first == null || last == null) {
            Text(
                text = stringResource(if (state.hasAny) R.string.history_range_empty else R.string.history_part_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(
                    if (state.hasAny) "measurement-range-empty" else "measurement-history-empty",
                ),
            )
        } else if (first.key != last.key) {
            MeasurementChart(
                history = state.entries,
                unit = unit,
                description = stringResource(
                    R.string.progress_measurement_chart_summary,
                    lengthName(state.type),
                    lengthText(first.value, unit),
                    sinceDay(first.key, state.today),
                    lengthText(last.value, unit),
                    sinceDay(last.key, state.today),
                ),
            )
        }
    }
}

/** A day: tapping it changes its entry, or without one ([value] null) opens its photos. */
@Composable
private fun EntryRow(
    day: LocalDate,
    value: String?,
    isFirst: Boolean,
    today: LocalDate,
    photos: DayPhotos,
    onClick: () -> Unit,
) {
    val tag = "measurement-entry-$day"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = PeakSpacing.touchTarget)
            .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm)
            .testTag(tag),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = localizedDate(day, if (day.year == today.year) "EEEEMMMd" else "EEEEMMMdy"),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (isFirst) {
                Text(
                    text = stringResource(R.string.history_first_entry),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("$tag-first"),
                )
            }
        }
        if (value == null) {
            DayPhotosIcon(day, Modifier.testTag("history-photos-$day"))
        } else {
            DayPhotosButton(day, photos)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabular(),
                modifier = Modifier.testTag("$tag-value"),
            )
            Icon(
                Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.history_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One entry's value: Save, or Delete with Undo after it, so it doesn't ask first. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun EntryDialog(entry: EditedEntry, onAction: (MeasurementHistoryAction) -> Unit) {
    val inCm = entry.draft.units.length == LengthUnit.CM
    val error = stringResource(
        if (inCm) R.string.measurement_error_length_cm else R.string.measurement_error_length_in,
    ).takeIf { entry.field in entry.draft.errors }
    AlertDialog(
        onDismissRequest = { onAction(MeasurementHistoryAction.EditCancel) },
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(
                text = stringResource(
                    R.string.history_edit_title,
                    lengthName(entry.field.type),
                    localizedDate(entry.date, "yMMMd"),
                ),
                modifier = Modifier.testTag("measurement-edit-title"),
            )
        },
        text = {
            OutlinedTextField(
                value = entry.draft.text(entry.field),
                onValueChange = { onAction(MeasurementHistoryAction.EditText(it)) },
                suffix = { Text(stringResource(if (inCm) R.string.unit_cm else R.string.unit_in)) },
                isError = error != null,
                supportingText = error?.let {
                    { Text(it, modifier = Modifier.testTag("measurement-edit-error")) }
                },
                enabled = !entry.draft.isSaving,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("measurement-edit-value"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onAction(MeasurementHistoryAction.EditSave) },
                enabled = entry.draft.canSave,
                modifier = Modifier.testTag("measurement-edit-save"),
            ) { Text(stringResource(R.string.measurement_save)) }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { onAction(MeasurementHistoryAction.EditDelete) },
                    enabled = !entry.draft.isSaving,
                    modifier = Modifier.testTag("measurement-edit-delete"),
                ) { Text(stringResource(R.string.common_delete)) }
                TextButton(
                    onClick = { onAction(MeasurementHistoryAction.EditCancel) },
                    enabled = !entry.draft.isSaving,
                    modifier = Modifier.testTag("measurement-edit-cancel"),
                ) { Text(stringResource(R.string.measurement_cancel)) }
            }
        },
    )
}

//region Previews
private val previewToday = LocalDate.of(2026, 12, 19)

private val previewState = MeasurementHistoryState(
    today = previewToday,
    isLoading = false,
    all = mapOf(
        MeasurementType.WAIST to listOf(102.0, 100.5, 100.0, 99.0, 98.5, 98.0)
            .withIndex().associate { (i, cm) -> previewToday.minusWeeks((5L - i) * 2) to cm },
    ),
)

@Composable
private fun HistoryPreview(
    state: MeasurementHistoryState,
    photoDays: Set<LocalDate> = setOf(previewToday),
) = PeakPreview {
    MeasurementHistoryContent(state, onAction = {}, onBack = {}, photos = DayPhotos(photoDays))
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementHistoryPreview() = HistoryPreview(previewState)

@PreviewLightDark
@Composable
private fun MeasurementHistoryPartEmptyPreview() =
    HistoryPreview(previewState.copy(chosenType = MeasurementType.ARMS), photoDays = emptySet())

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MeasurementHistoryOnlyPhotosPreview() =
    HistoryPreview(previewState, photoDays = setOf(previewToday, previewToday.minusDays(5)))

@PreviewLightDark
@Composable
private fun MeasurementHistoryPartOnlyPhotosPreview() =
    HistoryPreview(previewState.copy(chosenType = MeasurementType.ARMS))

@PreviewLightDark
@Composable
private fun MeasurementHistoryNoEntriesPreview() =
    HistoryPreview(previewState.copy(all = emptyMap()), photoDays = setOf(previewToday.minusDays(18)))

@PreviewLightDark
@Composable
private fun MeasurementHistoryErrorPreview() = HistoryPreview(previewState.copy(isError = true))

@PreviewLightDark
@Composable
private fun EntryDialogPreview() = PeakPreview {
    EntryDialog(
        EditedEntry(
            previewToday,
            MeasurementField.Waist,
            MeasurementDraft(Units(), mapOf(MeasurementField.Waist to "98.0"), focus = MeasurementField.Waist),
        ),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun EntryDialogErrorPreview() = PeakPreview {
    EntryDialog(
        EditedEntry(
            previewToday,
            MeasurementField.Waist,
            MeasurementDraft(Units(), mapOf(MeasurementField.Waist to "5"), focus = MeasurementField.Waist),
        ),
        onAction = {},
    )
}
//endregion
