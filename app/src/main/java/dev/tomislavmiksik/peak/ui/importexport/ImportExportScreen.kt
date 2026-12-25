package dev.tomislavmiksik.peak.ui.importexport

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.ImportSource
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.InfoNote
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/** The types the file picker offers: CSV files report themselves in several ways. */
internal val CSV_MIME_TYPES =
    arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")

/**
 * Import and export (TOM-150, TOM-151), opened from Profile's Your data card. From Hevy and From a
 * Peak export open Android's file picker, which needs no storage permission; a picked file opens
 * the import screen for its source. Export writes the ticked files and opens the share menu.
 */
@Composable
fun ImportExportScreen(
    onBack: () -> Unit,
    onFilePicked: (uri: String, source: ImportSource) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportExportViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.export_share_title)
    var source by rememberSaveable { mutableStateOf(ImportSource.HEVY) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onFilePicked(it.toString(), source) }
    }
    EventsEffect(viewModel) { event ->
        when (event) {
            is ExportEvent.Share -> context.startActivity(shareIntent(event.uris.map(Uri::parse), shareTitle))
        }
    }
    ImportExportContent(
        state = state,
        onAction = viewModel::trySendAction,
        onBack = onBack,
        onPick = {
            source = it
            picker.launch(CSV_MIME_TYPES)
        },
        modifier = modifier,
    )
}

/** Android's share menu with the export files, each readable by the app the person picks. */
private fun shareIntent(uris: List<Uri>, title: String): Intent {
    val send = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.single())
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
    }
    send.type = CSV_TYPE
    send.clipData = ClipData.newRawUri(null, uris.first()).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return Intent.createChooser(send, title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

private const val CSV_TYPE = "text/csv"

@Composable
private fun ImportExportContent(
    state: ExportState,
    onAction: (ExportAction) -> Unit,
    onBack: () -> Unit,
    onPick: (ImportSource) -> Unit,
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
            BackAndTitle(stringResource(R.string.import_export_title), "import-export", onBack)
            PeakCard(
                modifier = Modifier.padding(horizontal = PeakSpacing.lg),
                verticalSpacing = PeakSpacing.sm,
            ) {
                ImportCardTitle(stringResource(R.string.import_export_import))
                Text(
                    text = stringResource(R.string.import_export_import_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("import-export-import-body"),
                )
                ImportNavRow(
                    icon = Icons.Outlined.FitnessCenter,
                    family = PeakTheme.extendedColors.data.weight,
                    title = stringResource(R.string.import_export_hevy),
                    subtitle = stringResource(R.string.import_export_hevy_sub),
                    tag = "import-export-hevy",
                    onClick = { onPick(ImportSource.HEVY) },
                )
                ImportNavRow(
                    icon = Icons.Outlined.Description,
                    family = PeakTheme.extendedColors.data.goal,
                    title = stringResource(R.string.import_export_peak),
                    subtitle = stringResource(R.string.import_export_peak_sub),
                    tag = "import-export-peak",
                    onClick = { onPick(ImportSource.PEAK) },
                )
                InfoNote(stringResource(R.string.import_export_note))
            }
            ExportCard(state, onAction)
            if (state.hasData) FilesCard(state.today)
        }
    }
}

//region Previews
private val previewState = ExportState(
    measurementDays = 205,
    foodDays = 48,
    lastExport = LocalDate.of(2026, 12, 3),
    today = LocalDate.of(2026, 12, 22),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ImportExportPreview() = PeakPreview {
    ImportExportContent(state = previewState, onAction = {}, onBack = {}, onPick = {})
}

@PreviewLightDark
@Composable
private fun ImportExportNothingPreview() = PeakPreview {
    ImportExportContent(state = ExportState(
        measurementDays = 0,
        foodDays = 0,
        today = previewState.today,
    ), onAction = {}, onBack = {}, onPick = {})
}

@Preview(locale = "hr", name = "In Croatian")
@Composable
private fun ImportExportCroatianPreview() = PeakPreview {
    ImportExportContent(state = previewState, onAction = {}, onBack = {}, onPick = {})
}
//endregion
