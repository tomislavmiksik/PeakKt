package dev.tomislavmiksik.peak.ui.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.AppVersion
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.GoalPace
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.NutritionTracking
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightGoal
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.core.language.AppLanguage
import dev.tomislavmiksik.peak.core.language.AppLanguages
import dev.tomislavmiksik.peak.core.units.UnitFormat
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakSnackbarHost
import dev.tomislavmiksik.peak.ui.base.components.ScreenHeader
import dev.tomislavmiksik.peak.ui.base.components.SnackbarTone
import dev.tomislavmiksik.peak.ui.base.components.ToneSnackbarVisuals
import dev.tomislavmiksik.peak.ui.base.openHealthConnectInstall
import dev.tomislavmiksik.peak.ui.base.openHealthConnectSettings
import dev.tomislavmiksik.peak.ui.calculator.BlockOfferSheetHost
import dev.tomislavmiksik.peak.ui.calculator.CalculatorMode
import dev.tomislavmiksik.peak.ui.calculator.CalculatorSavedSnackbar
import dev.tomislavmiksik.peak.ui.home.components.HomeCard
import dev.tomislavmiksik.peak.ui.language.LanguageDialog
import dev.tomislavmiksik.peak.ui.language.languageName
import dev.tomislavmiksik.peak.ui.onboarding.formatKcal
import dev.tomislavmiksik.peak.ui.onboarding.titleRes
import dev.tomislavmiksik.peak.ui.onboarding.weekLabel
import dev.tomislavmiksik.peak.ui.profile.components.ComingSoonRow
import dev.tomislavmiksik.peak.ui.profile.components.EditGoalSheet
import dev.tomislavmiksik.peak.ui.profile.components.EditProfileSheet
import dev.tomislavmiksik.peak.ui.profile.components.HealthConnectRow
import dev.tomislavmiksik.peak.ui.profile.components.RowIcon
import dev.tomislavmiksik.peak.ui.profile.components.SettingsRow
import dev.tomislavmiksik.peak.ui.profile.components.TrackingDialog
import dev.tomislavmiksik.peak.ui.profile.components.UnitsDialog
import dev.tomislavmiksik.peak.ui.profile.components.label
import dev.tomislavmiksik.peak.ui.profile.components.unitsSummary
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat

/** Profile and settings (TOM-114), opened from the Home avatar. */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onOpenMyRegimen: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenImportExport: () -> Unit = {},
    onOpenCalculator: (CalculatorMode) -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted -> viewModel.trySendAction(ProfileAction.PermissionsResult(granted)) }

    // Also catches the person coming back from Health Connect's screens or Google Play.
    LifecycleResumeEffect(viewModel) {
        viewModel.trySendAction(ProfileAction.Resumed)
        onPauseOrDispose {}
    }

    EventsEffect(viewModel) { event ->
        when (event) {
            is ProfileEvent.LaunchPermissionRequest -> permissionLauncher.launch(event.permissions)
            ProfileEvent.OpenHealthConnectSettings -> context.openHealthConnectSettings()
            ProfileEvent.OpenHealthConnectInstall -> context.openHealthConnectInstall()
            is ProfileEvent.ComposeFeedback -> if (!context.composeFeedback(event.version)) {
                viewModel.trySendAction(ProfileAction.FeedbackAppMissing)
            }

            ProfileEvent.ShowSaved -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val visuals = ToneSnackbarVisuals(
                    message = context.getString(R.string.profile_saved),
                    tone = SnackbarTone.Success,
                    actionLabel = context.getString(R.string.profile_undo),
                )
                if (snackbarHostState.showSnackbar(visuals) == SnackbarResult.ActionPerformed) {
                    viewModel.trySendAction(ProfileAction.Undo)
                }
            }

            ProfileEvent.ShowWriteFailed -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(context.getString(R.string.profile_save_failed), SnackbarTone.Error),
                )
            }

            ProfileEvent.ShowNoEmailApp -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    ToneSnackbarVisuals(context.getString(R.string.profile_feedback_no_app), SnackbarTone.Neutral),
                )
            }
        }
    }

    // Peak's language is Android's per-app language, not ViewModel state (TOM-138). OK recreates
    // the activity in the new language, which reads it again; the dialog doesn't reopen.
    val language = remember { AppLanguages.current() }
    var languageDialogOpen by remember { mutableStateOf(false) }

    CalculatorSavedSnackbar(snackbarHostState)
    BlockOfferSheetHost(snackbarHostState)

    ProfileContent(
        state = state,
        onAction = viewModel::trySendAction,
        onOpenCalculator = onOpenCalculator,
        onBack = onBack,
        onOpenMyRegimen = onOpenMyRegimen,
        onOpenImportExport = onOpenImportExport,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
        language = language,
        onLanguageClick = { languageDialogOpen = true },
    )

    if (languageDialogOpen) {
        LanguageDialog(
            current = language,
            systemLanguage = AppLanguages.systemLanguage(context),
            onConfirm = { picked ->
                languageDialogOpen = false
                if (picked != language) AppLanguages.set(picked)
            },
            onDismiss = { languageDialogOpen = false },
        )
    }
}

/** A new email to Peak's feedback address; false when the phone has no email app. */
private fun Context.composeFeedback(version: AppVersion): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(getString(R.string.profile_feedback_email)))
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.profile_feedback_subject, version.name, version.code))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

@Composable
private fun ProfileContent(
    state: ProfileState,
    onAction: (ProfileAction) -> Unit,
    onBack: () -> Unit,
    onOpenMyRegimen: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenImportExport: () -> Unit = {},
    onOpenCalculator: (CalculatorMode) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    language: AppLanguage = AppLanguage.System,
    onLanguageClick: () -> Unit = {},
) {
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
                .verticalScroll(rememberScrollState())
                .padding(bottom = PeakSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .padding(start = PeakSpacing.sm, top = PeakSpacing.sm)
                    .testTag("profile-back"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
            }
            ScreenHeader(
                title = stringResource(R.string.profile_title),
                modifier = Modifier.testTag("profile-title"),
            )
            val horizontal = Modifier.padding(horizontal = PeakSpacing.lg)
            val user = state.user
            when {
                state.isError -> Text(
                    text = stringResource(R.string.profile_error),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = horizontal.testTag("profile-error"),
                )

                state.isLoading || user == null -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.testTag("profile-loading"))
                }

                else -> {
                    HeaderCard(user, state.units, state.latestWeightKg, onAction, horizontal)
                    GoalsCard(user, state.units, onAction, { onOpenCalculator(CalculatorMode.Goal) }, horizontal)
                    NutritionCard(
                        tracking = state.tracking,
                        onOpenMyRegimen = onOpenMyRegimen,
                        onRecalculate = { onOpenCalculator(CalculatorMode.Recalculate) },
                        onAction = onAction,
                        modifier = horizontal,
                    )
                    YourDataCard(state.healthConnect, onAction, onOpenImportExport, horizontal)
                    PreferencesCard(state.units, language, onAction, onLanguageClick, horizontal)
                    AboutCard(state.version, onAction, horizontal)
                }
            }
        }
    }

    when (val editor = state.editor) {
        is ProfileEditor.Profile -> EditProfileSheet(editor, onAction)
        is ProfileEditor.Goal -> EditGoalSheet(editor, onAction)
        is ProfileEditor.UnitsDraft -> UnitsDialog(editor.units, onAction)
        ProfileEditor.Tracking -> TrackingDialog(
            current = state.tracking,
            onConfirm = { onAction(ProfileAction.TrackingPicked(it)) },
            onDismiss = { onAction(ProfileAction.TrackingDismiss) },
        )
        null -> Unit
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

// region Header card

@Composable
private fun HeaderCard(
    user: User,
    units: Units,
    latestWeightKg: Double?,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier,
) {
    val parts = listOfNotNull(
        user.height?.let { UnitFormat.height(it, units.length).asString() },
        latestWeightKg?.let { UnitFormat.weight(it, units.weight).asString() },
        user.goalWeightKg?.let {
            stringResource(R.string.profile_summary_goal, UnitFormat.weight(it, units.weight).asString())
        },
    )
    val summary = parts.takeIf { it.isNotEmpty() }
        ?.joinToString(stringResource(R.string.profile_summary_separator))
        ?: stringResource(R.string.profile_add_details)
    HomeCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        ) {
            Avatar(user.name)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.name ?: stringResource(R.string.profile_add_name),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("profile-name"),
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("profile-summary"),
                )
            }
            IconButton(
                onClick = { onAction(ProfileAction.EditProfileClick) },
                modifier = Modifier.testTag("profile-edit"),
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.profile_edit_profile))
            }
        }
    }
}

@Composable
private fun Avatar(name: String?) {
    val initials = name?.initials()
    // TOM-150: the weight family's soft tint, as the mock-up's avatar.
    val family = PeakTheme.extendedColors.data.weight
    Surface(
        shape = CircleShape,
        color = family.soft,
        contentColor = family.onSoft,
    ) {
        // No fixed size: the circle wraps its content with padding and is made square around it.
        Box(contentAlignment = Alignment.Center, modifier = Modifier.squareAroundContent().padding(PeakSpacing.md)) {
            if (initials.isNullOrEmpty()) {
                Icon(Icons.Default.Person, contentDescription = null)
            } else {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("profile-initials"),
                )
            }
        }
    }
}

/** Measures the content and lays it out in a square as big as its longer side, centred. */
private fun Modifier.squareAroundContent(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val side = maxOf(placeable.width, placeable.height)
    layout(side, side) {
        placeable.place((side - placeable.width) / 2, (side - placeable.height) / 2)
    }
}

private fun String.initials(): String =
    split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

// endregion

// region Goals

@Composable
private fun GoalsCard(
    user: User,
    units: Units,
    onAction: (ProfileAction) -> Unit,
    onOpenGoal: () -> Unit,
    modifier: Modifier,
) {
    val integer = NumberFormat.getIntegerInstance()
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.xs) {
        CardTitle(stringResource(R.string.profile_goals))
        SettingsRow(
            title = stringResource(R.string.profile_goal_steps),
            subtitle = stringResource(R.string.profile_goal_steps_sub),
            value = integer.format(user.goalSteps),
            tag = "profile-goal-steps",
            onClick = { onAction(ProfileAction.GoalClick(GoalKind.Steps)) },
        )
        SettingsRow(
            title = stringResource(R.string.profile_goal_cardio),
            subtitle = stringResource(R.string.profile_goal_cardio_sub),
            value = stringResource(R.string.profile_minutes, integer.format(user.goalCardioMinutesWeekly)),
            tag = "profile-goal-cardio",
            onClick = { onAction(ProfileAction.GoalClick(GoalKind.Cardio)) },
        )
        SettingsRow(
            title = stringResource(R.string.profile_goal_weight),
            subtitle = stringResource(R.string.profile_goal_weight_sub),
            value = user.goalWeightKg?.let { UnitFormat.weight(it, units.weight).asString() }
                ?: stringResource(R.string.profile_not_set),
            tag = "profile-goal-weight",
            onClick = { onAction(ProfileAction.GoalClick(GoalKind.GoalWeight)) },
        )
        GoalAndPaceRow(user, onOpenGoal)
    }
}

/** The goal picked on Your goal with its daily calories, or "Not set" (TOM-125). */
@Composable
private fun GoalAndPaceRow(user: User, onClick: () -> Unit) {
    val goal = user.weightGoal
    val kcal = user.goalKcal?.formatKcal()
    val pace = user.weightGoalPace
    SettingsRow(
        title = stringResource(R.string.profile_goal_pace),
        subtitle = goal?.let {
            val name = stringResource(it.titleRes())
            when {
                user.goalKcalIsOwn -> stringResource(R.string.profile_goal_pace_own, name)
                pace == null -> name
                else -> stringResource(R.string.profile_goal_pace_sub, name, pace.weekLabel())
            }
        },
        value = when {
            goal == null || kcal == null -> stringResource(R.string.profile_not_set)
            // The person's own number is exact; Peak's is an estimate.
            user.goalKcalIsOwn -> stringResource(R.string.profile_goal_pace_kcal, kcal)
            else -> stringResource(R.string.onboarding_goal_kcal_short, kcal)
        },
        tag = "profile-goal-pace",
        onClick = onClick,
    )
}

// endregion

// region Nutrition, Data, About

@Composable
private fun NutritionCard(
    tracking: NutritionTracking,
    onOpenMyRegimen: () -> Unit,
    onRecalculate: () -> Unit,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier,
) {
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.xs) {
        CardTitle(stringResource(R.string.profile_nutrition))
        SettingsRow(
            title = stringResource(R.string.profile_my_regimen),
            subtitle = stringResource(R.string.profile_my_regimen_sub),
            tag = "profile-my-regimen",
            onClick = onOpenMyRegimen,
        )
        SettingsRow(
            title = stringResource(R.string.profile_recalculate),
            subtitle = stringResource(
                if (tracking == NutritionTracking.Macros) {
                    R.string.profile_recalculate_sub_macros
                } else {
                    R.string.profile_recalculate_sub
                },
            ),
            tag = "profile-recalculate",
            onClick = onRecalculate,
        )
        // Blocks, or Calories and macros (TOM-137).
        SettingsRow(
            title = stringResource(R.string.profile_tracking),
            subtitle = stringResource(R.string.profile_tracking_sub),
            value = tracking.label(),
            tag = "profile-tracking",
            onClick = { onAction(ProfileAction.TrackingClick) },
        )
    }
}

@Composable
private fun YourDataCard(
    healthConnect: HealthConnectStatus?,
    onAction: (ProfileAction) -> Unit,
    onOpenImportExport: () -> Unit,
    modifier: Modifier,
) {
    val data = PeakTheme.extendedColors.data
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.xs) {
        CardTitle(stringResource(R.string.profile_your_data))
        HealthConnectRow(healthConnect, onAction, icon = RowIcon(Icons.Outlined.FavoriteBorder, data.heart))
        // TOM-150.
        SettingsRow(
            title = stringResource(R.string.profile_import_export),
            subtitle = stringResource(R.string.profile_import_export_sub),
            tag = "profile-import-export",
            icon = RowIcon(Icons.Outlined.SwapVert, data.measurements),
            onClick = onOpenImportExport,
        )
        // TOM-134: shown off until Google Drive backup is built.
        ComingSoonRow(
            title = stringResource(R.string.profile_backup),
            subtitle = stringResource(R.string.profile_backup_sub),
            tag = "profile-backup",
            withSwitch = true,
            icon = RowIcon(Icons.Outlined.CloudUpload, data.goal),
        )
    }
}

@Composable
private fun PreferencesCard(
    units: Units,
    language: AppLanguage,
    onAction: (ProfileAction) -> Unit,
    onLanguageClick: () -> Unit,
    modifier: Modifier,
) {
    val data = PeakTheme.extendedColors.data
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.xs) {
        CardTitle(stringResource(R.string.profile_preferences))
        SettingsRow(
            title = stringResource(R.string.profile_units),
            value = unitsSummary(units),
            tag = "profile-units",
            icon = RowIcon(Icons.Outlined.Straighten, data.weight),
            onClick = { onAction(ProfileAction.UnitsClick) },
        )
        SettingsRow(
            title = stringResource(R.string.profile_language),
            value = languageName(language),
            tag = "profile-language",
            icon = RowIcon(Icons.Outlined.Translate, data.weight),
            onClick = onLanguageClick,
        )
    }
}

@Composable
private fun AboutCard(version: AppVersion, onAction: (ProfileAction) -> Unit, modifier: Modifier) {
    HomeCard(modifier = modifier, verticalSpacing = PeakSpacing.xs) {
        CardTitle(stringResource(R.string.profile_about))
        SettingsRow(
            title = stringResource(R.string.profile_version),
            value = stringResource(R.string.profile_version_value, version.name, version.code),
            tag = "profile-version",
        )
        // TOM-135.
        ComingSoonRow(
            title = stringResource(R.string.profile_privacy),
            subtitle = stringResource(R.string.profile_privacy_sub),
            tag = "profile-privacy",
        )
        ComingSoonRow(title = stringResource(R.string.profile_terms), tag = "profile-terms")
        SettingsRow(
            title = stringResource(R.string.profile_feedback),
            subtitle = stringResource(R.string.profile_feedback_sub),
            tag = "profile-feedback",
            onClick = { onAction(ProfileAction.FeedbackClick) },
        )
        // TOM-139.
        ComingSoonRow(
            title = stringResource(R.string.profile_licenses),
            subtitle = stringResource(R.string.profile_licenses_sub),
            tag = "profile-licenses",
        )
    }
}

// endregion

//region Previews
private val previewVersion = AppVersion("1.0.0", 42)

private fun previewState(
    user: User = User(),
    units: Units = Units(),
    latestWeightKg: Double? = null,
    healthConnect: HealthConnectStatus? = HealthConnectStatus.Connected,
) = ProfileState(
    version = previewVersion,
    isLoading = false,
    user = user,
    units = units,
    latestWeightKg = latestWeightKg,
    healthConnect = healthConnect,
)

private val filledUser = User(
    name = "Tomislav Miksik",
    height = 186.0,
    goalWeightKg = 90.0,
    weightGoal = WeightGoal.LOSE,
    weightGoalPace = GoalPace.KG_0_5,
    goalKcal = 2220,
)

@Composable
private fun ProfilePreview(state: ProfileState, language: AppLanguage = AppLanguage.System) = PeakPreview {
    ProfileContent(state = state, onAction = {}, onBack = {}, onOpenMyRegimen = {}, language = language)
}

/** Peak set to Hrvatski (TOM-138): the screen in Croatian, and the Language row says so. */
@Preview(locale = "hr", name = "In Croatian")
@PreviewFontScale
@Composable
private fun ProfileCroatianPreview() =
    ProfilePreview(previewState(user = filledUser, latestWeightKg = 94.1), language = AppLanguage.Croatian)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ProfileNewInstallPreview() = ProfilePreview(previewState())

@PreviewLightDark
@Composable
private fun ProfileFilledPreview() = ProfilePreview(previewState(user = filledUser, latestWeightKg = 94.1))

@PreviewLightDark
@Composable
private fun ProfileImperialPreview() = ProfilePreview(
    previewState(
        user = filledUser.copy(goalKcal = 1800, goalKcalIsOwn = true),
        units = Units(WeightUnit.LBS, LengthUnit.IN, DistanceUnit.MI),
        latestWeightKg = 94.1,
    ),
)

@PreviewLightDark
@Composable
private fun ProfileMacrosPreview() = ProfilePreview(previewState().copy(tracking = NutritionTracking.Macros))

@PreviewLightDark
@Composable
private fun ProfileTrackingDialogPreview() =
    ProfilePreview(previewState().copy(editor = ProfileEditor.Tracking))

@PreviewLightDark
@Composable
private fun ProfileNotConnectedPreview() =
    ProfilePreview(previewState(healthConnect = HealthConnectStatus.NoPermission))

@PreviewLightDark
@Composable
private fun ProfileNotInstalledPreview() =
    ProfilePreview(previewState(healthConnect = HealthConnectStatus.NotInstalled))

@PreviewLightDark
@Composable
private fun ProfileLoadingPreview() = ProfilePreview(ProfileState(version = previewVersion))

@PreviewLightDark
@Composable
private fun ProfileErrorPreview() =
    ProfilePreview(ProfileState(version = previewVersion, isLoading = false, isError = true))
//endregion
