package dev.tomislavmiksik.peak.ui.meals

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.base.fabClearance
import dev.tomislavmiksik.peak.ui.food.components.rememberCroatianNames
import dev.tomislavmiksik.peak.ui.food.components.shortDate
import dev.tomislavmiksik.peak.ui.meals.components.MealCard
import dev.tomislavmiksik.peak.ui.meals.components.MealChip
import dev.tomislavmiksik.peak.ui.meals.components.MealEditorSheet
import dev.tomislavmiksik.peak.ui.meals.components.previewMeals
import dev.tomislavmiksik.peak.ui.nutrition.components.colors
import dev.tomislavmiksik.peak.ui.nutrition.components.massName
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Saved meals (TOM-117), from Nutrition's Quick log card. */
@Composable
fun SavedMealsScreen(
    onBack: () -> Unit,
    onLogged: () -> Unit,
    onAddFood: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SavedMealsViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    EventsEffect(viewModel) { event ->
        when (event) {
            SavedMealsEvent.Logged -> onLogged()
            SavedMealsEvent.OpenAddFood -> onAddFood()
            SavedMealsEvent.ShowLogFailed -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(resources.getString(R.string.meals_log_failed), SnackbarTone.Error),
                )
            }
        }
    }
    SavedMealsContent(
        state = state,
        croatian = rememberCroatianNames(),
        onAction = viewModel::trySendAction,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun SavedMealsContent(
    state: SavedMealsState,
    croatian: Boolean,
    onAction: (SavedMealsAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val content = state.content
    val hasMeals = content is SavedMealsContent.Loaded && content.meals.isNotEmpty()
    var fabTop by remember { mutableStateOf<Float?>(null) }
    val listState = rememberLazyListState()
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The app's scaffold already handles the bars; this one only places the FAB and snackbar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { PeakSnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (hasMeals) {
                val newMeal = stringResource(R.string.meals_new)
                ExtendedFloatingActionButton(
                    onClick = { onAction(SavedMealsAction.NewMeal) },
                    // Shrinks to its icon once the list scrolls, as Nutrition's Add food does.
                    expanded = fabExpanded,
                    icon = { Icon(Icons.Default.Add, contentDescription = newMeal.takeUnless { fabExpanded }) },
                    text = { Text(newMeal) },
                    modifier = Modifier
                        .onGloballyPositioned { fabTop = it.boundsInRoot().top }
                        .testTag("meals-new"),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
        ) {
            Header(state, hasMeals, onBack)
            when (content) {
                SavedMealsContent.Loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(PeakSpacing.xl),
                    contentAlignment = Alignment.TopCenter,
                ) { CircularProgressIndicator(modifier = Modifier.testTag("meals-loading")) }

                SavedMealsContent.Error -> EmptyState(
                    title = stringResource(R.string.meals_error),
                    body = stringResource(R.string.meals_error_body),
                    primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                        onAction(SavedMealsAction.Retry)
                    },
                )

                is SavedMealsContent.Loaded -> if (hasMeals) {
                    MealList(content.meals, state, croatian, onAction, listState, fabTop)
                } else {
                    // Text only, like the app's other empty states: the illustration style is undecided.
                    EmptyState(
                        title = stringResource(R.string.meals_empty_title),
                        body = stringResource(R.string.meals_empty_body),
                        primaryAction = EmptyStateAction(stringResource(R.string.meals_create_first)) {
                            onAction(SavedMealsAction.NewMeal)
                        },
                    )
                }
            }
        }
    }
    state.editor?.let { editor ->
        MealEditorSheet(
            editor = editor,
            croatian = croatian,
            tracking = state.tracking,
            sizes = state.sizes,
            onAction = onAction,
        )
    }
}

@Composable
private fun Header(state: SavedMealsState, hasMeals: Boolean, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = PeakSpacing.sm, end = PeakSpacing.lg, top = PeakSpacing.sm),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("meals-back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
        }
        Text(
            text = stringResource(R.string.meals_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .semantics { heading() }
                .testTag("meals-title"),
        )
    }
    Column(
        modifier = Modifier.padding(horizontal = PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
    ) {
        if (hasMeals && state.tracking == NutritionTracking.Blocks) BlockSizesLine(state.sizes)
        state.pastDay?.let { day ->
            Text(
                text = stringResource(R.string.meals_log_day, shortDate(day)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("meals-log-day"),
            )
        }
    }
}

/** "1 block = 25 g protein, 30 g carbs, 10 g fat", each with its macro's colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockSizesLine(sizes: BlockSizes) {
    val title = stringResource(R.string.meals_block_equals)
    val parts = Macro.entries.map { macro ->
        macro to stringResource(R.string.nutrition_logged_grams, sizes[macro].toString(), macro.massName())
    }
    val description = "$title ${parts.joinToString { it.second }}"
    val style = MaterialTheme.typography.bodySmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = description
            testTag = "meals-block-sizes"
        },
    ) {
        Text(title, style = style, color = color)
        parts.forEach { (macro, text) ->
            val swatch = SpanStyle(color = macro.colors().color)
            Text(
                text = buildAnnotatedString {
                    withStyle(swatch) { append("■ ") }
                    append(text)
                },
                style = style,
                color = color,
            )
        }
    }
}

@Composable
private fun MealList(
    meals: List<Meal>,
    state: SavedMealsState,
    croatian: Boolean,
    onAction: (SavedMealsAction) -> Unit,
    listState: LazyListState,
    fabTopPx: Float?,
) {
    val density = LocalDensity.current
    var listBottom by remember { mutableFloatStateOf(0f) }
    val clearance = fabClearance(listBottom, fabTopPx, with(density) { PeakSpacing.lg.toPx() })
    val shown = meals.filter(state.filter::matches)
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.sm),
        ) {
            listOf(
                Triple(MealFilter.All, R.string.meals_filter_all, "all"),
                Triple(MealFilter.Training, R.string.nutrition_day_training, "training"),
                Triple(MealFilter.Rest, R.string.nutrition_day_rest, "rest"),
            ).forEach { (filter, label, tag) ->
                MealChip(
                    label = stringResource(label),
                    selected = state.filter == filter,
                    onClick = { onAction(SavedMealsAction.FilterChange(filter)) },
                    tag = "meals-filter-$tag",
                )
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { listBottom = it.boundsInRoot().bottom },
            contentPadding = PaddingValues(
                start = PeakSpacing.lg,
                end = PeakSpacing.lg,
                bottom = with(density) { clearance.toDp() },
            ),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            if (shown.isEmpty()) {
                item(key = "no-match") {
                    Text(
                        text = stringResource(R.string.meals_no_match),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("meals-no-match"),
                    )
                }
            }
            items(shown, key = { it.id }) { meal ->
                MealCard(
                    meal = meal,
                    croatian = croatian,
                    tracking = state.tracking,
                    sizes = state.sizes,
                    canLog = !state.isLogging,
                    onEdit = { onAction(SavedMealsAction.Edit(meal)) },
                    onLog = { onAction(SavedMealsAction.Log(meal)) },
                )
            }
        }
    }
}

//region Previews
@Composable
private fun ScreenPreview(state: SavedMealsState) = PeakPreview {
    SavedMealsContent(state = state, croatian = false, onAction = {}, onBack = {})
}

private val previewLoaded = SavedMealsState(content = SavedMealsContent.Loaded(previewMeals))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SavedMealsPreview() = ScreenPreview(previewLoaded)

@PreviewLightDark
@Composable
private fun SavedMealsPastDayMacrosPreview() = ScreenPreview(
    previewLoaded.copy(tracking = NutritionTracking.Macros, pastDay = LocalDate.of(2026, 12, 21)),
)

@PreviewLightDark
@Composable
private fun SavedMealsNoMatchPreview() = ScreenPreview(
    SavedMealsState(content = SavedMealsContent.Loaded(previewMeals.take(2).drop(1)), filter = MealFilter.Rest),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun SavedMealsEmptyPreview() = ScreenPreview(SavedMealsState(SavedMealsContent.Loaded(emptyList())))

@PreviewLightDark
@Composable
private fun SavedMealsLoadingPreview() = ScreenPreview(SavedMealsState())

@PreviewLightDark
@Composable
private fun SavedMealsErrorPreview() = ScreenPreview(SavedMealsState(SavedMealsContent.Error))
//endregion
