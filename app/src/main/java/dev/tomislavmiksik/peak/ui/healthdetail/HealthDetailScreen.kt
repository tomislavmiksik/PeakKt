package dev.tomislavmiksik.peak.ui.healthdetail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.health.connect.client.PermissionController
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DetailPeriod
import dev.tomislavmiksik.peak.core.domain.model.EnergyDayReport
import dev.tomislavmiksik.peak.core.domain.model.EnergyRangeReport
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.HeartDayReport
import dev.tomislavmiksik.peak.core.domain.model.HeartRangeReport
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepRangeReport
import dev.tomislavmiksik.peak.core.domain.model.StepsDayReport
import dev.tomislavmiksik.peak.core.domain.model.StepsRangeReport
import dev.tomislavmiksik.peak.ui.base.EventsEffect
import dev.tomislavmiksik.peak.ui.base.components.EmptyState
import dev.tomislavmiksik.peak.ui.base.components.EmptyStateAction
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.PeakTabs
import dev.tomislavmiksik.peak.ui.base.openHealthConnectInstall
import dev.tomislavmiksik.peak.ui.base.openHealthConnectSettings
import dev.tomislavmiksik.peak.ui.progress.history.HistoryHeader
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import java.time.LocalDate

/** One of Home's Health Connect numbers over a day, a week or a month (TOM-155). */
@Composable
fun HealthDetailScreen(
    onBack: () -> Unit,
    onOpenDay: (HealthMetric, LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HealthDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.stateFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { viewModel.trySendAction(HealthDetailAction.PermissionsAnswered) }

    // Also after Health Connect's settings, Google Play, or a night in the background.
    LifecycleResumeEffect(viewModel) {
        viewModel.trySendAction(HealthDetailAction.Resume)
        onPauseOrDispose {}
    }
    EventsEffect(viewModel) { event ->
        when (event) {
            is HealthDetailEvent.RequestPermissions -> permissionLauncher.launch(event.permissions)
            HealthDetailEvent.OpenHealthConnectSettings -> context.openHealthConnectSettings()
        }
    }
    HealthDetailContent(
        state = state,
        onAction = viewModel::trySendAction,
        onBack = onBack,
        onOpenDay = { onOpenDay(state.metric, it) },
        onInstall = { context.openHealthConnectInstall() },
        modifier = modifier,
    )
}

@Composable
private fun HealthDetailContent(
    state: HealthDetailState,
    onAction: (HealthDetailAction) -> Unit,
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        HistoryHeader(stringResource(state.metric.title), subtitle = null, onBack = onBack, tag = "detail")
        when (state.content) {
            DetailContent.NotInstalled -> EmptyState(
                title = stringResource(R.string.home_hc_missing_title),
                body = stringResource(R.string.home_hc_missing_body),
                primaryAction = EmptyStateAction(stringResource(R.string.home_hc_get), onInstall),
            )

            DetailContent.NoAccess -> EmptyState(
                title = stringResource(R.string.detail_no_access_title),
                body = stringResource(R.string.detail_no_access_body),
                primaryAction = EmptyStateAction(
                    stringResource(if (state.hasAsked) R.string.home_hc_open_settings else R.string.detail_allow),
                ) { onAction(HealthDetailAction.Allow) },
            )

            DetailContent.Failed -> EmptyState(
                title = stringResource(R.string.home_hc_unavailable_title),
                body = stringResource(R.string.detail_failed_body),
                primaryAction = EmptyStateAction(stringResource(R.string.common_retry)) {
                    onAction(HealthDetailAction.Retry)
                },
            )

            is DetailContent.Loaded, DetailContent.Loading -> PeriodContent(state, onAction, onOpenDay)
        }
    }
}

@Composable
private fun PeriodContent(
    state: HealthDetailState,
    onAction: (HealthDetailAction) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(PeakSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "period") {
            PeakTabs(
                labels = listOf(
                    stringResource(R.string.detail_period_day),
                    stringResource(R.string.detail_period_week),
                    stringResource(R.string.detail_period_month),
                ),
                selectedIndex = state.period.ordinal,
                onSelect = { onAction(HealthDetailAction.SelectPeriod(DetailPeriod.entries[it])) },
                testTagPrefix = "detail-period",
            )
        }
        item(key = "range") {
            PeriodSwitcher(
                period = state.period,
                range = state.range,
                today = state.today,
                onEarlier = { onAction(HealthDetailAction.Earlier) },
                onLater = { onAction(HealthDetailAction.Later) },
            )
        }
        val content = state.content as? DetailContent.Loaded
        if (content == null) {
            item(key = "loading") { DetailSkeleton() }
            return@LazyColumn
        }
        if (content.mayMissHistory) {
            item(key = "history") { HistoryNote(onAllow = { onAction(HealthDetailAction.Allow) }) }
        }
        if (content.report.isEmpty) {
            item(key = "empty") { DetailEmptyCard(state.period) }
        } else {
            report(content, state, onOpenDay)
        }
    }
}

/** The card, and under a week or month its days. */
private fun LazyListScope.report(
    content: DetailContent.Loaded,
    state: HealthDetailState,
    onOpenDay: (LocalDate) -> Unit,
) {
    val unit = state.units.distance
    when (val report = content.report) {
        is StepsDayReport -> {
            item(key = "card") { StepsDayCard(report, state.stepGoal, unit, isToday = state.day == state.today) }
            item(key = "note") { DetailNote(stringResource(R.string.detail_steps_note)) }
        }

        is StepsRangeReport -> {
            item(key = "card") { StepsRangeCard(report, state.stepGoal, state.today) }
            item(key = "days") { DetailDays(stepsRows(report, state.stepGoal, unit, state.today), onOpenDay) }
            item(key = "note") { DetailNote(stringResource(R.string.detail_steps_note_days)) }
        }

        is SleepDayReport -> {
            report.night?.let { night -> item(key = "card") { SleepDayCard(night) } }
            if (report.naps.isNotEmpty()) item(key = "naps") { SleepNaps(report.naps) }
            item(key = "note") {
                DetailNote(
                    stringResource(
                        if (report.naps.isEmpty()) R.string.detail_sleep_note else R.string.detail_sleep_note_naps,
                    ),
                )
            }
        }

        is SleepRangeReport -> {
            // A week can have naps only.
            if (report.nights.isNotEmpty()) item(key = "card") { SleepRangeCard(report) }
            item(key = "days") { DetailDays(sleepRows(report), onOpenDay) }
            item(key = "note") { DetailNote(stringResource(R.string.detail_sleep_note_days)) }
        }

        is HeartDayReport -> {
            item(key = "card") { HeartDayCard(report) }
            item(key = "note") { DetailNote(stringResource(R.string.detail_heart_note)) }
        }

        is HeartRangeReport -> {
            item(key = "card") { HeartRangeCard(report, state.today) }
            item(key = "days") { DetailDays(heartRows(report, state.today), onOpenDay) }
            item(key = "note") { DetailNote(stringResource(R.string.detail_heart_note_days)) }
        }

        is EnergyDayReport -> {
            item(key = "card") { EnergyDayCard(report, isToday = state.day == state.today) }
            item(key = "note") {
                DetailNote(
                    stringResource(
                        if (report.isEstimate) R.string.detail_energy_note_estimate else R.string.detail_energy_note,
                    ),
                )
            }
        }

        is EnergyRangeReport -> {
            item(key = "card") { EnergyRangeCard(report, state.today) }
            item(key = "days") { DetailDays(energyRows(report, state.today), onOpenDay) }
            item(key = "note") { DetailNote(stringResource(R.string.detail_energy_note)) }
        }
    }
}

@get:StringRes
private val HealthMetric.title: Int
    get() = when (this) {
        HealthMetric.Steps -> R.string.detail_steps
        HealthMetric.Sleep -> R.string.detail_sleep
        HealthMetric.HeartRate -> R.string.detail_heart
        HealthMetric.Energy -> R.string.detail_energy
    }

//region Previews
@Composable
private fun DetailPreview(
    content: DetailContent,
    period: DetailPeriod = DetailPeriod.Day,
    asked: Boolean = false,
    metric: HealthMetric = HealthMetric.Steps,
) = PeakPreview {
    HealthDetailContent(
        state = HealthDetailState(
            metric = metric,
            period = period,
            day = previewDetailToday,
            today = previewDetailToday,
            content = content,
            hasAsked = asked,
        ),
        onAction = {},
        onBack = {},
        onOpenDay = {},
        onInstall = {},
    )
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun StepsDetailDayPreview() = DetailPreview(DetailContent.Loaded(previewStepsDay))

@PreviewLightDark
@PreviewFontScale
@Composable
private fun StepsDetailWeekPreview() =
    DetailPreview(DetailContent.Loaded(previewStepsRange(DetailPeriod.Week)), DetailPeriod.Week)

@PreviewLightDark
@Composable
private fun StepsDetailMonthPreview() =
    DetailPreview(DetailContent.Loaded(previewStepsRange(DetailPeriod.Month)), DetailPeriod.Month)

@PreviewLightDark
@Composable
private fun SleepDetailDayPreview() = DetailPreview(DetailContent.Loaded(previewSleepDay), metric = HealthMetric.Sleep)

@PreviewLightDark
@Composable
private fun SleepDetailOnlyNapPreview() =
    DetailPreview(DetailContent.Loaded(previewSleepDay.copy(night = null)), metric = HealthMetric.Sleep)

@PreviewLightDark
@Composable
private fun SleepDetailWeekPreview() =
    DetailPreview(DetailContent.Loaded(previewSleepWeek), DetailPeriod.Week, metric = HealthMetric.Sleep)

@PreviewLightDark
@Composable
private fun HeartDetailDayPreview() =
    DetailPreview(DetailContent.Loaded(previewHeartDay), metric = HealthMetric.HeartRate)

@PreviewLightDark
@Composable
private fun EnergyDetailWeekPreview() =
    DetailPreview(DetailContent.Loaded(previewEnergyWeek), DetailPeriod.Week, metric = HealthMetric.Energy)

@PreviewLightDark
@Composable
private fun HealthDetailEmptyPreview() = DetailPreview(
    DetailContent.Loaded(StepsDayReport(total = null, hours = emptyList()), mayMissHistory = true),
)

@PreviewLightDark
@Composable
private fun HealthDetailLoadingPreview() = DetailPreview(DetailContent.Loading)

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HealthDetailNoAccessPreview() = DetailPreview(DetailContent.NoAccess)

@PreviewLightDark
@Composable
private fun HealthDetailTurnedDownPreview() = DetailPreview(DetailContent.NoAccess, asked = true)

@PreviewLightDark
@Composable
private fun HealthDetailNotInstalledPreview() = DetailPreview(DetailContent.NotInstalled)

@PreviewLightDark
@Composable
private fun HealthDetailFailedPreview() = DetailPreview(DetailContent.Failed)
//endregion
