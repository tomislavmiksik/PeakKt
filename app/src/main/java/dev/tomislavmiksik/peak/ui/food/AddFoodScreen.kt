package dev.tomislavmiksik.peak.ui.food

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.food.components.SelectedFoodSheet
import dev.tomislavmiksik.peak.ui.food.components.blockChipText
import dev.tomislavmiksik.peak.ui.food.components.per100gText
import dev.tomislavmiksik.peak.ui.food.components.previewChicken
import dev.tomislavmiksik.peak.ui.food.components.previewFoods
import dev.tomislavmiksik.peak.ui.food.components.rememberCroatianNames
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** Add food (TOM-116): search the built-in foods and add one to today. */
@Composable
fun AddFoodScreen(
    onBack: () -> Unit,
    onAdded: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddFoodViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val results = viewModel.results.collectAsLazyPagingItems()
    val croatian = rememberCroatianNames()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    LaunchedEffect(croatian) { viewModel.trySendAction(AddFoodAction.LanguageKnown(croatian)) }
    EventsEffect(viewModel) { event ->
        when (event) {
            is AddFoodEvent.Added -> onAdded()
            AddFoodEvent.ShowAddFailed -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(resources.getString(R.string.add_food_failed), SnackbarTone.Error),
                )
            }
        }
    }

    AddFoodContent(
        state = state,
        results = results,
        croatian = croatian,
        onAction = viewModel::trySendAction,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun AddFoodContent(
    state: AddFoodState,
    results: LazyPagingItems<FoodItem>,
    croatian: Boolean,
    onAction: (AddFoodAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    focusSearch: Boolean = true,
) {
    val focusRequester = remember { FocusRequester() }
    if (focusSearch) {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { PeakSnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .imePadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = PeakSpacing.sm, end = PeakSpacing.lg, top = PeakSpacing.sm),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("food-back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                }
                Text(
                    text = stringResource(R.string.add_food_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .semantics { heading() }
                        .testTag("food-title"),
                )
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = { onAction(AddFoodAction.QueryChange(it)) },
                placeholder = { Text(stringResource(R.string.add_food_search)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { onAction(AddFoodAction.QueryChange("")) },
                            modifier = Modifier.testTag("food-search-clear"),
                        ) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.add_food_clear)) }
                    }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm)
                    .focusRequester(focusRequester)
                    .testTag("food-search"),
            )
            FoodResults(
                results = results,
                query = state.query,
                croatian = croatian,
                tracking = state.tracking,
                sizes = state.sizes,
                onPick = { onAction(AddFoodAction.Pick(it)) },
                onRetry = { onAction(AddFoodAction.Retry) },
                modifier = Modifier.weight(1f),
            )
        }
    }
    state.sheet?.let { sheet ->
        SelectedFoodSheet(
            sheet = sheet,
            croatian = croatian,
            tracking = state.tracking,
            sizes = state.sizes,
            isAdding = state.isAdding,
            onAction = onAction,
        )
    }
}

@Composable
private fun FoodResults(
    results: LazyPagingItems<FoodItem>,
    query: String,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    onPick: (FoodItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val refresh = results.loadState.refresh
    when {
        // A failed read is an error with Retry, never "no results".
        refresh is LoadState.Error -> Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(PeakSpacing.lg)
                .testTag("food-error"),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        ) {
            Text(stringResource(R.string.add_food_error), style = MaterialTheme.typography.titleMedium)
            FilledTonalButton(
                onClick = {
                    onRetry()
                    results.retry()
                },
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("food-retry"),
            ) { Text(stringResource(R.string.common_retry)) }
        }

        refresh is LoadState.NotLoading && results.itemCount == 0 && query.isNotBlank() -> Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(PeakSpacing.lg)
                .testTag("food-no-results"),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        ) {
            Text(
                text = stringResource(R.string.add_food_no_results_title, query.trim()),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("food-no-results-title"),
            )
            Text(
                text = stringResource(R.string.add_food_no_results_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Also between a cleared search and its first page: a list holding only the footer
        // would keep the footer in view and open the new list scrolled down.
        results.itemCount == 0 -> Box(
            modifier = modifier.fillMaxWidth().padding(PeakSpacing.xl),
            contentAlignment = Alignment.TopCenter,
        ) { CircularProgressIndicator(modifier = Modifier.testTag("food-loading")) }

        else -> LazyColumn(
            // Each search starts at the top.
            state = remember(query) { LazyListState() },
            modifier = modifier
                .fillMaxWidth()
                .testTag("food-list"),
            contentPadding = PaddingValues(bottom = PeakSpacing.xl),
        ) {
            items(count = results.itemCount, key = results.itemKey { it.id }) { index ->
                results[index]?.let { food ->
                    FoodRow(
                        food = food,
                        croatian = croatian,
                        tracking = tracking,
                        sizes = sizes,
                        onClick = { onPick(food) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = PeakSpacing.lg))
                }
            }
            item(key = "attribution") {
                Text(
                    text = stringResource(R.string.add_food_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(PeakSpacing.lg)
                        .testTag("food-attribution"),
                )
            }
        }
    }
}

@Composable
private fun FoodRow(
    food: FoodItem,
    croatian: Boolean,
    tracking: NutritionTracking,
    sizes: BlockSizes,
    onClick: () -> Unit,
) {
    val tag = "food-row-${food.id}"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.md)
            .testTag(tag),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs)) {
            Text(
                text = food.displayName(croatian),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("$tag-name"),
            )
            Text(
                text = per100gText(food),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("$tag-macros"),
            )
        }
        if (tracking == NutritionTracking.Blocks) {
            food.blocks(sizes)?.let { blocks ->
                Text(
                    text = blockChipText(blocks),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("$tag-chip"),
                )
            }
        }
    }
}

//region Previews
@Composable
private fun previewItems(foods: List<FoodItem>): LazyPagingItems<FoodItem> =
    remember(foods) { flowOf(PagingData.from(foods)) }.collectAsLazyPagingItems()

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AddFoodResultsPreview() = PeakPreview {
    AddFoodContent(
        state = AddFoodState(query = "chicken"),
        results = previewItems(previewFoods),
        croatian = false,
        onAction = {},
        onBack = {},
        focusSearch = false,
    )
}

@PreviewLightDark
@Composable
private fun AddFoodCroatianPreview() = PeakPreview {
    AddFoodContent(
        state = AddFoodState(query = "pileća"),
        results = previewItems(previewFoods),
        croatian = true,
        onAction = {},
        onBack = {},
        focusSearch = false,
    )
}

@PreviewLightDark
@Composable
private fun AddFoodMacrosPreview() = PeakPreview {
    AddFoodContent(
        state = AddFoodState(tracking = NutritionTracking.Macros),
        results = previewItems(previewFoods),
        croatian = false,
        onAction = {},
        onBack = {},
        focusSearch = false,
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun AddFoodNoResultsPreview() = PeakPreview {
    AddFoodContent(
        state = AddFoodState(query = "xyzzy"),
        results = previewItems(emptyList()),
        croatian = false,
        onAction = {},
        onBack = {},
        focusSearch = false,
    )
}

@PreviewLightDark
@Composable
private fun AddFoodSheetPreview() = PeakPreview {
    AddFoodContent(
        state = AddFoodState(query = "chicken", sheet = FoodSheet(previewChicken, "222")),
        results = previewItems(previewFoods),
        croatian = false,
        onAction = {},
        onBack = {},
        focusSearch = false,
    )
}
@PreviewLightDark
@Composable
private fun AddFoodErrorPreview() = PeakPreview {
    val failed = remember {
        flowOf(
            PagingData.from(
                emptyList<FoodItem>(),
                sourceLoadStates = LoadStates(
                    refresh = LoadState.Error(java.io.IOException("preview")),
                    prepend = LoadState.NotLoading(endOfPaginationReached = true),
                    append = LoadState.NotLoading(endOfPaginationReached = true),
                ),
            ),
        )
    }.collectAsLazyPagingItems()
    AddFoodContent(
        state = AddFoodState(query = "chicken"),
        results = failed,
        croatian = false,
        onAction = {},
        onBack = {},
        focusSearch = false,
    )
}
//endregion
