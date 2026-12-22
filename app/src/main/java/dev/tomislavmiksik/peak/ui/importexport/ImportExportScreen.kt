package dev.tomislavmiksik.peak.ui.importexport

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
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/** The types the file picker offers: CSV files report themselves in several ways. */
internal val CSV_MIME_TYPES =
    arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream")

/**
 * Import and export (TOM-150), opened from Profile's Your data card. From Hevy opens Android's
 * file picker, which needs no storage permission; a picked file opens Import from Hevy.
 */
@Composable
fun ImportExportScreen(onBack: () -> Unit, onFilePicked: (String) -> Unit, modifier: Modifier = Modifier) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { onFilePicked(it.toString()) }
    }
    ImportExportContent(onBack = onBack, onFromHevy = { picker.launch(CSV_MIME_TYPES) }, modifier = modifier)
}

@Composable
private fun ImportExportContent(onBack: () -> Unit, onFromHevy: () -> Unit, modifier: Modifier = Modifier) {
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
            HomeCard(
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
                    onClick = onFromHevy,
                )
                ImportNote(stringResource(R.string.import_export_note))
            }
        }
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun ImportExportPreview() = PeakPreview { ImportExportContent(onBack = {}, onFromHevy = {}) }

@Preview(locale = "hr", name = "In Croatian")
@Composable
private fun ImportExportCroatianPreview() = PeakPreview { ImportExportContent(onBack = {}, onFromHevy = {}) }
//endregion
