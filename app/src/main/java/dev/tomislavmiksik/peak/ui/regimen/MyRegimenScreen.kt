package dev.tomislavmiksik.peak.ui.regimen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.clockTime
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.ScreenHeader
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.base.components.squareToContent
import dev.tomislavmiksik.peak.ui.calculator.CalculatorSavedSnackbar
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.nutrition.components.colors
import dev.tomislavmiksik.peak.ui.nutrition.components.label
import dev.tomislavmiksik.peak.ui.nutrition.components.shortName
import dev.tomislavmiksik.peak.ui.regimen.components.DayTypeSheetHost
import dev.tomislavmiksik.peak.ui.regimen.components.LastMealTimeDialog
import dev.tomislavmiksik.peak.ui.regimen.components.dayTypeName
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

/** My regimen (TOM-105, TOM-118). [onCalculate] opens the block calculator; null in onboarding (TOM-125). */
@Composable
fun MyRegimenScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    onCalculate: (() -> Unit)? = null,
    viewModel: MyRegimenViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    EventsEffect(viewModel) { event ->
        when (event) {
            MyRegimenEvent.ShowWriteFailed -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(context.getString(R.string.regimen_snackbar_failed), SnackbarTone.Error),
                )
            }
        }
    }

    CalculatorSavedSnackbar(snackbarHostState)

    MyRegimenContent(
        state = state,
        onAction = viewModel::trySendAction,
        onBack = onBack,
        onDone = onDone,
        onCalculate = onCalculate,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
private fun MyRegimenContent(
    state: MyRegimenState,
    onAction: (MyRegimenAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
    onCalculate: (() -> Unit)? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    // Block sizes save when their field is left, so going back leaves the field first.
    val focusManager = LocalFocusManager.current
    var isEditingSize by remember { mutableStateOf(false) }
    val leave = {
        focusManager.clearFocus()
        onBack()
    }
    BackHandler(enabled = isEditingSize, onBack = leave)
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { PeakSnackbarHost(hostState = snackbarHostState) },
        // Only in onboarding (Manual), where no bottom bar sits under the screen: finishes it.
        bottomBar = {
            onDone?.let { done ->
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        done()
                    },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = PeakSpacing.lg, vertical = PeakSpacing.md)
                        .fillMaxWidth()
                        .heightIn(min = PeakSpacing.touchTarget)
                        .testTag("regimen-done"),
                ) { Text(stringResource(R.string.regimen_done)) }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                // Takes the focus the window hands out when a dialog closes, so it doesn't land on
                // the Protein field and open the keyboard.
                .focusTarget()
                .verticalScroll(rememberScrollState())
                .padding(bottom = PeakSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            IconButton(
                onClick = leave,
                modifier = Modifier
                    .padding(start = PeakSpacing.sm, top = PeakSpacing.sm)
                    .testTag("regimen-back"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
            }
            ScreenHeader(
                title = stringResource(R.string.regimen_title),
                modifier = Modifier.testTag("regimen-title"),
            )
            val horizontal = Modifier.padding(horizontal = PeakSpacing.lg)
            when {
                state.isLoading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.testTag("regimen-loading"))
                }

                state.isError -> Text(
                    text = stringResource(R.string.regimen_error),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = horizontal.testTag("regimen-error"),
                )

                else -> {
                    BlockSizeCard(state, onAction, horizontal, onEditingChange = { isEditingSize = it })
                    DayTypesCard(state, onAction, horizontal)
                    onCalculate?.let { calculate ->
                        OutlinedButton(
                            onClick = {
                                // Leaving a size field saves it, before the calculator reads it.
                                focusManager.clearFocus()
                                calculate()
                            },
                            contentPadding = PaddingValues(horizontal = PeakSpacing.xl, vertical = PeakSpacing.lg),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = horizontal
                                .fillMaxWidth()
                                .testTag("regimen-calculate"),
                        ) {
                            Text(
                                stringResource(
                                    if (state.tracking == NutritionTracking.Macros) {
                                        R.string.regimen_calculate_macros
                                    } else {
                                        R.string.regimen_calculate
                                    },
                                ),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    ScheduleCard(state, onAction, horizontal)
                    EatingWindowCard(state.lastMeal, onAction, horizontal)
                }
            }
        }
    }

    DayTypeSheetHost(state = state, onAction = onAction)
    if (state.isPickingTime) {
        LastMealTimeDialog(
            initial = state.lastMeal ?: DEFAULT_LAST_MEAL,
            onConfirm = { onAction(MyRegimenAction.TimePicked(it)) },
            onDismiss = { onAction(MyRegimenAction.TimePickerDismiss) },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm), modifier = modifier) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

// region Block size

@Composable
private fun BlockSizeCard(
    state: MyRegimenState,
    onAction: (MyRegimenAction) -> Unit,
    modifier: Modifier,
    onEditingChange: (Boolean) -> Unit,
) {
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.md) {
        SectionTitle(stringResource(R.string.regimen_block_size))
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            modifier = Modifier.onFocusChanged { onEditingChange(it.hasFocus) },
        ) {
            Macro.entries.forEach { macro ->
                BlockSizeField(
                    macro = macro,
                    text = state.sizeInputs[macro].orEmpty(),
                    isError = state.sizeError(macro),
                    onAction = onAction,
                )
            }
        }
        Note(stringResource(R.string.regimen_block_note))
        // Calories and macros shows grams on the day types, still counted in these blocks (TOM-137).
        if (state.tracking == NutritionTracking.Macros) {
            Note(
                text = stringResource(R.string.regimen_block_note_macros),
                modifier = Modifier.testTag("regimen-block-note-macros"),
            )
        }
    }
}

@Composable
private fun RowScope.BlockSizeField(
    macro: Macro,
    text: String,
    isError: Boolean,
    onAction: (MyRegimenAction) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = text,
        onValueChange = { onAction(MyRegimenAction.BlockSizeChanged(macro, it)) },
        label = {
            // Croatian shows "UH" so the three fields fit at large text; TalkBack still reads the full word.
            val fullName = macro.label()
            Text(
                text = if (macro == Macro.Carb) stringResource(R.string.regimen_block_carb_label) else fullName,
                modifier = Modifier.semantics { contentDescription = fullName },
            )
        },
        suffix = { Text(stringResource(R.string.regimen_block_grams_suffix)) },
        isError = isError,
        supportingText = if (isError) {
            {
                Text(
                    text = stringResource(R.string.regimen_block_error),
                    modifier = Modifier.testTag("regimen-block-${macro.tag}-error"),
                )
            }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = Modifier
            .weight(1f)
            .onFocusChanged { if (!it.isFocused) onAction(MyRegimenAction.BlockSizeFocusLost(macro)) }
            .testTag("regimen-block-${macro.tag}"),
    )
}

internal val Macro.tag: String
    get() = when (this) {
        Macro.Protein -> "protein"
        Macro.Carb -> "carb"
        Macro.Fat -> "fat"
    }

// endregion

// region Day types

@Composable
private fun DayTypesCard(state: MyRegimenState, onAction: (MyRegimenAction) -> Unit, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        SectionTitle(stringResource(R.string.regimen_day_types))
        state.dayTypes.forEach { card ->
            DayTypeRow(
                card = card,
                onClick = { onAction(MyRegimenAction.DayTypeClick(card.id)) },
                tracking = state.tracking,
            )
        }
        TextButton(
            onClick = { onAction(MyRegimenAction.NewDayTypeClick) },
            modifier = Modifier
                .heightIn(min = PeakSpacing.touchTarget)
                .testTag("regimen-daytype-new"),
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text(
                text = stringResource(R.string.regimen_new_day_type),
                modifier = Modifier.padding(start = PeakSpacing.sm),
            )
        }
    }
}

@Composable
internal fun DayTypeRow(
    card: DayTypeCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tracking: NutritionTracking = NutritionTracking.Blocks,
) {
    val name = card.dayTypeName()
    val blocks = card.blocks
    // Calories and macros shows each target in grams instead of blocks (TOM-137).
    val grams = card.grams.takeIf { tracking == NutritionTracking.Macros }
    val editLabel = stringResource(R.string.regimen_edit_action)
    HomeCard(
        modifier = modifier.testTag("regimen-daytype-${card.id}"),
        onClick = onClick,
        clickLabel = editLabel,
        verticalSpacing = PeakSpacing.sm,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .testTag("regimen-daytype-${card.id}-name"),
            )
            Text(
                text = card.kcal?.let { stringResource(R.string.regimen_kcal, it) }
                    ?: stringResource(R.string.regimen_not_set),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("regimen-daytype-${card.id}-kcal"),
            )
        }
        if (blocks != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
                Macro.entries.forEach { macro ->
                    BlockChip(
                        macro = macro,
                        count = blocks[macro],
                        testTag = "regimen-daytype-${card.id}-${macro.tag}",
                        grams = grams?.get(macro),
                    )
                }
            }
        }
    }
}

/** A macro's blocks, or [grams] in Calories and macros. [isMuted] is neutral, for blocks being replaced. */
@Composable
internal fun BlockChip(
    macro: Macro,
    count: Int,
    testTag: String,
    grams: Int? = null,
    isMuted: Boolean = false,
) {
    val colors = macro.colors()
    Text(
        text = grams?.let { stringResource(R.string.regimen_grams_chip, it, macro.shortName()) }
            ?: stringResource(R.string.regimen_block_chip, count, macro.shortName()),
        style = MaterialTheme.typography.labelLarge,
        color = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else colors.onSoft,
        // A soft tinted pill, faint in dark theme (TOM-147).
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isMuted) MaterialTheme.colorScheme.surfaceContainerHigh else colors.soft)
            .padding(horizontal = PeakSpacing.sm, vertical = PeakSpacing.xs)
            .testTag(testTag),
    )
}

// endregion

// region Weekly schedule

@Composable
private fun ScheduleCard(state: MyRegimenState, onAction: (MyRegimenAction) -> Unit, modifier: Modifier) {
    val cards = state.dayTypes.associateBy { it.id }
    val enabled = state.canEditSchedule
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.md) {
        SectionTitle(stringResource(R.string.regimen_schedule))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            state.schedule.forEach { cell ->
                val card = cards[cell.dayTypeId]
                ScheduleCellItem(
                    day = cell.day,
                    shortLabel = card?.shortLabel().orEmpty(),
                    fullName = card?.dayTypeName().orEmpty(),
                    isTraining = cell.dayTypeId == BuiltInDayType.Training.id,
                    enabled = enabled,
                    onClick = { onAction(MyRegimenAction.ScheduleClick(cell.day)) },
                )
            }
        }
        Note(
            stringResource(if (enabled) R.string.regimen_schedule_note else R.string.regimen_schedule_locked),
        )
    }
}

@Composable
private fun ScheduleCellItem(
    day: DayOfWeek,
    shortLabel: String,
    fullName: String,
    isTraining: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    locale: Locale = Locale.getDefault(),
) {
    val description = stringResource(
        R.string.regimen_schedule_cell_description,
        day.getDisplayName(TextStyle.FULL, locale),
        fullName,
    )
    val action = stringResource(R.string.regimen_schedule_action)
    val tag = "regimen-schedule-${day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).lowercase()}"
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs),
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClickLabel = action, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
    ) {
        Text(
            text = day.getDisplayName(TextStyle.SHORT, locale),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            contentAlignment = Alignment.Center,
            // At least a touch target, squared, so the letter grows the circle at large text sizes.
            modifier = Modifier
                .sizeIn(minWidth = PeakSpacing.touchTarget, minHeight = PeakSpacing.touchTarget)
                .squareToContent()
                .clip(CircleShape)
                // Training in the activity tint, as on Home (TOM-147).
                .background(
                    if (isTraining) {
                        PeakTheme.extendedColors.data.activity.soft
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                ),
        ) {
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                color = if (isTraining) {
                    PeakTheme.extendedColors.data.activity.onSoft
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.testTag("$tag-label"),
            )
        }
    }
}

@Composable
private fun DayTypeCard.shortLabel(): String = when (id) {
    BuiltInDayType.Training.id -> stringResource(R.string.regimen_training_short)
    BuiltInDayType.Rest.id -> stringResource(R.string.regimen_rest_short)
    else -> name.orEmpty().take(2)
}

// endregion

// region Eating window

@Composable
private fun EatingWindowCard(lastMeal: LocalTime?, onAction: (MyRegimenAction) -> Unit, modifier: Modifier) {
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.md) {
        SectionTitle(stringResource(R.string.regimen_eating_window))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PeakSpacing.touchTarget)
                .clip(MaterialTheme.shapes.medium)
                .clickable { onAction(MyRegimenAction.LastMealClick) }
                .testTag("regimen-last-meal"),
        ) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.regimen_last_meal), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.regimen_last_meal_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = lastMeal?.let { clockTime(it) } ?: stringResource(R.string.regimen_not_set),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("regimen-last-meal-value"),
            )
        }
    }
}

/** The phone's short time format: 17:30, or 5:30 PM. */
private val DEFAULT_LAST_MEAL: LocalTime = LocalTime.of(19, 0)

// endregion

//region Previews
private fun previewState(
    targets: List<DayTargets> = listOf(
        DayTargets("training", 4, 5, 5, null),
        DayTargets("rest", 4, 4, 4, null),
        DayTargets("refeed", 4, 8, 2, null, name = "Refeed"),
    ),
    lastMeal: LocalTime? = LocalTime.of(17, 30),
    proteinInput: String = "25",
    tracking: NutritionTracking = NutritionTracking.Blocks,
) = MyRegimenState(
    tracking = tracking,
    isLoading = false,
    stored = Stored(
        sizes = BlockSizes.DEFAULT,
        targets = targets,
        schedule = emptyMap(),
        lastMeal = lastMeal,
    ),
    sizeInputs = mapOf(Macro.Protein to proteinInput, Macro.Carb to "30", Macro.Fat to "10"),
)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MyRegimenLoadedPreview() = PeakPreview {
    MyRegimenContent(state = previewState(), onAction = {}, onBack = {}, onCalculate = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MyRegimenMacrosPreview() = PeakPreview {
    MyRegimenContent(
        state = previewState(tracking = NutritionTracking.Macros),
        onAction = {},
        onBack = {},
        onCalculate = {},
    )
}

@PreviewLightDark
@Composable
private fun MyRegimenNotSetPreview() = PeakPreview {
    MyRegimenContent(state = previewState(targets = emptyList(), lastMeal = null), onAction = {}, onBack = {})
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun MyRegimenOnboardingPreview() = PeakPreview {
    MyRegimenContent(
        state = previewState(targets = emptyList(), lastMeal = null),
        onAction = {},
        onBack = {},
        onDone = {},
    )
}

@PreviewLightDark
@Composable
private fun MyRegimenInvalidSizePreview() = PeakPreview {
    MyRegimenContent(state = previewState(proteinInput = "0"), onAction = {}, onBack = {})
}

@PreviewLightDark
@Composable
private fun MyRegimenLoadingPreview() = PeakPreview {
    MyRegimenContent(state = MyRegimenState(), onAction = {}, onBack = {})
}

@PreviewLightDark
@Composable
private fun MyRegimenErrorPreview() = PeakPreview {
    MyRegimenContent(state = MyRegimenState(isLoading = false, isError = true), onAction = {}, onBack = {})
}
//endregion
