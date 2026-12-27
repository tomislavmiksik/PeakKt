package dev.tomislavmiksik.peak.ui.licenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.AppVersion
import dev.tomislavmiksik.peak.ui.base.components.BackHeader
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.RowIcon
import dev.tomislavmiksik.peak.ui.base.components.SectionTitle
import dev.tomislavmiksik.peak.ui.base.components.SettingsRowFrame
import dev.tomislavmiksik.peak.ui.base.openHealthConnectSettings
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

private const val USDA_URL = "https://fdc.nal.usda.gov/"
private const val OPEN_FOOD_FACTS_URL = "https://world.openfoodfacts.org/"
private const val ODBL_URL = "https://opendatacommons.org/licenses/odbl/1-0/"
private const val STORYSET_URL = "https://storyset.com/"

/** Data sources and licenses (TOM-139), from Profile. */
@Composable
fun DataSourcesScreen(
    onBack: () -> Unit,
    onOpenLibraries: () -> Unit,
    viewModel: LicensesViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    DataSourcesContent(
        state = state,
        onBack = onBack,
        onOpenLibraries = onOpenLibraries,
        onOpenHealthConnect = context::openHealthConnectSettings,
        onOpenPage = rememberWebLink(snackbarHostState),
        snackbarHostState = snackbarHostState,
    )
}

@Composable
private fun DataSourcesContent(
    state: LicensesState,
    onBack: () -> Unit,
    onOpenLibraries: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onOpenPage: (String) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { PeakSnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            BackHeader(title = stringResource(R.string.profile_licenses), onBack = onBack, tag = "sources")
            Column(
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PeakSpacing.lg)
                    .padding(bottom = PeakSpacing.xxl),
            ) {
                FoodData(onOpenPage)
                SectionTitle(stringResource(R.string.sources_health))
                PeakCard {
                    LinkRow(
                        title = stringResource(R.string.profile_health_connect),
                        subtitle = stringResource(R.string.sources_health_connect_sub),
                        tag = "sources-health-connect",
                        icon = RowIcon(Icons.Outlined.FavoriteBorder, PeakTheme.extendedColors.data.heart),
                        clickLabel = stringResource(R.string.profile_health_connect_open),
                        onClick = onOpenHealthConnect,
                    )
                }
                OpenSource(state, onOpenLibraries, onOpenPage)
                AboutPeak(state.version)
            }
        }
    }
}

@Composable
private fun FoodData(onOpenPage: (String) -> Unit) {
    val data = PeakTheme.extendedColors.data
    SectionTitle(stringResource(R.string.sources_food))
    PeakCard(verticalSpacing = PeakSpacing.xs) {
        LinkRow(
            title = stringResource(R.string.sources_usda),
            subtitle = stringResource(R.string.sources_usda_sub),
            tag = "sources-usda",
            icon = RowIcon(Icons.AutoMirrored.Outlined.MenuBook, data.weight),
            onClick = { onOpenPage(USDA_URL) },
        )
        LinkRow(
            title = stringResource(R.string.add_food_source_off),
            subtitle = stringResource(R.string.sources_off_sub),
            tag = "sources-off",
            icon = RowIcon(Icons.Outlined.QrCodeScanner, data.weight),
            onClick = { onOpenPage(OPEN_FOOD_FACTS_URL) },
        )
        LinkRow(
            title = stringResource(R.string.sources_odbl),
            subtitle = stringResource(R.string.sources_odbl_sub),
            tag = "sources-odbl",
            onClick = { onOpenPage(ODBL_URL) },
        )
    }
}

@Composable
private fun OpenSource(state: LicensesState, onOpenLibraries: () -> Unit, onOpenPage: (String) -> Unit) {
    SectionTitle(stringResource(R.string.sources_open_source))
    PeakCard(verticalSpacing = PeakSpacing.xs) {
        // Without the count until the list is read; the list's own screen says so if it can't be.
        SettingsRowFrame(
            title = stringResource(R.string.licenses_title),
            subtitle = state.libraries?.let {
                pluralStringResource(R.plurals.sources_libraries, it.size, it.size)
            },
            tag = "sources-libraries",
            subtitleTag = "sources-libraries-sub",
            onClick = onOpenLibraries,
        ) {}
        LinkRow(
            title = stringResource(R.string.sources_illustrations),
            subtitle = stringResource(R.string.sources_illustrations_sub),
            tag = "sources-illustrations",
            onClick = { onOpenPage(STORYSET_URL) },
        )
    }
}

@Composable
private fun AboutPeak(version: AppVersion) {
    Column(
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        modifier = Modifier.padding(top = PeakSpacing.sm),
    ) {
        SmallText(stringResource(R.string.sources_version, version.name, version.code), "sources-version")
        SmallText(stringResource(R.string.sources_where_data_stays), "sources-where")
    }
}

@Composable
private fun SmallText(text: String, tag: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag(tag),
    )
}

/** A row that leaves Peak; the mark at its end says so. Its subtitle's test ID is `<tag>-sub`. */
@Composable
private fun LinkRow(
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit,
    icon: RowIcon? = null,
    clickLabel: String = stringResource(R.string.licenses_open_browser),
) {
    SettingsRowFrame(
        title = title,
        subtitle = subtitle,
        tag = tag,
        subtitleTag = "$tag-sub",
        icon = icon,
        clickLabel = clickLabel,
        onClick = onClick,
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

//region Previews
@Composable
private fun DataSourcesPreview(state: LicensesState) = PeakPreview {
    DataSourcesContent(state, onBack = {}, onOpenLibraries = {}, onOpenHealthConnect = {}, onOpenPage = {})
}

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "hr", name = "In Croatian")
@Composable
private fun DataSourcesLoadedPreview() =
    DataSourcesPreview(LicensesState(AppVersion("1.0.0", 42), libraries = previewLibraries))

@PreviewLightDark
@Composable
private fun DataSourcesLoadingPreview() = DataSourcesPreview(LicensesState(AppVersion("1.0.0", 42)))
//endregion
