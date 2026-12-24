package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SportsGymnastics
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.ExerciseCategory
import dev.tomislavmiksik.peak.core.domain.model.ExerciseSession
import dev.tomislavmiksik.peak.ui.base.components.PeakCard
import dev.tomislavmiksik.peak.ui.base.components.squareToContent
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun RecentActivityCard(
    sessions: List<ExerciseSession>,
    onAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    PeakCard(modifier = modifier, verticalSpacing = PeakSpacing.sm) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_recent_title),
                style = MaterialTheme.typography.titleMedium,
                // Weighted so the heading wraps before it squeezes the All button.
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = onAllClick) {
                Text(stringResource(R.string.home_recent_all))
            }
        }
        if (sessions.isEmpty()) {
            Text(
                text = stringResource(R.string.home_recent_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column {
                sessions.forEachIndexed { index, session ->
                    SessionRow(session, today)
                    if (index < sessions.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(session: ExerciseSession, today: LocalDate) {
    val style = session.category.style()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .padding(vertical = PeakSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
    ) {
        Surface(
            shape = CircleShape,
            color = style.container,
            contentColor = style.content,
        ) {
            // 24 dp icon and 8 dp around it: a 40 dp circle.
            Box(
                modifier = Modifier
                    .squareToContent()
                    .padding(PeakSpacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Icon(style.icon, contentDescription = null)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.title ?: stringResource(style.label),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
            )
            Text(
                text = sessionMeta(session, today),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Text(
            text = formatDuration(Duration.between(session.startTime, session.endTime).toMinutes()),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
private fun sessionMeta(session: ExerciseSession, today: LocalDate): String {
    val start = session.startTime.atZone(ZoneId.systemDefault())
    val time = start.format(DateTimeFormatter.ofPattern("HH:mm"))
    val day = when (start.toLocalDate()) {
        today -> stringResource(R.string.home_recent_today, time)
        today.minusDays(1) -> stringResource(R.string.home_recent_yesterday, time)
        else -> stringResource(
            R.string.home_recent_day,
            start.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]),
            time,
        )
    }
    return session.sourceApp?.let { stringResource(R.string.home_recent_meta, day, it) } ?: day
}

private data class CategoryStyle(
    val icon: ImageVector,
    val label: Int,
    val container: Color,
    val content: Color,
)

@Composable
private fun ExerciseCategory.style(): CategoryStyle {
    // The data tint's soft fill (TOM-146); Other has no tint and stays neutral.
    val family = dataFamily(PeakTheme.extendedColors.data)
    val container = family?.soft ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val content = family?.onSoft ?: MaterialTheme.colorScheme.onSurfaceVariant
    val (icon, label) = when (this) {
        ExerciseCategory.Strength -> Icons.Outlined.FitnessCenter to R.string.home_recent_strength
        ExerciseCategory.Cardio -> Icons.Outlined.FavoriteBorder to R.string.home_recent_cardio
        ExerciseCategory.Walking -> Icons.AutoMirrored.Outlined.DirectionsWalk to R.string.home_recent_walking
        ExerciseCategory.Running -> Icons.AutoMirrored.Outlined.DirectionsRun to R.string.home_recent_running
        ExerciseCategory.Cycling -> Icons.AutoMirrored.Outlined.DirectionsBike to R.string.home_recent_cycling
        ExerciseCategory.Other -> Icons.Outlined.SportsGymnastics to R.string.home_recent_other
    }
    return CategoryStyle(icon, label, container, content)
}

//region Previews
@Preview(widthDp = 390)
@PreviewLightDark
@PreviewFontScale
@Composable
private fun RecentActivityCard_default_preview() {
    val today = LocalDate.of(2026, 12, 1)
    val zone = ZoneId.systemDefault()
    fun at(day: LocalDate, hour: Int, minute: Int) = day.atTime(hour, minute).atZone(zone).toInstant()
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            RecentActivityCard(
                sessions = listOf(
                    ExerciseSession(
                        id = "1",
                        title = "Push A",
                        category = ExerciseCategory.Strength,
                        startTime = at(today, 18, 5),
                        endTime = at(today, 19, 29),
                        sourceApp = "Hevy",
                    ),
                    ExerciseSession(
                        id = "2",
                        title = null,
                        category = ExerciseCategory.Cardio,
                        startTime = at(today, 19, 30),
                        endTime = at(today, 20, 0),
                        sourceApp = null,
                    ),
                    ExerciseSession(
                        id = "3",
                        title = null,
                        category = ExerciseCategory.Walking,
                        startTime = at(today.minusDays(1), 12, 10),
                        endTime = at(today.minusDays(1), 12, 52),
                        sourceApp = "Pixel Watch",
                    ),
                    ExerciseSession(
                        id = "4",
                        title = null,
                        category = ExerciseCategory.Running,
                        startTime = at(today.minusDays(2), 7, 0),
                        endTime = at(today.minusDays(2), 7, 35),
                        sourceApp = null,
                    ),
                    ExerciseSession(
                        id = "5",
                        title = null,
                        category = ExerciseCategory.Cycling,
                        startTime = at(today.minusDays(3), 17, 15),
                        endTime = at(today.minusDays(3), 18, 20),
                        sourceApp = null,
                    ),
                    ExerciseSession(
                        id = "6",
                        title = null,
                        category = ExerciseCategory.Other,
                        startTime = at(today.minusDays(4), 9, 0),
                        endTime = at(today.minusDays(4), 9, 40),
                        sourceApp = null,
                    ),
                ),
                onAllClick = {},
                today = today,
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}

@Preview(widthDp = 390)
@Composable
private fun RecentActivityCard_empty_preview() {
    PeakTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            RecentActivityCard(
                sessions = emptyList(),
                onAllClick = {},
                modifier = Modifier.padding(PeakSpacing.lg),
            )
        }
    }
}
//endregion
