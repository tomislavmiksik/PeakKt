package dev.tomislavmiksik.peak.ui.nutrition

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.BlockFormat
import dev.tomislavmiksik.peak.core.domain.GramFormat
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.DateSwitcher
import dev.tomislavmiksik.peak.ui.base.components.MonthCalendarDialog
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.ScreenHeader
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.base.components.heightOfText
import dev.tomislavmiksik.peak.ui.base.fabClearance
import dev.tomislavmiksik.peak.ui.base.scrollToKeepEndClear
import dev.tomislavmiksik.peak.ui.food.components.rememberCroatianNames
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.home.components.SkeletonBlock
import dev.tomislavmiksik.peak.ui.meals.components.mealLoggedText
import dev.tomislavmiksik.peak.ui.nutrition.components.BlocksCard
import dev.tomislavmiksik.peak.ui.nutrition.components.DayChip
import dev.tomislavmiksik.peak.ui.nutrition.components.LastMealChip
import dev.tomislavmiksik.peak.ui.nutrition.components.LoggedTodayCard
import dev.tomislavmiksik.peak.ui.nutrition.components.MacrosCard
import dev.tomislavmiksik.peak.ui.nutrition.components.MovedTrainingNotice
import dev.tomislavmiksik.peak.ui.nutrition.components.QuickLogCard
import dev.tomislavmiksik.peak.ui.nutrition.components.massName
import dev.tomislavmiksik.peak.ui.nutrition.components.shortName
import dev.tomislavmiksik.peak.ui.regimen.components.dayTypeName
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs
import kotlinx.coroutines.launch

/** Nutrition today (TOM-100, TOM-115). */
@Composable
fun NutritionScreen(
    onAddFood: (LocalDate?) -> Unit,
    onOpenMyRegimen: () -> Unit,
    onOpenSavedMeals: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val undoLabel = stringResource(R.string.nutrition_undo)
    val shortNames = Macro.entries.associateWith { it.shortName() }
    val massNames = Macro.entries.associateWith { it.massName() }

    val croatian = rememberCroatianNames()
    val resources = LocalResources.current
    EventsEffect(viewModel) { event ->
        when (event) {
            is NutritionEvent.ShowFoodAdded -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(
                        resources.getString(
                            R.string.nutrition_snackbar_food_added,
                            event.undo.displayName(croatian),
                            GramFormat.format(event.undo.grams),
                        ),
                        SnackbarTone.Neutral,
                        actionLabel = undoLabel,
                    ),
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.trySendAction(NutritionAction.UndoAddFood(event.undo))
                }
            }

            is NutritionEvent.ShowMealLogged -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(
                        resources.mealLoggedText(event.undo, state.tracking),
                        SnackbarTone.Neutral,
                        actionLabel = undoLabel,
                    ),
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.trySendAction(NutritionAction.UndoLogMeal(event.undo))
                }
            }

            is NutritionEvent.ShowFoodRemoved -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(
                        resources.getString(R.string.nutrition_snackbar_food_removed, event.undo.displayName(croatian)),
                        SnackbarTone.Neutral,
                        actionLabel = undoLabel,
                    ),
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.trySendAction(NutritionAction.UndoRemoveFood(event.undo))
                }
            }

            is NutritionEvent.OpenAddFood -> onAddFood(event.date)
            is NutritionEvent.OpenSavedMeals -> onOpenSavedMeals(event.date)
            NutritionEvent.OpenMyRegimen -> onOpenMyRegimen()
            NutritionEvent.ShowWriteFailed -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(context.getString(R.string.nutrition_snackbar_failed), SnackbarTone.Error),
                )
            }

            is NutritionEvent.ShowLogged -> scope.launch {
                // "Logged: +1 P" with blocks, "Logged: +25 g protein" in Calories and macros (TOM-137).
                val message = if (state.tracking == NutritionTracking.Macros) {
                    context.getString(
                        if (event.grams > 0) {
                            R.string.nutrition_snackbar_logged_grams
                        } else {
                            R.string.nutrition_snackbar_removed_grams
                        },
                        GramFormat.format(abs(event.grams)),
                        massNames.getValue(event.macro),
                    )
                } else {
                    context.getString(
                        if (event.blocks > 0) {
                            R.string.nutrition_snackbar_logged
                        } else {
                            R.string.nutrition_snackbar_removed
                        },
                        BlockFormat.format(abs(event.blocks)),
                        shortNames.getValue(event.macro),
                    )
                }
                // Each tap replaces the last snackbar, so only the latest tap can be undone.
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(message, SnackbarTone.Neutral, actionLabel = undoLabel),
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.trySendAction(NutritionAction.Undo(event.undo))
                }
            }
        }
    }

    NutritionContent(
        state = state,
        onAction = viewModel::trySendAction,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun NutritionContent(
    state: NutritionState,
    onAction: (NutritionAction) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val content = state.content
    val addFood = stringResource(R.string.nutrition_add_food)
    val listState = rememberLazyListState()
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    val fabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    // Room under the last card follows what floats over the list's end: Add food (taller at
    // large text sizes) and, while it shows, the Undo snackbar above it. Positions are in root
    // coordinates.
    val density = LocalDensity.current
    var listBottom by remember { mutableFloatStateOf(0f) }
    var fabTop by remember { mutableStateOf<Float?>(null) }
    var snackbarTop by remember { mutableStateOf<Float?>(null) }
    val clearance = fabClearance(
        listBottomPx = listBottom,
        fabTopPx = listOfNotNull(fabTop.takeIf { content is NutritionContent.Loaded }, snackbarTop).minOrNull(),
        gapPx = with(density) { PeakSpacing.lg.toPx() },
    )
    var appliedClearance by remember { mutableFloatStateOf(clearance) }
    LaunchedEffect(clearance) {
        val old = appliedClearance
        appliedClearance = clearance
        // The Undo snackbar came up over the line just logged: move the list up by the overlap.
        val info = listState.layoutInfo
        val last = info.visibleItemsInfo.lastOrNull()?.takeIf { it.index == info.totalItemsCount - 1 }
        val scroll = scrollToKeepEndClear(
            lastItemBottomPx = last?.let { (it.offset + it.size).toFloat() },
            viewportHeightPx = info.viewportSize.height.toFloat(),
            oldClearancePx = old,
            newClearancePx = clearance,
        )
        if (scroll > 0f) {
            // Let the new padding lay out first, so there is room to scroll into.
            withFrameNanos { }
            listState.animateScrollBy(scroll)
        }
    }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The app's scaffold already handles the bars; this one only places the FAB and snackbar.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            PeakSnackbarHost(
                hostState = snackbarHostState,
                // Empty, the host has no height and covers nothing.
                modifier = Modifier.onGloballyPositioned { coordinates ->
                    snackbarTop = coordinates.boundsInRoot().top.takeIf { coordinates.size.height > 0 }
                },
            )
        },
        floatingActionButton = {
            if (content is NutritionContent.Loaded) {
                ExtendedFloatingActionButton(
                    onClick = { onAction(NutritionAction.AddFoodClick) },
                    // Shrinks to its icon once the list scrolls, so it covers less of the cards.
                    expanded = fabExpanded,
                    // Collapsed, the icon carries the label for TalkBack.
                    icon = {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = addFood.takeUnless { fabExpanded },
                        )
                    },
                    text = { Text(addFood) },
                    modifier = Modifier
                        .onGloballyPositioned { fabTop = it.boundsInRoot().top }
                        .testTag("nutrition-add-food"),
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            // The title and the day stay in sight while the cards scroll, as on Progress (TOM-152).
            ScreenHeader(title = stringResource(R.string.nutrition_title))
            DateSwitcher(
                date = state.date,
                today = state.today,
                onDateChange = { onAction(NutritionAction.SelectDate(it)) },
                onOpenCalendar = { calendarOpen = true },
                tag = "nutrition",
                modifier = Modifier.padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.xs),
            )
            NutritionList(state, onAction, listState, clearance, onListBottom = { listBottom = it })
        }
    }
    if (state.isPickingDayType) {
        DayTypePickerSheet(state = state, onAction = onAction)
    }
    if (calendarOpen) {
        MonthCalendarDialog(
            selected = state.date,
            today = state.today,
            loggedDays = state.loggedDays,
            onSelect = {
                calendarOpen = false
                onAction(NutritionAction.SelectDate(it))
            },
            onDismiss = { calendarOpen = false },
        )
    }
}

@Composable
private fun NutritionList(
    state: NutritionState,
    onAction: (NutritionAction) -> Unit,
    listState: LazyListState,
    clearancePx: Float,
    onListBottom: (Float) -> Unit,
) {
    val horizontal = Modifier.padding(horizontal = PeakSpacing.lg)
    val content = state.content
    val density = LocalDensity.current
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { onListBottom(it.boundsInRoot().bottom) },
        contentPadding = PaddingValues(top = PeakSpacing.sm, bottom = with(density) { clearancePx.toDp() }),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        when (content) {
            NutritionContent.Loading -> item(key = "loading") { LoadingCard(horizontal) }
            NutritionContent.Error -> item(key = "error") {
                MessageCard(
                    title = stringResource(
                        if (state.isToday) R.string.nutrition_error else R.string.nutrition_error_day,
                    ),
                    body = null,
                    actionLabel = stringResource(R.string.common_retry),
                    onAction = { onAction(NutritionAction.Retry) },
                    tag = "nutrition-error",
                    modifier = horizontal,
                )
            }

            NutritionContent.NoTarget -> item(key = "no-target") {
                MessageCard(
                    title = stringResource(R.string.nutrition_no_target_title),
                    body = stringResource(R.string.nutrition_no_target_body),
                    actionLabel = null,
                    onAction = {},
                    tag = "nutrition-no-target",
                    modifier = horizontal,
                )
            }

            is NutritionContent.Loaded -> loaded(state, content, onAction, horizontal)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.loaded(
    state: NutritionState,
    content: NutritionContent.Loaded,
    onAction: (NutritionAction) -> Unit,
    horizontal: Modifier,
) {
    item(key = "day") {
        Column(modifier = horizontal, verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                DayChip(
                    dayKind = content.dayKind,
                    customName = state.customDayName,
                    onClick = { onAction(NutritionAction.DayChipClick) },
                    isToday = state.isToday,
                )
                // A reminder for the day in progress, so only on today (TOM-152).
                state.lastMeal?.takeIf { state.isToday }?.let { LastMealChip(time = it) }
            }
            content.movedFrom?.let { MovedTrainingNotice(movedFrom = it, isToday = state.isToday) }
        }
    }
    item(key = "blocks") {
        val onAdjust = { macro: Macro, blocks: Double -> onAction(NutritionAction.Adjust(macro, blocks)) }
        when (state.tracking) {
            NutritionTracking.Blocks -> BlocksCard(
                rows = content.rows,
                eatenKcal = content.eatenKcal,
                targetKcal = content.targetKcal,
                proteinGrams = content.proteinGrams,
                onAdjust = onAdjust,
                modifier = horizontal,
                isToday = state.isToday,
            )

            NutritionTracking.Macros -> MacrosCard(
                rows = content.rows,
                eatenKcal = content.eatenKcal,
                targetKcal = content.macrosTargetKcal,
                onAdjust = onAdjust,
                modifier = horizontal,
                isToday = state.isToday,
            )
        }
    }
    item(key = "quick-log") { QuickLog(state, content.sizes, onAction, horizontal) }
    item(key = "logged") {
        LoggedTodayCard(
            logged = content.logged,
            onLogFirstMealClick = { onAction(NutritionAction.AddFoodClick) },
            modifier = horizontal,
            tracking = state.tracking,
            foods = content.foods,
            onRemoveFood = { onAction(NutritionAction.RemoveFood(it)) },
            isToday = state.isToday,
        )
    }
}

@Composable
private fun QuickLog(
    state: NutritionState,
    sizes: BlockSizes,
    onAction: (NutritionAction) -> Unit,
    modifier: Modifier,
) {
    QuickLogCard(
        meals = state.quickMeals,
        hasMeals = !state.meals.isNullOrEmpty(),
        tracking = state.tracking,
        sizes = sizes,
        onLogMeal = { onAction(NutritionAction.LogMeal(it)) },
        onAllMeals = { onAction(NutritionAction.AllMealsClick) },
        modifier = modifier,
    )
}

private val NutritionContent.Loaded.sizes: BlockSizes
    get() = rows.associate { it.macro to it.gramsPerBlock }.let { grams ->
        BlockSizes(
            proteinGrams = grams[Macro.Protein] ?: 0,
            carbGrams = grams[Macro.Carb] ?: 0,
            fatGrams = grams[Macro.Fat] ?: 0,
        )
    }

/** The blocks card's shape with no numbers, for the moment before the first read. */
@Composable
private fun LoadingCard(modifier: Modifier = Modifier) {
    HomeCard(modifier = modifier.testTag("nutrition-loading")) {
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .heightOfText(MaterialTheme.typography.headlineMedium),
        )
        repeat(Macro.entries.size) {
            SkeletonBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    // Three body lines: 72 dp at the default text size, like a macro's row.
                    .heightOfText(MaterialTheme.typography.bodyLarge, lines = SKELETON_ROW_LINES),
            )
        }
    }
}

@Composable
private fun MessageCard(
    title: String,
    body: String?,
    actionLabel: String?,
    onAction: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    HomeCard(modifier = modifier.testTag(tag), verticalSpacing = PeakSpacing.sm) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        body?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        actionLabel?.let {
            FilledTonalButton(
                onClick = onAction,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("$tag-action"),
            ) { Text(it) }
        }
    }
}

/** "Today is…": every day type, today's checked, and the way to My regimen (TOM-118). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun DayTypePickerSheet(state: NutritionState, onAction: (NutritionAction) -> Unit) {
    val today = (state.content as? NutritionContent.Loaded)?.dayTypeId
    ModalBottomSheet(
        onDismissRequest = { onAction(NutritionAction.DayTypePickerDismiss) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        DayTypePickerContent(state.dayTypes, today, onAction, isToday = state.isToday)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DayTypePickerContent(
    options: List<DayTypeOption>,
    today: String?,
    onAction: (NutritionAction) -> Unit,
    isToday: Boolean = true,
) {
    Column(
        modifier = Modifier
            .semantics { testTagsAsResourceId = true }
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = PeakSpacing.lg)
            .selectableGroup(),
    ) {
        Text(
            text = stringResource(
                if (isToday) R.string.nutrition_day_picker_title else R.string.nutrition_day_picker_title_day,
            ),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(horizontal = PeakSpacing.xl, vertical = PeakSpacing.sm)
                .semantics { heading() }
                .testTag("nutrition-day-picker-title"),
        )
        options.forEach { option ->
            val selected = option.id == today
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = PeakSpacing.touchTarget)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onAction(NutritionAction.PickDayType(option.id)) },
                    )
                    .padding(horizontal = PeakSpacing.xl)
                    .testTag("nutrition-daytype-option-${option.id}"),
            ) {
                RadioButton(selected = selected, onClick = null)
                Text(
                    text = dayTypeName(option.id, option.name),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = PeakSpacing.sm))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PeakSpacing.touchTarget)
                .clickable(role = Role.Button) { onAction(NutritionAction.EditRegimenClick) }
                .padding(horizontal = PeakSpacing.xl)
                .testTag("nutrition-edit-regimen"),
        ) {
            Icon(Icons.Outlined.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.nutrition_edit_regimen), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private const val SKELETON_ROW_LINES = 3f

//region Previews
private val previewDate = LocalDate.of(2026, 12, 8)

private fun previewLoaded(
    protein: Double = 1.0,
    carb: Double = 0.5,
    fat: Double = 0.0,
    dayKind: DayKind = DayKind.Training,
    movedFrom: DayOfWeek? = null,
    proteinTarget: Int = 4,
) = NutritionState(
    date = previewDate,
    content = NutritionContent.Loaded(
        dayKind = dayKind,
        dayTypeId = if (dayKind == DayKind.Rest) "rest" else "training",
        movedFrom = movedFrom,
        rows = listOf(
            MacroRow(Macro.Protein, protein, proteinTarget, 25, canRemove = protein > 0),
            MacroRow(Macro.Carb, carb, if (dayKind == DayKind.Rest) 4 else 5, 30, canRemove = carb > 0),
            MacroRow(Macro.Fat, fat, if (dayKind == DayKind.Rest) 4 else 5, 10, canRemove = fat > 0),
        ),
        eatenKcal = 180,
        targetKcal = if (dayKind == DayKind.Rest) 1430 else 1670,
        proteinGrams = protein * 25,
        logged = if (protein + carb + fat > 0) {
            LoggedButtons(
                blocks = mapOf(Macro.Protein to protein, Macro.Carb to carb, Macro.Fat to fat),
                at = LocalTime.of(13, 5),
                grams = mapOf(Macro.Protein to protein * 25, Macro.Carb to carb * 30, Macro.Fat to fat * 10),
            )
        } else {
            null
        },
    ),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun NutritionTodayPreview() = PeakPreview { NutritionContent(state = previewLoaded(), onAction = {}) }

@PreviewLightDark
@Composable
private fun NutritionFirstDayPreview() = PeakPreview {
    NutritionContent(state = previewLoaded(protein = 0.0, carb = 0.0), onAction = {})
}

@PreviewLightDark
@Composable
private fun NutritionOverGoalPreview() = PeakPreview {
    NutritionContent(state = previewLoaded(protein = 5.0, carb = 5.0, fat = 2.5), onAction = {})
}

@PreviewLightDark
@Composable
private fun NutritionRestMovedPreview() = PeakPreview {
    NutritionContent(state = previewLoaded(movedFrom = DayOfWeek.MONDAY), onAction = {})
}

@PreviewLightDark
@Composable
private fun NutritionRestPreview() = PeakPreview {
    NutritionContent(state = previewLoaded(dayKind = DayKind.Rest), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun NutritionMacrosPreview() = PeakPreview {
    NutritionContent(state = previewLoaded().copy(tracking = NutritionTracking.Macros), onAction = {})
}

@PreviewLightDark
@Composable
private fun NutritionMacrosFirstDayPreview() = PeakPreview {
    NutritionContent(
        state = previewLoaded(protein = 0.0, carb = 0.0).copy(tracking = NutritionTracking.Macros),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun NutritionMacrosOverGoalPreview() = PeakPreview {
    NutritionContent(
        state = previewLoaded(protein = 5.0, carb = 5.0, fat = 2.5).copy(tracking = NutritionTracking.Macros),
        onAction = {},
    )
}

/** A past day (TOM-152): the switcher reads its date, the titles drop "today", no last meal chip. */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun NutritionPastDayPreview() = PeakPreview {
    NutritionContent(
        state = previewLoaded(movedFrom = DayOfWeek.MONDAY).copy(
            today = previewDate.plusDays(2),
            lastMeal = LocalTime.of(19, 0),
        ),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun NutritionPastDayMacrosPreview() = PeakPreview {
    NutritionContent(
        state = previewLoaded().copy(today = previewDate.plusDays(1), tracking = NutritionTracking.Macros),
        onAction = {},
    )
}

@PreviewLightDark
@Composable
private fun DayTypePickerPastDayPreview() = PeakPreview {
    DayTypePickerContent(
        options = listOf(DayTypeOption("training", null), DayTypeOption("rest", null)),
        today = "rest",
        onAction = {},
        isToday = false,
    )
}

@PreviewLightDark
@Composable
private fun NutritionLoadingPreview() = PeakPreview {
    NutritionContent(state = NutritionState(previewDate, NutritionContent.Loading), onAction = {})
}

@PreviewLightDark
@Composable
private fun NutritionErrorPreview() = PeakPreview {
    NutritionContent(state = NutritionState(previewDate, NutritionContent.Error), onAction = {})
}

@PreviewLightDark
@Composable
private fun NutritionNoTargetPreview() = PeakPreview {
    NutritionContent(state = NutritionState(previewDate, NutritionContent.NoTarget), onAction = {})
}
@PreviewLightDark
@Composable
private fun NutritionLastMealPreview() = PeakPreview {
    NutritionContent(state = previewLoaded().copy(lastMeal = LocalTime.of(17, 30)), onAction = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun DayTypePickerPreview() = PeakPreview {
    DayTypePickerContent(
        options = listOf(
            DayTypeOption("training", null),
            DayTypeOption("rest", null),
            DayTypeOption("refeed", "Refeed"),
        ),
        today = "training",
        onAction = {},
    )
}
//endregion
