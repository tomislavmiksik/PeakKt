package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

/**
 * The header every top-level screen starts with: a small [subtitle] (a date, a period) above the
 * screen's [title], and an optional [action] at the end.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: HeaderAction? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = PeakSpacing.xl,
                end = PeakSpacing.lg,
                top = PeakSpacing.lg,
                bottom = PeakSpacing.sm,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Weighted so a long title or a large font wraps the text instead of squeezing the action.
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = PeakSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(PeakSpacing.xxs),
        ) {
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("header-subtitle"),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .testTag("header-title")
                    .semantics { heading() },
            )
        }
        when (action) {
            is HeaderAction.Avatar -> HeaderAvatar(action)
            is HeaderAction.Settings -> IconButton(
                onClick = action.onClick,
                modifier = Modifier.testTag("header-settings"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            null -> Unit
        }
    }
}

@Composable
private fun HeaderAvatar(action: HeaderAction.Avatar) {
    val description = stringResource(R.string.header_avatar_description)
    // The weight tint, as the Profile avatar (TOM-149, TOM-150).
    val tint = PeakTheme.extendedColors.data.weight
    Surface(
        onClick = action.onClick,
        shape = CircleShape,
        color = tint.soft,
        contentColor = tint.onSoft,
        modifier = Modifier
            .testTag("header-avatar")
            .semantics {
                contentDescription = description
                role = Role.Button
            },
    ) {
        // Padding around the icon or initials, squared, at least a touch target: 48 dp at the
        // default text size, larger when the initials grow.
        Box(
            modifier = Modifier
                .sizeIn(minWidth = PeakSpacing.touchTarget, minHeight = PeakSpacing.touchTarget)
                .squareToContent()
                .padding(PeakSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            val initials = action.userName?.initials()
            if (initials.isNullOrEmpty()) {
                Icon(Icons.Default.Person, contentDescription = null)
            } else {
                Text(text = initials, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

private fun String.initials(): String =
    split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun ScreenHeaderAvatarPreview() = PeakPreview {
    ScreenHeader(
        title = "Hi, Tomislav",
        subtitle = "Tuesday, December 1",
        action = HeaderAction.Avatar(userName = "Tomislav Mikšik", onClick = {}),
    )
}

@PreviewLightDark
@Composable
private fun ScreenHeaderAvatarNoNamePreview() = PeakPreview {
    ScreenHeader(
        title = "Hi",
        subtitle = "Tuesday, December 1",
        action = HeaderAction.Avatar(userName = null, onClick = {}),
    )
}

@PreviewLightDark
@Composable
private fun ScreenHeaderSettingsPreview() = PeakPreview {
    ScreenHeader(
        title = "Activity",
        subtitle = "This week",
        action = HeaderAction.Settings(onClick = {}),
    )
}

@PreviewLightDark
@Composable
private fun ScreenHeaderLongTitlePreview() = PeakPreview {
    ScreenHeader(
        title = "Measurements and progress photos",
        subtitle = "Since you started, 14 weeks ago",
        action = HeaderAction.Settings(onClick = {}),
    )
}

@PreviewLightDark
@Composable
private fun ScreenHeaderTitleOnlyPreview() = PeakPreview {
    ScreenHeader(title = "Progress")
}
//endregion
