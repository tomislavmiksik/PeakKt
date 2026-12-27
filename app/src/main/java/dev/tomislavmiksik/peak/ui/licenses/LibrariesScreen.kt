package dev.tomislavmiksik.peak.ui.licenses

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.AppVersion
import dev.tomislavmiksik.peak.core.domain.model.LibraryLicense
import dev.tomislavmiksik.peak.core.domain.model.OpenSourceLibrary
import dev.tomislavmiksik.peak.ui.base.components.BackHeader
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.SectionTitle
import dev.tomislavmiksik.peak.ui.base.components.SettingsRowFrame
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/** Open source licenses (TOM-139): every library in this build, by name. */
@Composable
fun LibrariesScreen(
    onBack: () -> Unit,
    onOpenLibrary: (String) -> Unit,
    viewModel: LicensesViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    LibrariesContent(state, onBack, onOpenLibrary, onRetry = { viewModel.trySendAction(LicensesAction.Retry) })
}

/** The license of the library [id], with its whole text. */
@Composable
fun LibraryLicenseScreen(
    id: String,
    onBack: () -> Unit,
    viewModel: LicensesViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LibraryLicenseContent(
        state = state,
        id = id,
        onBack = onBack,
        onOpenPage = rememberWebLink(snackbarHostState),
        onRetry = { viewModel.trySendAction(LicensesAction.Retry) },
        snackbarHostState = snackbarHostState,
    )
}

@Composable
private fun LibrariesContent(
    state: LicensesState,
    onBack: () -> Unit,
    onOpenLibrary: (String) -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        BackHeader(title = stringResource(R.string.licenses_title), onBack = onBack, tag = "libraries")
        LibrariesOrError(state, onRetry) { libraries ->
            LazyColumn(contentPadding = listPadding, modifier = Modifier.testTag("libraries-list")) {
                items(libraries, key = { it.id }) { library ->
                    val tag = "libraries-row-${library.id.substringAfter(':')}"
                    SettingsRowFrame(
                        title = library.name,
                        subtitle = stringResource(
                            R.string.licenses_row_sub,
                            library.version,
                            library.licenses.joinToString { it.name },
                        ),
                        tag = tag,
                        subtitleTag = "$tag-sub",
                        onClick = { onOpenLibrary(library.id) },
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun LibraryLicenseContent(
    state: LicensesState,
    id: String,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    onRetry: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val library = state.libraries?.firstOrNull { it.id == id }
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
            BackHeader(
                title = library?.name ?: stringResource(R.string.licenses_title),
                subtitle = library?.let { "${it.id} ${it.version}" },
                onBack = onBack,
                tag = "license",
            )
            LibrariesOrError(state, onRetry) {
                LazyColumn(contentPadding = listPadding, modifier = Modifier.testTag("license-text")) {
                    library?.licenses?.forEach { license ->
                        item { LicenseHeading(license, onOpenPage) }
                        items(license.paragraphs) {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = PeakSpacing.xs),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseHeading(license: LibraryLicense, onOpenPage: (String) -> Unit) {
    Column {
        SectionTitle(license.name)
        license.url?.let { url ->
            TextButton(onClick = { onOpenPage(url) }, modifier = Modifier.testTag("license-open")) {
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.padding(end = PeakSpacing.sm),
                )
                Text(stringResource(R.string.licenses_open_browser))
            }
        }
    }
}

/** [content] with the libraries, the error with Retry, or nothing for the moment the list is being read. */
@Composable
private fun LibrariesOrError(
    state: LicensesState,
    onRetry: () -> Unit,
    content: @Composable (List<OpenSourceLibrary>) -> Unit,
) {
    when {
        state.isError -> EmptyState(
            title = stringResource(R.string.licenses_error_title),
            body = stringResource(R.string.licenses_error_body),
            primaryAction = EmptyStateAction(stringResource(R.string.common_retry), onRetry),
        )

        state.libraries != null -> content(state.libraries)
    }
}

private val listPadding = PaddingValues(start = PeakSpacing.lg, end = PeakSpacing.lg, bottom = PeakSpacing.xxl)

//region Previews
private val previewLicense = LibraryLicense(
    name = "Apache License 2.0",
    url = "https://www.apache.org/licenses/LICENSE-2.0",
    paragraphs = listOf(
        "TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION",
        "1. Definitions.",
        "\"License\" shall mean the terms and conditions for use, reproduction, and distribution.",
    ),
)

internal val previewLibraries = listOf(
    OpenSourceLibrary("androidx.compose.ui:ui", "Compose UI", "1.13.1", listOf(previewLicense)),
    OpenSourceLibrary(
        "androidx.health.connect:connect-client-external-protobuf",
        "Health Connect Client External Protobuf",
        "1.1.0",
        listOf(previewLicense.copy(name = "BSD 3-Clause License")),
    ),
    OpenSourceLibrary("com.squareup.retrofit2:retrofit", "Retrofit", "2.11.0", listOf(previewLicense)),
)

private val previewState = LicensesState(AppVersion("1.0.0", 42), previewLibraries)
private val previewError = LicensesState(AppVersion("1.0.0", 42), isError = true)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LibrariesPreview() = PeakPreview { LibrariesContent(previewState, {}, {}, {}) }

@PreviewLightDark
@Composable
private fun LibrariesErrorPreview() = PeakPreview { LibrariesContent(previewError, {}, {}, {}) }

@PreviewLightDark
@PreviewFontScale
@Composable
private fun LibraryLicensePreview() = PeakPreview {
    LibraryLicenseContent(previewState, previewLibraries.first().id, {}, {}, {})
}
//endregion
