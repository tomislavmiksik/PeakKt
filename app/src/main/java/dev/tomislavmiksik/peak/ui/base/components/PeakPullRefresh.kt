package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * Pull down to re-sync. Shows Peak's spinner while [isRefreshing]; [content] must scroll
 * vertically (a `LazyColumn` or a `verticalScroll` column) for the pull to register.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeakPullRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .testTag("pull-refresh-indicator"),
            )
        },
        content = content,
    )
}

//region Previews
@Composable
private fun PullRefreshPreviewContent(isRefreshing: Boolean) = PeakPreview {
    PeakPullRefresh(isRefreshing = isRefreshing, onRefresh = {}, modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(5) { index ->
                Text(
                    text = "Row ${index + 1}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(PeakSpacing.lg),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PeakPullRefreshIdlePreview() = PullRefreshPreviewContent(isRefreshing = false)

@PreviewLightDark
@Composable
private fun PeakPullRefreshRefreshingPreview() = PullRefreshPreviewContent(isRefreshing = true)
//endregion
